/*
 * Zalith Launcher 2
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

package com.movtery.zalithlauncher.setting

import android.content.Context
import android.os.Build
import com.movtery.zalithlauncher.game.plugin.driver.BUILTIN_PANVK_DRIVER_ID
import com.movtery.zalithlauncher.game.plugin.driver.BUILTIN_PANVK_LIBRARY
import com.movtery.zalithlauncher.game.renderer.config.GlobalRendererConfigStore
import com.movtery.zalithlauncher.game.renderer.mali.MaliRendererAdvisor
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.utils.device.Architecture
import com.movtery.zalithlauncher.utils.device.GpuDetector
import com.movtery.zalithlauncher.utils.platform.bytesToMB
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import com.movtery.zalithlauncher.utils.string.splitPreservingQuotes
import java.io.File

private const val LWJGL_LIB_NAME_ARG = "-Dorg.lwjgl.opengl.libname="
private const val PANVK_MIN_API = 31

/**
 * 初始化处理所有设置项
 * @param reloadAll 是否仅刷新已物化设置项，而不执行一次性初始化
 */
fun loadAllSettings(context: Context, reloadAll: Boolean = false) {
    if (reloadAll) {
        RendererSettings.reloadAll()
        GameSettings.reloadAll()
        ControlSettings.reloadAll()
        LauncherSettings.reloadAll()
        GameUiSettings.reloadAll()
        MiscSettings.reloadAll()
        return
    }

    val gpuInfo = runCatching { GpuDetector.detectGpu() }.getOrNull()
    if (GameSettings.ramAllocation.getValue() == null) {
        val ram = findBestRAMAllocation(context, gpuInfo)
        GameSettings.ramAllocation.save(ram)
    }
    val jvmArgs = GameSettings.jvmArgs.getValue()
    jvmArgs.splitPreservingQuotes().find { it.startsWith(LWJGL_LIB_NAME_ARG) }?.let { arg ->
        GameSettings.jvmArgs.save(jvmArgs.replace(arg, ""))
    }

    val hasBundledPanvk = Build.VERSION.SDK_INT >= PANVK_MIN_API &&
        gpuInfo != null &&
        gpuInfo.supportsPanvk &&
        gpuInfo.hasMaliDeviceNode &&
        File(context.applicationInfo.nativeLibraryDir, BUILTIN_PANVK_LIBRARY).isFile

    if (RendererSettings.renderer.getValue().isEmpty() && gpuInfo != null && gpuInfo.isMali) {
        runCatching {
            RendererSettings.renderer.save(MobileGluesRenderer.getUniqueIdentifier())
            RendererSettings.zinkPreferSystemDriver.save(!hasBundledPanvk)
            if (hasBundledPanvk) {
                RendererSettings.vulkanDriver.save(BUILTIN_PANVK_DRIVER_ID)
                RendererSettings.panvkBundleInitialized.save(true)
            }
            MaliRendererAdvisor.applyMobileGluesPreset(
                gpuInfo = gpuInfo,
                vulkanCaps = null,
                store = GlobalRendererConfigStore
            )
        }
    } else if (hasBundledPanvk && !RendererSettings.panvkBundleInitialized.getValue()) {
        runCatching {
            if (RendererSettings.vulkanDriver.getValue() == RendererSettings.vulkanDriver.defaultValue) {
                RendererSettings.vulkanDriver.save(BUILTIN_PANVK_DRIVER_ID)
                RendererSettings.zinkPreferSystemDriver.save(false)
            }
            RendererSettings.panvkBundleInitialized.save(true)
        }
    }
}

/**
 * This functions aims at finding the best default RAM amount,
 * according to the RAM amount of the physical device.
 * Put not enough RAM ? Minecraft will lag and crash.
 * Put too much RAM ?
 * The GC will lag, android won't be able to breathe properly.
 * [Modified from PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher/blob/5de6822/app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/prefs/LauncherPreferences.java#L142-L154)
 * @param context Context needed to get the total memory of the device.
 * @return The best default value found.
 */
fun findBestRAMAllocation(context: Context, gpuInfo: com.movtery.zalithlauncher.utils.device.GpuInfo? = null): Int {
    if (Architecture.is32BitsDevice) return 696

    val deviceRam = getTotalMemory(context).bytesToMB().toInt()
    val defaultRam = when {
        deviceRam < 1024 -> 296
        deviceRam < 1536 -> 448
        deviceRam < 2048 -> 656
        deviceRam < 3064 -> 936
        deviceRam < 4096 -> 1144
        deviceRam < 6144 -> 1536
        else -> 2048 //Default RAM allocation for 64 bits
    }
    val maliCap = gpuInfo?.let {
        MaliRendererAdvisor.recommendedHeapCapMb(it, deviceRam)
    }
    return if (maliCap != null) minOf(defaultRam, maliCap) else defaultRam
}
