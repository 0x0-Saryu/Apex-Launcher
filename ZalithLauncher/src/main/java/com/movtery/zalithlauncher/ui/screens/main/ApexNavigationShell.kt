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

package com.movtery.zalithlauncher.ui.screens.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.components.influencedByBackgroundColor
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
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
 * Adaptive Material 3 navigation shell that switches between a bottom [NavigationBar] on compact
 * screens and a side [NavigationRail] on medium/expanded screens.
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

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val useRail = maxWidth >= MaterialTheme.spacing.compactBreakpoint

        val railContainerColor = influencedByBackgroundColor(
            color = MaterialTheme.colorScheme.surfaceContainer,
            enabled = useTransparentContainer
        )
        val blurRadius = LauncherSettings.backgroundBlur.state

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier
                        .width(MaterialTheme.spacing.navRailWidth)
                        .fillMaxHeight(),
                    color = railContainerColor,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .backgroundGlass(
                                blur = blurRadius,
                                color = railContainerColor,
                                enabled = useTransparentContainer
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical))
                                .padding(vertical = MaterialTheme.spacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ApexPrimaryDestination.entries.forEach { destination ->
                                val isSelected = selectedDestination == destination
                                val label = stringResource(destination.labelRes)
                                Box(
                                    modifier = Modifier
                                        .size(
                                            width = MaterialTheme.spacing.navRailPillWidth,
                                            height = MaterialTheme.spacing.navRailPillHeight
                                        )
                                        .clip(RoundedCornerShape(MaterialTheme.spacing.lg))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent
                                        )
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = label
                                            role = Role.Tab
                                        }
                                        .clickable { onSelectDestination(destination) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(destination.iconRes),
                                        contentDescription = label,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(MaterialTheme.spacing.iconMd)
                                    )
                                }
                            }
                        }
                        if (useTransparentContainer) {
                            Box(
                                modifier = Modifier
                                    .width(MaterialTheme.spacing.hairLine)
                                    .fillMaxHeight()
                                    .background(
                                        MaterialTheme.colorScheme.outlineVariant.copy(
                                            alpha = RAIL_DIVIDER_ALPHA
                                        )
                                    )
                            )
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
                    NavigationBar(
                        modifier = Modifier.backgroundGlass(
                            blur = blurRadius,
                            color = railContainerColor,
                            enabled = useTransparentContainer
                        ),
                        containerColor = railContainerColor,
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

private const val RAIL_DIVIDER_ALPHA = 0.25f
