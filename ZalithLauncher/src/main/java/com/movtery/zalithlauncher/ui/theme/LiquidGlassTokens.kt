/*
 * Apex Launcher (derivative of Zalith Launcher 2)
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Additional Terms: see APEX_LICENSE.md (GPL-3.0 Section 7).
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Optical layering constants for translucent Liquid Glass panels and navigation shells.
 * Kept inside ui/theme to comply with design token and detekt MagicNumber rules.
 */
@Suppress("MagicNumber")
object LiquidGlassTokens {
    val RimStrokeWidth: Dp = 1.dp
    val ElevatedDepthElevation: Dp = 6.dp
    val ShellDepthElevation: Dp = 8.dp
    val RecessedBorderWidth: Dp = 0.8.dp
    val SpecularHeightFraction: Float = 0.42f

    const val PERCENT_SCALE: Float = 100f
    const val WALLPAPER_MIN_ALPHA: Float = 0.20f
    const val BASE_SURFACE_ALPHA_DARK: Float = 0.84f
    const val BASE_SURFACE_ALPHA_LIGHT: Float = 0.90f
    const val RECESSED_SURFACE_ALPHA_DARK: Float = 0.68f
    const val RECESSED_SURFACE_ALPHA_LIGHT: Float = 0.78f

    const val SHEEN_TOP_ALPHA_DARK: Float = 0.14f
    const val SHEEN_TOP_ALPHA_LIGHT: Float = 0.36f
    const val SHEEN_MID_ALPHA_DARK: Float = 0.04f
    const val SHEEN_MID_ALPHA_LIGHT: Float = 0.10f
    const val RIM_TOP_ALPHA_DARK: Float = 0.34f
    const val RIM_TOP_ALPHA_LIGHT: Float = 0.66f
    const val RIM_BOTTOM_ALPHA_DARK: Float = 0.14f
    const val RIM_BOTTOM_ALPHA_LIGHT: Float = 0.18f

    const val THEME_RIM_MIX_DARK: Float = 0.42f
    const val THEME_RIM_MIX_LIGHT: Float = 0.24f
    const val THEME_SHEEN_MIX_DARK: Float = 0.28f
    const val THEME_SHEEN_MIX_LIGHT: Float = 0.16f
    const val THEME_CARD_TINT_DARK: Float = 0.08f
    const val THEME_CARD_TINT_LIGHT: Float = 0.05f
    const val THEME_ITEM_TINT_DARK: Float = 0.06f
    const val THEME_ITEM_TINT_LIGHT: Float = 0.04f

    const val PILL_GLOW_ALPHA: Float = 0.28f
    const val PILL_RIM_TOP_ALPHA: Float = 0.48f
    const val PILL_RIM_BOTTOM_ALPHA: Float = 0.18f
    const val RECESSED_RIM_ALPHA_DARK: Float = 0.20f
    const val RECESSED_RIM_ALPHA_LIGHT: Float = 0.24f
    const val MEDIA_TINT_ALPHA: Float = 0.16f
    const val DEFAULT_SUBTLE_DIVIDER_ALPHA: Float = 0.22f
}
