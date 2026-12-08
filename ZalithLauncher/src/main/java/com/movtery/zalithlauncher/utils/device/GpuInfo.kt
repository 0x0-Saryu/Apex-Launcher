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

package com.movtery.zalithlauncher.utils.device

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.utils.logging.Logger
import java.io.File
import java.util.concurrent.atomic.AtomicReference

private const val TAG = "GpuDetector"

enum class GpuVendor(val displayName: String) {
    ADRENO("Qualcomm Adreno"),
    MALI("ARM Mali"),
    XCLIPSE("Samsung Xclipse"),
    POWERVR("Imagination PowerVR"),
    OTHER("Unknown / Other")
}

enum class MaliArchitecture(val displayName: String) {
    MIDGARD("Midgard (Mali-T6xx/T7xx/T8xx)"),
    BIFROST("Bifrost (Mali-G31/G51/G52/G71/G72/G76)"),
    VALHALL("Valhall (Mali-G57/G68/G77/G78/G310/G510/G610/G710/G615/G715)"),
    FIFTH_GEN("5th Gen (Immortalis-G715/G720/G925, Mali-G720/G725/G925)"),
    UNKNOWN("Mali (Unknown Generation)")
}

data class GpuInfo(
    val vendor: GpuVendor,
    val vendorRaw: String,
    val rendererRaw: String,
    val glVersionRaw: String,
    val maliArchitecture: MaliArchitecture = MaliArchitecture.UNKNOWN,
    val maliModelNumber: Int? = null,
    val hasDriRenderNode: Boolean = false,
    val hasMaliDeviceNode: Boolean = false
) {
    val isMali: Boolean get() = vendor == GpuVendor.MALI
    val isAdreno: Boolean get() = vendor == GpuVendor.ADRENO
}

private val MALI_MODEL_REGEX = Regex("""(?i)\b(?:Immortalis|Mali)-([GT])(\d{2,3})\b""")
private val BIFROST_MODELS = setOf(31, 51, 52, 71, 72, 76)
private val VALHALL_MODELS = setOf(57, 68, 77, 78, 310, 510, 610, 615, 710, 715)
private val FIFTH_GEN_MALI_MODELS = setOf(720, 725, 925)

/**
 * Pure parser for EGL/GLES GPU identification strings.
 */
fun parseGpuInfo(
    vendor: String?,
    renderer: String?,
    glVersion: String? = null,
    hasDriRenderNode: Boolean = false,
    hasMaliDeviceNode: Boolean = false
): GpuInfo {
    val v = vendor?.trim().orEmpty()
    val r = renderer?.trim().orEmpty()
    val glVer = glVersion?.trim().orEmpty()

    val detectedVendor = when {
        v.contains("Qualcomm", ignoreCase = true) || r.contains("Adreno", ignoreCase = true) ->
            GpuVendor.ADRENO
        v.contains("ARM", ignoreCase = true) ||
            r.contains("Mali", ignoreCase = true) ||
            r.contains("Immortalis", ignoreCase = true) ->
            GpuVendor.MALI
        r.contains("Xclipse", ignoreCase = true) ->
            GpuVendor.XCLIPSE
        v.contains("Imagination", ignoreCase = true) || r.contains("PowerVR", ignoreCase = true) ->
            GpuVendor.POWERVR
        else -> GpuVendor.OTHER
    }

    if (detectedVendor != GpuVendor.MALI) {
        return GpuInfo(
            vendor = detectedVendor,
            vendorRaw = v,
            rendererRaw = r,
            glVersionRaw = glVer,
            maliArchitecture = MaliArchitecture.UNKNOWN,
            maliModelNumber = null,
            hasDriRenderNode = hasDriRenderNode,
            hasMaliDeviceNode = hasMaliDeviceNode
        )
    }

    val match = MALI_MODEL_REGEX.find(r)
    val prefix = match?.groupValues?.get(1)?.uppercase()
    val modelNum = match?.groupValues?.get(2)?.toIntOrNull()
    val isImmortalis = r.contains("Immortalis", ignoreCase = true)

    val arch = when {
        prefix == "T" -> MaliArchitecture.MIDGARD
        isImmortalis -> MaliArchitecture.FIFTH_GEN
        modelNum == null -> MaliArchitecture.UNKNOWN
        modelNum in FIFTH_GEN_MALI_MODELS -> MaliArchitecture.FIFTH_GEN
        modelNum in VALHALL_MODELS -> MaliArchitecture.VALHALL
        modelNum in BIFROST_MODELS -> MaliArchitecture.BIFROST
        modelNum >= 720 -> MaliArchitecture.FIFTH_GEN
        modelNum in 300..719 -> MaliArchitecture.VALHALL
        else -> MaliArchitecture.UNKNOWN
    }

    return GpuInfo(
        vendor = GpuVendor.MALI,
        vendorRaw = v,
        rendererRaw = r,
        glVersionRaw = glVer,
        maliArchitecture = arch,
        maliModelNumber = modelNum,
        hasDriRenderNode = hasDriRenderNode,
        hasMaliDeviceNode = hasMaliDeviceNode
    )
}

object GpuDetector {
    private const val KEY_VENDOR = "apex_gpu_vendor"
    private const val KEY_RENDERER = "apex_gpu_renderer"
    private const val KEY_GL_VERSION = "apex_gpu_gl_version"

    private val cachedInfo = AtomicReference<GpuInfo?>(null)
    private val probeLock = Any()

    fun detectGpu(forceRefresh: Boolean = false): GpuInfo {
        if (!forceRefresh) {
            cachedInfo.get()?.let { return it }
        }
        synchronized(probeLock) {
            if (!forceRefresh) {
                cachedInfo.get()?.let { return it }
                loadCachedFromMmkv()?.let { persisted ->
                    cachedInfo.set(persisted)
                    return persisted
                }
            }
            val probed = probeEglGpu()
            if (probed.rendererRaw.isNotBlank()) {
                saveCachedToMmkv(probed)
            }
            cachedInfo.set(probed)
            return probed
        }
    }

    private fun loadCachedFromMmkv(): GpuInfo? = runCatching {
        val mmkv = launcherMMKV()
        val renderer = mmkv.decodeString(KEY_RENDERER)?.takeIf { it.isNotBlank() } ?: return@runCatching null
        val vendor = mmkv.decodeString(KEY_VENDOR).orEmpty()
        val glVersion = mmkv.decodeString(KEY_GL_VERSION)
        parseGpuInfo(vendor, renderer, glVersion, checkDriAccess(), checkMaliNode())
    }.getOrNull()

    private fun saveCachedToMmkv(info: GpuInfo) {
        runCatching {
            val mmkv = launcherMMKV()
            mmkv.encode(KEY_VENDOR, info.vendorRaw)
            mmkv.encode(KEY_RENDERER, info.rendererRaw)
            mmkv.encode(KEY_GL_VERSION, info.glVersionRaw)
        }
    }

    private fun checkDriAccess(): Boolean = runCatching {
        val driDir = File("/dev/dri")
        driDir.isDirectory && (driDir.listFiles()?.any { it.name.startsWith("renderD") && it.canRead() } == true)
    }.getOrDefault(false)

    private fun checkMaliNode(): Boolean = runCatching {
        File("/dev/mali0").exists()
    }.getOrDefault(false)

    private fun probeEglGpu(): GpuInfo {
        val dri = checkDriAccess()
        val maliNode = checkMaliNode()

        val eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
            Logger.error(TAG, "Failed to get EGL display")
            return parseGpuInfo(null, null, null, dri, maliNode)
        }
        if (!EGL14.eglInitialize(eglDisplay, null, 0, null, 0)) {
            Logger.error(TAG, "Failed to initialize EGL")
            return parseGpuInfo(null, null, null, dri, maliNode)
        }

        val eglAttributes = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(eglDisplay, eglAttributes, 0, configs, 0, 1, numConfigs, 0) ||
            numConfigs[0] == 0
        ) {
            Logger.error(TAG, "Failed to choose an EGL config")
            return parseGpuInfo(null, null, null, dri, maliNode)
        }

        val contextAttributes = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
            EGL14.EGL_NONE
        )
        val context = EGL14.eglCreateContext(eglDisplay, configs[0]!!, EGL14.EGL_NO_CONTEXT, contextAttributes, 0)
        if (context == EGL14.EGL_NO_CONTEXT) {
            Logger.error(TAG, "Failed to create EGL context")
            return parseGpuInfo(null, null, null, dri, maliNode)
        }

        if (!EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, context)) {
            EGL14.eglDestroyContext(eglDisplay, context)
            Logger.error(TAG, "Failed to make EGL context current")
            return parseGpuInfo(null, null, null, dri, maliNode)
        }

        val vendor = GLES20.glGetString(GLES20.GL_VENDOR)
        val renderer = GLES20.glGetString(GLES20.GL_RENDERER)
        val version = GLES20.glGetString(GLES20.GL_VERSION)

        EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroyContext(eglDisplay, context)
        // Do NOT call eglTerminate(EGL_DEFAULT_DISPLAY): RenderThread (HWUI) shares this display process-wide.

        val info = parseGpuInfo(vendor, renderer, version, dri, maliNode)
        Logger.info(TAG, "Detected GPU: vendor=${info.vendor} (${info.vendorRaw}), renderer=${info.rendererRaw}, maliArch=${info.maliArchitecture}, dri=${info.hasDriRenderNode}")
        return info
    }
}
