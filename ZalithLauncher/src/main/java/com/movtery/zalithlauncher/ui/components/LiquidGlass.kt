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

package com.movtery.zalithlauncher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItemColors
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.enums.BackgroundBlur
import com.movtery.zalithlauncher.setting.enums.isLauncherInDarkTheme
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
import com.movtery.zalithlauncher.ui.theme.LiquidGlassTokens
import com.movtery.zalithlauncher.viewmodel.LocalBackgroundViewModel

private const val FULL_OPAQUE_PERCENT = 100

/**
 * Provides an additive opacity percentage boost (with a readable floor) for text-dense screens
 * such as Settings, Downloads, and Version Management when a custom wallpaper is active.
 */
val LocalSurfaceOpacityBoost = compositionLocalOf { 0 }

@Composable
fun resolvedSurfaceOpacityPercent(): Int {
    val base = LauncherSettings.launcherBackgroundOpacity.state
    val boost = LocalSurfaceOpacityBoost.current
    return if (boost > 0) {
        (base + boost).coerceIn(LiquidGlassTokens.DENSE_SCREEN_MIN_OPACITY, FULL_OPAQUE_PERCENT)
    } else {
        base
    }
}

/**
 * Resolves a translucent panel color whose alpha tracks [LauncherSettings.launcherBackgroundOpacity]
 * whenever a custom wallpaper is active, and applies soft translucency for optical glass layering
 * on solid launcher themes as well.
 */
@Composable
fun liquidGlassContainerColor(
    baseColor: Color,
    isSubSurface: Boolean = false,
    isShell: Boolean = false
): Color {
    val hasWallpaper = LocalBackgroundViewModel.current?.isValid == true
    val isDark = isLauncherInDarkTheme()
    val tintMix = if (isSubSurface) {
        if (isDark) LiquidGlassTokens.THEME_ITEM_TINT_DARK else LiquidGlassTokens.THEME_ITEM_TINT_LIGHT
    } else {
        if (isDark) LiquidGlassTokens.THEME_CARD_TINT_DARK else LiquidGlassTokens.THEME_CARD_TINT_LIGHT
    }
    val tintedBase = lerp(baseColor, MaterialTheme.colorScheme.primary, tintMix)
    val opacityFraction = (resolvedSurfaceOpacityPercent() / LiquidGlassTokens.PERCENT_SCALE)
        .coerceIn(LiquidGlassTokens.WALLPAPER_MIN_ALPHA, 1f)
    val resolvedAlpha = when {
        hasWallpaper && isShell -> opacityFraction.coerceAtLeast(LiquidGlassTokens.SHELL_MIN_ALPHA_WALLPAPER)
        hasWallpaper -> opacityFraction
        isShell -> if (isDark) {
            LiquidGlassTokens.SHELL_SURFACE_ALPHA_DARK
        } else {
            LiquidGlassTokens.SHELL_SURFACE_ALPHA_LIGHT
        }
        isSubSurface -> if (isDark) {
            LiquidGlassTokens.RECESSED_SURFACE_ALPHA_DARK
        } else {
            LiquidGlassTokens.RECESSED_SURFACE_ALPHA_LIGHT
        }
        else -> if (isDark) {
            LiquidGlassTokens.BASE_SURFACE_ALPHA_DARK
        } else {
            LiquidGlassTokens.BASE_SURFACE_ALPHA_LIGHT
        }
    }
    return tintedBase.copy(alpha = resolvedAlpha)
}

/**
 * Paints soft ambient radial glow orbs behind translucent Liquid Glass surfaces when no custom
 * wallpaper is active, giving cards and navigation shells visible depth and light refraction.
 */
@Composable
fun Modifier.liquidGlassAmbientBackdrop(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val isDark = isLauncherInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val primaryAlpha = if (isDark) {
        LiquidGlassTokens.AMBIENT_PRIMARY_ORB_DARK
    } else {
        LiquidGlassTokens.AMBIENT_PRIMARY_ORB_LIGHT
    }
    val tertiaryAlpha = if (isDark) {
        LiquidGlassTokens.AMBIENT_TERTIARY_ORB_DARK
    } else {
        LiquidGlassTokens.AMBIENT_TERTIARY_ORB_LIGHT
    }
    val secondaryAlpha = if (isDark) {
        LiquidGlassTokens.AMBIENT_SECONDARY_ORB_DARK
    } else {
        LiquidGlassTokens.AMBIENT_SECONDARY_ORB_LIGHT
    }

    return this.drawWithCache {
        val maxDim = size.maxDimension.coerceAtLeast(1f)
        val primaryBrush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = primaryAlpha), Color.Transparent),
            center = Offset(
                size.width * LiquidGlassTokens.AMBIENT_ORB_PRIMARY_X,
                size.height * LiquidGlassTokens.AMBIENT_ORB_PRIMARY_Y
            ),
            radius = maxDim * LiquidGlassTokens.AMBIENT_ORB_RADIUS_PRIMARY
        )
        val tertiaryBrush = Brush.radialGradient(
            colors = listOf(tertiary.copy(alpha = tertiaryAlpha), Color.Transparent),
            center = Offset(
                size.width * LiquidGlassTokens.AMBIENT_ORB_TERTIARY_X,
                size.height * LiquidGlassTokens.AMBIENT_ORB_TERTIARY_Y
            ),
            radius = maxDim * LiquidGlassTokens.AMBIENT_ORB_RADIUS_PRIMARY
        )
        val secondaryBrush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = secondaryAlpha), Color.Transparent),
            center = Offset(
                size.width * LiquidGlassTokens.AMBIENT_ORB_SECONDARY_X,
                size.height * LiquidGlassTokens.AMBIENT_ORB_SECONDARY_Y
            ),
            radius = maxDim * LiquidGlassTokens.AMBIENT_ORB_RADIUS_SECONDARY
        )
        onDrawBehind {
            drawRect(brush = primaryBrush)
            drawRect(brush = tertiaryBrush)
            drawRect(brush = secondaryBrush)
        }
    }
}

/**
 * Returns frosted-glass [ButtonColors] for secondary actions so only primary hero CTAs stay luminous.
 */
@Composable
fun frostedGlassButtonColors(
    contentColor: Color = MaterialTheme.colorScheme.onSurface
): ButtonColors {
    val isDark = isLauncherInDarkTheme()
    val alpha = if (isDark) {
        LiquidGlassTokens.FROSTED_BUTTON_ALPHA_DARK
    } else {
        LiquidGlassTokens.FROSTED_BUTTON_ALPHA_LIGHT
    }
    val container = lerp(
        MaterialTheme.colorScheme.surfaceContainerHigh,
        MaterialTheme.colorScheme.primary,
        if (isDark) LiquidGlassTokens.THEME_ITEM_TINT_DARK else LiquidGlassTokens.THEME_ITEM_TINT_LIGHT
    ).copy(alpha = alpha)
    return ButtonDefaults.buttonColors(
        containerColor = container,
        contentColor = contentColor,
        disabledContainerColor = container.copy(alpha = alpha * LiquidGlassTokens.SpecularHeightFraction),
        disabledContentColor = contentColor.copy(alpha = LiquidGlassTokens.SpecularHeightFraction)
    )
}

/**
 * Adds a glossy top specular highlight and luminous inner rim to primary hero action buttons.
 */
@Composable
fun Modifier.liquidGlassGlossyButtonOverlay(shape: Shape): Modifier {
    val rimColor = Color.White
    val strokeWidth = LiquidGlassTokens.RimStrokeWidth
    return this.drawWithCache {
        val sheenHeight = (size.height * LiquidGlassTokens.SpecularHeightFraction).coerceAtLeast(1f)
        val sheenBrush = Brush.verticalGradient(
            colors = listOf(
                rimColor.copy(alpha = LiquidGlassTokens.GLOSS_BUTTON_TOP_ALPHA),
                Color.Transparent
            ),
            startY = 0f,
            endY = sheenHeight
        )
        val rimBrush = Brush.linearGradient(
            colors = listOf(
                rimColor.copy(alpha = LiquidGlassTokens.GLOSS_BUTTON_RIM_ALPHA),
                rimColor.copy(alpha = LiquidGlassTokens.RIM_MID_ALPHA_DARK),
                Color.Transparent
            ),
            start = Offset.Zero,
            end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        )
        val outline = shape.createOutline(size, layoutDirection, this)
        val strokePx = strokeWidth.toPx()
        onDrawWithContent {
            drawContent()
            drawRect(brush = sheenBrush, size = Size(size.width, sheenHeight))
            drawOutline(outline = outline, brush = rimBrush, style = Stroke(width = strokePx))
        }
    }
}

/**
 * Builds a hairline inner rim border for recessed sub-panels inside Liquid Glass cards.
 */
@Composable
fun rememberRecessedGlassBorder(isDark: Boolean = isLauncherInDarkTheme()): BorderStroke {
    val hasWallpaper = LocalBackgroundViewModel.current?.isValid == true
    val opacityFraction = (LauncherSettings.launcherBackgroundOpacity.state / LiquidGlassTokens.PERCENT_SCALE)
        .coerceIn(LiquidGlassTokens.WALLPAPER_MIN_ALPHA, 1f)
    val baseRimColor = if (isDark) {
        lerp(Color.White, MaterialTheme.colorScheme.primary, LiquidGlassTokens.THEME_RIM_MIX_DARK)
    } else {
        lerp(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.primary, LiquidGlassTokens.THEME_RIM_MIX_LIGHT)
    }
    val alpha = if (isDark) {
        LiquidGlassTokens.RECESSED_RIM_ALPHA_DARK
    } else {
        LiquidGlassTokens.RECESSED_RIM_ALPHA_LIGHT
    } * if (hasWallpaper) {
        opacityFraction.coerceAtLeast(LiquidGlassTokens.SpecularHeightFraction)
    } else {
        1f
    }
    val stroke = LiquidGlassTokens.RecessedBorderWidth
    return remember(baseRimColor, alpha, stroke) {
        BorderStroke(stroke, baseRimColor.copy(alpha = alpha))
    }
}

@Composable
fun liquidGlassNavRailItemColors(): NavigationRailItemColors = NavigationRailItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.primary,
    selectedTextColor = MaterialTheme.colorScheme.primary,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)

/**
 * Returns translucent Liquid Glass [SwitchColors] with a frosted unchecked track and glowing checked state.
 */
@Composable
fun liquidGlassSwitchColors(): SwitchColors {
    val isDark = isLauncherInDarkTheme()
    val trackAlpha = if (isDark) {
        LiquidGlassTokens.SWITCH_GLASS_TRACK_ALPHA_DARK
    } else {
        LiquidGlassTokens.SWITCH_GLASS_TRACK_ALPHA_LIGHT
    }
    val borderAlpha = if (isDark) {
        LiquidGlassTokens.RECESSED_RIM_ALPHA_DARK
    } else {
        LiquidGlassTokens.RECESSED_RIM_ALPHA_LIGHT
    }
    return SwitchDefaults.colors(
        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = LiquidGlassTokens.BASE_SURFACE_ALPHA_LIGHT),
        checkedBorderColor = Color.White.copy(alpha = LiquidGlassTokens.RIM_TOP_ALPHA_DARK),
        checkedIconColor = MaterialTheme.colorScheme.primary,
        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = trackAlpha),
        uncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = borderAlpha),
        uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest
    )
}

/**
 * Returns translucent Liquid Glass [SelectableChipColors] for filter chips across Download and Settings.
 */
@Composable
fun liquidGlassFilterChipColors(): SelectableChipColors {
    val unselectedContainer = liquidGlassContainerColor(
        baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        isSubSurface = true
    )
    val selectedContainer = lerp(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.primary,
        LiquidGlassTokens.THEME_ITEM_TINT_DARK
    ).copy(alpha = LiquidGlassTokens.BASE_SURFACE_ALPHA_LIGHT)
    return FilterChipDefaults.filterChipColors(
        containerColor = unselectedContainer,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = selectedContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
    )
}

/**
 * Builds a specular glass rim [BorderStroke] for filter chips, brightening when selected.
 */
@Composable
fun liquidGlassFilterChipBorder(
    enabled: Boolean,
    selected: Boolean
): BorderStroke {
    val isDark = isLauncherInDarkTheme()
    val alpha = when {
        !enabled -> LiquidGlassTokens.RIM_BOTTOM_ALPHA_DARK
        selected -> LiquidGlassTokens.PILL_RIM_TOP_ALPHA
        isDark -> LiquidGlassTokens.RECESSED_RIM_ALPHA_DARK
        else -> LiquidGlassTokens.RECESSED_RIM_ALPHA_LIGHT
    }
    val rimColor = if (selected) {
        lerp(Color.White, MaterialTheme.colorScheme.primary, LiquidGlassTokens.THEME_RIM_MIX_DARK)
    } else if (isDark) {
        Color.White
    } else {
        MaterialTheme.colorScheme.outline
    }
    return BorderStroke(
        width = LiquidGlassTokens.RecessedBorderWidth,
        color = rimColor.copy(alpha = alpha)
    )
}

/**
 * Applies Liquid Glass optical depth: ambient elevation, optional blurred wallpaper backing via
 * [backgroundGlass], an upper specular highlight sheen, and a vertical gradient rim highlight
 * drawn in a single cached draw pass without blur modifiers.
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    containerColor: Color,
    accentGlowColor: Color = Color.Transparent,
    withElevation: Boolean = true,
    elevationDp: androidx.compose.ui.unit.Dp = LiquidGlassTokens.ElevatedDepthElevation,
    blurOverride: Int = LauncherSettings.backgroundBlur.state
): Modifier {
    val hasWallpaper = LocalBackgroundViewModel.current?.isValid == true
    val blur = blurOverride
    val opacityPercent = resolvedSurfaceOpacityPercent()
    val blurType = LauncherSettings.backgroundBlurType.state
    val isDark = isLauncherInDarkTheme()

    val opacityFraction = (opacityPercent / LiquidGlassTokens.PERCENT_SCALE)
        .coerceIn(LiquidGlassTokens.WALLPAPER_MIN_ALPHA, 1f)
    val sheenScale = if (hasWallpaper) {
        opacityFraction.coerceAtLeast(LiquidGlassTokens.SpecularHeightFraction)
    } else {
        1f
    }
    val drawBaseFill = !(
        hasWallpaper &&
            blurType != BackgroundBlur.Background &&
            blur > 0 &&
            opacityPercent < FULL_OPAQUE_PERCENT
        )

    val sheenTop = (if (isDark) LiquidGlassTokens.SHEEN_TOP_ALPHA_DARK else LiquidGlassTokens.SHEEN_TOP_ALPHA_LIGHT) * sheenScale
    val sheenMid = (if (isDark) LiquidGlassTokens.SHEEN_MID_ALPHA_DARK else LiquidGlassTokens.SHEEN_MID_ALPHA_LIGHT) * sheenScale
    val rimTop = (if (isDark) LiquidGlassTokens.RIM_TOP_ALPHA_DARK else LiquidGlassTokens.RIM_TOP_ALPHA_LIGHT) * sheenScale
    val rimMid = (if (isDark) LiquidGlassTokens.RIM_MID_ALPHA_DARK else LiquidGlassTokens.RIM_MID_ALPHA_LIGHT) * sheenScale
    val rimBottom = (if (isDark) LiquidGlassTokens.RIM_BOTTOM_ALPHA_DARK else LiquidGlassTokens.RIM_BOTTOM_ALPHA_LIGHT) * sheenScale
    val primaryColor = MaterialTheme.colorScheme.primary
    val sheenColor = lerp(
        Color.White,
        primaryColor,
        if (isDark) LiquidGlassTokens.THEME_SHEEN_MIX_DARK else LiquidGlassTokens.THEME_SHEEN_MIX_LIGHT
    )
    val rimTopColor = lerp(
        Color.White,
        primaryColor,
        if (isDark) LiquidGlassTokens.THEME_RIM_MIX_DARK else LiquidGlassTokens.THEME_RIM_MIX_LIGHT
    )
    val rimBottomColor = lerp(
        if (isDark) Color.White else MaterialTheme.colorScheme.outline,
        primaryColor,
        if (isDark) LiquidGlassTokens.THEME_RIM_MIX_DARK else LiquidGlassTokens.THEME_RIM_MIX_LIGHT
    )

    return this
        .then(
            if (withElevation && !hasWallpaper) {
                Modifier.shadow(elevation = elevationDp, shape = shape, clip = false)
            } else {
                Modifier
            }
        )
        .clip(shape)
        .backgroundGlass(
            blur = blur,
            color = containerColor,
            enabled = hasWallpaper
        )
        .drawWithCache {
            val sheenHeight = (size.height * LiquidGlassTokens.SpecularHeightFraction).coerceAtLeast(1f)
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(
                    sheenColor.copy(alpha = sheenTop),
                    sheenColor.copy(alpha = sheenMid),
                    Color.Transparent
                ),
                startY = 0f,
                endY = sheenHeight
            )
            val tintBrush = if (accentGlowColor.alpha > 0f) {
                Brush.radialGradient(
                    colors = listOf(accentGlowColor, Color.Transparent),
                    center = Offset(size.width * LiquidGlassTokens.SpecularHeightFraction, 0f),
                    radius = (size.maxDimension * LiquidGlassTokens.SpecularHeightFraction).coerceAtLeast(1f)
                )
            } else {
                null
            }
            val rimStrokeWidthPx = LiquidGlassTokens.RimStrokeWidth.toPx()
            val rimBrush = Brush.linearGradient(
                colors = listOf(
                    rimTopColor.copy(alpha = rimTop),
                    rimTopColor.copy(alpha = rimMid),
                    rimBottomColor.copy(alpha = rimBottom)
                ),
                start = Offset.Zero,
                end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            )
            val outline = shape.createOutline(size, layoutDirection, this)
            onDrawBehind {
                if (drawBaseFill) {
                    drawOutline(outline = outline, color = containerColor)
                }
                if (tintBrush != null) {
                    drawRect(brush = tintBrush, size = Size(size.width, size.height))
                }
                drawRect(
                    brush = sheenBrush,
                    size = Size(size.width, sheenHeight)
                )
                drawOutline(
                    outline = outline,
                    brush = rimBrush,
                    style = Stroke(width = rimStrokeWidthPx)
                )
            }
        }
}
