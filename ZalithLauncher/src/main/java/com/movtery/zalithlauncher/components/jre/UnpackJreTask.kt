/*
 * Zalith Launcher 2 / Apex Launcher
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

package com.movtery.zalithlauncher.components.jre

import android.content.Context
import android.content.res.AssetManager
import com.movtery.zalithlauncher.ZLApplication
import com.movtery.zalithlauncher.components.AbstractUnpackTask
import com.movtery.zalithlauncher.components.InstallableItem
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.utils.device.Architecture
import com.movtery.zalithlauncher.utils.file.readString
import com.movtery.zalithlauncher.utils.logging.Logger

private const val TAG = "UnpackJreTask"

class UnpackJreTask(
    private val context: Context,
    private val jre: Jre
) : AbstractUnpackTask() {
    private val assetManager: AssetManager = context.assets
    private var bundledVersion: String? = null
    private var hasBundledAssets: Boolean = false

    init {
        runCatching {
            val allPacks = assetManager.list(jre.jrePath)
            val runtime = getRuntimeByArch()
            if (allPacks != null && allPacks.contains(runtime) && allPacks.contains("universal.tar.xz")) {
                bundledVersion = assetManager.open("${jre.jrePath}/version").readString()
                hasBundledAssets = true
            }
        }.onFailure { e ->
            Logger.warning(TAG, "No bundled JRE asset for ${jre.jrePath}", e)
        }
    }

    fun isCheckFailed(): Boolean = false

    override suspend fun checkState(): InstallableItem.State {
        return runCatching {
            val installedVersion = RuntimesManager.loadInternalRuntimeVersion(jre.jreName)
            when {
                hasBundledAssets -> {
                    when {
                        installedVersion == null -> InstallableItem.State.NOT_STARTED
                        bundledVersion != installedVersion -> InstallableItem.State.PENDING
                        else -> InstallableItem.State.FINISHED
                    }
                }
                RuntimesManager.isRuntimeUsable(jre.jreName) -> InstallableItem.State.FINISHED
                else -> InstallableItem.State.NOT_STARTED
            }
        }.onFailure { e ->
            Logger.error("CheckJre", "An exception occurred while detecting the Java Runtime.", e)
        }.getOrElse {
            InstallableItem.State.NOT_STARTED
        }
    }

    private fun getRuntimeByArch() = "bin-" + Architecture.archAsString(ZLApplication.DEVICE_ARCHITECTURE) + ".tar.xz"

    override suspend fun run() {
        if (hasBundledAssets) {
            val ver = bundledVersion ?: "1"
            RuntimesManager.installRuntimeBinPack(
                universalFileInputStream = assetManager.open("${jre.jrePath}/universal.tar.xz"),
                platformBinsInputStream = assetManager.open("${jre.jrePath}/${getRuntimeByArch()}"),
                name = jre.jreName,
                binPackVersion = ver,
                updateProgress = { textRes, textArgs ->
                    updateMessage(context.getString(textRes, *textArgs))
                }
            )
            RuntimesManager.postPrepare(jre.jreName)
            return
        }

        JreRuntimeDownloader.ensureJreInstalled(
            jre = jre,
            onStatus = { status -> updateMessage(status) },
        )
    }
}
