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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.enums.BackgroundBlur
import com.movtery.zalithlauncher.setting.enums.isLauncherInDarkTheme
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
import com.movtery.zalithlauncher.ui.theme.LiquidGlassTokens
import com.movtery.zalithlauncher.viewmodel.LocalBackgroundViewModel

private const val FULL_OPAQUE_PERCENT = 100

/**
 * Resolves a translucent panel color whose alpha tracks [LauncherSettings.launcherBackgroundOpacity]
 * whenever a custom wallpaper is active, and applies soft translucency for optical glass layering
 * on solid launcher themes as well.
 */
@Composable
fun liquidGlassContainerColor(
    baseColor: Color,
    isSubSurface: Boolean = false
): Color {
    val hasWallpaper = LocalBackgroundViewModel.current?.isValid == true
    val isDark = isLauncherInDarkTheme()
    val opacityFraction = (LauncherSettings.launcherBackgroundOpacity.state / LiquidGlassTokens.PERCENT_SCALE)
        .coerceIn(LiquidGlassTokens.WALLPAPER_MIN_ALPHA, 1f)
    val resolvedAlpha = if (hasWallpaper) {
        opacityFraction
    } else if (isSubSurface) {
        if (isDark) LiquidGlassTokens.RECESSED_SURFACE_ALPHA_DARK else LiquidGlassTokens.RECESSED_SURFACE_ALPHA_LIGHT
    } else {
        if (isDark) LiquidGlassTokens.BASE_SURFACE_ALPHA_DARK else LiquidGlassTokens.BASE_SURFACE_ALPHA_LIGHT
    }
    return baseColor.copy(alpha = resolvedAlpha)
}

/**
 * Builds a hairline inner rim border for recessed sub-panels inside Liquid Glass cards.
 */
@Composable
fun rememberRecessedGlassBorder(isDark: Boolean = isLauncherInDarkTheme()): BorderStroke {
    val hasWallpaper = LocalBackgroundViewModel.current?.isValid == true
    val opacityFraction = (LauncherSettings.launcherBackgroundOpacity.state / LiquidGlassTokens.PERCENT_SCALE)
        .coerceIn(LiquidGlassTokens.WALLPAPER_MIN_ALPHA, 1f)
    val baseRimColor = if (isDark) Color.White else MaterialTheme.colorScheme.outline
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
    elevationDp: androidx.compose.ui.unit.Dp = LiquidGlassTokens.ElevatedDepthElevation
): Modifier {
    val hasWallpaper = LocalBackgroundViewModel.current?.isValid == true
    val blur = LauncherSettings.backgroundBlur.state
    val opacityPercent = LauncherSettings.launcherBackgroundOpacity.state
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
    val rimBottom = (if (isDark) LiquidGlassTokens.RIM_BOTTOM_ALPHA_DARK else LiquidGlassTokens.RIM_BOTTOM_ALPHA_LIGHT) * sheenScale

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
                    Color.White.copy(alpha = sheenTop),
                    Color.White.copy(alpha = sheenMid),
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
            val rimBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = rimTop),
                    Color.White.copy(alpha = rimBottom)
                ),
                startY = 0f,
                endY = size.height.coerceAtLeast(1f)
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
