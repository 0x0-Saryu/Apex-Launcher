package com.movtery.zalithlauncher.launcher.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaPlaybackMonitorTest {
    @Test
    fun `resolveMediaAppLabel maps YT Music and Spotify packages`() {
        assertEquals("YouTube Music", resolveMediaAppLabel("com.google.android.apps.youtube.music"))
        assertEquals("Spotify", resolveMediaAppLabel("com.spotify.music"))
        assertEquals("YouTube", resolveMediaAppLabel("com.google.android.youtube"))
    }

    @Test
    fun `resolveMediaAppLabel uses fallback resolver or formatted segment`() {
        assertEquals("Custom Player", resolveMediaAppLabel("com.example.player") { "Custom Player" })
        assertEquals("Musicapp", resolveMediaAppLabel("org.demo.musicapp"))
        assertNull(resolveMediaAppLabel("  "))
    }

    @Test
    fun `selectPrimaryMediaSession prefers actively playing stream over paused`() {
        val pausedSpotify = MediaSessionSummary(
            packageName = "com.spotify.music",
            playerDisplayName = "Spotify",
            title = "Paused Track",
            artist = "Artist A",
            isPlaying = false,
            isBuffering = false
        )
        val playingYtMusic = MediaSessionSummary(
            packageName = "com.google.android.apps.youtube.music",
            playerDisplayName = "YouTube Music",
            title = "Active Track",
            artist = "Artist B",
            isPlaying = true,
            isBuffering = false
        )
        val selected = selectPrimaryMediaSession(listOf(pausedSpotify, playingYtMusic))
        assertEquals("Active Track", selected?.title)
    }

    @Test
    fun `selectPrimaryMediaSession prefers known music player when tied`() {
        val pausedChrome = MediaSessionSummary(
            packageName = "com.android.chrome",
            playerDisplayName = "Chrome",
            title = "Web Audio",
            artist = "Site",
            isPlaying = false,
            isBuffering = false
        )
        val pausedSpotify = MediaSessionSummary(
            packageName = "com.spotify.music",
            playerDisplayName = "Spotify",
            title = "Spotify Song",
            artist = "Band",
            isPlaying = false,
            isBuffering = false
        )
        val selected = selectPrimaryMediaSession(listOf(pausedChrome, pausedSpotify))
        assertEquals("Spotify", selected?.playerDisplayName)
    }
}
