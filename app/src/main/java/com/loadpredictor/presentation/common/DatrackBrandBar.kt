package com.loadpredictor.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.AppThemeMode
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.SpaceGroteskFontFamily
import androidx.compose.ui.semantics.heading

/**
 * Geometric D-housing + 3-bar Signal Orange fuel meter mark matching the launcher icon.
 */
@Composable
fun DatrackBrandMark(
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = colors.surface2,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )
        drawRoundRect(
            color = colors.borderHighlight,
            topLeft = Offset(0.75f, 0.75f),
            size = Size(w - 1.5f, h - 1.5f),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
            style = Stroke(width = 1.5f)
        )

        val dPath = Path().apply {
            val left = w * 0.25f
            val top = h * 0.23f
            val bottom = h * 0.77f
            val midX = w * 0.52f
            moveTo(left, top)
            lineTo(midX, top)
            cubicTo(
                w * 0.80f, top,
                w * 0.80f, bottom,
                midX, bottom
            )
            lineTo(left, bottom)
            close()
        }
        drawPath(
            path = dPath,
            color = colors.textHigh,
            style = Stroke(
                width = w * 0.085f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val barStroke = w * 0.065f
        val barStart = w * 0.37f
        drawLine(
            color = colors.primary,
            start = Offset(barStart, h * 0.39f),
            end = Offset(w * 0.56f, h * 0.39f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = colors.primary,
            start = Offset(barStart, h * 0.50f),
            end = Offset(w * 0.63f, h * 0.50f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = colors.primary,
            start = Offset(barStart, h * 0.61f),
            end = Offset(w * 0.50f, h * 0.61f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatrackTopBar(
    onOpenDataTools: () -> Unit,
    modifier: Modifier = Modifier,
    themeMode: AppThemeMode? = null,
    onCycleThemeMode: (() -> Unit)? = null
) {
    val colors = DatrackTheme.colors
    TopAppBar(
        modifier = modifier,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatrackBrandMark()
                Text(
                    text = "DATRACK",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = colors.textHigh,
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        actions = {
            if (themeMode != null && onCycleThemeMode != null) {
                val icon = when (themeMode) {
                    AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                    AppThemeMode.LIGHT -> Icons.Default.LightMode
                    AppThemeMode.DARK -> Icons.Default.DarkMode
                }
                IconButton(
                    onClick = onCycleThemeMode,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Theme: ${themeMode.label}",
                        tint = colors.textMedium
                    )
                }
            }
            IconButton(
                onClick = onOpenDataTools,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Settings" }
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = colors.textMedium
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            titleContentColor = colors.textHigh
        )
    )
}
