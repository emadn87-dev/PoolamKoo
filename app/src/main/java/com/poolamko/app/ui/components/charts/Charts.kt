package com.poolamko.app.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class BarEntry(val label: String, val value: Long, val color: Color)
data class BarGroup(val label: String, val values: List<Long>)
data class LinePoint(val label: String, val value: Long)
data class DonutSlice(val label: String, val value: Long, val color: Color)

@Composable
fun BarChart(
    entries: List<BarEntry>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 150.dp,
    valueLabel: (Long) -> String,
) {
    if (entries.isEmpty()) {
        ChartEmpty(modifier)
        return
    }
    val max = entries.maxOf { it.value }.coerceAtLeast(1L)
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        entries.forEach { e ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    valueLabel(e.value),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = Alignment.BottomCenter) {
                    val frac by animateFloatAsState(
                        targetValue = (e.value.toFloat() / max.toFloat()).coerceIn(0f, 1f),
                        animationSpec = tween(700, easing = FastOutSlowInEasing),
                        label = "bar",
                    )
                    Box(
                        Modifier.fillMaxWidth(0.62f).fillMaxHeight(frac)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(e.color),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    e.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun GroupedBarChart(
    groups: List<BarGroup>,
    colors: List<Color>,
    seriesNames: List<String>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 150.dp,
) {
    if (groups.isEmpty()) {
        ChartEmpty(modifier)
        return
    }
    val max = groups.flatMap { it.values }.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Column(modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            seriesNames.forEachIndexed { i, name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(colors[i]))
                    Spacer(Modifier.width(6.dp))
                    Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            groups.forEach { g ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = Alignment.BottomCenter) {
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            g.values.forEachIndexed { i, v ->
                                val frac by animateFloatAsState(
                                    targetValue = (v.toFloat() / max.toFloat()).coerceIn(0f, 1f),
                                    animationSpec = tween(700, easing = FastOutSlowInEasing),
                                    label = "gbar",
                                )
                                Box(
                                    Modifier.weight(1f).fillMaxHeight(frac)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(colors[i % colors.size]),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        g.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun LineChart(
    points: List<LinePoint>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    if (points.size < 2) {
        ChartEmpty(modifier)
        return
    }
    val anim = remember(points) { Animatable(0f) }
    LaunchedEffect(points) { anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val progress = anim.value
    val max = points.maxOf { it.value }.coerceAtLeast(1L)
    val min = points.minOf { it.value }.coerceAtMost(0L)
    val grid = MaterialTheme.colorScheme.outlineVariant
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            val w = size.width
            val h = size.height
            val pad = 10f
            val range = (max - min).coerceAtLeast(1L).toFloat()
            fun x(i: Int) = pad + (w - 2 * pad) * (i.toFloat() / (points.size - 1))
            fun y(v: Long) = h - pad - (h - 2 * pad) * ((v - min).toFloat() / range) * progress
            for (g in 0..3) {
                val gy = pad + (h - 2 * pad) * g / 3f
                drawLine(grid, Offset(pad, gy), Offset(w - pad, gy), 1f)
            }
            val path = Path()
            points.forEachIndexed { i, p ->
                if (i == 0) path.moveTo(x(i), y(p.value)) else path.lineTo(x(i), y(p.value))
            }
            val area = Path().apply {
                addPath(path)
                lineTo(x(points.size - 1), h - pad)
                lineTo(x(0), h - pad)
                close()
            }
            drawPath(area, brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f))))
            drawPath(path, color = color, style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            points.forEachIndexed { i, p -> drawCircle(color, radius = 4f, center = Offset(x(i), y(p.value))) }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            points.forEach {
                Text(
                    it.label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    centerTitle: String,
    centerValue: String,
    modifier: Modifier = Modifier,
) {
    val total = slices.sumOf { it.value }.coerceAtLeast(1L)
    val anim = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) { anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val progress = anim.value
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val stroke = size.minDimension * 0.20f
            val d = size.minDimension - stroke
            val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            val sz = Size(d, d)
            drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(stroke))
            var start = -90f
            slices.forEach { s ->
                val full = (s.value.toFloat() / total.toFloat()) * 360f
                drawArc(s.color, start, full * progress, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Butt))
                start += full
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                centerValue,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChartEmpty(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
        Text(
            "داده‌ای برای نمایش نیست",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}