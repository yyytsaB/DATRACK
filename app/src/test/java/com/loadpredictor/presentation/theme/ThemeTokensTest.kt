package com.loadpredictor.presentation.theme

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.ResourceFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTokensTest {

    @Test
    fun bundledFontFamiliesContainOnlyResourceFonts() {
        val outfitFonts = (OutfitFontFamily as? FontListFontFamily)?.fonts
        assertTrue("OutfitFontFamily must be a FontListFontFamily", outfitFonts != null && outfitFonts.isNotEmpty())
        assertTrue("OutfitFontFamily must contain only bundled ResourceFonts", outfitFonts!!.all { it is ResourceFont })

        val monoFonts = (DmMonoFontFamily as? FontListFontFamily)?.fonts
        assertTrue("DmMonoFontFamily must be a FontListFontFamily", monoFonts != null && monoFonts.isNotEmpty())
        assertTrue("DmMonoFontFamily must contain only bundled ResourceFonts", monoFonts!!.all { it is ResourceFont })
    }

    @Test
    fun widgetLightAndAppDarkSchemesAreDistinct() {
        assertNotEquals(AppDarkColorScheme.surface, WidgetLightColorScheme.surface)
        assertNotEquals(AppDarkColorScheme.onSurface, WidgetLightColorScheme.onSurface)
        assertNotEquals(AppDarkColorScheme.primary, WidgetLightColorScheme.primary)
    }

    @Test
    fun progressColorsAdaptForLightAndDarkThemes() {
        assertEquals(MintPrimary, getDataProgressColor(0.8f, isDarkTheme = true))
        assertEquals(MintPrimaryLight, getDataProgressColor(0.8f, isDarkTheme = false))

        val darkInt = getDataProgressIntColor(0.8f, isDarkTheme = true)
        val lightInt = getDataProgressIntColor(0.8f, isDarkTheme = false)
        assertNotEquals(darkInt, lightInt)
        assertEquals(MintPrimaryLight.toArgb(), lightInt)
    }
}
