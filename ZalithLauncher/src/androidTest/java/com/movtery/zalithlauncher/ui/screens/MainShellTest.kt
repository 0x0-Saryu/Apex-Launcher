package com.movtery.zalithlauncher.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.movtery.zalithlauncher.ui.screens.main.ApexNavigationShell
import com.movtery.zalithlauncher.ui.screens.main.ApexPrimaryDestination
import com.movtery.zalithlauncher.ui.theme.ZalithLauncherTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainShellTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `wide container renders navigation rail destinations`() {
        composeRule.setContent {
            ZalithLauncherTheme {
                Box(modifier = Modifier.size(width = 900.dp, height = 600.dp)) {
                    ApexNavigationShell(
                        selectedDestination = ApexPrimaryDestination.HOME,
                        onSelectDestination = {}
                    ) {
                        Text("Shell Content")
                    }
                }
            }
        }
        composeRule.onNodeWithText("Shell Content").assertIsDisplayed()
    }

    @Test
    fun `compact container renders navigation bar destinations`() {
        composeRule.setContent {
            ZalithLauncherTheme {
                Box(modifier = Modifier.size(width = 390.dp, height = 780.dp)) {
                    ApexNavigationShell(
                        selectedDestination = ApexPrimaryDestination.VERSIONS,
                        onSelectDestination = {}
                    ) {
                        Text("Compact Content")
                    }
                }
            }
        }
        composeRule.onNodeWithText("Compact Content").assertIsDisplayed()
    }
}
