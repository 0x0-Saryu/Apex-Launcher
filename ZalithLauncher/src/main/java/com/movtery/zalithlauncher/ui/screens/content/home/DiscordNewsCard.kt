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

package com.movtery.zalithlauncher.ui.screens.content.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.launcher.news.NewsItem
import com.movtery.zalithlauncher.launcher.news.NewsUiState
import com.movtery.zalithlauncher.ui.components.MarkdownView
import com.movtery.zalithlauncher.ui.components.liquidGlassContainerColor
import com.movtery.zalithlauncher.ui.components.liquidGlassSurface
import com.movtery.zalithlauncher.ui.components.rememberRecessedGlassBorder
import com.movtery.zalithlauncher.ui.theme.LiquidGlassTokens
import com.movtery.zalithlauncher.ui.theme.spacing

/**
 * Displays live community announcements fetched from the Apex Discord news relay inside a Liquid Glass card.
 */
@Composable
fun DiscordNewsCard(
    uiState: NewsUiState,
    onRefresh: () -> Unit,
    onSelectItem: (NewsItem) -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false,
) {
    val cardContainerColor = liquidGlassContainerColor(
        baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
    val subSurfaceColor = liquidGlassContainerColor(
        baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
        isSubSurface = true
    )
    val recessedBorder = rememberRecessedGlassBorder()
    val visibleLimit = if (compactMode) COMPACT_VISIBLE_NEWS_ITEMS else MAX_VISIBLE_NEWS_ITEMS
    val outerPadding = if (compactMode) MaterialTheme.spacing.md else MaterialTheme.spacing.lg
    val sectionSpacing = if (compactMode) MaterialTheme.spacing.sm else MaterialTheme.spacing.md
    val inviteUrl = BuildKeys.DISCORD_INVITE_URL.trim()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = cardContainerColor,
                accentGlowColor = MaterialTheme.colorScheme.primary.copy(
                    alpha = LiquidGlassTokens.MEDIA_TINT_ALPHA
                )
            ),
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(outerPadding),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_article_outlined),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(MaterialTheme.spacing.iconLg)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.apex_news_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!compactMode) {
                            Text(
                                text = stringResource(R.string.apex_news_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (inviteUrl.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = subSurfaceColor,
                        border = recessedBorder,
                        modifier = Modifier.clickable { onOpenLink(inviteUrl) }
                    ) {
                        Text(
                            text = stringResource(R.string.apex_news_join_discord),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.padding(
                                horizontal = MaterialTheme.spacing.sm,
                                vertical = MaterialTheme.spacing.xs
                            )
                        )
                    }
                }

                IconButton(onClick = onRefresh) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.generic_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when (uiState) {
                is NewsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = MaterialTheme.spacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.apex_news_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is NewsUiState.NotConfigured -> {
                    NewsFriendlyFallbackContent(
                        containerColor = subSurfaceColor,
                        borderStroke = recessedBorder,
                        onOpenLink = onOpenLink,
                        onRetry = null
                    )
                }

                is NewsUiState.Error -> {
                    if (uiState.cachedItems.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = stringResource(R.string.apex_news_cached_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    horizontal = MaterialTheme.spacing.sm,
                                    vertical = MaterialTheme.spacing.xs
                                )
                            )
                        }
                        NewsItemsList(
                            items = uiState.cachedItems.take(visibleLimit),
                            itemContainerColor = subSurfaceColor,
                            compactMode = compactMode,
                            onSelectItem = onSelectItem
                        )
                        TextButton(onClick = onRefresh) {
                            Text(stringResource(R.string.apex_action_retry))
                        }
                    } else {
                        NewsFriendlyFallbackContent(
                            containerColor = subSurfaceColor,
                            borderStroke = recessedBorder,
                            onOpenLink = onOpenLink,
                            onRetry = onRefresh
                        )
                    }
                }

                is NewsUiState.Success -> {
                    if (uiState.items.isEmpty()) {
                        Text(
                            text = stringResource(R.string.apex_news_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        NewsItemsList(
                            items = uiState.items.take(visibleLimit),
                            itemContainerColor = subSurfaceColor,
                            compactMode = compactMode,
                            onSelectItem = onSelectItem
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsItemsList(
    items: List<NewsItem>,
    itemContainerColor: Color,
    compactMode: Boolean,
    onSelectItem: (NewsItem) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(
            if (compactMode) MaterialTheme.spacing.xs else MaterialTheme.spacing.sm
        )
    ) {
        items.forEachIndexed { index, item ->
            NewsRowItem(
                item = item,
                containerColor = itemContainerColor,
                compactMode = compactMode,
                onClick = { onSelectItem(item) }
            )
            if (index < items.lastIndex) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.primary.copy(
                        alpha = LiquidGlassTokens.DEFAULT_SUBTLE_DIVIDER_ALPHA
                    )
                )
            }
        }
    }
}

@Composable
private fun NewsRowItem(
    item: NewsItem,
    containerColor: Color,
    compactMode: Boolean,
    onClick: () -> Unit
) {
    val borderStroke = rememberRecessedGlassBorder()
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compactMode) MaterialTheme.spacing.sm else MaterialTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)
            ) {
                if (item.pinned) {
                    AssistChip(
                        onClick = onClick,
                        label = { Text(stringResource(R.string.apex_news_pinned)) }
                    )
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (compactMode) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (item.summary.isNotBlank() && item.summary != item.title) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compactMode) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!compactMode) {
                val publishedDate = item.publishedAtIso.take(DATE_PREFIX_LENGTH)
                Text(
                    text = if (publishedDate.isNotBlank()) "${item.author} • $publishedDate" else item.author,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * Displays the full Discord post body with Markdown formatting and an optional image header.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscordNewsDetailSheet(
    item: NewsItem?,
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit
) {
    if (item == null) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MaterialTheme.spacing.lg)
                .padding(bottom = MaterialTheme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            val datePart = item.publishedAtIso.take(DATE_PREFIX_LENGTH)
            Text(
                text = if (datePart.isNotBlank()) "${item.author} • $datePart" else item.author,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            item.imageUrl?.takeIf { it.isNotBlank() }?.let { imageUrl ->
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MaterialTheme.spacing.cardMediaHeight)
                        .clip(MaterialTheme.shapes.large)
                )
            }

            MarkdownView(
                content = item.bodyMarkdown,
                modifier = Modifier.fillMaxWidth()
            )

            item.jumpUrl?.takeIf { it.isNotBlank() }?.let { jumpUrl ->
                Spacer(modifier = Modifier.height(MaterialTheme.spacing.xs))
                Button(
                    onClick = {
                        onOpenLink(jumpUrl)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.apex_news_open_in_discord))
                }
            }
        }
    }
}

private const val MAX_VISIBLE_NEWS_ITEMS = 4
private const val COMPACT_VISIBLE_NEWS_ITEMS = 2
private const val DATE_PREFIX_LENGTH = 10

@Composable
private fun NewsFriendlyFallbackContent(
    containerColor: Color,
    borderStroke: androidx.compose.foundation.BorderStroke,
    onOpenLink: (String) -> Unit,
    onRetry: (() -> Unit)?
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs)
        ) {
            Text(
                text = stringResource(R.string.apex_news_fallback_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.apex_news_fallback_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val inviteUrl = BuildKeys.DISCORD_INVITE_URL.trim()
        if (inviteUrl.isNotEmpty()) {
            OutlinedButton(onClick = { onOpenLink(inviteUrl) }) {
                Text(stringResource(R.string.apex_news_join_discord))
            }
        }
        if (onRetry != null) {
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.apex_action_retry))
            }
        }
    }
}
