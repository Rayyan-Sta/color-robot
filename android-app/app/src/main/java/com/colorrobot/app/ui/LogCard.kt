// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.colorrobot.app.model.LogEntry
import com.colorrobot.app.model.LogType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

private fun colorForLogType(type: LogType): Color = when (type) {
    LogType.SENT -> Color(0xFF1E88E5)
    LogType.RECEIVED -> Color(0xFF43A047)
    LogType.ERROR -> Color(0xFFE53935)
    LogType.INFO -> Color(0xFF757575)
}

private fun prefixForLogType(type: LogType): String = when (type) {
    LogType.SENT -> "→"
    LogType.RECEIVED -> "←"
    LogType.ERROR -> "!"
    LogType.INFO -> "·"
}

@Composable
fun LogCard(
    logs: List<LogEntry>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClear) {
                    Text("Clear")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(top = 4.dp)
            ) {
                items(logs) { entry ->
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text(
                            text = timeFormat.format(Date(entry.timestampMs)),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "${prefixForLogType(entry.type)} ${entry.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorForLogType(entry.type)
                        )
                    }
                }
            }
        }
    }
}
