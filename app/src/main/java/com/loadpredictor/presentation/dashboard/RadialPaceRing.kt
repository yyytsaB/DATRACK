package com.loadpredictor.presentation.dashboard

import androidx.compose.animation.animateColorAsState
import com.loadpredictor.presentation.common.CappedFontScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.presentation.theme.getDataProgressColor
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Calibrated 360-degree Tactile Instrument Radial Dial displaying remaining data,
 * precision outer bezel tick marks, and an animated progress arc with a tip indicator pip.
 */
@Composable
fun TactileFuelGauge(
    remainingRatio: Float,
    heroDisplay: HeroBalanceDisplay,
    pace: BurnPace,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    val targetProgress = when (pace) {
        BurnPace.EXPIRED, BurnPace.DEPLETED -> 0f
        else -> remainingRatio.coerceIn(0f, 1f)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "TactileRadialProgress"
    )

    val gaugeColor by animateColorAsState(
        targetValue = getDataProgressColor(remainingRatio, isDarkTheme = colors.isDark),
        animationSpec = tween(durationMillis = 400),
        label = "TactileRadialColor"
    )
    val trackColor = colors.ringTrack
    val majorTickColor = colors.textLow.copy(alpha = 0.55f)
    val minorTickColor = colors.outline.copy(alpha = 0.75f)
    val pipColor = colors.surface1
    val percentText = "${(targetProgress * 100f).roundToInt()}%"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        // The dial grows with the text size as far as the card allows; past that the
        // text inside stops growing, so it never runs into the ring.
        val fontScale = LocalDensity.current.fontScale
        val dialSize = minOf(DIAL_SIZE * fontScale.coerceIn(1f, 1.4f), maxWidth)
        Box(
            modifier = Modifier.size(dialSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(dialSize)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension / 2f - 2.dp.toPx()

                // 1. Calibrated 48-tick outer bezel (major marks at 12, 3, 6, 9 o'clock)
                val majorTickLen = 5.dp.toPx()
                val minorTickLen = 3.dp.toPx()
                val majorStroke = 2.dp.toPx()
                val minorStroke = 1.2.dp.toPx()
                for (i in 0 until 48) {
                    val isMajor = i % 12 == 0
                    val angleRad = Math.toRadians(-90.0 + i * 7.5)
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val innerR = outerRadius - if (isMajor) majorTickLen else minorTickLen
                    drawLine(
                        color = if (isMajor) majorTickColor else minorTickColor,
                        start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                        end = Offset(center.x + outerRadius * cosA, center.y + outerRadius * sinA),
                        strokeWidth = if (isMajor) majorStroke else minorStroke,
                        cap = StrokeCap.Round
                    )
                }

                // 2. Subtle inner radial dial tint
                val ringRadius = outerRadius - 12.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            gaugeColor.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = ringRadius * 0.96f
                    ),
                    radius = ringRadius * 0.96f,
                    center = center
                )

                // 3. Background 360-degree track
                val strokePx = 13.dp.toPx()
                val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )

                // 4. Animated remaining-balance progress arc + tip indicator pip
                if (animatedProgress > 0.005f) {
                    val sweep = animatedProgress * 360f
                    drawArc(
                        color = gaugeColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    if (animatedProgress > 0.01f) {
                        val tipAngle = Math.toRadians(-90.0 + sweep)
                        val tipCenter = Offset(
                            x = center.x + ringRadius * cos(tipAngle).toFloat(),
                            y = center.y + ringRadius * sin(tipAngle).toFloat()
                        )
                        drawCircle(
                            color = pipColor,
                            radius = 3.dp.toPx(),
                            center = tipCenter
                        )
                    }
                }
            }

            val gaugeDescription = "${heroDisplay.primaryValue} ${heroDisplay.unitLabel} remaining " +
                "${heroDisplay.totalLabel}, $percentText"
            CappedFontScale(dialSize / DIAL_SIZE) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clearAndSetSemantics { contentDescription = gaugeDescription }
                        .padding(horizontal = 32.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = heroDisplay.primaryValue,
                            fontSize = if (heroDisplay.primaryValue.length >= 4) 36.sp else 42.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = colors.textHigh,
                            letterSpacing = (-1.5).sp,
                            lineHeight = 44.sp,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline()
                        )
                        if (heroDisplay.unitLabel.isNotEmpty()) {
                            Text(
                                text = heroDisplay.unitLabel,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = gaugeColor,
                                maxLines = 1,
                                modifier = Modifier.alignByBaseline()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = heroDisplay.totalLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = colors.textMedium,
                        maxLines = 1
                    )
                    Text(
                        text = "remaining",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.textLow,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.surface2
                    ) {
                        Text(
                            text = percentText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = gaugeColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private val DIAL_SIZE = 228.dp

@Composable
fun RadialPaceRing(
    remainingRatio: Float,
    heroDisplay: HeroBalanceDisplay,
    pace: BurnPace,
    modifier: Modifier = Modifier
) {
    TactileFuelGauge(
        remainingRatio = remainingRatio,
        heroDisplay = heroDisplay,
        pace = pace,
        modifier = modifier
    )
}
