package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextMuted
import kotlin.math.hypot

@Composable
fun VirtualJoystick(
    labelTop: String,
    labelBottom: String,
    labelLeft: String,
    labelRight: String,
    size: Dp = 136.dp,
    testTag: String,
    onMove: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var stickOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(size)
            .testTag(testTag)
            .pointerInput(size) {
                val maxRadius = (this.size.width.coerceAtMost(this.size.height) * 0.36f).coerceAtLeast(24f)
                detectDragGestures(
                    onDragEnd = {
                        stickOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        stickOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = stickOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > maxRadius) {
                            Offset(next.x / dist * maxRadius, next.y / dist * maxRadius)
                        } else next
                        stickOffset = clamped
                        val normX = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                        // Upward drag = positive Y
                        val normY = (-clamped.y / maxRadius).coerceIn(-1f, 1f)
                        onMove(normX, normY)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension * 0.45f

            // Outer housing ring
            drawCircle(
                color = MoonBgSecondary.copy(alpha = 0.55f),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = MoonBorder.copy(alpha = 0.85f),
                radius = outerR,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            // Inner deadzone guide ring
            drawCircle(
                color = MoonBorder.copy(alpha = 0.4f),
                radius = outerR * 0.48f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Crosshair ticks
            drawLine(
                color = MoonBorder.copy(alpha = 0.35f),
                start = Offset(center.x - outerR * 0.75f, center.y),
                end = Offset(center.x + outerR * 0.75f, center.y),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = MoonBorder.copy(alpha = 0.35f),
                start = Offset(center.x, center.y - outerR * 0.75f),
                end = Offset(center.x, center.y + outerR * 0.75f),
                strokeWidth = 1.dp.toPx()
            )

            // Thumb puck
            val thumbCenter = center + stickOffset
            drawCircle(
                color = MoonPrimaryBlue.copy(alpha = 0.28f),
                radius = 25.dp.toPx(),
                center = thumbCenter
            )
            drawCircle(
                color = Color(0xFF1E2A44),
                radius = 19.dp.toPx(),
                center = thumbCenter
            )
            drawCircle(
                color = MoonPrimaryBlue,
                radius = 19.dp.toPx(),
                center = thumbCenter,
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = 5.dp.toPx(),
                center = thumbCenter
            )
        }

        // Axis micro-labels
        Text(
            text = labelTop,
            style = MaterialTheme.typography.labelSmall,
            color = MoonTextMuted,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
        )
        Text(
            text = labelBottom,
            style = MaterialTheme.typography.labelSmall,
            color = MoonTextMuted,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
        )
        Text(
            text = labelLeft,
            style = MaterialTheme.typography.labelSmall,
            color = MoonTextMuted,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 5.dp)
        )
        Text(
            text = labelRight,
            style = MaterialTheme.typography.labelSmall,
            color = MoonTextMuted,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 5.dp)
        )
    }
}
