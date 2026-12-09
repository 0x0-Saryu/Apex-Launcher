package com.movtery.zalithlauncher.game.launch

import com.movtery.zalithlauncher.utils.device.parseGpuInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MaliLaunchEnvTest {
    @Test
    fun zinkOnMaliInjectsSystemDriverAndLazyDescriptors() {
        val env = mutableMapOf<String, String>()
        val mali = parseGpuInfo("ARM", "Mali-G610")

        applyMaliLaunchEnv(
            envMap = env,
            needsZinkOverride = true,
            gpuInfo = mali,
            cacheDirPath = "/tmp/cache",
            autoOptimize = true,
        )

        assertEquals("1", env["POJAV_ZINK_PREFER_SYSTEM_DRIVER"])
        assertEquals("lazy", env["ZINK_DESCRIPTORS"])
        assertEquals("1", env["MESA_DISK_CACHE_SINGLE_FILE"])
        assertEquals("/tmp/cache", env["MESA_SHADER_CACHE_DIR"])
    }

    @Test
    fun autoOptimizeDisabledSkipsInjection() {
        val env = mutableMapOf<String, String>()
        val mali = parseGpuInfo("ARM", "Mali-G610")

        applyMaliLaunchEnv(
            envMap = env,
            needsZinkOverride = true,
            gpuInfo = mali,
            cacheDirPath = "/tmp/cache",
            autoOptimize = false,
        )

        assertFalse(env.containsKey("ZINK_DESCRIPTORS"))
    }

    @Test
    fun customPanvkWithPreferSystemOffInjectsPanvkVarsAndPreservesCustomDriver() {
        val env = mutableMapOf<String, String>()
        val bifrost = parseGpuInfo("ARM", "Mali-G76 MC4", hasMaliDeviceNode = true)

        applyMaliLaunchEnv(
            envMap = env,
            needsZinkOverride = true,
            gpuInfo = bifrost,
            cacheDirPath = "/tmp/cache",
            autoOptimize = true,
            preferSystemDriver = false,
            hasCustomPanvkDriver = true,
            panvkNoMediump = true,
            panvkForceIdvs = true,
            panvkDisableWsiAfbc = true,
        )

        assertEquals("0", env["POJAV_ZINK_PREFER_SYSTEM_DRIVER"])
        assertEquals("1", env["PAN_I_WANT_A_BROKEN_VULKAN_DRIVER"])
        assertEquals("1", env["PANVK_NO_MEDIUMP"])
        assertEquals("1", env["PANVK_FORCE_IDVS"])
        assertEquals("wsi_no_afbc", env["PANVK_DEBUG"])
        assertEquals("256M", env["MESA_SHADER_CACHE_MAX_SIZE"])
    }

    @Test
    fun nativeVulkanWithPanvkStillAppliesPanvkTuningWithoutZink() {
        val env = mutableMapOf<String, String>()
        val valhall = parseGpuInfo("ARM", "Mali-G57 MC2", hasMaliDeviceNode = true)

        applyMaliLaunchEnv(
            envMap = env,
            needsZinkOverride = false,
            gpuInfo = valhall,
            cacheDirPath = "/tmp/panvk_cache",
            autoOptimize = true,
            preferSystemDriver = false,
            hasCustomPanvkDriver = true,
            panvkDisableWsiAfbc = true,
        )

        assertFalse(env.containsKey("ZINK_DESCRIPTORS"))
        assertEquals("1", env["PAN_I_WANT_A_BROKEN_VULKAN_DRIVER"])
        assertEquals("/tmp/panvk_cache", env["MESA_SHADER_CACHE_DIR"])
        assertEquals("wsi_no_afbc", env["PANVK_DEBUG"])
    }
}
