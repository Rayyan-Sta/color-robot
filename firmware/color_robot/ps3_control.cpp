// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#include "ps3_control.h"
#include "config.h"
#include "motors.h"
#include <Ps3Controller.h>
#include <esp_bt.h>

// ─────────────────────────────────────────────
//  ps3_control.cpp  —  DualShock 3 / clone BT
//
//  Control mapping:
//    X button        → forward (all 4 motors)
//    Square button   → backward
//    D-pad UP        → forward
//    D-pad DOWN      → backward
//    D-pad LEFT      → turn left
//    D-pad RIGHT     → turn right
//    Left  stick Y   → left  motors (tank left side)
//    Right stick Y   → right motors (tank right side)
//    Analog sticks override buttons when pushed past DEADZONE
//
//  Pairing (one-time setup):
//    1. Flash sketch → open Serial Monitor 115200
//    2. Note printed BT MAC: "[BT] ESP32 MAC: XX:XX:XX:XX:XX:XX"
//    3. Connect controller via USB to PC
//    4. Run SixaxisPairTool → paste ESP32 MAC → click Update
//    5. Unplug USB, hold PS button → LED 1 blinks → solid = connected
//
//  If clone refuses pairing, see BLUEPAD32 note at bottom.
// ─────────────────────────────────────────────

static bool _connected = false;

// ── Analog stick mapping ──────────────────────
// PS3 lib: 0=full up, 128=center, 255=full down
// We want: positive = forward, negative = backward
static int stickToSpeed(uint8_t rawValue) {
  int v = 128 - (int)rawValue;  // center=0, up=+127, down=-127
  if (abs(v) < PS3_DEADZONE) return 0;
  // Scale deadzone edge → SPEED_MAX
  int mapped = map(abs(v), PS3_DEADZONE, 128, 0, SPEED_MAX);
  return (v > 0 ? 1 : -1) * mapped;
}

// ── Callbacks ─────────────────────────────────
static void onPs3Connect() {
  _connected = true;
  Serial.println("[PS3] Controller connected!");
  // Brief rumble to confirm
  Ps3.setRumble(80, 80);
  delay(250);
  Ps3.setRumble(0, 0);
}

static void onPs3Disconnect() {
  _connected = false;
  stopAll();
  Serial.println("[PS3] Controller disconnected — motors stopped");
}

// ── Public API ────────────────────────────────

void controllerInit() {
  // Print BT MAC so you can enter it in SixaxisPairTool
  uint8_t mac[6];
  esp_read_mac(mac, ESP_MAC_BT);
  Serial.printf("[BT] ESP32 MAC: %02X:%02X:%02X:%02X:%02X:%02X\n",
                mac[0], mac[1], mac[2], mac[3], mac[4], mac[5]);
  Serial.println("[BT] Waiting for PS3 controller...");
  Serial.println("     -> Use SixaxisPairTool on PC to write above MAC to controller");

  Ps3.attachOnConnect(onPs3Connect);
  Ps3.attachOnDisconnect(onPs3Disconnect);
  // Use the MAC defined in config.h — this must match what
  // SixaxisPairTool wrote into the controller over USB.
  Ps3.begin(PS3_BT_MAC);
}

bool controllerConnected() {
  return _connected && Ps3.isConnected();
}

void controllerUpdate() {
  if (!controllerConnected()) return;

  // ── Read analog sticks ──
  int leftSpeed  = stickToSpeed(Ps3.data.analog.stick.ly);
  int rightSpeed = stickToSpeed(Ps3.data.analog.stick.ry);
  bool analogActive = (abs(leftSpeed) > 0 || abs(rightSpeed) > 0);

  if (analogActive) {
    // Independent tank drive
    driveLeft(leftSpeed);
    driveRight(rightSpeed);
    Serial.printf("[PS3] Tank  L=%d  R=%d\n", leftSpeed, rightSpeed);
    return;
  }

  // ── Digital buttons (analog sticks not active) ──
  bool btnX      = Ps3.data.button.cross;
  bool btnSq     = Ps3.data.button.square;
  bool dpadUp    = Ps3.data.button.up;
  bool dpadDown  = Ps3.data.button.down;
  bool dpadLeft  = Ps3.data.button.left;
  bool dpadRight = Ps3.data.button.right;

  if      (btnX      || dpadUp)    { moveForward(SPEED_MAX);    Serial.println("[PS3] Forward"); }
  else if (btnSq     || dpadDown)  { moveBackward(SPEED_MAX);   Serial.println("[PS3] Backward"); }
  else if (dpadLeft)               { turnLeft(SPEED_TURN);      Serial.println("[PS3] Left"); }
  else if (dpadRight)              { turnRight(SPEED_TURN);     Serial.println("[PS3] Right"); }
  else                             { stopAll(); }
}

/*
 * ─────────────────────────────────────────────
 *  BLUEPAD32 FALLBACK (for stubborn clones)
 * ─────────────────────────────────────────────
 *  If your controller won't pair with the jvpernis PS3 lib:
 *
 *  1. Install "Bluepad32" via Arduino Library Manager
 *  2. Replace contents of ps3_control.cpp with:
 *
 *  #include <Bluepad32.h>
 *  ControllerPtr myController = nullptr;
 *
 *  void onConnected(ControllerPtr ctl) {
 *    myController = ctl;
 *    Serial.println("[BP32] Controller connected");
 *  }
 *  void onDisconnected(ControllerPtr ctl) {
 *    myController = nullptr;
 *    stopAll();
 *  }
 *  void ps3Init() {
 *    BP32.setup(&onConnected, &onDisconnected);
 *    BP32.forgetBluetoothKeys(); // optional: clear old pairings
 *  }
 *  bool ps3IsConnected() { return myController && myController->isConnected(); }
 *  void ps3Update() {
 *    BP32.update();
 *    if (!ps3IsConnected()) return;
 *    int lx = myController->axisY();   // -512 to 512
 *    int rx = myController->axisRY();
 *    driveLeft(map(lx, -512, 512, -SPEED_MAX, SPEED_MAX));
 *    driveRight(map(rx, -512, 512, -SPEED_MAX, SPEED_MAX));
 *    if (myController->a()) moveForward(SPEED_MAX);   // Cross
 *    if (myController->x()) moveBackward(SPEED_MAX);  // Square
 *  }
 *
 *  Bluepad32 handles DS3, DS4, DS5, Xbox One/360, Switch Pro,
 *  8BitDo, and most clones without any SixaxisPairTool needed.
 */
