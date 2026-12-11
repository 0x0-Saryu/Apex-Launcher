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

package com.movtery.zalithlauncher.viewmodel

import android.os.Build
import androidx.annotation.Keep
import androidx.lifecycle.ViewModel
import com.movtery.zalithlauncher.game.plugin.driver.Driver
import com.movtery.zalithlauncher.game.plugin.driver.DriverPluginManager
import com.movtery.zalithlauncher.game.version.installed.utils.isLowerVer
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.vulkan_checker.VCOperation
import com.movtery.zalithlauncher.ui.vulkan_checker.VulkanUnsupportedReason
import com.movtery.zalithlauncher.utils.GSON
import com.movtery.zalithlauncher.utils.device.GpuDetector
import com.movtery.zalithlauncher.utils.device.VulkanCapabilities
import com.movtery.zalithlauncher.utils.device.VulkanCheckRequest
import com.movtery.zalithlauncher.utils.device.VulkanChecker
import com.movtery.zalithlauncher.utils.device.VulkanRequirements
import com.movtery.zalithlauncher.utils.device.normalizeMcVersion
import com.movtery.zalithlauncher.utils.device.profileSupport
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume

private const val TAG = "VulkanCheckerViewModel"
private const val KEY_VULKAN_CHECK_RECORD = "vulkanCheckRecord"
private const val PANVK_MIN_API = 31

data class VulkanCheckOutcome(
    val capabilities: VulkanCapabilities?,
    val useTurnip: Boolean,
    val unsupportedReason: VulkanUnsupportedReason? = null,
    val gpuGenerationName: String? = null,
)

@Keep
data class VulkanCheckRecord(
    val useTurnip: Boolean,
    val driverPath: String,
    /** 设备可支持的 Minecraft 版本范围，[Range.until] 为排他上界，null 表示无上界 */
    val supportedRanges: List<Range> = emptyList(),
    val version: Int = 0,
) {
    @Keep
    data class Range(
        val since: String,
        val until: String?
    )

    /** 判断指定 Minecraft 版本是否落在已支持的版本范围内 */
    fun isSupported(mcVersion: String): Boolean {
        return supportedRanges.any { range ->
            !mcVersion.isLowerVer(range.since) &&
                    (range.until == null || mcVersion.isLowerVer(range.until))
        }
    }
}

class VulkanCheckerViewModel: ViewModel() {
    private val _vcOperation = MutableStateFlow<VCOperation>(VCOperation.None)
    val vcOperation = _vcOperation.asStateFlow()

    private val mutex = Mutex()

    var vulkanCheckerCont: (Continuation<Unit>)? = null
        private set

    fun changeOperation(operation: VCOperation) {
        _vcOperation.update { operation }
    }

    suspend fun waitForVulkanChecker(request: VulkanCheckRequest) {
        suspendCancellableCoroutine { cont ->
            vulkanCheckerCont = cont
            changeOperation(VCOperation.Tip(request))

            cont.invokeOnCancellation {
                vulkanCheckerCont = null
            }
        }
    }

    fun resumeCont() {
        vulkanCheckerCont?.resume(Unit)
        vulkanCheckerCont = null
    }

    suspend fun check(request: VulkanCheckRequest): VCOperation.Result {
        return mutex.withLock {
            val driver = DriverPluginManager.getDriver(request.driverId)
            val useCustomDriver = useCustomDriver(request, driver)
            val gpu = GpuDetector.detectGpu()
            val earlyUnsupported = when {
                useCustomDriver && driver.isPanvk && Build.VERSION.SDK_INT < PANVK_MIN_API ->
                    VulkanUnsupportedReason.PANVK_MIN_API_31
                useCustomDriver && driver.isPanvk && gpu.isMali && !gpu.supportsPanvk ->
                    VulkanUnsupportedReason.MIDGARD_NO_PANVK
                else -> null
            }
            val capabilities = if (earlyUnsupported == null) {
                doCheck(useCustomDriver, driver)
            } else {
                null
            }
            val finalReason = earlyUnsupported ?: if (capabilities == null && gpu.isMali && !gpu.supportsPanvk) {
                VulkanUnsupportedReason.MALI_GENERATION_UNSUPPORTED
            } else {
                null
            }
            saveRecord(
                VulkanCheckRecord(
                    useTurnip = useCustomDriver,
                    driverPath = driverPath(useCustomDriver, driver),
                    supportedRanges = capabilities?.profileSupport()
                        ?.filter { it.supported }
                        ?.map { VulkanCheckRecord.Range(since = it.since, until = it.until) }
                        ?: emptyList(),
                    version = VulkanRequirements.VULKAN_REQUIREMENTS_VERSION
                )
            )
            VCOperation.Result(
                data = capabilities,
                driverName = if (useCustomDriver) driver.name else null,
                usedCustomDriver = capabilities?.isCustomDriver ?: false,
                unsupportedReason = finalReason,
                gpuGenerationName = if (gpu.isMali) gpu.maliGeneration.displayName else null,
            )
        }
    }

    suspend fun ensureSupported(
        mcVersion: String?,
        request: VulkanCheckRequest
    ): Boolean {
        val driver = DriverPluginManager.getDriver(request.driverId)
        val useCustomDriver = useCustomDriver(request, driver)
        val normalizedMcVersion = mcVersion?.let(::normalizeMcVersion)
        val path = driverPath(useCustomDriver, driver)

        loadRecord()?.takeIf { last ->
            last.version == VulkanRequirements.VULKAN_REQUIREMENTS_VERSION &&
            last.useTurnip == useCustomDriver && last.driverPath == path
        }?.let {
            return normalizedMcVersion != null && it.isSupported(normalizedMcVersion)
        }

        waitForVulkanChecker(request)
        val record = loadRecord() ?: return false
        return normalizedMcVersion != null && record.isSupported(normalizedMcVersion)
    }

    private fun driverPath(useCustomDriver: Boolean, driver: Driver): String {
        return if (useCustomDriver) "${driver.path}|${driver.libraryName}|${driver.gpu.id}" else ""
    }

    private fun useCustomDriver(request: VulkanCheckRequest, driver: Driver): Boolean {
        return !driver.isLauncher && request.useCustomDriver
    }

    private suspend fun doCheck(useCustomDriver: Boolean, driver: Driver): VulkanCapabilities? {
        return withContext(Dispatchers.IO) {
            if (useCustomDriver) {
                val tempDir = File(PathManager.DIR_CACHE, "vulkan_temp").apply { mkdirs() }
                val searchPath = driver.effectiveSearchPath(PathManager.DIR_NATIVE_LIB)
                val libName = driver.libraryName.takeIf { it.isNotBlank() }
                VulkanChecker.checkCapabilities(
                    useCustomDriver = true,
                    nativeDir = searchPath,
                    driverLib = libName,
                    driverGpu = driver.gpu.id,
                    cacheDir = tempDir.absolutePath
                )
            } else {
                VulkanChecker.checkCapabilities(
                    useCustomDriver = false,
                    nativeDir = null,
                    driverLib = null,
                    driverGpu = null,
                    cacheDir = null
                )
            }
        }
    }

    private fun loadRecord(): VulkanCheckRecord? {
        val json = launcherMMKV().getString(KEY_VULKAN_CHECK_RECORD, null) ?: return null
        return runCatching {
            GSON.fromJson(json, VulkanCheckRecord::class.java)
        }.onFailure { e ->
            Logger.warning(TAG, "Failed to read vulkan check record", e)
        }.getOrNull()
    }

    private fun saveRecord(record: VulkanCheckRecord) {
        runCatching {
            launcherMMKV()
                .putString(KEY_VULKAN_CHECK_RECORD, GSON.toJson(record))
                .apply()
        }.onFailure { e ->
            Logger.warning(TAG, "Failed to save vulkan check record", e)
        }
    }
}