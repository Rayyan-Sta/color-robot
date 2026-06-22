// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.model

import org.json.JSONException
import org.json.JSONObject

data class RobotData(
    val rawR: Int = 0,
    val rawG: Int = 0,
    val rawB: Int = 0,
    val rawC: Int = 0,
    val normR: Int = 0,
    val normG: Int = 0,
    val normB: Int = 0,
    val wbR: Float = 1.0f,
    val wbG: Float = 1.0f,
    val wbB: Float = 1.0f,
    val color: DetectedColor = DetectedColor.UNKNOWN,
    val ps3Connected: Boolean = false
) {
    companion object {
        /**
         * Parses a single line of JSON pushed by the robot, e.g.:
         * {"rr":1200,"rg":980,"rb":870,"rc":3500,"nr":210,"ng":175,"nb":155,
         *  "wbr":1.0833,"wbg":1.1250,"wbb":1.2500,"color":"RED","ps3":false}
         *
         * Returns null if the string is not valid/expected JSON so the caller
         * can log it as a raw/error line instead of crashing.
         */
        fun parseOrNull(json: String): RobotData? {
            return try {
                val obj = JSONObject(json)
                RobotData(
                    rawR = obj.optInt("rr"),
                    rawG = obj.optInt("rg"),
                    rawB = obj.optInt("rb"),
                    rawC = obj.optInt("rc"),
                    normR = obj.optInt("nr"),
                    normG = obj.optInt("ng"),
                    normB = obj.optInt("nb"),
                    wbR = obj.optDouble("wbr", 1.0).toFloat(),
                    wbG = obj.optDouble("wbg", 1.0).toFloat(),
                    wbB = obj.optDouble("wbb", 1.0).toFloat(),
                    color = DetectedColor.fromString(obj.optString("color", "UNKNOWN")),
                    ps3Connected = obj.optBoolean("ps3", false)
                )
            } catch (e: JSONException) {
                null
            }
        }
    }
}
