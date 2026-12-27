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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.stoichlab.domain.TitrationCurveResult
import com.northfield.stoichlab.domain.TitrationPoint
import kotlin.math.abs

private data class PlotBounds(
    val padLeft: Float = 28f,
    val padRight: Float = 16f,
    val padTop: Float = 14f,
    val padBottom: Float = 18f,
    val plotW: Float,
    val plotH: Float,
)

private data class TitrationPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val grid: Color,
    val surface: Color,
    val onSurface: Color,
)

@Composable
fun TitrationCurveCanvas(
    curve: TitrationCurveResult,
    scrubVolumeMl: Double,
    onScrubVolumeChange: (Double) -> Unit,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val palette = TitrationPalette(
        primary = MaterialTheme.colorScheme.primary,
        secondary = MaterialTheme.colorScheme.secondary,
        tertiary = MaterialTheme.colorScheme.tertiary,
        grid = MaterialTheme.colorScheme.outlineVariant,
        surface = MaterialTheme.colorScheme.surfaceContainerLow,
        onSurface = MaterialTheme.colorScheme.onSurface,
    )
    val haptic = LocalHapticFeedback.current
    var lastHapticVol by remember { mutableDoubleStateOf(-10.0) }

    val updateScrubFromX: (Float, Float) -> Unit = { x, width ->
        if (width > 0f) {
            val plotW = (width - 44f).coerceAtLeast(1f)
            val vol = (((x - 28f) / plotW).coerceIn(0f, 1f)) * curve.maxVolumeMl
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
                detectTapGestures { offset -> updateScrubFromX(offset.x, size.width.toFloat()) }
            }
            .pointerInput(curve.maxVolumeMl) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateScrubFromX(change.position.x, size.width.toFloat())
                }
            },
    ) {
        val bounds = PlotBounds(
            plotW = (size.width - 44f).coerceAtLeast(1f),
            plotH = (size.height - 32f).coerceAtLeast(1f),
        )
        drawTitrationGrid(curve, bounds, palette)
        drawTitrationCurves(curve, bounds, palette)
        drawEquivalenceAndCrosshair(curve, scrubVolumeMl, bounds, palette)
    }
}

private fun xForVol(v: Double, maxVol: Double, b: PlotBounds): Float =
    b.padLeft + ((v / maxVol).coerceIn(0.0, 1.0) * b.plotW).toFloat()

private fun yForPh(ph: Double, b: PlotBounds): Float =
    b.padTop + ((1.0 - (ph / 14.0).coerceIn(0.0, 1.0)) * b.plotH).toFloat()

private fun DrawScope.drawTitrationGrid(
    curve: TitrationCurveResult,
    b: PlotBounds,
    p: TitrationPalette,
) {
    drawRect(
        color = p.surface,
        topLeft = Offset(b.padLeft, b.padTop),
        size = Size(b.plotW, b.plotH),
    )

    val (bandLow, bandHigh, bandColor) = when {
        curve.recommendedIndicator.contains("Phenolphthalein") ->
            Triple(8.2, 10.0, p.secondary.copy(alpha = 0.14f))
        curve.recommendedIndicator.contains("Methyl Orange") ->
            Triple(3.1, 4.4, p.tertiary.copy(alpha = 0.16f))
        else ->
            Triple(6.0, 7.6, p.primary.copy(alpha = 0.14f))
    }
    val bandTopY = yForPh(bandHigh, b)
    val bandBotY = yForPh(bandLow, b)
    drawRect(
        color = bandColor,
        topLeft = Offset(b.padLeft, bandTopY),
        size = Size(b.plotW, (bandBotY - bandTopY).coerceAtLeast(2f)),
    )

    listOf(0.0, 2.0, 4.0, 6.0, 7.0, 8.0, 10.0, 12.0, 14.0).forEach { ph ->
        val y = yForPh(ph, b)
        val isNeutral = ph == 7.0
        drawLine(
            color = if (isNeutral) p.grid.copy(alpha = 0.9f) else p.grid.copy(alpha = 0.5f),
            start = Offset(b.padLeft, y),
            end = Offset(b.padLeft + b.plotW, y),
            strokeWidth = if (isNeutral) 2f else 1f,
            pathEffect = if (isNeutral) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null,
        )
    }

    for (i in 0..4) {
        val x = b.padLeft + (b.plotW * i / 4f)
        drawLine(
            color = p.grid.copy(alpha = 0.45f),
            start = Offset(x, b.padTop),
            end = Offset(x, b.padTop + b.plotH),
            strokeWidth = 1f,
        )
    }
}

private fun DrawScope.drawTitrationCurves(
    curve: TitrationCurveResult,
    b: PlotBounds,
    p: TitrationPalette,
) {
    if (curve.diproticOverlayPoints.size > 1) {
        val overlayPath = buildCurvePath(curve.diproticOverlayPoints, curve.maxVolumeMl, b)
        drawPath(
            path = overlayPath,
            color = p.secondary,
            style = Stroke(
                width = 5f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
            ),
        )
    }
    if (curve.points.size > 1) {
        val strokePath = buildCurvePath(curve.points, curve.maxVolumeMl, b)
        val fillPath = Path().apply {
            moveTo(xForVol(curve.points.first().volumeMl, curve.maxVolumeMl, b), b.padTop + b.plotH)
            curve.points.forEach { pt ->
                lineTo(xForVol(pt.volumeMl, curve.maxVolumeMl, b), yForPh(pt.ph, b))
            }
            lineTo(xForVol(curve.points.last().volumeMl, curve.maxVolumeMl, b), b.padTop + b.plotH)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(p.primary.copy(alpha = 0.22f), Color.Transparent),
                startY = b.padTop,
                endY = b.padTop + b.plotH,
            ),
        )
        drawPath(
            path = strokePath,
            color = p.primary,
            style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

private fun buildCurvePath(
    points: List<TitrationPoint>,
    maxVol: Double,
    b: PlotBounds,
): Path = Path().apply {
    points.forEachIndexed { idx, pt ->
        val x = xForVol(pt.volumeMl, maxVol, b)
        val y = yForPh(pt.ph, b)
        if (idx == 0) moveTo(x, y) else lineTo(x, y)
    }
}

private fun DrawScope.drawEquivalenceAndCrosshair(
    curve: TitrationCurveResult,
    scrubVolumeMl: Double,
    b: PlotBounds,
    p: TitrationPalette,
) {
    val eqX = xForVol(curve.equivalenceVolumeMl, curve.maxVolumeMl, b)
    val eqY = yForPh(curve.equivalencePh, b)
    drawLine(
        color = p.tertiary.copy(alpha = 0.7f),
        start = Offset(eqX, b.padTop),
        end = Offset(eqX, b.padTop + b.plotH),
        strokeWidth = 2.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
    )
    drawCircle(color = p.tertiary, radius = 10f, center = Offset(eqX, eqY))
    drawCircle(color = p.surface, radius = 5f, center = Offset(eqX, eqY))

    val scrubPh = curve.interpolatePhAt(scrubVolumeMl)
    val scrubX = xForVol(scrubVolumeMl, curve.maxVolumeMl, b)
    val scrubY = yForPh(scrubPh, b)
    drawLine(
        color = p.onSurface.copy(alpha = 0.65f),
        start = Offset(scrubX, b.padTop),
        end = Offset(scrubX, b.padTop + b.plotH),
        strokeWidth = 2f,
    )
    drawLine(
        color = p.onSurface.copy(alpha = 0.4f),
        start = Offset(b.padLeft, scrubY),
        end = Offset(b.padLeft + b.plotW, scrubY),
        strokeWidth = 1.5f,
    )
    drawCircle(color = p.onSurface, radius = 9f, center = Offset(scrubX, scrubY))
    drawCircle(color = p.primary, radius = 5.5f, center = Offset(scrubX, scrubY))
}
