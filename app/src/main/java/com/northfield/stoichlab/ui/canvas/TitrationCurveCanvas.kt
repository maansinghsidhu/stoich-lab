package com.northfield.stoichlab.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.stoichlab.domain.TitrationCurveResult
import kotlin.math.abs

@Composable
fun TitrationCurveCanvas(
    curve: TitrationCurveResult,
    scrubVolumeMl: Double,
    onScrubVolumeChange: (Double) -> Unit,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainerLow
    val onSurface = MaterialTheme.colorScheme.onSurface
    val haptic = LocalHapticFeedback.current
    var lastHapticVol by remember { mutableDoubleStateOf(-10.0) }

    val updateScrubFromX: (Float, Float) -> Unit = { x, width ->
        if (width > 0f) {
            val padLeft = 28f
            val padRight = 16f
            val plotW = (width - padLeft - padRight).coerceAtLeast(1f)
            val fraction = ((x - padLeft) / plotW).coerceIn(0f, 1f)
            val vol = fraction * curve.maxVolumeMl
            if (abs(vol - curve.equivalenceVolumeMl) < 0.6 &&
                abs(lastHapticVol - curve.equivalenceVolumeMl) >= 0.6
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastHapticVol = vol
            onScrubVolumeChange(vol)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .semantics { contentDescription = accessibilityLabel }
            .pointerInput(curve.maxVolumeMl) {
                detectTapGestures { offset ->
                    updateScrubFromX(offset.x, size.width.toFloat())
                }
            }
            .pointerInput(curve.maxVolumeMl) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateScrubFromX(change.position.x, size.width.toFloat())
                }
            },
    ) {
        val padLeft = 28f
        val padRight = 16f
        val padTop = 14f
        val padBottom = 18f
        val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
        val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)

        drawRect(
            color = surfaceContainer,
            topLeft = Offset(padLeft, padTop),
            size = Size(plotW, plotH),
        )

        fun xForVol(v: Double): Float =
            padLeft + ((v / curve.maxVolumeMl).coerceIn(0.0, 1.0) * plotW).toFloat()

        fun yForPh(ph: Double): Float =
            padTop + ((1.0 - (ph / 14.0).coerceIn(0.0, 1.0)) * plotH).toFloat()

        // Indicator color transition band
        val (bandLow, bandHigh, bandColor) = when {
            curve.recommendedIndicator.contains("Phenolphthalein") ->
                Triple(8.2, 10.0, secondaryColor.copy(alpha = 0.14f))
            curve.recommendedIndicator.contains("Methyl Orange") ->
                Triple(3.1, 4.4, tertiaryColor.copy(alpha = 0.16f))
            else ->
                Triple(6.0, 7.6, primaryColor.copy(alpha = 0.14f))
        }
        val bandTopY = yForPh(bandHigh)
        val bandBotY = yForPh(bandLow)
        drawRect(
            color = bandColor,
            topLeft = Offset(padLeft, bandTopY),
            size = Size(plotW, (bandBotY - bandTopY).coerceAtLeast(2f)),
        )

        // Graduated pH gridlines (0, 2, 4, 6, 7, 8, 10, 12, 14)
        listOf(0.0, 2.0, 4.0, 6.0, 7.0, 8.0, 10.0, 12.0, 14.0).forEach { ph ->
            val y = yForPh(ph)
            val isNeutral = ph == 7.0
            drawLine(
                color = if (isNeutral) gridColor.copy(alpha = 0.9f) else gridColor.copy(alpha = 0.5f),
                start = Offset(padLeft, y),
                end = Offset(padLeft + plotW, y),
                strokeWidth = if (isNeutral) 2f else 1f,
                pathEffect = if (isNeutral) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null,
            )
        }

        // Vertical volume gridlines (quartiles)
        for (i in 0..4) {
            val x = padLeft + (plotW * i / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.45f),
                start = Offset(x, padTop),
                end = Offset(x, padTop + plotH),
                strokeWidth = 1f,
            )
        }

        // Optional Pro Diprotic Comparison Overlay
        if (curve.diproticOverlayPoints.size > 1) {
            val overlayPath = Path()
            curve.diproticOverlayPoints.forEachIndexed { idx, pt ->
                val x = xForVol(pt.volumeMl)
                val y = yForPh(pt.ph)
                if (idx == 0) overlayPath.moveTo(x, y) else overlayPath.lineTo(x, y)
            }
            drawPath(
                path = overlayPath,
                color = secondaryColor,
                style = Stroke(
                    width = 5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                ),
            )
        }

        // Primary S-curve path + subtle volumetric fill
        if (curve.points.size > 1) {
            val strokePath = Path()
            val fillPath = Path()
            curve.points.forEachIndexed { idx, pt ->
                val x = xForVol(pt.volumeMl)
                val y = yForPh(pt.ph)
                if (idx == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, padTop + plotH)
                    fillPath.lineTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            val lastX = xForVol(curve.points.last().volumeMl)
            fillPath.lineTo(lastX, padTop + plotH)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    startY = padTop,
                    endY = padTop + plotH,
                ),
            )
            drawPath(
                path = strokePath,
                color = primaryColor,
                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Equivalence point marker
        val eqX = xForVol(curve.equivalenceVolumeMl)
        val eqY = yForPh(curve.equivalencePh)
        drawLine(
            color = tertiaryColor.copy(alpha = 0.7f),
            start = Offset(eqX, padTop),
            end = Offset(eqX, padTop + plotH),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
        )
        drawCircle(
            color = tertiaryColor,
            radius = 10f,
            center = Offset(eqX, eqY),
        )
        drawCircle(
            color = surfaceContainer,
            radius = 5f,
            center = Offset(eqX, eqY),
        )

        // Interactive scrub crosshair
        val scrubPh = curve.interpolatePhAt(scrubVolumeMl)
        val scrubX = xForVol(scrubVolumeMl)
        val scrubY = yForPh(scrubPh)
        drawLine(
            color = onSurface.copy(alpha = 0.65f),
            start = Offset(scrubX, padTop),
            end = Offset(scrubX, padTop + plotH),
            strokeWidth = 2f,
        )
        drawLine(
            color = onSurface.copy(alpha = 0.4f),
            start = Offset(padLeft, scrubY),
            end = Offset(padLeft + plotW, scrubY),
            strokeWidth = 1.5f,
        )
        drawCircle(
            color = onSurface,
            radius = 9f,
            center = Offset(scrubX, scrubY),
        )
        drawCircle(
            color = primaryColor,
            radius = 5.5f,
            center = Offset(scrubX, scrubY),
        )
    }
}
