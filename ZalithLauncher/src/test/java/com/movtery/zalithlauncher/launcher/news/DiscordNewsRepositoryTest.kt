package com.movtery.zalithlauncher.launcher.news

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DiscordNewsRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var client: HttpClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = HttpClient(OkHttp) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }

    @After
    fun tearDown() {
        client.close()
        server.shutdown()
    }

    @Test
    fun `returns NotConfigured when DISCORD_NEWS_URL is blank`() = runBlocking {
        val repo = DiscordNewsRepository(
            feedUrlProvider = { "   " },
            httpClient = client,
            cacheFileProvider = { tempFolder.newFile("cache.json") }
        )
        assertEquals(NewsUiState.NotConfigured, repo.fetchNews())
    }

    @Test
    fun `fetches worker json, pins pinned items first, caches offline, and falls back on network error`() = runBlocking {
        val cacheFile = tempFolder.newFile("discord_news_cache.json").apply { delete() }
        val repo = DiscordNewsRepository(
            feedUrlProvider = { server.url("/news.json").toString() },
            httpClient = client,
            cacheFileProvider = { cacheFile }
        )

        val payload = """
            {
              "schemaVersion": 1,
              "updatedAt": "2026-12-08T12:00:00Z",
              "items": [
                {
                  "id": "101",
                  "title": "Routine Patch",
                  "content": "Routine Patch\n- Improved shader cache.",
                  "authorName": "Apex Bot",
                  "publishedAt": "2026-12-08T10:00:00Z",
                  "discordUrl": "https://discord.com/channels/1/2/101",
                  "pinned": false
                },
                {
                  "id": "102",
                  "title": "Mali Vulkan Fix",
                  "content": "## Important\nBig.LITTLE affinity & EGL fallback enabled.",
                  "authorName": "Kaito",
                  "publishedAt": "2026-12-07T08:00:00Z",
                  "discordUrl": "https://discord.com/channels/1/2/102",
                  "pinned": true
                }
              ]
            }
        """.trimIndent()

        server.enqueue(MockResponse.Builder().code(200).body(payload).build())

        val first = repo.fetchNews()
        assertTrue(first is NewsUiState.Success)
        val success = first as NewsUiState.Success
        assertFalse(success.isFromCache)
        assertEquals(2, success.items.size)
        // Pinned item 102 should sort first even though timestamp is older
        assertEquals("102", success.items[0].id)
        assertEquals("Important", success.items[0].summary)
        assertEquals("Improved shader cache.", success.items[1].summary)
        assertTrue(cacheFile.isFile)

        // Second request fails with 503 -> returns cached items inside Error state
        server.enqueue(MockResponse.Builder().code(503).body("Downstream error").build())
        val fallback = repo.fetchNews()
        assertTrue(fallback is NewsUiState.Error)
        val errorState = fallback as NewsUiState.Error
        assertEquals(2, errorState.cachedItems.size)
        assertEquals("102", errorState.cachedItems[0].id)
    }
}
