package com.movtery.zalithlauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class ApexThemeContrastTest {
    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        val bright = max(l1, l2) + 0.05
        val dark = min(l1, l2) + 0.05
        return bright / dark
    }

    private fun assertTextPair(name: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$name contrast $ratio < 4.5", ratio >= 4.5)
    }

    private fun assertUiPair(name: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$name UI contrast $ratio < 3.0", ratio >= 3.0)
    }

    @Test
    fun lightSchemeMeetsWcagAaContrast() {
        with(ApexCrimsonPalette) {
            assertTextPair("light onPrimary/primary", onPrimaryLight, primaryLight)
            assertTextPair("light onPrimaryContainer/primaryContainer", onPrimaryContainerLight, primaryContainerLight)
            assertTextPair("light onSecondary/secondary", onSecondaryLight, secondaryLight)
            assertTextPair("light onSecondaryContainer/secondaryContainer", onSecondaryContainerLight, secondaryContainerLight)
            assertTextPair("light onSurface/surface", onSurfaceLight, surfaceLight)
            assertTextPair("light onSurfaceVariant/surfaceContainer", onSurfaceVariantLight, surfaceContainerLight)
            assertTextPair("light onError/error", onErrorLight, errorLight)
            assertUiPair("light primary/surface", primaryLight, surfaceLight)
            assertUiPair("light outline/surface", outlineLight, surfaceLight)
        }
    }

    @Test
    fun darkSchemeMeetsWcagAaContrast() {
        with(ApexCrimsonPalette) {
            assertTextPair("dark onPrimary/primary", onPrimaryDark, primaryDark)
            assertTextPair("dark onPrimaryContainer/primaryContainer", onPrimaryContainerDark, primaryContainerDark)
            assertTextPair("dark onSecondary/secondary", onSecondaryDark, secondaryDark)
            assertTextPair("dark onSecondaryContainer/secondaryContainer", onSecondaryContainerDark, secondaryContainerDark)
            assertTextPair("dark onSurface/surface", onSurfaceDark, surfaceDark)
            assertTextPair("dark onSurfaceVariant/surfaceContainer", onSurfaceVariantDark, surfaceContainerDark)
            assertTextPair("dark onError/error", onErrorDark, errorDark)
            assertUiPair("dark primary/surface", primaryDark, surfaceDark)
            assertUiPair("dark outline/surface", outlineDark, surfaceDark)
        }
    }
}
