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

package com.movtery.zalithlauncher.ui.screens.content.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.plugin.driver.DriverPluginManager
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.renderer.mali.MaliAdvisoryKey
import com.movtery.zalithlauncher.game.renderer.mali.MaliRendererAdvisor
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.unit.BooleanSettingUnit
import com.movtery.zalithlauncher.ui.components.influencedByBackgroundColor
import com.movtery.zalithlauncher.ui.components.liquidGlassContainerColor
import com.movtery.zalithlauncher.ui.components.liquidGlassSurface
import com.movtery.zalithlauncher.ui.components.liquidGlassSwitchColors
import com.movtery.zalithlauncher.ui.theme.LiquidGlassTokens
import com.movtery.zalithlauncher.ui.theme.spacing
import com.movtery.zalithlauncher.utils.device.GpuDetector
import com.movtery.zalithlauncher.utils.device.GpuInfo
import com.movtery.zalithlauncher.utils.device.MaliArchitecture
import com.movtery.zalithlauncher.utils.device.VulkanCapabilities
import com.movtery.zalithlauncher.utils.device.VulkanChecker
import com.movtery.zalithlauncher.utils.platform.bytesToMB
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class GpuDiagnosticSnapshot(
    val gpuInfo: GpuInfo,
    val vulkanCaps: VulkanCapabilities?,
    val totalMemoryMb: Int,
    val panvkActive: Boolean,
)

/**
 * Displays live GPU vendor, ARM Mali sub-architecture, Vulkan capabilities, PanVK status, and Mali auto-tuning controls.
 */
@Composable
fun GpuDiagnosticsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedDriverId = RendererSettings.vulkanDriver.state
    val preferSystemDriver = RendererSettings.zinkPreferSystemDriver.state

    val snapshot by produceState<GpuDiagnosticSnapshot?>(
        initialValue = null,
        context,
        selectedDriverId,
        preferSystemDriver
    ) {
        value = withContext(Dispatchers.IO) {
            val gpu = GpuDetector.detectGpu()
            val driver = DriverPluginManager.getDriver(selectedDriverId)
            val useCustomDriver = !driver.isLauncher && !preferSystemDriver
            val panvkActive = useCustomDriver && driver.isPanvk && gpu.isMali
            val vulkan = runCatching {
                val probeCacheDir = File(context.cacheDir, "vulkan_probe").apply { mkdirs() }
                if (useCustomDriver) {
                    val searchPath = driver.effectiveSearchPath(PathManager.DIR_NATIVE_LIB)
                    val libName = driver.libraryName.takeIf { it.isNotBlank() }
                    VulkanChecker.checkCapabilities(
                        useCustomDriver = true,
                        nativeDir = searchPath,
                        driverLib = libName,
                        driverGpu = driver.gpu.id,
                        cacheDir = probeCacheDir.absolutePath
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
            }.getOrNull()
            val totalMemMb = runCatching { getTotalMemory(context).bytesToMB().toInt() }.getOrDefault(0)
            GpuDiagnosticSnapshot(
                gpuInfo = gpu,
                vulkanCaps = vulkan,
                totalMemoryMb = totalMemMb,
                panvkActive = panvkActive
            )
        }
    }

    val autoOptimize = RendererSettings.maliAutoOptimize.state
    val panvkNoMediump = RendererSettings.panvkDisableMediump.state
    val panvkForceIdvs = RendererSettings.panvkForceIdvs.state
    val panvkDisableWsiAfbc = RendererSettings.panvkDisableWsiAfbc.state
    val zinkLazyDescriptors = RendererSettings.zinkLazyDescriptors.state

    val glassContainerColor = liquidGlassContainerColor(
        baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
    val subSurfaceColor = influencedByBackgroundColor(
        color = MaterialTheme.colorScheme.surfaceContainerLow
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = glassContainerColor,
                accentGlowColor = MaterialTheme.colorScheme.primary.copy(
                    alpha = LiquidGlassTokens.MEDIA_TINT_ALPHA
                )
            ),
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_video_settings),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(MaterialTheme.spacing.iconLg)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.apex_gpu_diagnostics_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.apex_gpu_diagnostics_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val current = snapshot
            if (current == null) {
                Text(
                    text = stringResource(R.string.apex_gpu_probing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val gpu = current.gpuInfo
                val preset = MaliRendererAdvisor.buildPreset(
                    gpuInfo = gpu,
                    vulkanCaps = current.vulkanCaps,
                    totalMemoryMb = current.totalMemoryMb,
                    androidApiLevel = Build.VERSION.SDK_INT,
                    panvkActive = current.panvkActive,
                    panvkNoMediump = panvkNoMediump,
                    panvkForceIdvs = panvkForceIdvs,
                    panvkDisableWsiAfbc = panvkDisableWsiAfbc,
                    zinkLazyDescriptors = zinkLazyDescriptors,
                )
                val recommendedName = Renderers.getRenderers()
                    .find { it.getUniqueIdentifier() == preset.recommendedRendererId }
                    ?.getRendererName()
                    ?: preset.recommendedRendererId

                val rowDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = LiquidGlassTokens.DEFAULT_SUBTLE_DIVIDER_ALPHA
                )
                DiagnosticRow(
                    label = stringResource(R.string.apex_gpu_label_renderer),
                    value = gpu.rendererRaw.ifBlank { gpu.vendor.displayName }
                )
                HorizontalDivider(color = rowDividerColor)
                DiagnosticRow(
                    label = stringResource(R.string.apex_gpu_label_vendor),
                    value = if (gpu.isMali) {
                        "${gpu.vendor.displayName} • ${gpu.maliGeneration.displayName}"
                    } else {
                        gpu.vendor.displayName
                    }
                )
                if (gpu.isMali) {
                    HorizontalDivider(color = rowDividerColor)
                    val kernelText = when {
                        gpu.hasMaliDeviceNode && gpu.hasDriRenderNode ->
                            "${stringResource(R.string.apex_gpu_kernel_kbase)} + /dev/dri"
                        gpu.hasMaliDeviceNode -> stringResource(R.string.apex_gpu_kernel_kbase)
                        gpu.hasDriRenderNode -> stringResource(R.string.apex_gpu_kernel_dri)
                        else -> stringResource(R.string.apex_gpu_kernel_unknown)
                    }
                    DiagnosticRow(
                        label = stringResource(R.string.apex_gpu_label_kernel),
                        value = kernelText
                    )
                }
                HorizontalDivider(color = rowDividerColor)
                DiagnosticRow(
                    label = stringResource(R.string.apex_gpu_label_vulkan),
                    value = current.vulkanCaps?.let { caps ->
                        val zinkStatus = if (preset.zinkCapable) {
                            stringResource(R.string.apex_gpu_zink_ready)
                        } else {
                            stringResource(R.string.apex_gpu_zink_limited)
                        }
                        val vkDeviceSuffix = if (caps.deviceName.isNotBlank()) " (${caps.deviceName})" else ""
                        "v${caps.versionString}$vkDeviceSuffix • $zinkStatus"
                    } ?: stringResource(R.string.apex_gpu_vulkan_unavailable)
                )
                HorizontalDivider(color = rowDividerColor)
                DiagnosticRow(
                    label = stringResource(R.string.apex_gpu_label_recommended),
                    value = recommendedName
                )

                if (preset.advisoryKeys.isNotEmpty() || preset.notes.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = subSurfaceColor
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(MaterialTheme.spacing.md),
                            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs)
                        ) {
                            if (preset.advisoryKeys.isNotEmpty()) {
                                preset.advisoryKeys.forEach { key ->
                                    val localizedNote = resolveAdvisoryText(
                                        key = key,
                                        gpu = gpu,
                                        heapCapMb = preset.recommendedMaxHeapMb
                                    )
                                    Text(
                                        text = "• $localizedNote",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                preset.notes.forEach { note ->
                                    Text(
                                        text = "• $note",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            DiagnosticSwitchRow(
                title = stringResource(R.string.apex_gpu_auto_optimize_title),
                summary = stringResource(R.string.apex_gpu_auto_optimize_summary),
                unit = RendererSettings.maliAutoOptimize,
                checked = autoOptimize
            )

            val detectedGpu = current?.gpuInfo
            if (detectedGpu != null && detectedGpu.isMali && autoOptimize) {
                DiagnosticSwitchRow(
                    title = stringResource(R.string.apex_gpu_zink_lazy_descriptors_title),
                    summary = stringResource(R.string.apex_gpu_zink_lazy_descriptors_summary),
                    unit = RendererSettings.zinkLazyDescriptors,
                    checked = zinkLazyDescriptors
                )
            }
            if (detectedGpu != null && detectedGpu.isMali && detectedGpu.supportsPanvk && autoOptimize) {
                DiagnosticSwitchRow(
                    title = stringResource(R.string.apex_gpu_panvk_no_mediump_title),
                    summary = stringResource(R.string.apex_gpu_panvk_no_mediump_summary),
                    unit = RendererSettings.panvkDisableMediump,
                    checked = panvkNoMediump
                )
                DiagnosticSwitchRow(
                    title = stringResource(R.string.apex_gpu_panvk_no_wsi_afbc_title),
                    summary = stringResource(R.string.apex_gpu_panvk_no_wsi_afbc_summary),
                    unit = RendererSettings.panvkDisableWsiAfbc,
                    checked = panvkDisableWsiAfbc
                )
                if (detectedGpu.maliArchitecture == MaliArchitecture.BIFROST) {
                    DiagnosticSwitchRow(
                        title = stringResource(R.string.apex_gpu_panvk_force_idvs_title),
                        summary = stringResource(R.string.apex_gpu_panvk_force_idvs_summary),
                        unit = RendererSettings.panvkForceIdvs,
                        checked = panvkForceIdvs
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveAdvisoryText(
    key: MaliAdvisoryKey,
    gpu: GpuInfo,
    heapCapMb: Int?
): String = when (key) {
    MaliAdvisoryKey.MIDGARD_PROFILE -> stringResource(R.string.apex_gpu_note_midgard)
    MaliAdvisoryKey.BIFROST_PROFILE -> stringResource(R.string.apex_gpu_note_bifrost)
    MaliAdvisoryKey.VALHALL_PROFILE -> stringResource(R.string.apex_gpu_note_valhall)
    MaliAdvisoryKey.FIFTH_GEN_PROFILE -> stringResource(R.string.apex_gpu_note_fifth_gen)
    MaliAdvisoryKey.UNKNOWN_MALI_PROFILE -> stringResource(R.string.apex_gpu_note_unknown_mali)
    MaliAdvisoryKey.NON_MALI_PROFILE -> stringResource(R.string.apex_gpu_note_non_mali, gpu.vendor.displayName)
    MaliAdvisoryKey.ZINK_CAPABLE -> stringResource(R.string.apex_gpu_note_zink_capable)
    MaliAdvisoryKey.ZINK_LIMITED -> stringResource(R.string.apex_gpu_note_zink_limited)
    MaliAdvisoryKey.DRI_AVAILABLE -> stringResource(R.string.apex_gpu_note_dri_available)
    MaliAdvisoryKey.DRI_MISSING -> stringResource(R.string.apex_gpu_note_dri_missing)
    MaliAdvisoryKey.PANVK_SUPPORTED -> stringResource(R.string.apex_gpu_note_panvk_supported)
    MaliAdvisoryKey.PANVK_ACTIVE -> stringResource(R.string.apex_gpu_note_panvk_active)
    MaliAdvisoryKey.PANVK_UNSUPPORTED_MIDGARD ->
        stringResource(R.string.apex_gpu_note_panvk_unsupported_midgard, gpu.maliGeneration.displayName)
    MaliAdvisoryKey.PANVK_UNTESTED_MODEL -> stringResource(
        R.string.apex_gpu_note_panvk_untested_model,
        gpu.rendererRaw.ifBlank { "Mali-G${gpu.maliModelNumber}" }
    )
    MaliAdvisoryKey.LOW_RAM_MALI_HEAP_CAP ->
        stringResource(R.string.apex_gpu_note_low_ram_heap, heapCapMb ?: DEFAULT_LOW_RAM_HINT_MB)
    MaliAdvisoryKey.PANFROST_MIDGARD_V4_GLES2 -> stringResource(R.string.apex_gpu_note_panfrost_midgard_v4)
}

@Composable
private fun DiagnosticSwitchRow(
    title: String,
    summary: String,
    unit: BooleanSettingUnit,
    checked: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { unit.save(it) },
            colors = liquidGlassSwitchColors()
        )
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = MaterialTheme.spacing.md)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private const val GPU_CARD_BORDER_ALPHA = 0.28f
private const val DEFAULT_LOW_RAM_HINT_MB = 768
