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

import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.GLOBAL_JSON
import com.movtery.zalithlauncher.path.PathManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches read-only Discord announcement feeds from the configured Cloudflare Worker relay and caches them offline.
 */
@Singleton
class DiscordNewsRepository internal constructor(
    private val feedUrlProvider: () -> String,
    private val httpClient: HttpClient,
    private val cacheFileProvider: () -> File
) {
    @Inject
    constructor() : this(
        feedUrlProvider = { BuildKeys.DISCORD_NEWS_URL },
        httpClient = GLOBAL_CLIENT,
        cacheFileProvider = { File(PathManager.DIR_FILES_PRIVATE, "discord_news_cache.json") }
    )

    @Serializable
    internal data class DiscordNewsFeedDto(
        @SerialName("schemaVersion") val schemaVersion: Int = 1,
        @SerialName("updatedAt") val updatedAt: String? = null,
        @SerialName("items") val items: List<DiscordNewsItemDto> = emptyList()
    )

    @Serializable
    internal data class DiscordNewsItemDto(
        @SerialName("id") val id: String,
        @SerialName("title") val title: String = "Announcement",
        @SerialName("content") val content: String = "",
        @SerialName("authorName") val authorName: String = "Apex Team",
        @SerialName("imageUrl") val imageUrl: String? = null,
        @SerialName("publishedAt") val publishedAt: String = "",
        @SerialName("discordUrl") val discordUrl: String? = null,
        @SerialName("pinned") val pinned: Boolean = false
    ) {
        fun toDomain(): NewsItem {
            val cleanSummary = content
                .lineSequence()
                .map { it.trim().replace(Regex("^[#>*\\-]+\\s*"), "") }
                .firstOrNull { it.isNotBlank() && it != title.trim() }
                ?.take(160)
                ?: title
            return NewsItem(
                id = id,
                title = title.ifBlank { "Announcement" },
                summary = cleanSummary,
                bodyMarkdown = content.ifBlank { title },
                author = authorName.ifBlank { "Apex Team" },
                publishedAtIso = publishedAt,
                jumpUrl = discordUrl,
                imageUrl = imageUrl,
                pinned = pinned
            )
        }
    }

    data class FeedLoadResult(
        val items: List<NewsItem>,
        val fromCache: Boolean,
        val updatedAtIso: String?,
        val warning: String? = null
    )

    fun readCached(): FeedLoadResult? {
        val cacheFile = runCatching { cacheFileProvider() }.getOrNull() ?: return null
        if (!cacheFile.isFile) return null
        return runCatching {
            val dto = GLOBAL_JSON.decodeFromString<DiscordNewsFeedDto>(cacheFile.readText())
            FeedLoadResult(
                items = sortNews(dto.items.map { it.toDomain() }),
                fromCache = true,
                updatedAtIso = dto.updatedAt
            )
        }.getOrNull()
    }

    /**
     * Loads the latest news feed from [BuildKeys.DISCORD_NEWS_URL] or returns [NewsUiState.NotConfigured] if unset.
     */
    suspend fun fetchNews(): NewsUiState = withContext(Dispatchers.IO) {
        val url = feedUrlProvider().trim()
        if (url.isEmpty()) {
            return@withContext NewsUiState.NotConfigured
        }

        try {
            val rawJson = httpClient.get(url).body<String>()
            val trimmed = rawJson.trimStart()
            if (!trimmed.startsWith("{")) {
                error("News endpoint did not return JSON")
            }
            val dto = GLOBAL_JSON.decodeFromString<DiscordNewsFeedDto>(trimmed)
            writeCache(trimmed)
            val items = sortNews(dto.items.map { it.toDomain() })
            NewsUiState.Success(
                items = items,
                isFromCache = false,
                lastUpdatedIso = dto.updatedAt
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (th: Throwable) {
            val cached = readCached()
            if (cached != null && cached.items.isNotEmpty()) {
                NewsUiState.Error(
                    message = friendlyErrorMessage(th),
                    cachedItems = cached.items
                )
            } else {
                NewsUiState.Error(
                    message = friendlyErrorMessage(th)
                )
            }
        }
    }

    private fun friendlyErrorMessage(th: Throwable): String {
        val raw = th.message.orEmpty()
        return when {
            raw.contains("did not return JSON", ignoreCase = true) ||
                raw.contains("Unexpected JSON", ignoreCase = true) ||
                raw.contains("<!DOCTYPE", ignoreCase = true) ->
                "Feed berita belum memakai endpoint JSON worker."
            else -> "Tidak dapat memuat berita saat ini."
        }
    }

    private fun writeCache(rawJson: String) {
        runCatching {
            val file = cacheFileProvider()
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(rawJson)
            if (!temp.renameTo(file)) {
                file.writeText(rawJson)
                temp.delete()
            }
        }
    }

    private fun sortNews(items: List<NewsItem>): List<NewsItem> =
        items.sortedWith(
            compareByDescending<NewsItem> { it.pinned }
                .thenByDescending { it.publishedAtIso }
        )
}
