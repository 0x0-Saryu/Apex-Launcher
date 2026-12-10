/*
 * Apex Launcher (derivative of Zalith Launcher 2)
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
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

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing tokens on a 4dp/8dp grid for Apex Launcher (Material You Expressive).
 */
@Suppress("MagicNumber")
data class ApexSpacing(
    val none: Dp = 0.dp,
    val hairLine: Dp = 1.dp,
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 6.dp,
    val md: Dp = 10.dp,
    val lg: Dp = 12.dp,
    val xl: Dp = 16.dp,
    val xxl: Dp = 20.dp,
    val xxxl: Dp = 28.dp,
    val section: Dp = 36.dp,
    val hero: Dp = 40.dp,
    val touchMin: Dp = 48.dp,
    val actionHeight: Dp = 48.dp,
    val iconSm: Dp = 16.dp,
    val iconMd: Dp = 18.dp,
    val iconLg: Dp = 20.dp,
    val avatarLg: Dp = 44.dp,
    val navRailWidth: Dp = 76.dp,
    val navRailPillWidth: Dp = 54.dp,
    val navRailPillHeight: Dp = 28.dp,
    val cardMediaHeight: Dp = 136.dp,
    val miniArtworkSize: Dp = 46.dp,
    val meterTrackHeight: Dp = 6.dp,
    val compactBreakpoint: Dp = 600.dp,
    val compactHeightBreakpoint: Dp = 520.dp,
)

val LocalSpacing = staticCompositionLocalOf { ApexSpacing() }

val MaterialTheme.spacing: ApexSpacing
    @Composable
    @ReadOnlyComposable
    get() = LocalSpacing.current
