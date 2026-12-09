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

package com.movtery.zalithlauncher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.launcher.profile.ApexProfileState
import com.movtery.zalithlauncher.launcher.profile.AvatarSource
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.theme.spacing
import java.io.File

/**
 * Displays the user's selected profile avatar (custom photo, Google account photo, or Minecraft skin face)
 * framed with Material 3 Crimson/Gray surface tokens.
 */
@Composable
fun ApexProfileAvatar(
    profileState: ApexProfileState,
    account: Account?,
    avatarSize: Dp,
    modifier: Modifier = Modifier,
    refreshKey: Any? = null,
    contentDescription: String = stringResource(R.string.apex_profile_avatar_cd),
) {
    val context = LocalContext.current
    val avatarSizePx = with(LocalDensity.current) { avatarSize.roundToPx().coerceAtLeast(1) }
    val customFile = remember(profileState.customAvatarPath) {
        profileState.customAvatarPath?.takeIf { it.isNotBlank() }?.let(::File)
    }
    val remoteUrl = profileState.googleProfile?.photoUrl?.takeIf { it.isNotBlank() }

    val model: Any? = remember(
        profileState.avatarSource,
        customFile,
        profileState.customAvatarVersion,
        remoteUrl
    ) {
        when (profileState.avatarSource) {
            AvatarSource.CUSTOM_IMAGE -> customFile
            AvatarSource.GOOGLE_ACCOUNT -> remoteUrl
            AvatarSource.MINECRAFT_SKIN -> null
        }
    }

    val shape = CircleShape
    Surface(
        modifier = modifier.size(avatarSize),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = MaterialTheme.spacing.xxs,
            color = MaterialTheme.colorScheme.primary
        )
    ) {
        if (model != null) {
            val request = remember(context, model, profileState.customAvatarVersion, avatarSizePx) {
                ImageRequest.Builder(context)
                    .data(model)
                    .size(Size(avatarSizePx, avatarSizePx))
                    .memoryCacheKey("apex_avatar_${profileState.avatarSource}_${profileState.customAvatarVersion}_$model")
                    .crossfade(true)
                    .build()
            }
            val painter = rememberAsyncImagePainter(model = request)
            val painterState by painter.state.collectAsStateWithLifecycle()
            if (painterState is AsyncImagePainter.State.Success) {
                Image(
                    painter = painter,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )
            } else {
                FallbackMinecraftOrIcon(account = account, avatarSize = avatarSize, refreshKey = refreshKey)
            }
        } else {
            FallbackMinecraftOrIcon(account = account, avatarSize = avatarSize, refreshKey = refreshKey)
        }
    }
}

@Composable
private fun FallbackMinecraftOrIcon(
    account: Account?,
    avatarSize: Dp,
    refreshKey: Any?
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (account != null) {
            PlayerFace(
                modifier = Modifier.fillMaxSize(),
                account = account,
                avatarSize = avatarSize,
                refreshKey = refreshKey
            )
        } else {
            Image(
                painter = painterResource(R.drawable.img_launcher),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}
