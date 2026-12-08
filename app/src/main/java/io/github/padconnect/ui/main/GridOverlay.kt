/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.padconnect.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun GridOverlay(
    columns: Int,
    rows: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val lineColor = Color.White.copy(alpha = 0.16f)
        val majorLineColor = Color.White.copy(alpha = 0.32f)
        val cellWidth = size.width / columns
        val cellHeight = size.height / rows

        for (col in 0..columns) {
            val x = col * cellWidth
            drawLine(
                color = if (col % 4 == 0) majorLineColor else lineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = if (col % 4 == 0) 1.5.dp.toPx() else 1.dp.toPx()
            )
        }

        for (row in 0..rows) {
            val y = row * cellHeight
            drawLine(
                color = if (row % 4 == 0) majorLineColor else lineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = if (row % 4 == 0) 1.5.dp.toPx() else 1.dp.toPx()
            )
        }
    }
}