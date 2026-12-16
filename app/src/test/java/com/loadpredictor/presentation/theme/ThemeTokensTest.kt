package com.loadpredictor.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.ResourceFont
import com.loadpredictor.domain.model.BurnPace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTokensTest {

    @Test
    fun bundledFontFamiliesContainOnlyResourceFonts() {
        val displayFonts = (SpaceGroteskFontFamily as? FontListFontFamily)?.fonts
        assertTrue(
            "SpaceGroteskFontFamily must be a FontListFontFamily",
            displayFonts != null && displayFonts.isNotEmpty()
        )
        assertTrue(
            "SpaceGroteskFontFamily must contain only bundled ResourceFonts",
            displayFonts!!.all { it is ResourceFont }
        )

        val monoFonts = (JetBrainsMonoFontFamily as? FontListFontFamily)?.fonts
        assertTrue(
            "JetBrainsMonoFontFamily must be a FontListFontFamily",
            monoFonts != null && monoFonts.isNotEmpty()
        )
        assertTrue(
            "JetBrainsMonoFontFamily must contain only bundled ResourceFonts",
            monoFonts!!.all { it is ResourceFont }
        )
    }

    @Test
    fun lightAndDarkColorSchemesAndPalettesAreDistinct() {
        assertNotEquals(TactileDarkColors.background, TactileLightColors.background)
        assertNotEquals(TactileDarkColors.surface1, TactileLightColors.surface1)
        assertNotEquals(TactileDarkColors.textHigh, TactileLightColors.textHigh)
        assertNotEquals(TactileDarkColors.primary, TactileLightColors.primary)

        assertNotEquals(AppDarkColorScheme.surface, AppLightColorScheme.surface)
        assertNotEquals(AppDarkColorScheme.onSurface, AppLightColorScheme.onSurface)
        assertNotEquals(AppDarkColorScheme.primary, AppLightColorScheme.primary)
        assertNotEquals(WidgetDarkColorScheme.surface, WidgetLightColorScheme.surface)
    }

    @Test
    fun progressAndPaceColorsAdaptForLightAndDarkThemes() {
        assertEquals(TactileDarkColors.paceOnTrack, getDataProgressColor(0.8f, isDarkTheme = true))
        assertEquals(TactileLightColors.paceOnTrack, getDataProgressColor(0.8f, isDarkTheme = false))
        assertEquals(TactileDarkColors.primary, getDataProgressColor(0.18f, isDarkTheme = true))
        assertEquals(TactileLightColors.primary, getDataProgressColor(0.18f, isDarkTheme = false))

        val darkInt = getDataProgressIntColor(0.8f, isDarkTheme = true)
        val lightInt = getDataProgressIntColor(0.8f, isDarkTheme = false)
        assertNotEquals(darkInt, lightInt)
        assertEquals(TactileLightColors.paceOnTrack.toArgb(), lightInt)

        assertEquals(TactileDarkColors.paceWarning, getPaceAccentColor(BurnPace.BURNING_FAST, isDarkTheme = true))
        assertEquals(TactileLightColors.paceWarning, getPaceAccentColor(BurnPace.BURNING_FAST, isDarkTheme = false))
    }

    @Test
    fun textColorsMeetNormalTextContrastOnEverySurface() {
        listOf(TactileDarkColors, TactileLightColors).forEach { palette ->
            val surfaces = mapOf(
                "background" to palette.background,
                "surface1" to palette.surface1,
                "surface2" to palette.surface2,
                "surfaceRecessed" to palette.surfaceRecessed
            )
            val texts = mapOf(
                "textHigh" to palette.textHigh,
                "textMedium" to palette.textMedium,
                "textLow" to palette.textLow,
                "primary" to palette.primary,
                "paceOnTrack" to palette.paceOnTrack,
                "paceConservative" to palette.paceConservative,
                "paceWarning" to palette.paceWarning,
                "paceCalibrating" to palette.paceCalibrating,
                "paceCritical" to palette.paceCritical
            )
            texts.forEach { (textName, text) ->
                surfaces.forEach { (surfaceName, surface) ->
                    assertContrast(4.5f, text, surface, "$textName on $surfaceName, dark=${palette.isDark}")
                }
            }
        }
    }

    @Test
    fun chartMarksAndControlEdgesStandOutFromTheirCards() {
        listOf(TactileDarkColors, TactileLightColors).forEach { palette ->
            listOf(
                "chartBarMuted" to palette.chartBarMuted,
                "chartBarAccent" to palette.chartBarAccent,
                "chartBarAccentBright" to palette.chartBarAccentBright,
                "chartAverageLine" to palette.chartAverageLine,
                "control edge" to palette.textLow
            ).forEach { (name, color) ->
                assertContrast(3f, color, palette.surface1, "$name, dark=${palette.isDark}")
            }
        }
    }

    private fun assertContrast(minimum: Float, first: Color, second: Color, label: String) {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        val ratio = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue("$label is $ratio:1, needs $minimum:1", ratio >= minimum)
    }
}
