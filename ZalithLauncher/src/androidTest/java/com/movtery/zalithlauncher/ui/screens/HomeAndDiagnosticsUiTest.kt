package com.movtery.zalithlauncher.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.movtery.zalithlauncher.launcher.news.NewsItem
import com.movtery.zalithlauncher.launcher.news.NewsUiState
import com.movtery.zalithlauncher.ui.screens.content.home.DiscordNewsCard
import com.movtery.zalithlauncher.ui.theme.ZalithLauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeAndDiagnosticsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `discord news card displays items and dispatches click`() {
        var clickedId: String? = null
        val sample = NewsItem(
            id = "msg-42",
            title = "Apex Mali Update",
            summary = "Reduced frame stutter on Bifrost and Valhall.",
            bodyMarkdown = "## Changelog\n- Multi-core affinity enabled",
            author = "Apex Team",
            publishedAtIso = "2026-12-08T09:00:00Z",
            pinned = true
        )

        composeRule.setContent {
            ZalithLauncherTheme {
                DiscordNewsCard(
                    uiState = NewsUiState.Success(items = listOf(sample)),
                    onRefresh = {},
                    onSelectItem = { clickedId = it.id },
                    onOpenLink = {}
                )
            }
        }

        composeRule.onNodeWithText("Apex Mali Update").assertIsDisplayed().performClick()
        assertEquals("msg-42", clickedId)
    }

    @Test
    fun `discord news card renders offline cached banner on network error`() {
        val cached = NewsItem(
            id = "cached-1",
            title = "Cached Release Note",
            summary = "Available offline.",
            bodyMarkdown = "Cached body",
            author = "Bot",
            publishedAtIso = "2026-12-07T09:00:00Z"
        )

        composeRule.setContent {
            ZalithLauncherTheme {
                DiscordNewsCard(
                    uiState = NewsUiState.Error(
                        message = "Timeout",
                        cachedItems = listOf(cached)
                    ),
                    onRefresh = {},
                    onSelectItem = {},
                    onOpenLink = {}
                )
            }
        }

        composeRule.onNodeWithText("Cached Release Note").assertIsDisplayed()
    }
}
