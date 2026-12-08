package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Currency
import com.example.data.model.HistoricalRatePoint
import com.example.ui.calculator.ExpressionEvaluator.toCleanString
import com.example.ui.theme.dpadFocusable
import java.util.Locale

@Composable
fun Crypto24hMiniChart(
    cryptoCurrency: Currency,
    fiatCurrency: Currency,
    points: List<HistoricalRatePoint>,
    isLoading: Boolean,
    availableCryptos: List<Currency>,
    onSelectCrypto: (Currency) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rates = remember(points) { points.map { it.rate } }
    val minRate = remember(rates) { rates.minOrNull() ?: 0.0 }
    val maxRate = remember(rates) { rates.maxOrNull() ?: 1.0 }
    val firstRate = rates.firstOrNull() ?: 0.0
    val lastRate = rates.lastOrNull() ?: 0.0
    val changePercent = if (firstRate > 0.0) ((lastRate - firstRate) / firstRate) * 100.0 else 0.0
    val isPositive = changePercent >= 0.0

    val trendColor = if (isPositive) Color(0xFF10B981) else Color(0xFFEF4444)
    val referenceLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    var scrubbedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val activePoint = scrubbedIndex?.let { points.getOrNull(it) } ?: points.lastOrNull()

    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(cryptoCurrency.code, fiatCurrency.code, points.size) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("crypto_24h_mini_chart_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Header Row: Pair identity + Live/Scrubbed Price & 24h % Change
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cryptoCurrency.flagOrIcon,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${cryptoCurrency.code} / ${fiatCurrency.code}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("crypto_24h_pair_title")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.crypto_24h_badge),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (scrubbedIndex != null && activePoint != null) {
                                stringResource(R.string.crypto_24h_at_time, activePoint.date)
                            } else {
                                stringResource(R.string.crypto_24h_subtitle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (activePoint != null) {
                            "${fiatCurrency.symbol}${activePoint.rate.toCleanString()}"
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("crypto_24h_price_value")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(trendColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("crypto_24h_change_pill")
                    ) {
                        Icon(
                            imageVector = if (isPositive) {
                                Icons.AutoMirrored.Filled.TrendingUp
                            } else {
                                Icons.AutoMirrored.Filled.TrendingDown
                            },
                            contentDescription = null,
                            tint = trendColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${if (isPositive) "+" else ""}${String.format(Locale.US, "%.2f", changePercent)}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = trendColor
                        )
                    }
                }
            }

            // Optional Crypto Switcher Chips when multiple cryptos are tracked
            if (availableCryptos.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(availableCryptos, key = { it.code }) { crypto ->
                        val isSelected = crypto.code == cryptoCurrency.code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .dpadFocusable(shape = RoundedCornerShape(10.dp))
                                .clickable { onSelectCrypto(crypto) }
                                .testTag("crypto_24h_chip_${crypto.code}")
                        ) {
                            Text(
                                text = "${crypto.flagOrIcon} ${crypto.code}",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mini Sparkline Line Chart Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .testTag("crypto_24h_mini_canvas"),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading && points.isEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                } else if (points.size < 2) {
                    Text(
                        text = stringResource(R.string.no_historical_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    if (size.width <= 0 || points.size < 2) return@detectTapGestures
                                    val step = size.width.toFloat() / (points.size - 1)
                                    val tapped = (offset.x / step).toInt().coerceIn(0, points.size - 1)
                                    scrubbedIndex = if (scrubbedIndex == tapped) null else tapped
                                }
                            }
                            .pointerInput(points) {
                                detectHorizontalDragGestures(
                                    onDragEnd = { scrubbedIndex = null },
                                    onDragCancel = { scrubbedIndex = null },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        if (size.width <= 0 || points.size < 2) return@detectHorizontalDragGestures
                                        val step = size.width.toFloat() / (points.size - 1)
                                        val dragged = (change.position.x / step).toInt().coerceIn(0, points.size - 1)
                                        scrubbedIndex = dragged
                                    }
                                )
                            }
                    ) {
                        val width = size.width
                        val height = size.height
                        val topPad = height * 0.12f
                        val bottomPad = height * 0.14f
                        val usableHeight = (height - topPad - bottomPad).coerceAtLeast(1f)
                        val range = (maxRate - minRate).let { if (it <= 0.0) 1.0 else it }

                        fun pointOffset(index: Int): Offset {
                            val x = index * (width / (points.size - 1).coerceAtLeast(1))
                            val normalizedY = ((points[index].rate - minRate) / range).toFloat()
                            val y = (height - bottomPad) - (normalizedY * usableHeight)
                            return Offset(x, y)
                        }

                        // Dashed 24h opening price reference line
                        val openY = pointOffset(0).y
                        drawLine(
                            color = referenceLineColor,
                            start = Offset(0f, openY),
                            end = Offset(width, openY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )

                        val coords = List(points.size) { i -> pointOffset(i) }

                        // Smooth cubic Bezier path
                        val linePath = Path()
                        val fillPath = Path()
                        coords.forEachIndexed { i, pt ->
                            if (i == 0) {
                                linePath.moveTo(pt.x, pt.y)
                                fillPath.moveTo(pt.x, height)
                                fillPath.lineTo(pt.x, pt.y)
                            } else {
                                val prev = coords[i - 1]
                                val controlX = (prev.x + pt.x) / 2f
                                linePath.cubicTo(controlX, prev.y, controlX, pt.y, pt.x, pt.y)
                                fillPath.cubicTo(controlX, prev.y, controlX, pt.y, pt.x, pt.y)
                            }
                        }
                        fillPath.lineTo(coords.last().x, height)
                        fillPath.close()

                        clipRect(right = width * revealProgress.value) {
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        trendColor.copy(alpha = 0.26f),
                                        trendColor.copy(alpha = 0.0f)
                                    ),
                                    startY = 0f,
                                    endY = height
                                )
                            )

                            drawPath(
                                path = linePath,
                                color = trendColor,
                                style = Stroke(
                                    width = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        // Active scrubbed dot or live terminal pulse dot
                        val focusIndex = (scrubbedIndex ?: coords.lastIndex).coerceIn(0, coords.lastIndex)
                        val focusOffset = coords[focusIndex]

                        if (scrubbedIndex != null) {
                            drawLine(
                                color = trendColor.copy(alpha = 0.45f),
                                start = Offset(focusOffset.x, 0f),
                                end = Offset(focusOffset.x, height),
                                strokeWidth = 1.2.dp.toPx()
                            )
                        }

                        if (revealProgress.value > 0.95f || scrubbedIndex != null) {
                            drawCircle(
                                color = trendColor.copy(alpha = 0.22f),
                                radius = 7.dp.toPx(),
                                center = focusOffset
                            )
                            drawCircle(
                                color = trendColor,
                                radius = 4.dp.toPx(),
                                center = focusOffset
                            )
                            drawCircle(
                                color = surfaceColor,
                                radius = 1.8.dp.toPx(),
                                center = focusOffset
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Footer: 24h Low / High + Refresh Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(
                            R.string.crypto_24h_low,
                            "${fiatCurrency.symbol}${minRate.toCleanString()}"
                        ),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.crypto_24h_high,
                            "${fiatCurrency.symbol}${maxRate.toCleanString()}"
                        ),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("crypto_24h_refresh_btn")
                        .dpadFocusable(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.action_sync),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
