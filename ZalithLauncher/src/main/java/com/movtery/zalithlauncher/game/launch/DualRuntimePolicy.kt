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

package com.movtery.zalithlauncher.game.launch

import com.google.gson.annotations.SerializedName

enum class RuntimeMode {
    @SerializedName("JAVA_JVM")
    JAVA_JVM,

    @SerializedName("HORIZON_RUST")
    HORIZON_RUST,

    @SerializedName("AUTO")
    AUTO,
}

enum class RuntimeFallbackReason {
    NONE,
    UNSUPPORTED_MC_VERSION,
    JAVA_MODLOADER_PRESENT,
    UNSUPPORTED_ABI,
    VULKAN_UNAVAILABLE,
    ONLINE_AUTH_REQUIRES_JVM,
    HORIZON_BINARY_NOT_BUNDLED,
}

data class DualRuntimeDecision(
    val effectiveMode: RuntimeMode,
    val fallbackReason: RuntimeFallbackReason = RuntimeFallbackReason.NONE,
)

/**
 * Guardrails for routing a profile between the existing Java JVM backend and the
 * Horizon Rust + Starling Android optimization runtime.
 */
object DualRuntimePolicy {
    private const val MIN_HORIZON_MAJOR = 26
    private const val MIN_HORIZON_MINOR = 3

    fun resolve(
        requestedMode: RuntimeMode,
        minecraftVersion: String?,
        hasJavaModLoader: Boolean,
        isArm64: Boolean,
        hasVulkanSupport: Boolean,
        requiresOnlineJavaAuth: Boolean,
        horizonRuntimeAvailable: Boolean,
    ): DualRuntimeDecision {
        if (requestedMode == RuntimeMode.JAVA_JVM) {
            return DualRuntimeDecision(RuntimeMode.JAVA_JVM)
        }

        val failureReason = when {
            !horizonRuntimeAvailable -> RuntimeFallbackReason.HORIZON_BINARY_NOT_BUNDLED
            hasJavaModLoader -> RuntimeFallbackReason.JAVA_MODLOADER_PRESENT
            !isArm64 -> RuntimeFallbackReason.UNSUPPORTED_ABI
            !hasVulkanSupport -> RuntimeFallbackReason.VULKAN_UNAVAILABLE
            requiresOnlineJavaAuth -> RuntimeFallbackReason.ONLINE_AUTH_REQUIRES_JVM
            !supportsHorizonVersion(minecraftVersion) -> RuntimeFallbackReason.UNSUPPORTED_MC_VERSION
            else -> RuntimeFallbackReason.NONE
        }

        return if (failureReason == RuntimeFallbackReason.NONE) {
            DualRuntimeDecision(RuntimeMode.HORIZON_RUST)
        } else {
            DualRuntimeDecision(
                effectiveMode = RuntimeMode.JAVA_JVM,
                fallbackReason = failureReason,
            )
        }
    }

    internal fun supportsHorizonVersion(version: String?): Boolean {
        val normalized = version?.trim().orEmpty()
        if (normalized.isEmpty()) return false
        val match = Regex("""^(\d+)\.(\d+)""").find(normalized) ?: return false
        val major = match.groupValues[1].toIntOrNull() ?: return false
        val minor = match.groupValues[2].toIntOrNull() ?: return false
        return major > MIN_HORIZON_MAJOR || (major == MIN_HORIZON_MAJOR && minor >= MIN_HORIZON_MINOR)
    }
}
