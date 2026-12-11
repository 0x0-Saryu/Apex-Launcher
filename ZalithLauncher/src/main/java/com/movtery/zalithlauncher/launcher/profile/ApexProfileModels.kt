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

import kotlinx.serialization.Serializable

/**
 * Source used to render the launcher's primary profile avatar.
 */
enum class AvatarSource {
    MINECRAFT_SKIN,
    GOOGLE_ACCOUNT,
    CUSTOM_IMAGE
}

/**
 * Public Google profile metadata linked to Apex Launcher.
 */
@Serializable
data class GoogleProfile(
    val subject: String,
    val displayName: String,
    val email: String? = null,
    val photoUrl: String? = null
)

/**
 * Immutable UI state describing the active Apex profile avatar and Google link status.
 */
data class ApexProfileState(
    val avatarSource: AvatarSource = AvatarSource.MINECRAFT_SKIN,
    val googleProfile: GoogleProfile? = null,
    val customAvatarPath: String? = null,
    val customAvatarVersion: Long = 0L,
    val customHeroPath: String? = null,
    val customHeroVersion: Long = 0L,
    val isSigningIn: Boolean = false,
    val lastError: String? = null
) {
    val isGoogleSignedIn: Boolean
        get() = googleProfile != null
}
