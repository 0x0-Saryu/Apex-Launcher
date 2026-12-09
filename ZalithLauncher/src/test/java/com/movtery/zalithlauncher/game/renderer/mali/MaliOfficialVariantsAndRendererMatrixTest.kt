package com.movtery.zalithlauncher.game.renderer.mali

import com.movtery.zalithlauncher.game.launch.applyMaliLaunchEnv
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.renderer.config.ConfigScalar
import com.movtery.zalithlauncher.game.renderer.config.RendererConfigStore
import com.movtery.zalithlauncher.game.renderer.renderers.KopperZinkRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.utils.device.GpuVendor
import com.movtery.zalithlauncher.utils.device.MaliArchitecture
import com.movtery.zalithlauncher.utils.device.VulkanCapabilities
import com.movtery.zalithlauncher.utils.device.parseGpuInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Official ARM Mali GPU variants & launcher renderer menu compatibility matrix tests.
 */
class MaliOfficialVariantsAndRendererMatrixTest {

    private data class OfficialMaliVariant(
        val rendererString: String,
        val expectedArch: MaliArchitecture,
        val expectedModel: Int,
        val expectedGlslCacheMb: Int,
        val expectedComputeShader: Boolean,
        val expectedAngleMode: Int,
    )

    private val officialMaliCatalog = listOf(
        // Midgard (Mali-T6xx / T7xx / T8xx)
        OfficialMaliVariant("Mali-T628", MaliArchitecture.MIDGARD, 628, 48, false, 2),
        OfficialMaliVariant("Mali-T720", MaliArchitecture.MIDGARD, 720, 48, false, 2),
        OfficialMaliVariant("Mali-T760", MaliArchitecture.MIDGARD, 760, 48, false, 2),
        OfficialMaliVariant("Mali-T860", MaliArchitecture.MIDGARD, 860, 48, false, 2),
        OfficialMaliVariant("Mali-T880", MaliArchitecture.MIDGARD, 880, 48, false, 2),
        // Bifrost (Mali-G31 / G51 / G52 / G71 / G72 / G76)
        OfficialMaliVariant("Mali-G31", MaliArchitecture.BIFROST, 31, 64, false, 1),
        OfficialMaliVariant("Mali-G51", MaliArchitecture.BIFROST, 51, 64, false, 1),
        OfficialMaliVariant("Mali-G52 MC2", MaliArchitecture.BIFROST, 52, 64, false, 1),
        OfficialMaliVariant("Mali-G71 MP8", MaliArchitecture.BIFROST, 71, 64, false, 1),
        OfficialMaliVariant("Mali-G72 MP12", MaliArchitecture.BIFROST, 72, 64, false, 1),
        OfficialMaliVariant("Mali-G76 MC4", MaliArchitecture.BIFROST, 76, 64, false, 1),
        // Valhall (Mali-G57 / G68 / G77 / G78 / G310 / G510 / G610 / G615 / G710 / G715)
        OfficialMaliVariant("Mali-G57 MC2", MaliArchitecture.VALHALL, 57, 96, false, 1),
        OfficialMaliVariant("Mali-G68 MC4", MaliArchitecture.VALHALL, 68, 96, false, 1),
        OfficialMaliVariant("Mali-G77 MC9", MaliArchitecture.VALHALL, 77, 96, false, 1),
        OfficialMaliVariant("Mali-G78 MC14", MaliArchitecture.VALHALL, 78, 96, false, 1),
        OfficialMaliVariant("Mali-G310", MaliArchitecture.VALHALL, 310, 96, false, 1),
        OfficialMaliVariant("Mali-G510", MaliArchitecture.VALHALL, 510, 96, false, 1),
        OfficialMaliVariant("Mali-G610 MC6", MaliArchitecture.VALHALL, 610, 96, false, 1),
        OfficialMaliVariant("Mali-G615 MC6", MaliArchitecture.VALHALL, 615, 96, false, 1),
        OfficialMaliVariant("Mali-G710 MC10", MaliArchitecture.VALHALL, 710, 96, false, 1),
        OfficialMaliVariant("Mali-G715 MC7", MaliArchitecture.VALHALL, 715, 96, false, 1),
        // 5th Gen (Immortalis-G715 / G720 / G925, Mali-G720 / G725 / G925)
        OfficialMaliVariant("Immortalis-G715 MC11", MaliArchitecture.FIFTH_GEN, 715, 128, true, 1),
        OfficialMaliVariant("Immortalis-G720 MC12", MaliArchitecture.FIFTH_GEN, 720, 128, true, 1),
        OfficialMaliVariant("Mali-G720-Immortalis MC12", MaliArchitecture.FIFTH_GEN, 720, 128, true, 1),
        OfficialMaliVariant("Mali-G725", MaliArchitecture.FIFTH_GEN, 725, 128, true, 1),
        OfficialMaliVariant("Immortalis-G925 MC12", MaliArchitecture.FIFTH_GEN, 925, 128, true, 1),
        OfficialMaliVariant("Mali-G925", MaliArchitecture.FIFTH_GEN, 925, 128, true, 1),
    )

    private fun fullZinkVulkanCaps(deviceName: String) = VulkanCapabilities(
        apiVersionMajor = 1,
        apiVersionMinor = 3,
        apiVersionPatch = 260,
        extensions = emptyList(),
        features = mapOf(
            "multiDrawIndirect" to true,
            "fillModeNonSolid" to true,
        ),
        deviceName = deviceName,
        vendorId = 0x13B5,
    )

    private fun limitedVulkanCaps(deviceName: String) = VulkanCapabilities(
        apiVersionMajor = 1,
        apiVersionMinor = 1,
        apiVersionPatch = 0,
        extensions = emptyList(),
        features = mapOf(
            "multiDrawIndirect" to false,
            "fillModeNonSolid" to true,
        ),
        deviceName = deviceName,
        vendorId = 0x13B5,
    )

    @Test
    fun officialMaliCatalogMapsArchitecturesAndGraphicsSupportMatrix() {
        Renderers.init(reset = true)
        val registeredIds = Renderers.getRenderers().map { it.getUniqueIdentifier() }.toSet()

        for (variant in officialMaliCatalog) {
            val gpu = parseGpuInfo(
                vendor = "ARM",
                renderer = variant.rendererString,
                glVersion = "OpenGL ES 3.2 v1.r44p0",
                hasDriRenderNode = false,
                hasMaliDeviceNode = true,
            )

            assertEquals("Vendor mismatch for ${variant.rendererString}", GpuVendor.MALI, gpu.vendor)
            assertEquals("Arch mismatch for ${variant.rendererString}", variant.expectedArch, gpu.maliArchitecture)
            assertEquals("Model mismatch for ${variant.rendererString}", variant.expectedModel, gpu.maliModelNumber)

            // 1) Without full Zink Vulkan -> MobileGlues is recommended
            val limitedPreset = MaliRendererAdvisor.buildPreset(
                gpuInfo = gpu,
                vulkanCaps = limitedVulkanCaps(variant.rendererString),
                cacheDirPath = "/tmp/mali_cache",
            )
            assertFalse("${variant.rendererString} should not be Zink-capable on limited Vulkan", limitedPreset.zinkCapable)
            assertEquals(MobileGluesRenderer.getUniqueIdentifier(), limitedPreset.recommendedRendererId)
            assertTrue(limitedPreset.recommendedRendererId in registeredIds)
            assertTrue(MaliAdvisoryKey.ZINK_LIMITED in limitedPreset.advisoryKeys)
            assertTrue(MaliAdvisoryKey.DRI_MISSING in limitedPreset.advisoryKeys)

            // 2) With full Zink Vulkan -> 5th Gen recommends KopperZink, others recommend MobileGlues
            val fullPreset = MaliRendererAdvisor.buildPreset(
                gpuInfo = gpu,
                vulkanCaps = fullZinkVulkanCaps(variant.rendererString),
                cacheDirPath = "/tmp/mali_cache",
            )
            assertTrue("${variant.rendererString} should be Zink-capable on full Vulkan", fullPreset.zinkCapable)
            val expectedRecommended = if (variant.expectedArch == MaliArchitecture.FIFTH_GEN) {
                KopperZinkRenderer.getUniqueIdentifier()
            } else {
                MobileGluesRenderer.getUniqueIdentifier()
            }
            assertEquals(expectedRecommended, fullPreset.recommendedRendererId)
            assertTrue(fullPreset.recommendedRendererId in registeredIds)
            assertTrue(MaliAdvisoryKey.ZINK_CAPABLE in fullPreset.advisoryKeys)

            // 3) MobileGlues tuning overrides match Mali generation
            assertEquals(
                ConfigScalar.IntValue(variant.expectedAngleMode),
                fullPreset.mobileGluesOverrides["enableANGLE"]
            )
            assertEquals(
                ConfigScalar.BooleanValue(variant.expectedComputeShader),
                fullPreset.mobileGluesOverrides["enableExtComputeShader"]
            )
            assertEquals(
                ConfigScalar.IntValue(variant.expectedGlslCacheMb),
                fullPreset.mobileGluesOverrides["maxGlslCacheSize"]
            )

            // 4) Zink env vars are populated for Mesa/Zink shader cache (lazy descriptors opt-in)
            assertEquals("1", fullPreset.zinkEnv["POJAV_ZINK_PREFER_SYSTEM_DRIVER"])
            assertFalse(fullPreset.zinkEnv.containsKey("ZINK_DESCRIPTORS"))
            assertEquals("1", fullPreset.zinkEnv["MESA_DISK_CACHE_DATABASE"])
            assertEquals("/tmp/mali_cache", fullPreset.zinkEnv["MESA_SHADER_CACHE_DIR"])

            val launchEnv = linkedMapOf<String, String>()
            applyMaliLaunchEnv(
                envMap = launchEnv,
                needsZinkOverride = true,
                gpuInfo = gpu,
                cacheDirPath = "/tmp/mali_cache",
                autoOptimize = true,
                zinkLazyDescriptors = true,
            )
            assertEquals("lazy", launchEnv["ZINK_DESCRIPTORS"])
        }
    }

    @Test
    fun rendererMenuRegistersAllBuiltInRenderersWithoutIdConflicts() {
        Renderers.init(reset = true)
        val renderers = Renderers.getRenderers()

        assertTrue("Expected at least 7 built-in renderers", renderers.size >= 7)
        val uniqueIds = renderers.map { it.getUniqueIdentifier() }
        assertEquals("Duplicate renderer unique identifiers found", uniqueIds.distinct().size, uniqueIds.size)
        assertTrue(uniqueIds.all { it.isNotBlank() })
        assertTrue(MobileGluesRenderer.getUniqueIdentifier() in uniqueIds)
        assertTrue(KopperZinkRenderer.getUniqueIdentifier() in uniqueIds)
    }

    @Test
    fun driNodePresentSuppressesDriMissingAdvisory() {
        val gpu = parseGpuInfo(
            vendor = "ARM",
            renderer = "Mali-G57 MC2",
            hasDriRenderNode = true,
            hasMaliDeviceNode = true,
        )
        val preset = MaliRendererAdvisor.buildPreset(gpu, fullZinkVulkanCaps("Mali-G57 MC2"))
        assertFalse(MaliAdvisoryKey.DRI_MISSING in preset.advisoryKeys)
    }

    @Test
    fun applyMobileGluesPresetPersistsForAllMaliGenerations() {
        val sampleModels = listOf("Mali-T880", "Mali-G52 MC2", "Mali-G57 MC2", "Immortalis-G925 MC12")
        val mgId = MobileGluesRenderer.getUniqueIdentifier()

        for (model in sampleModels) {
            val store = InMemoryConfigStore()
            val gpu = parseGpuInfo("ARM", model)
            MaliRendererAdvisor.applyMobileGluesPreset(gpu, null, store)
            assertTrue("Expected overrides written for $model", store.keys(mgId).isNotEmpty())
        }
    }

    private class InMemoryConfigStore : RendererConfigStore {
        private val map = mutableMapOf<Pair<String, String>, ConfigScalar>()
        private val enabled = mutableMapOf<Pair<String, String>, Boolean>()
        override fun getValue(rendererId: String, entryId: String): ConfigScalar? = map[rendererId to entryId]
        override fun putValue(rendererId: String, entryId: String, value: ConfigScalar) { map[rendererId to entryId] = value }
        override fun getEnabled(rendererId: String, entryId: String): Boolean? = enabled[rendererId to entryId]
        override fun putEnabled(rendererId: String, entryId: String, enabled: Boolean) { this.enabled[rendererId to entryId] = enabled }
        override fun removeEntry(rendererId: String, entryId: String) { map.remove(rendererId to entryId) }
        override fun removeRenderer(rendererId: String) { map.keys.removeAll { it.first == rendererId } }
        override fun keys(rendererId: String): Set<String> = map.keys.filter { it.first == rendererId }.map { it.second }.toSet()
    }
}
