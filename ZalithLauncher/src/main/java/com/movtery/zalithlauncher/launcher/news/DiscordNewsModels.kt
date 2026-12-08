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

package com.movtery.zalithlauncher.launcher.news

/**
 * Domain model for an announcement published on the Apex Launcher Discord news relay.
 */
data class NewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val bodyMarkdown: String,
    val author: String,
    val publishedAtIso: String,
    val jumpUrl: String? = null,
    val imageUrl: String? = null,
    val pinned: Boolean = false
)

/**
 * UI state for the Discord news card shown on the home dashboard.
 */
sealed interface NewsUiState {
    data object Loading : NewsUiState

    data object NotConfigured : NewsUiState

    data class Success(
        val items: List<NewsItem>,
        val isFromCache: Boolean = false,
        val lastUpdatedIso: String? = null
    ) : NewsUiState

    data class Error(
        val message: String,
        val cachedItems: List<NewsItem> = emptyList()
    ) : NewsUiState
}
