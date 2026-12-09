package com.movtery.zalithlauncher.game.plugin.driver

import org.junit.Assert.assertEquals
import org.junit.Test

class DriverMetaTest {
    @Test
    fun parsesJimVulkanMaliPanvkMetaJson() {
        val sampleJson = """
            {
              "schemaVersion": 1,
              "name": "PanVK Mali Bifrost and Valhall (kbase) (Mesa 27.0.0-devel-abc123)",
              "description": "PanVK for Mali Bifrost and Valhall GPUs on the stock Arm kbase kernel driver.",
              "author": "JimVulkan",
              "packageVersion": "10",
              "vendor": "Mesa",
              "driverVersion": "Vulkan 1.3.310",
              "minApi": 31,
              "libraryName": "libvulkan_panfrost.so"
            }
        """.trimIndent()

        val meta = parseImportedDriverMeta(sampleJson)
        assertEquals("JimVulkan", meta.author)
        assertEquals(31, meta.minApi)
        assertEquals("libvulkan_panfrost.so", meta.libraryName)
        assertEquals("Vulkan 1.3.310", meta.driverVersion)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTraversalLibraryName() {
        val badJson = """
            {
              "name": "Bad Driver",
              "libraryName": "../libvulkan_panfrost.so"
            }
        """.trimIndent()

        parseImportedDriverMeta(badJson)
    }
}
