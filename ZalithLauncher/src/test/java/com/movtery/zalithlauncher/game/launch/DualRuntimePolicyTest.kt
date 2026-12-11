package com.movtery.zalithlauncher.game.launch

import org.junit.Assert.assertEquals
import org.junit.Test

class DualRuntimePolicyTest {
    @Test
    fun javaModeAlwaysResolvesToJavaWithoutFallback() {
        val decision = DualRuntimePolicy.resolve(
            requestedMode = RuntimeMode.JAVA_JVM,
            minecraftVersion = "26.3",
            hasJavaModLoader = false,
            isArm64 = true,
            hasVulkanSupport = true,
            requiresOnlineJavaAuth = false,
            horizonRuntimeAvailable = true,
        )
        assertEquals(RuntimeMode.JAVA_JVM, decision.effectiveMode)
        assertEquals(RuntimeFallbackReason.NONE, decision.fallbackReason)
    }

    @Test
    fun autoModeRoutesToHorizonOnSupported263Arm64VulkanVanilla() {
        val decision = DualRuntimePolicy.resolve(
            requestedMode = RuntimeMode.AUTO,
            minecraftVersion = "26.3",
            hasJavaModLoader = false,
            isArm64 = true,
            hasVulkanSupport = true,
            requiresOnlineJavaAuth = false,
            horizonRuntimeAvailable = true,
        )
        assertEquals(RuntimeMode.HORIZON_RUST, decision.effectiveMode)
        assertEquals(RuntimeFallbackReason.NONE, decision.fallbackReason)
    }

    @Test
    fun javaModLoaderForcesSafeJavaFallback() {
        val decision = DualRuntimePolicy.resolve(
            requestedMode = RuntimeMode.AUTO,
            minecraftVersion = "26.3",
            hasJavaModLoader = true,
            isArm64 = true,
            hasVulkanSupport = true,
            requiresOnlineJavaAuth = false,
            horizonRuntimeAvailable = true,
        )
        assertEquals(RuntimeMode.JAVA_JVM, decision.effectiveMode)
        assertEquals(RuntimeFallbackReason.JAVA_MODLOADER_PRESENT, decision.fallbackReason)
    }

    @Test
    fun pre263AndMissingVulkanAndOnlineAuthFallbackSafely() {
        val pre263 = DualRuntimePolicy.resolve(
            requestedMode = RuntimeMode.HORIZON_RUST,
            minecraftVersion = "1.21.4",
            hasJavaModLoader = false,
            isArm64 = true,
            hasVulkanSupport = true,
            requiresOnlineJavaAuth = false,
            horizonRuntimeAvailable = true,
        )
        assertEquals(RuntimeFallbackReason.UNSUPPORTED_MC_VERSION, pre263.fallbackReason)

        val noVulkan = DualRuntimePolicy.resolve(
            requestedMode = RuntimeMode.HORIZON_RUST,
            minecraftVersion = "26.3",
            hasJavaModLoader = false,
            isArm64 = true,
            hasVulkanSupport = false,
            requiresOnlineJavaAuth = false,
            horizonRuntimeAvailable = true,
        )
        assertEquals(RuntimeFallbackReason.VULKAN_UNAVAILABLE, noVulkan.fallbackReason)

        val onlineAuth = DualRuntimePolicy.resolve(
            requestedMode = RuntimeMode.AUTO,
            minecraftVersion = "26.3",
            hasJavaModLoader = false,
            isArm64 = true,
            hasVulkanSupport = true,
            requiresOnlineJavaAuth = true,
            horizonRuntimeAvailable = true,
        )
        assertEquals(RuntimeFallbackReason.ONLINE_AUTH_REQUIRES_JVM, onlineAuth.fallbackReason)
    }
}
