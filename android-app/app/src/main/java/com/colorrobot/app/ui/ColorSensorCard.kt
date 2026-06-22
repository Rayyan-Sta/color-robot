// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.colorrobot.app.model.DetectedColor
import com.colorrobot.app.model.RobotData

fun colorFor(detected: DetectedColor): Color = when (detected) {
    DetectedColor.RED -> Color(0xFFE53935)
    DetectedColor.GREEN -> Color(0xFF43A047)
    DetectedColor.BLUE -> Color(0xFF1E88E5)
    DetectedColor.WHITE -> Color(0xFFFFFFFF)
    DetectedColor.BLACK -> Color(0xFF212121)
    DetectedColor.UNKNOWN -> Color(0xFF9E9E9E)
}

fun textColorFor(detected: DetectedColor): Color = when (detected) {
    DetectedColor.WHITE -> Color(0xFF212121)
    else -> Color.White
}

@Composable
fun ColorSensorCard(
    data: RobotData,
    connected: Boolean,
    onCalibrate: () -> Unit,
    onResetWb: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Color Sensor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .padding(top = 12.dp, bottom = 12.dp)
                    .background(colorFor(data.color), RoundedCornerShape(16.dp))
                    .border(1.dp, Color.LightGray, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = data.color.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColorFor(data.color)
                )
            }

            ModeIndicator(ps3Connected = data.ps3Connected, connected = connected)

            RgbBar(label = "R", value = data.normR, barColor = Color(0xFFE53935))
            RgbBar(label = "G", value = data.normG, barColor = Color(0xFF43A047))
            RgbBar(label = "B", value = data.normB, barColor = Color(0xFF1E88E5))

            Text(
                text = "Raw  R:${data.rawR}  G:${data.rawG}  B:${data.rawB}  C:${data.rawC}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = "WB  ×${"%.4f".format(data.wbR)}  ×${"%.4f".format(data.wbG)}  ×${"%.4f".format(data.wbB)}",
                style = MaterialTheme.typography.bodySmall
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = onCalibrate, enabled = connected, modifier = Modifier.fillMaxWidth(0.5f)) {
                    Text("Calibrate")
                }
                OutlinedButton(onClick = onResetWb, enabled = connected, modifier = Modifier.fillMaxWidth()) {
                    Text("Reset WB")
                }
            }
        }
    }
}

@Composable
private fun ModeIndicator(ps3Connected: Boolean, connected: Boolean) {
    val (label, dotColor, bgColor) = if (!connected) {
        Triple("Mode unknown", Color.Gray, Color.Gray.copy(alpha = 0.12f))
    } else if (ps3Connected) {
        Triple("PS3 controller connected — manual mode", Color(0xFF1E88E5), Color(0xFF1E88E5).copy(alpha = 0.12f))
    } else {
        Triple("No controller — autonomous color mode", Color(0xFF43A047), Color(0xFF43A047).copy(alpha = 0.12f))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, androidx.compose.foundation.shape.CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = dotColor,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun RgbBar(label: String, value: Int, barColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(text = label, modifier = Modifier.size(20.dp), fontWeight = FontWeight.Bold)
        LinearProgressIndicator(
            progress = { (value / 255f).coerceIn(0f, 1f) },
            color = barColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(8.dp)
        )
        Text(text = value.toString(), modifier = Modifier.size(36.dp))
    }
}
