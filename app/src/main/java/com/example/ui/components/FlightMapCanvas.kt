package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.DroneTelemetryState
import com.example.model.FailureType
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlin.math.max

@Composable
fun FlightMapCanvas(
    telemetry: DroneTelemetryState,
    modifier: Modifier = Modifier,
    showFooterStats: Boolean = true
) {
    val gpsLost = telemetry.hasFailure(FailureType.GPS_UNAVAILABLE)

    Surface(
        modifier = modifier,
        color = MoonBgMain.copy(alpha = 0.92f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MoonBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxExtent = max(
                        120f,
                        max(
                            kotlin.math.abs(telemetry.posX - telemetry.homeX),
                            kotlin.math.abs(telemetry.posZ - telemetry.homeZ)
                        ) * 1.4f
                    )
                    val scale = (size.minDimension * 0.44f) / maxExtent

                    fun toMap(wx: Float, wz: Float): Offset = Offset(
                        x = center.x + (wx - telemetry.homeX) * scale,
                        y = center.y + (wz - telemetry.homeZ) * scale
                    )

                    // Tactical radar grid rings
                    for (r in listOf(0.33f, 0.66f, 1.0f)) {
                        drawCircle(
                            color = MoonBorder.copy(alpha = 0.35f),
                            radius = size.minDimension * 0.44f * r,
                            center = center,
                            style = Stroke(1.dp.toPx())
                        )
                    }
                    drawLine(
                        color = MoonBorder.copy(alpha = 0.3f),
                        start = Offset(center.x, 0f),
                        end = Offset(center.x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = MoonBorder.copy(alpha = 0.3f),
                        start = Offset(0f, center.y),
                        end = Offset(size.width, center.y),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Flight Breadcrumb Route
                    if (telemetry.pathPoints.size > 1) {
                        val path = Path()
                        telemetry.pathPoints.forEachIndexed { idx, (px, pz) ->
                            val pt = toMap(px, pz)
                            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                        }
                        drawPath(
                            path = path,
                            color = MoonPrimaryBlue.copy(alpha = 0.85f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Home Point Marker (H)
                    val homePt = toMap(telemetry.homeX, telemetry.homeZ)
                    drawCircle(
                        color = StatusSuccess.copy(alpha = 0.25f),
                        radius = 10.dp.toPx(),
                        center = homePt
                    )
                    drawCircle(
                        color = StatusSuccess,
                        radius = 5.dp.toPx(),
                        center = homePt
                    )

                    // Drone Marker & Heading Cone
                    val dronePt = toMap(telemetry.posX, telemetry.posZ)
                    val droneColor = if (gpsLost) StatusCritical else Color.White
                    rotate(degrees = telemetry.yawDeg, pivot = dronePt) {
                        val cone = Path().apply {
                            moveTo(dronePt.x, dronePt.y - 16.dp.toPx())
                            lineTo(dronePt.x - 10.dp.toPx(), dronePt.y + 8.dp.toPx())
                            lineTo(dronePt.x, dronePt.y + 3.dp.toPx())
                            lineTo(dronePt.x + 10.dp.toPx(), dronePt.y + 8.dp.toPx())
                            close()
                        }
                        drawPath(path = cone, color = MoonPrimaryBlue.copy(alpha = 0.32f))
                        val arrow = Path().apply {
                            moveTo(dronePt.x, dronePt.y - 9.dp.toPx())
                            lineTo(dronePt.x - 6.dp.toPx(), dronePt.y + 6.dp.toPx())
                            lineTo(dronePt.x, dronePt.y + 2.dp.toPx())
                            lineTo(dronePt.x + 6.dp.toPx(), dronePt.y + 6.dp.toPx())
                            close()
                        }
                        drawPath(path = arrow, color = droneColor)
                    }
                }

                // North indicator + GPS alert badge
                Text(
                    text = "N",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoonPrimaryBlue,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
                )
                if (gpsLost) {
                    Text(
                        text = "GPS LOST",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusCritical,
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    )
                }
            }

            if (showFooterStats) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format("%.4f, %.4f", telemetry.virtualLat, telemetry.virtualLon),
                        style = MaterialTheme.typography.labelSmall,
                        color = MoonTextMuted
                    )
                    Text(
                        text = "H: ${String.format("%.0fm", telemetry.distanceFromHomeM)} • ${String.format("%.0f° %s", telemetry.headingNormalized, telemetry.headingCardinal)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MoonTextSecondary
                    )
                }
            }
        }
    }
}
