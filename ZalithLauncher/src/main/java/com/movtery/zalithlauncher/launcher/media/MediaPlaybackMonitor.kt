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

package com.movtery.zalithlauncher.launcher.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_ARTWORK_DIM_PX = 128

private val KNOWN_MEDIA_APPS: Map<String, String> = mapOf(
    "com.google.android.apps.youtube.music" to "YouTube Music",
    "com.spotify.music" to "Spotify",
    "com.spotify.lite" to "Spotify Lite",
    "com.google.android.youtube" to "YouTube",
    "com.apple.android.music" to "Apple Music",
    "com.soundcloud.android" to "SoundCloud",
    "com.aspiro.tidal" to "TIDAL",
    "com.maxmpz.audioplayer" to "Poweramp",
    "com.aimp.player" to "AIMP",
    "com.amazon.mp3" to "Amazon Music",
    "com.zhiliaoapp.musically" to "TikTok",
    "com.ss.android.ugc.trill" to "TikTok",
    "com.android.chrome" to "Chrome"
)

private val PLAYER_PRIORITY: List<String> = listOf(
    "com.google.android.apps.youtube.music",
    "com.spotify.music",
    "com.spotify.lite",
    "com.apple.android.music",
    "com.soundcloud.android",
    "com.maxmpz.audioplayer",
    "com.aimp.player",
    "com.google.android.youtube"
)

data class MediaSessionSummary(
    val packageName: String,
    val playerDisplayName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val isBuffering: Boolean
)

data class ActiveMediaState(
    val hasListenerPermission: Boolean = false,
    val isAudioActive: Boolean = false,
    val isPlaying: Boolean = false,
    val packageName: String? = null,
    val playerDisplayName: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val albumArt: Bitmap? = null
) {
    val hasTrackMetadata: Boolean
        get() = !title.isNullOrBlank()
}

/**
 * Resolves a friendly media player label for common Android music packages or via PackageManager.
 */
fun resolveMediaAppLabel(
    packageName: String?,
    pmLabelResolver: ((String) -> String?)? = null
): String? {
    val pkg = packageName?.takeIf { it.isNotBlank() } ?: return null
    KNOWN_MEDIA_APPS[pkg]?.let { return it }
    pmLabelResolver?.invoke(pkg)?.takeIf { it.isNotBlank() }?.let { return it }
    return pkg.substringAfterLast('.').replaceFirstChar { ch -> ch.uppercase() }
}

/**
 * Picks the best active media controller candidate, preferring playing streams and recognized
 * music apps over idle background tabs.
 */
fun selectPrimaryMediaSession(sessions: List<MediaSessionSummary>): MediaSessionSummary? {
    if (sessions.isEmpty()) return null
    return sessions.maxWithOrNull(
        compareBy<MediaSessionSummary> { it.isPlaying }
            .thenBy { it.isBuffering }
            .thenBy { it.title.isNotBlank() }
            .thenBy {
                val idx = PLAYER_PRIORITY.indexOf(it.packageName)
                if (idx >= 0) PLAYER_PRIORITY.size - idx else -1
            }
    )
}

/**
 * Observes active Android media sessions (YouTube Music, Spotify, and system players) when
 * Notification Access is granted, or reports permissionless playback state via [AudioManager].
 */
class MediaPlaybackMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val sessionManager =
        appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val listenerComponent = ComponentName(appContext, ApexMediaListenerService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var activeController: MediaController? = null

    fun hasNotificationAccess(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(appContext)
            .contains(appContext.packageName)
    }

    fun buildNotificationAccessIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildOpenPlayerIntent(packageName: String?): Intent? {
        val pkg = packageName?.takeIf { it.isNotBlank() } ?: return null
        return appContext.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun togglePlayPause() {
        val controller = activeController
        if (controller != null) {
            val state = controller.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
            return
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun skipNext() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToNext()
            return
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun skipPrevious() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
            return
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun observe(): Flow<ActiveMediaState> = callbackFlow {
        val registeredCallbacks = mutableMapOf<MediaController, MediaController.Callback>()

        fun emitSnapshot() {
            val listenerGranted = hasNotificationAccess()
            val audioPlaying = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
            if (!listenerGranted || sessionManager == null) {
                activeController = null
                trySend(
                    ActiveMediaState(
                        hasListenerPermission = false,
                        isAudioActive = audioPlaying,
                        isPlaying = audioPlaying
                    )
                )
                return
            }

            val controllers = runCatching {
                sessionManager.getActiveSessions(listenerComponent)
            }.getOrDefault(emptyList())

            syncControllerCallbacks(controllers, registeredCallbacks) { emitSnapshot() }

            val summaries = controllers.map { controller ->
                val pkg = controller.packageName
                val playbackState = controller.playbackState?.state
                val meta = controller.metadata
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?: ""
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                    ?: ""
                val displayName = resolveMediaAppLabel(pkg) { resolvePackageLabel(it) } ?: pkg
                MediaSessionSummary(
                    packageName = pkg,
                    playerDisplayName = displayName,
                    title = title.trim(),
                    artist = artist.trim(),
                    isPlaying = playbackState == PlaybackState.STATE_PLAYING,
                    isBuffering = playbackState == PlaybackState.STATE_BUFFERING
                )
            }

            val chosenSummary = selectPrimaryMediaSession(summaries)
            val chosenController = chosenSummary?.let { summary ->
                controllers.firstOrNull { it.packageName == summary.packageName }
            }
            activeController = chosenController

            if (chosenSummary == null || chosenController == null) {
                trySend(
                    ActiveMediaState(
                        hasListenerPermission = true,
                        isAudioActive = audioPlaying,
                        isPlaying = audioPlaying
                    )
                )
                return
            }

            val rawArt = extractAlbumBitmap(chosenController.metadata)
            if (rawArt == null) {
                trySend(
                    ActiveMediaState(
                        hasListenerPermission = true,
                        isAudioActive = audioPlaying || chosenSummary.isPlaying || chosenSummary.isBuffering,
                        isPlaying = chosenSummary.isPlaying || chosenSummary.isBuffering,
                        packageName = chosenSummary.packageName,
                        playerDisplayName = chosenSummary.playerDisplayName,
                        title = chosenSummary.title.takeIf { it.isNotBlank() },
                        artist = chosenSummary.artist.takeIf { it.isNotBlank() },
                        albumArt = null
                    )
                )
            } else {
                launch(Dispatchers.Default) {
                    val scaledArt = runCatching { downscaleBitmap(rawArt) }.getOrNull()
                    trySend(
                        ActiveMediaState(
                            hasListenerPermission = true,
                            isAudioActive = audioPlaying || chosenSummary.isPlaying || chosenSummary.isBuffering,
                            isPlaying = chosenSummary.isPlaying || chosenSummary.isBuffering,
                            packageName = chosenSummary.packageName,
                            playerDisplayName = chosenSummary.playerDisplayName,
                            title = chosenSummary.title.takeIf { it.isNotBlank() },
                            artist = chosenSummary.artist.takeIf { it.isNotBlank() },
                            albumArt = scaledArt
                        )
                    )
                }
            }
        }

        val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener {
            emitSnapshot()
        }
        val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                emitSnapshot()
            }
        }

        runCatching {
            if (hasNotificationAccess()) {
                sessionManager?.addOnActiveSessionsChangedListener(
                    sessionListener,
                    listenerComponent,
                    mainHandler
                )
            }
        }
        runCatching {
            audioManager?.registerAudioPlaybackCallback(playbackCallback, mainHandler)
        }

        emitSnapshot()

        awaitClose {
            activeController = null
            registeredCallbacks.forEach { (controller, cb) ->
                runCatching { controller.unregisterCallback(cb) }
            }
            registeredCallbacks.clear()
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionListener) }
            runCatching { audioManager?.unregisterAudioPlaybackCallback(playbackCallback) }
        }
    }

    private fun syncControllerCallbacks(
        controllers: List<MediaController>,
        registered: MutableMap<MediaController, MediaController.Callback>,
        onChanged: () -> Unit
    ) {
        val currentSet = controllers.toSet()
        val iterator = registered.entries.iterator()
        while (iterator.hasNext()) {
            val (controller, cb) = iterator.next()
            if (controller !in currentSet) {
                runCatching { controller.unregisterCallback(cb) }
                iterator.remove()
            }
        }
        for (controller in controllers) {
            if (controller !in registered) {
                val cb = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        onChanged()
                    }

                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        onChanged()
                    }
                }
                controller.registerCallback(cb, mainHandler)
                registered[controller] = cb
            }
        }
    }

    private fun extractAlbumBitmap(metadata: MediaMetadata?): Bitmap? {
        if (metadata == null) return null
        return metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    }

    private fun downscaleBitmap(source: Bitmap): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= MAX_ARTWORK_DIM_PX || maxSide <= 0) return source
        val scale = MAX_ARTWORK_DIM_PX.toFloat() / maxSide.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun resolvePackageLabel(packageName: String): String? {
        return runCatching {
            val appInfo = appContext.packageManager.getApplicationInfo(packageName, 0)
            appContext.packageManager.getApplicationLabel(appInfo).toString()
        }.getOrNull()
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
