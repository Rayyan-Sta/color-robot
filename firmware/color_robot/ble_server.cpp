// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#include "ble_server.h"
#include "config.h"
#include "sensor.h"
#include "calibration.h"
#include "motors.h"
#include "ps3_control.h"

#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>
#include <Preferences.h>

// ─────────────────────────────────────────────
//  ble_server.cpp  —  Nordic UART Service (NUS)
//
//  Classic BT  → PS3 controller  (ps3_control.cpp)
//  BLE         → Phone / Base44  (this file)
//  Both stacks run simultaneously on the ESP32.
//
//  Pairing storage:
//    Up to BLE_MAX_PAIRED device addresses are
//    saved in NVS. New devices are auto-accepted
//    until the list is full. To clear pairings,
//    send "UNPAIR" from the app.
// ─────────────────────────────────────────────

static BLEServer*         pServer       = nullptr;
static BLECharacteristic* pTxChar       = nullptr;  // ESP32 → phone (notify)
static BLECharacteristic* pRxChar       = nullptr;  // phone  → ESP32 (write)

static bool     _bleConnected  = false;
static bool     _oldConnected  = false;
static uint32_t _lastNotify    = 0;

// ── Paired address whitelist ──────────────────
static Preferences pairedPrefs;
static String pairedAddrs[BLE_MAX_PAIRED];
static int    pairedCount = 0;

static void loadPaired() {
  pairedPrefs.begin("ble_paired", true);
  pairedCount = pairedPrefs.getInt("count", 0);
  for (int i = 0; i < pairedCount; i++) {
    pairedAddrs[i] = pairedPrefs.getString(("addr" + String(i)).c_str(), "");
  }
  pairedPrefs.end();
  Serial.printf("[BLE] %d paired device(s) loaded\n", pairedCount);
}

static void savePaired() {
  pairedPrefs.begin("ble_paired", false);
  pairedPrefs.putInt("count", pairedCount);
  for (int i = 0; i < pairedCount; i++) {
    pairedPrefs.putString(("addr" + String(i)).c_str(), pairedAddrs[i]);
  }
  pairedPrefs.end();
}

static bool isPaired(const String& addr) {
  for (int i = 0; i < pairedCount; i++) {
    if (pairedAddrs[i] == addr) return true;
  }
  return false;
}

static bool addPaired(const String& addr) {
  if (isPaired(addr)) return true;           // already stored
  if (pairedCount >= BLE_MAX_PAIRED) {
    Serial.println("[BLE] Paired list full — send UNPAIR to clear");
    return false;
  }
  pairedAddrs[pairedCount++] = addr;
  savePaired();
  Serial.printf("[BLE] Paired + saved: %s (%d/%d slots)\n",
                addr.c_str(), pairedCount, BLE_MAX_PAIRED);
  return true;
}

static void clearPaired() {
  pairedCount = 0;
  pairedPrefs.begin("ble_paired", false);
  pairedPrefs.clear();
  pairedPrefs.end();
  Serial.println("[BLE] All pairings cleared");
}

// ── Build sensor JSON string ──────────────────
static String buildSensorJson() {
  sensorRead();
  uint8_t nr, ng, nb;
  sensorGetNormalized(nr, ng, nb);
  DetectedColor color = sensorClassify(nr, ng, nb);

  float wr, wg, wb;
  calibrationGet(wr, wg, wb);

  String j = "{";
  j += "\"rr\":"  + String(sensorGetRawR()) + ",";
  j += "\"rg\":"  + String(sensorGetRawG()) + ",";
  j += "\"rb\":"  + String(sensorGetRawB()) + ",";
  j += "\"rc\":"  + String(sensorGetClear()) + ",";
  j += "\"nr\":"  + String(nr) + ",";
  j += "\"ng\":"  + String(ng) + ",";
  j += "\"nb\":"  + String(nb) + ",";
  j += "\"wbr\":" + String(wr, 4) + ",";
  j += "\"wbg\":" + String(wg, 4) + ",";
  j += "\"wbb\":" + String(wb, 4) + ",";
  j += "\"color\":\"" + String(colorName(color)) + "\",";
  j += "\"ps3\":" + String(controllerConnected() ? "true" : "false");
  j += "}\n";
  return j;
}

// ── Command handler ───────────────────────────
static void handleCommand(const String& cmd) {
  Serial.printf("[BLE] CMD: %s\n", cmd.c_str());

  if (cmd == "CALIBRATE") {
    sensorRead();
    bool ok = calibrationCapture();
    float wr, wg, wb;
    calibrationGet(wr, wg, wb);
    String resp = ok
      ? "{\"ok\":true,\"wbr\":" + String(wr,4) + ",\"wbg\":" + String(wg,4) + ",\"wbb\":" + String(wb,4) + "}\n"
      : "{\"ok\":false}\n";
    bleSend(resp);

  } else if (cmd == "RESET") {
    calibrationReset();
    bleSend("{\"ok\":true,\"msg\":\"WB reset\"}\n");

  } else if (cmd.startsWith("SET_WB:")) {
    // SET_WB:1.0000,1.0000,1.0000 — manual white-balance multipliers
    int c1 = cmd.indexOf(',', 7);
    int c2 = cmd.indexOf(',', c1 + 1);
    if (c1 > 7 && c2 > c1) {
      float r = cmd.substring(7, c1).toFloat();
      float g = cmd.substring(c1 + 1, c2).toFloat();
      float b = cmd.substring(c2 + 1).toFloat();
      calibrationSave(r, g, b);
      String resp = "{\"ok\":true,\"wbr\":" + String(r, 4) +
                    ",\"wbg\":" + String(g, 4) + ",\"wbb\":" + String(b, 4) + "}\n";
      bleSend(resp);
    } else {
      bleSend("{\"ok\":false,\"err\":\"SET_WB format: SET_WB:r,g,b\"}\n");
    }

  } else if (cmd == "DATA") {
    bleSend(buildSensorJson());

  } else if (cmd == "UNPAIR") {
    clearPaired();
    bleSend("{\"ok\":true,\"msg\":\"All pairings cleared\"}\n");

  } else if (cmd == "MOTOR:FWD")   { moveForward(SPEED_MAX);   bleSend("{\"motor\":\"FWD\"}\n");
  } else if (cmd == "MOTOR:REV")   { moveBackward(SPEED_MAX);  bleSend("{\"motor\":\"REV\"}\n");
  } else if (cmd == "MOTOR:LEFT")  { turnLeft(SPEED_TURN);     bleSend("{\"motor\":\"LEFT\"}\n");
  } else if (cmd == "MOTOR:RIGHT") { turnRight(SPEED_TURN);    bleSend("{\"motor\":\"RIGHT\"}\n");
  } else if (cmd == "MOTOR:STOP")  { stopAll();                bleSend("{\"motor\":\"STOP\"}\n");

  } else {
    bleSend("{\"err\":\"Unknown command: " + cmd + "\"}\n");
  }
}

// ── BLE Callbacks ─────────────────────────────
class ServerCallbacks : public BLEServerCallbacks {
  void onConnect(BLEServer* s, esp_ble_gatts_cb_param_t* param) override {
    // Get connecting device address
    char addrStr[18];
    uint8_t* addr = param->connect.remote_bda;
    snprintf(addrStr, sizeof(addrStr), "%02X:%02X:%02X:%02X:%02X:%02X",
             addr[0], addr[1], addr[2], addr[3], addr[4], addr[5]);
    String addrS = String(addrStr);

    Serial.printf("[BLE] Device connecting: %s\n", addrStr);

    // Accept new device and save to paired list
    addPaired(addrS);
    _bleConnected = true;

    // Keep advertising so second device can still connect
    // (BLE allows multiple connections, classic BT does not)
    BLEDevice::startAdvertising();
    Serial.printf("[BLE] Phone connected (%s) — still advertising for more\n", addrStr);
  }

  void onDisconnect(BLEServer* s) override {
    _bleConnected = (s->getConnectedCount() > 0);
    Serial.println("[BLE] A device disconnected");
    BLEDevice::startAdvertising(); // restart advertising
  }
};

class RxCallbacks : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic* c) override {
    String val = c->getValue().c_str();
    val.trim();
    if (val.length() > 0) {
      handleCommand(val);
    }
  }
};

// ── Public API ────────────────────────────────

void bleInit() {
  loadPaired();

  BLEDevice::init(BLE_DEVICE_NAME);
  pServer = BLEDevice::createServer();
  pServer->setCallbacks(new ServerCallbacks());

  // Create Nordic UART Service
  BLEService* pService = pServer->createService(BLE_SERVICE_UUID);

  // TX characteristic: ESP32 → phone (notify)
  pTxChar = pService->createCharacteristic(
    BLE_TX_UUID,
    BLECharacteristic::PROPERTY_NOTIFY
  );
  pTxChar->addDescriptor(new BLE2902());

  // RX characteristic: phone → ESP32 (write)
  pRxChar = pService->createCharacteristic(
    BLE_RX_UUID,
    BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_NR
  );
  pRxChar->setCallbacks(new RxCallbacks());

  pService->start();

  // Advertise
  BLEAdvertising* pAdv = BLEDevice::getAdvertising();
  pAdv->addServiceUUID(BLE_SERVICE_UUID);
  pAdv->setScanResponse(true);
  pAdv->setMinPreferred(0x06);  // helps iPhone connections
  pAdv->setMinPreferred(0x12);
  BLEDevice::startAdvertising();

  Serial.printf("[BLE] Advertising as \"%s\"\n", BLE_DEVICE_NAME);
  Serial.println("      Scan for it in your phone's BT settings or Base44 app");
  Serial.printf("      Supports up to %d paired devices\n", BLE_MAX_PAIRED);
}

bool bleConnected() {
  return _bleConnected;
}

void bleSend(String msg) {
  if (!_bleConnected || pTxChar == nullptr) return;
  // BLE MTU is typically 20 bytes; chunk if needed
  const int CHUNK = 20;
  for (int i = 0; i < (int)msg.length(); i += CHUNK) {
    String chunk = msg.substring(i, min(i + CHUNK, (int)msg.length()));
    pTxChar->setValue(chunk.c_str());
    pTxChar->notify();
    delay(10); // small gap between chunks
  }
}

void bleHandle() {
  // Reconnect guard
  if (!_bleConnected && _oldConnected) {
    delay(500);
    BLEDevice::startAdvertising();
  }
  _oldConnected = _bleConnected;

  // Push sensor data periodically when phone is connected
  if (_bleConnected && (millis() - _lastNotify >= BLE_NOTIFY_INTERVAL)) {
    _lastNotify = millis();
    bleSend(buildSensorJson());
  }
}
