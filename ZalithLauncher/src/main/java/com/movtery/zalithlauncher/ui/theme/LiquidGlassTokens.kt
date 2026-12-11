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
    val RimStrokeWidth: Dp = 1.15.dp
    val ElevatedDepthElevation: Dp = 6.dp
    val ShellDepthElevation: Dp = 10.dp
    val RecessedBorderWidth: Dp = 0.85.dp
    val SpecularHeightFraction: Float = 0.45f

    const val PERCENT_SCALE: Float = 100f
    const val WALLPAPER_MIN_ALPHA: Float = 0.20f
    const val SHELL_MIN_ALPHA_WALLPAPER: Float = 0.72f
    const val DENSE_SCREEN_OPACITY_OFFSET: Int = 20
    const val DENSE_SCREEN_MIN_OPACITY: Int = 65
    const val DISABLED_WALLPAPER_ALPHA: Float = 0.58f
    const val CTA_GLASS_ALPHA: Float = 0.85f
    const val CTA_BORDER_ALPHA: Float = 0.55f
    const val CTA_LUMINANCE_THRESHOLD: Float = 0.52f
    const val BLUR_PERCENT_TO_DP: Float = 0.40f
    const val SHELL_SURFACE_ALPHA_DARK: Float = 0.56f
    const val SHELL_SURFACE_ALPHA_LIGHT: Float = 0.78f
    const val BASE_SURFACE_ALPHA_DARK: Float = 0.62f
    const val BASE_SURFACE_ALPHA_LIGHT: Float = 0.82f
    const val RECESSED_SURFACE_ALPHA_DARK: Float = 0.44f
    const val RECESSED_SURFACE_ALPHA_LIGHT: Float = 0.66f

    const val AMBIENT_PRIMARY_ORB_DARK: Float = 0.22f
    const val AMBIENT_TERTIARY_ORB_DARK: Float = 0.16f
    const val AMBIENT_SECONDARY_ORB_DARK: Float = 0.12f
    const val AMBIENT_PRIMARY_ORB_LIGHT: Float = 0.14f
    const val AMBIENT_TERTIARY_ORB_LIGHT: Float = 0.10f
    const val AMBIENT_SECONDARY_ORB_LIGHT: Float = 0.08f
    const val AMBIENT_ORB_PRIMARY_X: Float = 0.14f
    const val AMBIENT_ORB_PRIMARY_Y: Float = 0.16f
    const val AMBIENT_ORB_TERTIARY_X: Float = 0.88f
    const val AMBIENT_ORB_TERTIARY_Y: Float = 0.84f
    const val AMBIENT_ORB_SECONDARY_X: Float = 0.68f
    const val AMBIENT_ORB_SECONDARY_Y: Float = 0.20f
    const val AMBIENT_ORB_RADIUS_PRIMARY: Float = 0.68f
    const val AMBIENT_ORB_RADIUS_SECONDARY: Float = 0.55f

    const val SHEEN_TOP_ALPHA_DARK: Float = 0.14f
    const val SHEEN_TOP_ALPHA_LIGHT: Float = 0.44f
    const val SHEEN_MID_ALPHA_DARK: Float = 0.04f
    const val SHEEN_MID_ALPHA_LIGHT: Float = 0.14f
    const val RIM_TOP_ALPHA_DARK: Float = 0.38f
    const val RIM_TOP_ALPHA_LIGHT: Float = 0.78f
    const val RIM_MID_ALPHA_DARK: Float = 0.12f
    const val RIM_MID_ALPHA_LIGHT: Float = 0.28f
    const val RIM_BOTTOM_ALPHA_DARK: Float = 0.06f
    const val RIM_BOTTOM_ALPHA_LIGHT: Float = 0.14f

    const val THEME_RIM_MIX_DARK: Float = 0.14f
    const val THEME_RIM_MIX_LIGHT: Float = 0.22f
    const val THEME_SHEEN_MIX_DARK: Float = 0.08f
    const val THEME_SHEEN_MIX_LIGHT: Float = 0.14f
    const val THEME_CARD_TINT_DARK: Float = 0.02f
    const val THEME_CARD_TINT_LIGHT: Float = 0.05f
    const val THEME_ITEM_TINT_DARK: Float = 0.01f
    const val THEME_ITEM_TINT_LIGHT: Float = 0.04f

    const val PILL_GLOW_ALPHA: Float = 0.28f
    const val PILL_RIM_TOP_ALPHA: Float = 0.54f
    const val PILL_RIM_BOTTOM_ALPHA: Float = 0.18f
    const val RECESSED_RIM_ALPHA_DARK: Float = 0.28f
    const val RECESSED_RIM_ALPHA_LIGHT: Float = 0.32f
    const val MEDIA_TINT_ALPHA: Float = 0.16f
    const val HERO_SCRIM_TOP_ALPHA: Float = 0.28f
    const val HERO_SCRIM_BOTTOM_ALPHA: Float = 0.88f
    const val HERO_MEDIA_OVERLAY_ALPHA: Float = 0.34f
    const val DEFAULT_SUBTLE_DIVIDER_ALPHA: Float = 0.22f
    const val GLOSS_BUTTON_TOP_ALPHA: Float = 0.28f
    const val GLOSS_BUTTON_RIM_ALPHA: Float = 0.58f
    const val FROSTED_BUTTON_ALPHA_DARK: Float = 0.42f
    const val FROSTED_BUTTON_ALPHA_LIGHT: Float = 0.64f
    const val SWITCH_GLASS_TRACK_ALPHA_DARK: Float = 0.48f
    const val SWITCH_GLASS_TRACK_ALPHA_LIGHT: Float = 0.68f
}
