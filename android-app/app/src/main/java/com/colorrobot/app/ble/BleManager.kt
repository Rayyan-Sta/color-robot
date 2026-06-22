// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import com.colorrobot.app.model.LogEntry
import com.colorrobot.app.model.LogType
import com.colorrobot.app.model.RobotData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Singleton responsible for all BLE communication with the ColorRobot ESP32.
 *
 * Protocol: Nordic UART Service (NUS).
 *  - RX characteristic (app -> robot, WRITE)
 *  - TX characteristic (robot -> app, NOTIFY)
 *
 * The robot chunks outgoing packets to 20 bytes, so incoming notification
 * bytes are buffered and only parsed once a full line (terminated by '\n')
 * has been received.
 */
@SuppressLint("MissingPermission") // permissions are checked by the caller (MainActivity) before connect()
object BleManager {

    private const val DEVICE_NAME = "ColorRobot"
    private val SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
    private val RX_CHAR_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
    private val TX_CHAR_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
    private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private const val SCAN_TIMEOUT_MS = 10_000L
    private const val BLE_CHUNK_SIZE = 20
    private const val BLE_CHUNK_DELAY_MS = 10L

    private val scope = CoroutineScope(Dispatchers.IO)

    private var bluetoothGatt: BluetoothGatt? = null
    private var rxCharacteristic: BluetoothGattCharacteristic? = null
    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null
    private var scanning = false

    private val incomingBuffer = StringBuilder()

    private val _bleState = MutableStateFlow<BleState>(BleState.Disconnected)
    val bleState: StateFlow<BleState> = _bleState.asStateFlow()

    private val _robotData = MutableSharedFlow<RobotData>(replay = 1)
    val robotData = _robotData.asSharedFlow()

    private val _logEvents = MutableSharedFlow<LogEntry>(extraBufferCapacity = 64)
    val logEvents = _logEvents.asSharedFlow()

    private fun log(type: LogType, text: String) {
        scope.launch {
            _logEvents.emit(LogEntry(System.currentTimeMillis(), type, text))
        }
    }

    /** Starts scanning for a device named "ColorRobot" advertising the NUS service. */
    fun connect(context: Context) {
        if (scanning || _bleState.value is BleState.Connected || _bleState.value is BleState.Connecting) return

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter

        if (adapter == null || !adapter.isEnabled) {
            _bleState.value = BleState.Error("Bluetooth is off")
            log(LogType.ERROR, "Bluetooth adapter is null or disabled")
            return
        }

        scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _bleState.value = BleState.Error("BLE scanner unavailable")
            return
        }

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        _bleState.value = BleState.Scanning
        log(LogType.INFO, "Scanning for $DEVICE_NAME...")
        scanning = true
        scanner?.startScan(listOf(filter), settings, scanCallback)

        scope.launch {
            delay(SCAN_TIMEOUT_MS)
            if (scanning) {
                stopScan()
                if (_bleState.value is BleState.Scanning) {
                    _bleState.value = BleState.Error("Robot not found — make sure it's powered on")
                    log(LogType.ERROR, "Scan timed out, robot not found")
                }
            }
        }
    }

    private fun stopScan() {
        if (scanning) {
            scanner?.stopScan(scanCallback)
            scanning = false
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            if (device.name == DEVICE_NAME || result.scanRecord?.deviceName == DEVICE_NAME) {
                stopScan()
                connectToDevice(device)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            _bleState.value = BleState.Error("Scan failed (code $errorCode)")
            log(LogType.ERROR, "BLE scan failed, code=$errorCode")
        }
    }

    private fun connectToDevice(device: BluetoothDevice) {
        _bleState.value = BleState.Connecting
        log(LogType.INFO, "Found ${device.name}, connecting...")
        bluetoothGatt = device.connectGatt(
            null,
            false,
            gattCallback,
            BluetoothDevice.TRANSPORT_LE
        )
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    log(LogType.INFO, "Connected, discovering services...")
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    val wasConnected = _bleState.value is BleState.Connected
                    _bleState.value = BleState.Disconnected
                    rxCharacteristic = null
                    incomingBuffer.clear()
                    log(LogType.INFO, "Disconnected")
                    if (wasConnected) {
                        // Auto-reconnect once after a short delay
                        scope.launch {
                            delay(2000)
                            if (_bleState.value is BleState.Disconnected) {
                                gatt.device?.let { connectToDevice(it) }
                            }
                        }
                    }
                    gatt.close()
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _bleState.value = BleState.Error("Service discovery failed")
                return
            }
            val service = gatt.getService(SERVICE_UUID)
            if (service == null) {
                _bleState.value = BleState.Error("NUS service not found on device")
                return
            }
            rxCharacteristic = service.getCharacteristic(RX_CHAR_UUID)
            val txChar = service.getCharacteristic(TX_CHAR_UUID)

            if (rxCharacteristic == null || txChar == null) {
                _bleState.value = BleState.Error("Required characteristics not found")
                return
            }

            gatt.setCharacteristicNotification(txChar, true)
            val descriptor = txChar.getDescriptor(CCCD_UUID)
            if (descriptor != null) {
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                gatt.writeDescriptor(descriptor)
            }

            _bleState.value = BleState.Connected(gatt.device.name ?: DEVICE_NAME)
            log(LogType.INFO, "Subscribed to notifications, ready")
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            val chunk = characteristic.value?.toString(Charsets.UTF_8) ?: return
            handleIncomingChunk(chunk)
        }
    }

    private fun handleIncomingChunk(chunk: String) {
        incomingBuffer.append(chunk)
        var newlineIndex = incomingBuffer.indexOf("\n")
        while (newlineIndex != -1) {
            val line = incomingBuffer.substring(0, newlineIndex).trim()
            incomingBuffer.delete(0, newlineIndex + 1)
            if (line.isNotEmpty()) {
                processLine(line)
            }
            newlineIndex = incomingBuffer.indexOf("\n")
        }
    }

    private fun processLine(line: String) {
        val parsed = RobotData.parseOrNull(line)
        if (parsed != null) {
            log(LogType.RECEIVED, line)
            scope.launch { _robotData.emit(parsed) }
        } else {
            log(LogType.ERROR, "Malformed message: $line")
        }
    }

    /** Sends a raw text command to the robot, chunked to 20 bytes with a 10ms delay between chunks. */
    fun sendCommand(command: String) {
        val gatt = bluetoothGatt
        val characteristic = rxCharacteristic
        if (gatt == null || characteristic == null || _bleState.value !is BleState.Connected) {
            log(LogType.ERROR, "Cannot send '$command' — not connected")
            return
        }

        val payload = (command + "\n").toByteArray(Charsets.UTF_8)
        log(LogType.SENT, command)

        scope.launch {
            var offset = 0
            while (offset < payload.size) {
                val end = minOf(offset + BLE_CHUNK_SIZE, payload.size)
                val chunk = payload.copyOfRange(offset, end)
                characteristic.value = chunk
                gatt.writeCharacteristic(characteristic)
                offset = end
                if (offset < payload.size) {
                    delay(BLE_CHUNK_DELAY_MS)
                }
            }
        }
    }

    fun disconnect() {
        stopScan()
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        rxCharacteristic = null
        incomingBuffer.clear()
        _bleState.value = BleState.Disconnected
        log(LogType.INFO, "Disconnected by user")
    }
}
