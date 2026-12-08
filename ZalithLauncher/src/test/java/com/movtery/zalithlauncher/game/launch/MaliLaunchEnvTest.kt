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
}
