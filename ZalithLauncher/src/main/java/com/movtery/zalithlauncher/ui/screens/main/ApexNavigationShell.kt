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

package com.movtery.zalithlauncher.ui.screens.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.components.liquidGlassContainerColor
import com.movtery.zalithlauncher.ui.components.liquidGlassSurface
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.theme.LiquidGlassTokens
import com.movtery.zalithlauncher.ui.theme.spacing

/**
 * Primary top-level destinations surfaced by [ApexNavigationShell].
 */
enum class ApexPrimaryDestination(
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int
) {
    HOME(R.drawable.ic_home_filled, R.string.apex_nav_home),
    VERSIONS(R.drawable.ic_dashboard_outlined, R.string.apex_nav_versions),
    DOWNLOAD(R.drawable.ic_download_2_filled, R.string.generic_download),
    MULTIPLAYER(R.drawable.ic_group_filled, R.string.terracotta),
    SETTINGS(R.drawable.ic_settings_filled, R.string.generic_setting);

    companion object {
        fun fromNavKey(key: TitledNavKey?): ApexPrimaryDestination? = when (key) {
            is NormalNavKey.LauncherMain -> HOME
            is NormalNavKey.VersionsManager, is NestedNavKey.VersionSettings -> VERSIONS
            is NestedNavKey.Download, is NestedNavKey.AddonInfo -> DOWNLOAD
            is NormalNavKey.Multiplayer -> MULTIPLAYER
            is NestedNavKey.Settings, is NormalNavKey.License -> SETTINGS
            else -> null
        }
    }
}

/**
 * Adaptive Material 3 navigation shell with Liquid Glass depth and background opacity linking.
 * Switches between a bottom [NavigationBar] on compact screens and a floating glass rail on wide screens.
 */
@Composable
fun ApexNavigationShell(
    selectedDestination: ApexPrimaryDestination?,
    onSelectDestination: (ApexPrimaryDestination) -> Unit,
    modifier: Modifier = Modifier,
    useTransparentContainer: Boolean = false,
    content: @Composable () -> Unit
) {
    val containerColor = if (useTransparentContainer) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.background
    }

    val configuration = LocalConfiguration.current
    val useRail = Dp(configuration.screenWidthDp.toFloat()) >= MaterialTheme.spacing.compactBreakpoint
    val railContainerColor = liquidGlassContainerColor(
        baseColor = MaterialTheme.colorScheme.surfaceContainer,
        isShell = true
    )
    val railShape = RoundedCornerShape(MaterialTheme.spacing.xl)
    val pillShape = RoundedCornerShape(MaterialTheme.spacing.lg)
    val selectedPillRimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = LiquidGlassTokens.PILL_RIM_TOP_ALPHA),
            Color.White.copy(alpha = LiquidGlassTokens.PILL_RIM_BOTTOM_ALPHA)
        )
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier
                        .padding(
                            start = MaterialTheme.spacing.sm,
                            top = MaterialTheme.spacing.sm,
                            bottom = MaterialTheme.spacing.sm
                        )
                        .width(MaterialTheme.spacing.navRailWidth)
                        .fillMaxHeight()
                        .liquidGlassSurface(
                            shape = railShape,
                            containerColor = railContainerColor,
                            accentGlowColor = MaterialTheme.colorScheme.primary.copy(
                                alpha = LiquidGlassTokens.PILL_GLOW_ALPHA
                            ),
                            withElevation = true,
                            elevationDp = LiquidGlassTokens.ShellDepthElevation
                        ),
                    shape = railShape,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical))
                            .padding(vertical = MaterialTheme.spacing.md, horizontal = MaterialTheme.spacing.xs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ApexPrimaryDestination.entries.forEach { destination ->
                            val isSelected = selectedDestination == destination
                            val label = stringResource(destination.labelRes)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .semantics {
                                        selected = isSelected
                                        contentDescription = label
                                        role = Role.Tab
                                    }
                                    .clickable { onSelectDestination(destination) }
                                    .padding(vertical = MaterialTheme.spacing.xxs),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(
                                            width = MaterialTheme.spacing.navRailPillWidth,
                                            height = MaterialTheme.spacing.navRailPillHeight
                                        )
                                        .clip(pillShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = MaterialTheme.spacing.hairLine,
                                                    brush = selectedPillRimBrush,
                                                    shape = pillShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(destination.iconRes),
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(MaterialTheme.spacing.iconMd)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Vertical + WindowInsetsSides.End
                            )
                        )
                ) {
                    content()
                }
            }
        } else {
            val bottomBarShape = RoundedCornerShape(
                topStart = MaterialTheme.spacing.xl,
                topEnd = MaterialTheme.spacing.xl
            )
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                containerColor = containerColor,
                contentWindowInsets = WindowInsets(
                    MaterialTheme.spacing.none,
                    MaterialTheme.spacing.none,
                    MaterialTheme.spacing.none,
                    MaterialTheme.spacing.none
                ),
                bottomBar = {
                    Box(
                        modifier = Modifier.liquidGlassSurface(
                            shape = bottomBarShape,
                            containerColor = railContainerColor,
                            accentGlowColor = MaterialTheme.colorScheme.primary.copy(
                                alpha = LiquidGlassTokens.PILL_GLOW_ALPHA
                            ),
                            withElevation = true,
                            elevationDp = LiquidGlassTokens.ShellDepthElevation
                        )
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            ApexPrimaryDestination.entries.forEach { destination ->
                                val selected = selectedDestination == destination
                                val label = stringResource(destination.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectDestination(destination) },
                                    icon = {
                                        Icon(
                                            painter = painterResource(destination.iconRes),
                                            contentDescription = label,
                                            modifier = Modifier.size(MaterialTheme.spacing.iconLg)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    alwaysShowLabel = selected,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    content()
                }
            }
        }
    }
}
