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

package com.movtery.zalithlauncher.launcher.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.movtery.zalithlauncher.path.GLOBAL_JSON
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.utils.logging.Logger
import com.tencent.mmkv.MMKV
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Coordinates the user's Apex profile avatar source, custom local avatar image, and Google sign-in state.
 */
object ApexProfileManager {
    private const val TAG = "ApexProfileManager"
    private const val MMKV_ID = "ApexProfile"
    private const val KEY_AVATAR_SOURCE = "avatar_source"
    private const val KEY_GOOGLE_PROFILE = "google_profile_json"
    private const val KEY_CUSTOM_VERSION = "custom_avatar_version"
    private const val KEY_CUSTOM_HERO_VERSION = "custom_hero_version"
    private const val MAX_AVATAR_DIMENSION_PX = 512
    private const val MAX_HERO_DIMENSION_PX = 1280

    val oauthRepository: GoogleOAuthRepository by lazy { GoogleOAuthRepository() }

    private val _state = MutableStateFlow(ApexProfileState())
    val state: StateFlow<ApexProfileState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    private fun mmkv(): MMKV = MMKV.mmkvWithID(MMKV_ID, MMKV.SINGLE_PROCESS_MODE)

    private fun customAvatarFile(): File =
        File(PathManager.DIR_FILES_PRIVATE, "custom_avatar.png")

    private fun customHeroFile(): File =
        File(PathManager.DIR_FILES_PRIVATE, "custom_hero.png")

    /**
     * Loads persisted avatar preference and Google profile summary into [state].
     */
    fun initialize() {
        if (initialized) return
        initialized = true
        runCatching {
            val prefs = mmkv()
            val savedSource = prefs.decodeString(KEY_AVATAR_SOURCE)
                ?.let { runCatching { AvatarSource.valueOf(it) }.getOrNull() }
                ?: AvatarSource.MINECRAFT_SKIN

            val profileJson = prefs.decodeString(KEY_GOOGLE_PROFILE)
            val googleProfile = profileJson?.let {
                runCatching { GLOBAL_JSON.decodeFromString<GoogleProfile>(it) }.getOrNull()
            }

            val customFile = customAvatarFile()
            val customPath = customFile.takeIf { it.isFile && it.length() > 0L }?.absolutePath
            val customVersion = prefs.decodeLong(KEY_CUSTOM_VERSION, 0L)
            val heroFile = customHeroFile()
            val customHeroPath = heroFile.takeIf { it.isFile && it.length() > 0L }?.absolutePath
            val customHeroVersion = prefs.decodeLong(KEY_CUSTOM_HERO_VERSION, 0L)

            val resolvedSource = when (savedSource) {
                AvatarSource.GOOGLE_ACCOUNT ->
                    if (googleProfile != null) AvatarSource.GOOGLE_ACCOUNT else AvatarSource.MINECRAFT_SKIN
                AvatarSource.CUSTOM_IMAGE ->
                    if (customPath != null) AvatarSource.CUSTOM_IMAGE else AvatarSource.MINECRAFT_SKIN
                AvatarSource.MINECRAFT_SKIN -> AvatarSource.MINECRAFT_SKIN
            }

            _state.value = ApexProfileState(
                avatarSource = resolvedSource,
                googleProfile = googleProfile,
                customAvatarPath = customPath,
                customAvatarVersion = customVersion,
                customHeroPath = customHeroPath,
                customHeroVersion = customHeroVersion
            )
        }.onFailure { th ->
            Logger.warning(TAG, "Failed to restore ApexProfile state: ${th.message}")
        }
    }

    /**
     * Starts an interactive Google OAuth PKCE flow and activates the Google profile photo on success.
     */
    suspend fun signInWithGoogle(openBrowser: suspend (String) -> Unit): Result<GoogleProfile> {
        initialize()
        _state.update { it.copy(isSigningIn = true, lastError = null) }
        return try {
            val profile = oauthRepository.signInInteractive(openBrowser = openBrowser)
            mmkv().encode(KEY_GOOGLE_PROFILE, GLOBAL_JSON.encodeToString(profile))
            mmkv().encode(KEY_AVATAR_SOURCE, AvatarSource.GOOGLE_ACCOUNT.name)
            _state.update {
                it.copy(
                    avatarSource = AvatarSource.GOOGLE_ACCOUNT,
                    googleProfile = profile,
                    isSigningIn = false,
                    lastError = null
                )
            }
            Result.success(profile)
        } catch (ce: CancellationException) {
            _state.update { it.copy(isSigningIn = false) }
            throw ce
        } catch (th: Throwable) {
            Logger.error(TAG, "Google sign-in failed", th)
            _state.update { it.copy(isSigningIn = false, lastError = th.message ?: th::class.simpleName) }
            Result.failure(th)
        }
    }

    /**
     * Signs out of Google, revokes and deletes stored OAuth tokens, and resets avatar source if needed.
     */
    suspend fun signOutGoogle() {
        initialize()
        oauthRepository.signOut()
        mmkv().removeValueForKey(KEY_GOOGLE_PROFILE)
        _state.update { current ->
            val nextSource = if (current.avatarSource == AvatarSource.GOOGLE_ACCOUNT) {
                if (current.customAvatarPath != null) AvatarSource.CUSTOM_IMAGE else AvatarSource.MINECRAFT_SKIN
            } else {
                current.avatarSource
            }
            mmkv().encode(KEY_AVATAR_SOURCE, nextSource.name)
            current.copy(
                avatarSource = nextSource,
                googleProfile = null,
                lastError = null
            )
        }
    }

    /**
     * Imports a user-selected image URI via Android Photo Picker, downsampling it to <= 512x512 PNG.
     */
    suspend fun importCustomAvatar(context: Context, uri: Uri): Result<String> {
        initialize()
        val target = customAvatarFile()
        return importSampledImage(context, uri, MAX_AVATAR_DIMENSION_PX, target).onSuccess { version ->
            mmkv().encode(KEY_CUSTOM_VERSION, version)
            mmkv().encode(KEY_AVATAR_SOURCE, AvatarSource.CUSTOM_IMAGE.name)
            _state.update {
                it.copy(
                    avatarSource = AvatarSource.CUSTOM_IMAGE,
                    customAvatarPath = target.absolutePath,
                    customAvatarVersion = version,
                    lastError = null
                )
            }
        }.onFailure { th ->
            Logger.error(TAG, "Failed to import custom avatar", th)
            _state.update { it.copy(lastError = th.message ?: th::class.simpleName) }
        }.map { target.absolutePath }
    }

    /**
     * Imports a user-selected Hero banner photo via Android Photo Picker, downsampling it to <= 1280px PNG.
     */
    suspend fun importCustomHero(context: Context, uri: Uri): Result<String> {
        initialize()
        val target = customHeroFile()
        return importSampledImage(context, uri, MAX_HERO_DIMENSION_PX, target).onSuccess { version ->
            mmkv().encode(KEY_CUSTOM_HERO_VERSION, version)
            _state.update {
                it.copy(
                    customHeroPath = target.absolutePath,
                    customHeroVersion = version,
                    lastError = null
                )
            }
        }.onFailure { th ->
            Logger.error(TAG, "Failed to import custom hero photo", th)
            _state.update { it.copy(lastError = th.message ?: th::class.simpleName) }
        }.map { target.absolutePath }
    }

    /**
     * Deletes the saved Hero banner photo.
     */
    fun clearCustomHero() {
        initialize()
        runCatching { customHeroFile().delete() }
        mmkv().removeValueForKey(KEY_CUSTOM_HERO_VERSION)
        _state.update {
            it.copy(
                customHeroPath = null,
                customHeroVersion = 0L,
                lastError = null
            )
        }
    }

    private suspend fun importSampledImage(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int,
        target: File
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = decodeSampledBitmap(context, uri, maxDimensionPx)
                ?: error("Selected file is not a supported image")
            val scaled = scaleBitmapDownIfNeeded(decoded, maxDimensionPx)
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.tmp")
            FileOutputStream(tmp).use { out ->
                check(scaled.compress(Bitmap.CompressFormat.PNG, 95, out)) {
                    "Failed to encode custom image PNG"
                }
            }
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()

            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }

            System.currentTimeMillis()
        }.onFailure { th ->
            if (th is CancellationException) throw th
        }
    }

    /**
     * Selects which avatar source to display (falls back to Minecraft skin if the source isn't ready).
     */
    fun selectAvatarSource(source: AvatarSource) {
        initialize()
        _state.update { current ->
            val allowed = when (source) {
                AvatarSource.MINECRAFT_SKIN -> AvatarSource.MINECRAFT_SKIN
                AvatarSource.GOOGLE_ACCOUNT ->
                    if (current.googleProfile != null) AvatarSource.GOOGLE_ACCOUNT else current.avatarSource
                AvatarSource.CUSTOM_IMAGE ->
                    if (current.customAvatarPath != null) AvatarSource.CUSTOM_IMAGE else current.avatarSource
            }
            mmkv().encode(KEY_AVATAR_SOURCE, allowed.name)
            current.copy(avatarSource = allowed, lastError = null)
        }
    }

    /**
     * Deletes the saved custom image and reverts to Google photo (if linked) or Minecraft skin.
     */
    fun clearCustomAvatar() {
        initialize()
        runCatching { customAvatarFile().delete() }
        mmkv().removeValueForKey(KEY_CUSTOM_VERSION)
        _state.update { current ->
            val nextSource = if (current.avatarSource == AvatarSource.CUSTOM_IMAGE) {
                if (current.googleProfile != null) AvatarSource.GOOGLE_ACCOUNT else AvatarSource.MINECRAFT_SKIN
            } else {
                current.avatarSource
            }
            mmkv().encode(KEY_AVATAR_SOURCE, nextSource.name)
            current.copy(
                avatarSource = nextSource,
                customAvatarPath = null,
                customAvatarVersion = 0L,
                lastError = null
            )
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun scaleBitmapDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
