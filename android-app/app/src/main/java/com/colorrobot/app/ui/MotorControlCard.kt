// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val buttonSize = 72.dp

@Composable
fun MotorControlCard(
    connected: Boolean,
    lastCommand: String?,
    onForward: () -> Unit,
    onReverse: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Motor Control",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            // Row 1: Forward
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                DPadButton(
                    icon = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Forward",
                    enabled = connected,
                    onClick = onForward
                )
            }

            // Row 2: Left, Stop, Right
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DPadButton(
                    icon = Icons.Filled.ArrowBack,
                    contentDescription = "Left",
                    enabled = connected,
                    onClick = onLeft
                )
                DPadButton(
                    icon = Icons.Filled.Stop,
                    contentDescription = "Stop",
                    enabled = connected,
                    onClick = onStop,
                    containerColor = MaterialTheme.colorScheme.error
                )
                DPadButton(
                    icon = Icons.Filled.ArrowForward,
                    contentDescription = "Right",
                    enabled = connected,
                    onClick = onRight
                )
            }

            // Row 3: Reverse
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                DPadButton(
                    icon = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Reverse",
                    enabled = connected,
                    onClick = onReverse
                )
            }

            Text(
                text = "Last command: ${lastCommand ?: "—"}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun DPadButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.primary
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(buttonSize),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = containerColor)
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(32.dp))
    }
}
