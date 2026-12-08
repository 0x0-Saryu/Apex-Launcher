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

package com.movtery.zalithlauncher.game.renderer.mali

import com.movtery.zalithlauncher.game.renderer.config.ConfigScalar
import com.movtery.zalithlauncher.game.renderer.config.RendererConfigStore
import com.movtery.zalithlauncher.game.renderer.renderers.KopperZinkRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.utils.device.GpuInfo
import com.movtery.zalithlauncher.utils.device.MaliArchitecture
import com.movtery.zalithlauncher.utils.device.VulkanCapabilities

enum class MaliAdvisoryKey {
    MIDGARD_PROFILE,
    BIFROST_PROFILE,
    VALHALL_PROFILE,
    FIFTH_GEN_PROFILE,
    UNKNOWN_MALI_PROFILE,
    NON_MALI_PROFILE,
    ZINK_CAPABLE,
    ZINK_LIMITED,
    DRI_AVAILABLE,
    DRI_MISSING
}

data class MaliTuningPreset(
    val recommendedRendererId: String,
    val zinkCapable: Boolean,
    val mobileGluesOverrides: Map<String, ConfigScalar>,
    val zinkEnv: Map<String, String>,
    val notes: List<String>,
    val advisoryKeys: List<MaliAdvisoryKey> = emptyList(),
)

object MaliRendererAdvisor {
    fun buildPreset(
        gpuInfo: GpuInfo,
        vulkanCaps: VulkanCapabilities? = null,
        cacheDirPath: String = "",
    ): MaliTuningPreset {
        val hasFullZinkVulkan = vulkanCaps != null &&
            vulkanCaps.isVersionSupported &&
            vulkanCaps.features["multiDrawIndirect"] == true &&
            vulkanCaps.features["fillModeNonSolid"] == true

        val zinkEnv = zinkEnvForMali(gpuInfo, cacheDirPath)

        if (!gpuInfo.isMali) {
            return MaliTuningPreset(
                recommendedRendererId = MobileGluesRenderer.getUniqueIdentifier(),
                zinkCapable = hasFullZinkVulkan,
                mobileGluesOverrides = emptyMap(),
                zinkEnv = emptyMap(),
                notes = listOf("Non-Mali GPU detected (${gpuInfo.vendor.displayName}); using default launcher profile."),
                advisoryKeys = listOf(MaliAdvisoryKey.NON_MALI_PROFILE)
            )
        }

        val notes = mutableListOf<String>()
        val advisoryKeys = mutableListOf<MaliAdvisoryKey>()
        val mgOverrides = linkedMapOf<String, ConfigScalar>()

        when (gpuInfo.maliArchitecture) {
            MaliArchitecture.MIDGARD -> {
                mgOverrides["enableANGLE"] = ConfigScalar.IntValue(2)
                mgOverrides["angleDepthClearFixMode"] = ConfigScalar.BooleanValue(true)
                mgOverrides["enableExtComputeShader"] = ConfigScalar.BooleanValue(false)
                mgOverrides["enableExtTimerQuery"] = ConfigScalar.BooleanValue(false)
                mgOverrides["maxGlslCacheSize"] = ConfigScalar.IntValue(48)
                mgOverrides["multidrawOrder"] = ConfigScalar.StringValue(
                    "multiarrays,unroll,multiindirect,multibasevertex,indirect,basevertex,native,compute"
                )
                notes += "Midgard profile: disabled ANGLE & compute multidraw to prevent legacy Mali-Txxx shader stalls."
                advisoryKeys += MaliAdvisoryKey.MIDGARD_PROFILE
            }
            MaliArchitecture.BIFROST -> {
                mgOverrides["enableANGLE"] = ConfigScalar.IntValue(1)
                mgOverrides["angleDepthClearFixMode"] = ConfigScalar.BooleanValue(true)
                mgOverrides["enableExtComputeShader"] = ConfigScalar.BooleanValue(false)
                mgOverrides["enableExtTimerQuery"] = ConfigScalar.BooleanValue(false)
                mgOverrides["maxGlslCacheSize"] = ConfigScalar.IntValue(64)
                mgOverrides["multidrawOrder"] = ConfigScalar.StringValue(
                    "multiindirect,multiarrays,unroll,multibasevertex,indirect,basevertex,native,compute"
                )
                notes += "Bifrost profile: enabled ANGLE depth fix and conservative multidraw fallback."
                advisoryKeys += MaliAdvisoryKey.BIFROST_PROFILE
            }
            MaliArchitecture.VALHALL -> {
                mgOverrides["enableANGLE"] = ConfigScalar.IntValue(1)
                mgOverrides["angleDepthClearFixMode"] = ConfigScalar.BooleanValue(true)
                mgOverrides["enableExtComputeShader"] = ConfigScalar.BooleanValue(false)
                mgOverrides["enableExtTimerQuery"] = ConfigScalar.BooleanValue(true)
                mgOverrides["maxGlslCacheSize"] = ConfigScalar.IntValue(96)
                mgOverrides["multidrawOrder"] = ConfigScalar.StringValue(
                    "multiindirect,multibasevertex,multiarrays,indirect,basevertex,unroll,native,compute"
                )
                notes += "Valhall profile: balanced GLSL cache (96 MB) with multiindirect/multibasevertex priority."
                advisoryKeys += MaliAdvisoryKey.VALHALL_PROFILE
            }
            MaliArchitecture.FIFTH_GEN -> {
                mgOverrides["enableANGLE"] = ConfigScalar.IntValue(1)
                mgOverrides["angleDepthClearFixMode"] = ConfigScalar.BooleanValue(false)
                mgOverrides["enableExtComputeShader"] = ConfigScalar.BooleanValue(true)
                mgOverrides["enableExtTimerQuery"] = ConfigScalar.BooleanValue(true)
                mgOverrides["maxGlslCacheSize"] = ConfigScalar.IntValue(128)
                mgOverrides["multidrawOrder"] = ConfigScalar.StringValue(
                    "native,multiindirect,multibasevertex,multiarrays,indirect,basevertex,unroll,compute"
                )
                notes += "5th-Gen Immortalis/Mali profile: unlocked compute shaders and 128 MB GLSL cache."
                advisoryKeys += MaliAdvisoryKey.FIFTH_GEN_PROFILE
            }
            MaliArchitecture.UNKNOWN -> {
                mgOverrides["enableANGLE"] = ConfigScalar.IntValue(1)
                mgOverrides["angleDepthClearFixMode"] = ConfigScalar.BooleanValue(true)
                mgOverrides["enableExtComputeShader"] = ConfigScalar.BooleanValue(false)
                mgOverrides["maxGlslCacheSize"] = ConfigScalar.IntValue(64)
                notes += "Safe generic Mali profile applied."
                advisoryKeys += MaliAdvisoryKey.UNKNOWN_MALI_PROFILE
            }
        }

        if (hasFullZinkVulkan) {
            notes += "System Vulkan supports Zink (Kopper Zink available for shaders/desktop GL)."
            advisoryKeys += MaliAdvisoryKey.ZINK_CAPABLE
        } else if (vulkanCaps != null) {
            notes += "System Vulkan lacks full Zink extensions (e.g. multiDrawIndirect/fillModeNonSolid); MobileGlues is recommended."
            advisoryKeys += MaliAdvisoryKey.ZINK_LIMITED
        }
        if (!gpuInfo.hasDriRenderNode) {
            notes += "Kernel /dev/dri render node unavailable; Panfrost requires custom kernel/root."
            advisoryKeys += MaliAdvisoryKey.DRI_MISSING
        }

        val recommended = if (gpuInfo.maliArchitecture == MaliArchitecture.FIFTH_GEN && hasFullZinkVulkan) {
            KopperZinkRenderer.getUniqueIdentifier()
        } else {
            MobileGluesRenderer.getUniqueIdentifier()
        }

        return MaliTuningPreset(
            recommendedRendererId = recommended,
            zinkCapable = hasFullZinkVulkan,
            mobileGluesOverrides = mgOverrides,
            zinkEnv = zinkEnv,
            notes = notes,
            advisoryKeys = advisoryKeys,
        )
    }

    fun zinkEnvForMali(gpuInfo: GpuInfo, cacheDirPath: String): Map<String, String> {
        if (!gpuInfo.isMali) return emptyMap()
        return buildMap {
            put("POJAV_ZINK_PREFER_SYSTEM_DRIVER", "1")
            put("ZINK_DESCRIPTORS", "lazy")
            put("MESA_DISK_CACHE_SINGLE_FILE", "1")
            if (cacheDirPath.isNotBlank()) {
                put("MESA_SHADER_CACHE_DIR", cacheDirPath)
                put("MESA_GLSL_CACHE_DIR", cacheDirPath)
            }
        }
    }

    fun applyMobileGluesPreset(
        gpuInfo: GpuInfo,
        vulkanCaps: VulkanCapabilities?,
        store: RendererConfigStore,
    ): MaliTuningPreset {
        val preset = buildPreset(gpuInfo, vulkanCaps)
        val mgId = MobileGluesRenderer.getUniqueIdentifier()
        preset.mobileGluesOverrides.forEach { (key, value) ->
            store.putValue(mgId, key, value)
        }
        return preset
    }
}
