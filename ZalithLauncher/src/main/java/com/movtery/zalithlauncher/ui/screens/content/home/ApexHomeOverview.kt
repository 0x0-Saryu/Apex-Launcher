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

package com.movtery.zalithlauncher.ui.screens.content.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.movtery.guide.GuideSide
import com.movtery.guide.guideNode
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.launcher.news.NewsItem
import com.movtery.zalithlauncher.launcher.news.NewsUiState
import com.movtery.zalithlauncher.launcher.profile.ApexProfileState
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.components.ApexProfileAvatar
import com.movtery.zalithlauncher.ui.components.influencedByBackgroundColor
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
import com.movtery.zalithlauncher.ui.theme.spacing
import com.movtery.zalithlauncher.utils.device.GpuDetector
import com.movtery.zalithlauncher.utils.device.GpuInfo
import com.movtery.zalithlauncher.viewmodel.LocalBackgroundViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Material You Expressive home dashboard presenting player identity, active Minecraft version launch
 * controls, Mali GPU status, and Discord community announcements.
 */
@Composable
fun ApexHomeOverview(
    account: Account?,
    profileState: ApexProfileState,
    version: Version?,
    isRefreshingVersion: Boolean,
    newsState: NewsUiState,
    onLaunchGame: (Version?) -> Unit,
    onSelectVersionClick: () -> Unit,
    onVersionSettingsClick: () -> Unit,
    onAccountClick: () -> Unit,
    onGpuSettingsClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onRefreshNews: () -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gpuInfo by produceState<GpuInfo?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            GpuDetector.detectGpu()
        }
    }

    var selectedNewsItem by remember { mutableStateOf<NewsItem?>(null) }

    DiscordNewsDetailSheet(
        item = selectedNewsItem,
        onDismiss = { selectedNewsItem = null },
        onOpenLink = onOpenLink
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val isWide = maxWidth >= MaterialTheme.spacing.compactBreakpoint
        val minPaneHeight = if (constraints.hasBoundedHeight) {
            (maxHeight - MaterialTheme.spacing.lg * 2).coerceAtLeast(MaterialTheme.spacing.none)
        } else {
            MaterialTheme.spacing.none
        }
        val paneHeightModifier = if (minPaneHeight > MaterialTheme.spacing.none) {
            Modifier.heightIn(min = minPaneHeight)
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MaterialTheme.spacing.lg)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lg),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(LEFT_PANE_WEIGHT)
                            .then(paneHeightModifier),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroLaunchCard(
                            account = account,
                            profileState = profileState,
                            version = version,
                            isRefreshingVersion = isRefreshingVersion,
                            gpuInfo = gpuInfo,
                            onLaunchGame = onLaunchGame,
                            onSelectVersionClick = onSelectVersionClick,
                            onVersionSettingsClick = onVersionSettingsClick,
                            onAccountClick = onAccountClick,
                            onDownloadClick = onDownloadClick
                        )
                        Spacer(modifier = Modifier.height(MaterialTheme.spacing.md))
                        QuickActionsStrip(
                            gpuInfo = gpuInfo,
                            onAccountClick = onAccountClick,
                            onSelectVersionClick = onSelectVersionClick,
                            onGpuSettingsClick = onGpuSettingsClick
                        )
                    }

                    DiscordNewsCard(
                        uiState = newsState,
                        onRefresh = onRefreshNews,
                        onSelectItem = { selectedNewsItem = it },
                        onOpenLink = onOpenLink,
                        modifier = Modifier
                            .weight(RIGHT_PANE_WEIGHT)
                            .then(paneHeightModifier)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lg)
                ) {
                    HeroLaunchCard(
                        account = account,
                        profileState = profileState,
                        version = version,
                        isRefreshingVersion = isRefreshingVersion,
                        gpuInfo = gpuInfo,
                        onLaunchGame = onLaunchGame,
                        onSelectVersionClick = onSelectVersionClick,
                        onVersionSettingsClick = onVersionSettingsClick,
                        onAccountClick = onAccountClick,
                        onDownloadClick = onDownloadClick
                    )
                    QuickActionsStrip(
                        gpuInfo = gpuInfo,
                        onAccountClick = onAccountClick,
                        onSelectVersionClick = onSelectVersionClick,
                        onGpuSettingsClick = onGpuSettingsClick
                    )
                    DiscordNewsCard(
                        uiState = newsState,
                        onRefresh = onRefreshNews,
                        onSelectItem = { selectedNewsItem = it },
                        onOpenLink = onOpenLink
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroLaunchCard(
    account: Account?,
    profileState: ApexProfileState,
    version: Version?,
    isRefreshingVersion: Boolean,
    gpuInfo: GpuInfo?,
    onLaunchGame: (Version?) -> Unit,
    onSelectVersionClick: () -> Unit,
    onVersionSettingsClick: () -> Unit,
    onAccountClick: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasCustomBackground = LocalBackgroundViewModel.current?.isValid == true
    val cardContainerColor = influencedByBackgroundColor(
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    )
    val subSurfaceColor = influencedByBackgroundColor(
        color = MaterialTheme.colorScheme.surfaceContainerLow
    )
    val cardBorder = if (hasCustomBackground) {
        BorderStroke(
            MaterialTheme.spacing.hairLine,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = CARD_BORDER_WALLPAPER_ALPHA)
        )
    } else {
        null
    }
    val cardElevation = if (hasCustomBackground) {
        CardDefaults.cardElevation(defaultElevation = MaterialTheme.spacing.none)
    } else {
        CardDefaults.elevatedCardElevation()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = cardContainerColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = cardElevation,
        border = cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .backgroundGlass(
                    blur = LauncherSettings.backgroundBlur.state,
                    color = cardContainerColor
                )
                .padding(MaterialTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .guideNode(
                        key = GuideKeys.Main.Step.Account,
                        holeShape = MaterialTheme.shapes.large,
                        preferSide = GuideSide.Below
                    )
                    .clickable(onClick = onAccountClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md)
            ) {
                ApexProfileAvatar(
                    profileState = profileState,
                    account = account,
                    avatarSize = MaterialTheme.spacing.avatarLg
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs)
                ) {
                    val primaryName = account?.username
                        ?: profileState.googleProfile?.displayName
                        ?: stringResource(R.string.apex_profile_not_logged)
                    Text(
                        text = primaryName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = profileState.googleProfile?.email
                        ?: stringResource(R.string.apex_home_tap_manage_account)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    gpuInfo?.let { gpu ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            val badgeLabel = if (gpu.isMali) {
                                gpu.rendererRaw.ifBlank { gpu.maliArchitecture.displayName }
                            } else {
                                gpu.vendor.displayName
                            }
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    horizontal = MaterialTheme.spacing.sm,
                                    vertical = MaterialTheme.spacing.xs
                                )
                            )
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = subSurfaceColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isRefreshingVersion) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MaterialTheme.spacing.lg)
                    )
                } else if (version != null && version.isValid()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSelectVersionClick)
                            .padding(MaterialTheme.spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md)
                    ) {
                        VersionIconImage(
                            modifier = Modifier.size(MaterialTheme.spacing.hero),
                            version = version
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = version.getVersionName(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = version.getVersionSummary(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onVersionSettingsClick) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_filled),
                                contentDescription = stringResource(R.string.versions_manage_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSelectVersionClick)
                            .padding(MaterialTheme.spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.apex_home_no_version_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.apex_home_no_version_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_download_2_filled),
                            contentDescription = stringResource(R.string.generic_download),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (version != null && version.isValid()) {
                        onLaunchGame(version)
                    } else {
                        onDownloadClick()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MaterialTheme.spacing.actionHeight)
                    .guideNode(
                        key = GuideKeys.Main.Step.VersionList,
                        holeShape = MaterialTheme.shapes.large,
                        preferSide = GuideSide.Above
                    ),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    painter = painterResource(
                        if (version != null && version.isValid()) {
                            R.drawable.ic_play_arrow_filled
                        } else {
                            R.drawable.ic_download_2_filled
                        }
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(MaterialTheme.spacing.iconLg)
                )
                Text(
                    text = if (version != null && version.isValid()) {
                        stringResource(R.string.main_launch_game)
                    } else {
                        stringResource(R.string.apex_home_install_minecraft)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = MaterialTheme.spacing.sm)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickActionsStrip(
    gpuInfo: GpuInfo?,
    onAccountClick: () -> Unit,
    onSelectVersionClick: () -> Unit,
    onGpuSettingsClick: () -> Unit
) {
    val chipContainerColor = influencedByBackgroundColor(
        color = MaterialTheme.colorScheme.surfaceContainerLow
    )
    val chipColors = AssistChipDefaults.assistChipColors(
        containerColor = chipContainerColor,
        labelColor = MaterialTheme.colorScheme.onSurface
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs)
    ) {
        AssistChip(
            onClick = onAccountClick,
            colors = chipColors,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_person_filled),
                    contentDescription = null,
                    modifier = Modifier.size(MaterialTheme.spacing.iconSm)
                )
            },
            label = { Text(stringResource(R.string.apex_home_chip_accounts)) }
        )
        AssistChip(
            onClick = onSelectVersionClick,
            colors = chipColors,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_dashboard_outlined),
                    contentDescription = null,
                    modifier = Modifier.size(MaterialTheme.spacing.iconSm)
                )
            },
            label = { Text(stringResource(R.string.apex_nav_versions)) }
        )
        AssistChip(
            onClick = onGpuSettingsClick,
            colors = chipColors,
            modifier = Modifier.guideNode(
                key = GuideKeys.Main.Step.CardTip,
                holeShape = MaterialTheme.shapes.small,
                preferSide = GuideSide.Above
            ),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_video_settings),
                    contentDescription = null,
                    modifier = Modifier.size(MaterialTheme.spacing.iconSm)
                )
            },
            label = {
                val gpuLabel = if (gpuInfo?.isMali == true) {
                    stringResource(R.string.apex_home_chip_mali_tuning)
                } else {
                    stringResource(R.string.settings_tab_renderer)
                }
                Text(gpuLabel)
            }
        )
    }
}

private const val LEFT_PANE_WEIGHT = 1.05f
private const val RIGHT_PANE_WEIGHT = 0.95f
private const val CARD_BORDER_WALLPAPER_ALPHA = 0.28f
