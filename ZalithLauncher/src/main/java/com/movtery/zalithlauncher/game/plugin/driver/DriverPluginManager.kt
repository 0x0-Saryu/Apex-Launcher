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

package com.movtery.zalithlauncher.game.plugin.driver

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.plugin.ApkPlugin
import com.movtery.zalithlauncher.game.plugin.ApkPluginManager
import com.movtery.zalithlauncher.game.plugin.cacheAppIcon
import com.movtery.zalithlauncher.path.GLOBAL_JSON
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.serialization.Serializable
import org.apache.commons.io.FileUtils
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

private const val TAG = "DriverPluginManager"
private const val IMPORTED_DRIVER_PREFIX = "zip_"
private const val DEFAULT_MIN_DRIVER_API = 28

@Serializable
data class ImportedDriverMeta(
    val schemaVersion: Int = 1,
    val name: String,
    val description: String = "",
    val author: String = "",
    val packageVersion: String = "",
    val vendor: String = "",
    val driverVersion: String = "",
    val minApi: Int = DEFAULT_MIN_DRIVER_API,
    val libraryName: String,
)

/**
 * Parses AdrenoTools-compatible `meta.json` descriptors used by drivers such as `JimVulkan/mali-panvk`.
 */
fun parseImportedDriverMeta(jsonText: String): ImportedDriverMeta {
    val meta = GLOBAL_JSON.decodeFromString(ImportedDriverMeta.serializer(), jsonText)
    require(meta.name.isNotBlank()) { "Driver meta.json is missing a driver name." }
    require(meta.libraryName.isNotBlank() && meta.libraryName.endsWith(".so")) {
        "Driver meta.json must specify a valid .so libraryName."
    }
    require(!meta.libraryName.contains('/') && !meta.libraryName.contains('\\')) {
        "Driver libraryName must be a filename, not a path."
    }
    return meta
}

/**
 * FCL & custom AdrenoTools/PanVK Vulkan driver manager.
 */
object DriverPluginManager: ApkPluginManager() {
    private val driverList: MutableList<Driver> = mutableListOf()

    fun getDriverList(): List<Driver> = driverList.toList()

    fun getDriver(driverId: String): Driver =
        driverList.find { it.id == driverId } ?: driverList[0]

    fun hasPanvkDriver(): Boolean = driverList.any { it.isPanvk }

    /**
     * Initializes built-in Turnip and reloads any imported ZIP Vulkan drivers (such as PanVK).
     */
    fun initDriver(context: Context) {
        driverList.clear()
        val applicationInfo = context.applicationInfo
        driverList.add(
            Driver(
                id = RendererSettings.vulkanDriver.defaultValue,
                appName = "",
                appVersion = "",
                name = "Turnip 24.3.4",
                path = applicationInfo.nativeLibraryDir,
                isLauncher = true,
                libraryName = "libvulkan_freedreno.so"
            )
        )
        loadImportedDrivers(context)
    }

    private fun loadImportedDrivers(context: Context) {
        val driversRoot = runCatching { PathManager.DIR_VULKAN_DRIVERS }.getOrNull() ?: return
        if (!driversRoot.isDirectory) return
        val dirs = driversRoot.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name } ?: return
        for (dir in dirs) {
            val metaFile = File(dir, "meta.json")
            if (!metaFile.isFile) continue
            val meta = runCatching { parseImportedDriverMeta(metaFile.readText()) }.getOrNull() ?: continue
            val libFile = File(dir, meta.libraryName)
            if (!libFile.isFile) continue
            val id = "$IMPORTED_DRIVER_PREFIX${dir.name}"
            if (driverList.any { it.id == id }) continue

            val versionText = meta.driverVersion.ifBlank { meta.packageVersion }
            val summaryText = listOfNotNull(
                meta.vendor.takeIf { it.isNotBlank() },
                versionText.takeIf { it.isNotBlank() },
                meta.author.takeIf { it.isNotBlank() }?.let { "by $it" },
                if (Build.VERSION.SDK_INT < meta.minApi) {
                    context.getString(R.string.apex_driver_min_api_warning, meta.minApi)
                } else null
            ).joinToString(" • ").ifBlank { meta.description.takeIf { it.isNotBlank() } }

            driverList.add(
                Driver(
                    id = id,
                    appName = meta.author,
                    appVersion = versionText,
                    name = meta.name,
                    summary = summaryText,
                    path = dir.absolutePath,
                    isLauncher = false,
                    libraryName = meta.libraryName,
                    isImportedZip = true
                )
            )
        }
    }

    /**
     * Imports an AdrenoTools / `JimVulkan/mali-panvk` ZIP driver (`meta.json` + `.so`) into private storage.
     */
    fun importDriverZip(context: Context, uri: Uri): Driver {
        val driversRoot = PathManager.DIR_VULKAN_DRIVERS.apply { mkdirs() }
        val stagingDir = File(PathManager.DIR_CACHE, "driver_import_${System.currentTimeMillis()}")
        stagingDir.mkdirs()

        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open selected driver archive.")
            stream.use { input ->
                ZipInputStream(input.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (!entry.isDirectory) {
                            val fileName = File(entry.name).name
                            if (fileName.isNotBlank() &&
                                !entry.name.contains("..") &&
                                (fileName == "meta.json" || fileName.endsWith(".so"))
                            ) {
                                val outFile = File(stagingDir, fileName)
                                FileOutputStream(outFile).use { out ->
                                    zip.copyTo(out)
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }

            val metaFile = File(stagingDir, "meta.json")
            require(metaFile.isFile) { "Missing meta.json inside driver archive." }
            val meta = parseImportedDriverMeta(metaFile.readText())
            require(Build.VERSION.SDK_INT >= meta.minApi) {
                "Driver requires Android API ${meta.minApi}+ (device is API ${Build.VERSION.SDK_INT})."
            }
            val libFile = File(stagingDir, meta.libraryName)
            require(libFile.isFile && libFile.length() > 0L) {
                "Missing ${meta.libraryName} inside driver archive."
            }

            val safeSlug = meta.name
                .replace(Regex("""[^A-Za-z0-9._-]+"""), "_")
                .trim('_')
                .ifBlank { "custom_driver" }
            val targetDir = File(driversRoot, safeSlug)
            if (targetDir.exists()) {
                FileUtils.deleteQuietly(targetDir)
            }
            targetDir.mkdirs()
            stagingDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    file.copyTo(File(targetDir, file.name), overwrite = true)
                }
            }

            initDriver(context)
            return getDriver("$IMPORTED_DRIVER_PREFIX$safeSlug").also {
                Logger.info(TAG, "Imported custom Vulkan driver: ${it.name} (${it.libraryName})")
            }
        } finally {
            FileUtils.deleteQuietly(stagingDir)
        }
    }

    fun deleteImportedDriver(context: Context, driverId: String): Boolean {
        if (!driverId.startsWith(IMPORTED_DRIVER_PREFIX)) return false
        val slug = driverId.removePrefix(IMPORTED_DRIVER_PREFIX)
        val targetDir = File(PathManager.DIR_VULKAN_DRIVERS, slug)
        val deleted = FileUtils.deleteQuietly(targetDir)
        initDriver(context)
        return deleted
    }

    /**
     * 通用 FCL 插件
     */
    override fun parseApkPlugin(
        context: Context,
        info: ApplicationInfo,
        loaded: (ApkPlugin) -> Unit
    ) {
        if (info.flags and ApplicationInfo.FLAG_SYSTEM == 0) {
            val metaData = info.metaData ?: return
            if (metaData.getBoolean("fclPlugin", false)) {
                val driver = metaData.getString("driver") ?: return
                val nativeLibraryDir = info.nativeLibraryDir
                val customLib = File(nativeLibraryDir, "libvulkan_panfrost.so")
                    .takeIf { it.isFile }?.name
                    ?: File(nativeLibraryDir).listFiles()
                        ?.firstOrNull { it.isFile && it.name.startsWith("libvulkan_") && it.name.endsWith(".so") }
                        ?.name
                    ?: ""

                val packageManager = context.packageManager
                val packageName = info.packageName
                val appName = info.loadLabel(packageManager).toString()
                val appVersion = packageManager.getPackageInfo(packageName, 0).versionName ?: ""

                val plugin = Driver(
                    id = packageName,
                    appName = appName,
                    appVersion = appVersion,
                    name = driver,
                    summary = context.getString(R.string.settings_renderer_from_plugins, appName),
                    path = nativeLibraryDir,
                    isLauncher = false,
                    libraryName = customLib
                )

                driverList.add(plugin)

                runCatching {
                    cacheAppIcon(context, info)
                    loaded(plugin)
                }
            }
        }
    }
}