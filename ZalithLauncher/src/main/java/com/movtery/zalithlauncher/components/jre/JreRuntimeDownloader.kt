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

package com.movtery.zalithlauncher.components.jre

import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.ZLApplication
import com.movtery.zalithlauncher.game.download.engine.Fetcher
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.GLOBAL_JSON
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.utils.device.Architecture
import com.movtery.zalithlauncher.utils.logging.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "JreRuntimeDownloader"

object JreRuntimeDownloader {
    private val jreLocks = ConcurrentHashMap<Jre, Mutex>()

    @Volatile
    private var cachedManifest: List<RemoteJreEntry>? = null

    private fun lockFor(jre: Jre): Mutex = jreLocks.computeIfAbsent(jre) { Mutex() }

    /**
     * Fetch the remote runtime manifest from [manifestUrl], returning parsed domain entries.
     */
    suspend fun fetchManifest(
        manifestUrl: String = BuildKeys.RUNTIME_MANIFEST_URL,
        client: HttpClient = GLOBAL_CLIENT,
        forceRefresh: Boolean = false,
    ): List<RemoteJreEntry> {
        if (!forceRefresh) {
            cachedManifest?.let { return it }
        }
        val targetUrl = manifestUrl.trim()
        if (targetUrl.isEmpty()) {
            throw IOException("RUNTIME_MANIFEST_URL is not configured.")
        }
        val body = withContext(Dispatchers.IO) {
            client.get(targetUrl).bodyAsText()
        }
        val entries = GLOBAL_JSON.decodeFromString(JreManifestDto.serializer(), body).toDomain()
        cachedManifest = entries
        return entries
    }

    /**
     * Ensure the official [jre] runtime is installed and usable, downloading it if absent.
     */
    suspend fun ensureJreInstalled(
        jre: Jre,
        manifestUrl: String = BuildKeys.RUNTIME_MANIFEST_URL,
        forceReinstall: Boolean = false,
        onStatus: (String) -> Unit = {},
    ): String = lockFor(jre).withLock {
        if (!forceReinstall && RuntimesManager.isRuntimeUsable(jre.jreName)) {
            return@withLock jre.jreName
        }

        onStatus("Fetching Java ${jre.majorVersion} manifest...")
        val entries = fetchManifest(manifestUrl = manifestUrl, forceRefresh = forceReinstall)
        val entry = entries.firstOrNull { it.majorVersion == jre.majorVersion || it.jreName == jre.jreName }
            ?: throw IOException("Java ${jre.majorVersion} entry not found in remote runtime manifest.")

        val archKey = Architecture.archAsString(ZLApplication.DEVICE_ARCHITECTURE)
        val binArtifact = entry.archBins[archKey]
            ?: throw IOException("No binary archive for architecture '$archKey' in ${entry.jreName}.")

        val tempDir = File(PathManager.DIR_CACHE, "jre_downloads/${entry.id}")
        val universalFile = File(tempDir, "universal.tar.xz")
        val binFile = File(tempDir, "bin-$archKey.tar.xz")

        try {
            withContext(Dispatchers.IO) {
                tempDir.mkdirs()
                onStatus("Downloading Java ${jre.majorVersion} common package...")
                downloadAndVerifySha256(entry.universal, universalFile)
                onStatus("Downloading Java ${jre.majorVersion} ($archKey) binaries...")
                downloadAndVerifySha256(binArtifact, binFile)

                onStatus("Installing Java ${jre.majorVersion}...")
                universalFile.inputStream().use { uniStream ->
                    binFile.inputStream().use { binStream ->
                        RuntimesManager.installRuntimeBinPack(
                            universalFileInputStream = uniStream,
                            platformBinsInputStream = binStream,
                            name = jre.jreName,
                            binPackVersion = entry.version,
                        )
                    }
                }
                RuntimesManager.postPrepare(jre.jreName)
            }
            Logger.info(TAG, "Installed on-demand Java runtime ${jre.jreName} (${entry.version}) for $archKey")
            return@withLock jre.jreName
        } finally {
            universalFile.delete()
            binFile.delete()
        }
    }

    /**
     * Ensure at least one compatible runtime for [majorVersion] is installed.
     */
    suspend fun ensureJreForMajorVersion(
        majorVersion: Int,
        onStatus: (String) -> Unit = {},
    ): String {
        RuntimesManager.getCompatibleJreName(majorVersion)?.let { return it }
        val targetJre = Jre.fromMajorVersion(majorVersion)
        return ensureJreInstalled(targetJre, onStatus = onStatus)
    }

    internal suspend fun downloadAndVerifySha256(artifact: JreArtifact, targetFile: File) {
        if (targetFile.isFile && verifySha256(targetFile, artifact.sha256)) {
            return
        }
        Fetcher.downloadFile(
            urls = listOf(artifact.url),
            targetFile = targetFile,
        )
        if (!verifySha256(targetFile, artifact.sha256)) {
            targetFile.delete()
            throw IOException("SHA-256 checksum mismatch for ${artifact.url}")
        }
    }

    internal fun verifySha256(file: File, expectedHex: String): Boolean {
        if (expectedHex.isBlank()) return true
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expectedHex.trim(), ignoreCase = true)
    }
}
