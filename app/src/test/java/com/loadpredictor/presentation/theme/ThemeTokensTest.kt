package com.loadpredictor.presentation.theme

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
}
