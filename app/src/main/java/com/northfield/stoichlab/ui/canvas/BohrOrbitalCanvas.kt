package com.northfield.stoichlab.ui.canvas

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.stoichlab.domain.ElementInfo
import com.northfield.stoichlab.ui.theme.TabularMetricLarge
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BohrOrbitalCanvas(
    element: ElementInfo,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bohr_orbits")
    val baseAngleDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bohr_angle",
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val nucleusBg = MaterialTheme.colorScheme.primaryContainer
    val onNucleus = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = modifier
            .size(216.dp)
            .semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = (size.minDimension / 2f) - 10f
            val nucleusRadius = 30.dp.toPx()
            val shellCount = element.shells.size.coerceAtLeast(1)

            drawCircle(
                color = nucleusBg,
                radius = nucleusRadius,
                center = center,
            )
            drawCircle(
                color = primary,
                radius = nucleusRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )

            element.shells.forEachIndexed { shellIdx, electronCount ->
                val t = (shellIdx + 1).toFloat() / shellCount.toFloat()
                val radius = nucleusRadius + 14.dp.toPx() + t * (maxRadius - nucleusRadius - 14.dp.toPx())
                val isValence = shellIdx == element.shells.lastIndex
                val speedFactor = if (shellIdx % 2 == 0) {
                    1f + (shellCount - shellIdx) * 0.25f
                } else {
                    -(1f + shellIdx * 0.2f)
                }
                val shellBaseRad = ((baseAngleDeg * speedFactor) % 360f) * (PI / 180.0)

                drawCircle(
                    color = if (isValence) secondary.copy(alpha = 0.7f) else ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = if (isValence) 2.dp.toPx() else 1.dp.toPx()),
                )

                val electronColor = if (isValence) secondary else primary
                val electronRadius = if (isValence) 4.2.dp.toPx() else 3.2.dp.toPx()
                for (e in 0 until electronCount) {
                    val theta = shellBaseRad + (2.0 * PI * e / electronCount.coerceAtLeast(1))
                    val ex = center.x + (radius * cos(theta)).toFloat()
                    val ey = center.y + (radius * sin(theta)).toFloat()
                    drawCircle(
                        color = electronColor,
                        radius = electronRadius,
                        center = Offset(ex, ey),
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = element.symbol,
                style = TabularMetricLarge.copy(fontSize = 19.sp, lineHeight = 22.sp),
                maxLines = 1,
                color = onNucleus,
            )
            Text(
                text = element.atomicNumber.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                maxLines = 1,
                color = onNucleus,
            )
        }
    }
}
