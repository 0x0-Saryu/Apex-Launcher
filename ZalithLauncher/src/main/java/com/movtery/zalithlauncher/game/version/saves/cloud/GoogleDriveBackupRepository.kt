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

package com.movtery.zalithlauncher.game.version.saves.cloud

import com.movtery.zalithlauncher.launcher.profile.ApexProfileManager
import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.GLOBAL_JSON
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.contentLength
import io.ktor.http.contentType
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.min

/**
 * Domain representation of a Minecraft world archive backed up to Google Drive.
 */
data class CloudWorldBackup(
    val fileId: String,
    val fileName: String,
    val sizeBytes: Long,
    val modifiedTime: String? = null,
    val versionTag: String? = null
)

/**
 * Google Drive v3 client restricted to the `drive.file` scope for backing up and restoring world archives.
 */
class GoogleDriveBackupRepository(
    private val httpClient: HttpClient = GLOBAL_CLIENT,
    private val tokenProvider: suspend () -> String? = {
        ApexProfileManager.oauthRepository.getValidAccessToken()
    },
    private val filesEndpoint: String = DRIVE_FILES_ENDPOINT,
    private val uploadEndpoint: String = DRIVE_UPLOAD_ENDPOINT,
    private val chunkSizeBytes: Int = DEFAULT_CHUNK_SIZE_BYTES
) {
    private val json = GLOBAL_JSON

    @Serializable
    internal data class DriveFileDto(
        @SerialName("id") val id: String,
        @SerialName("name") val name: String,
        @SerialName("size") val size: String? = null,
        @SerialName("modifiedTime") val modifiedTime: String? = null,
        @SerialName("appProperties") val appProperties: Map<String, String> = emptyMap()
    ) {
        fun toDomain(): CloudWorldBackup = CloudWorldBackup(
            fileId = id,
            fileName = name,
            sizeBytes = size?.toLongOrNull() ?: 0L,
            modifiedTime = modifiedTime,
            versionTag = appProperties["apex_mc_version"]
        )
    }

    @Serializable
    internal data class DriveFilesListDto(
        @SerialName("files") val files: List<DriveFileDto> = emptyList()
    )

    @Serializable
    internal data class CreateFolderRequestDto(
        @SerialName("name") val name: String,
        @SerialName("mimeType") val mimeType: String = FOLDER_MIME_TYPE
    )

    @Serializable
    internal data class UploadMetadataDto(
        @SerialName("name") val name: String,
        @SerialName("parents") val parents: List<String>,
        @SerialName("appProperties") val appProperties: Map<String, String> = emptyMap()
    )

    /**
     * Ensures the dedicated `ApexLauncherBackups` folder exists in the user's Drive and returns its folder ID.
     */
    suspend fun ensureBackupsFolder(accessToken: String): String = withContext(Dispatchers.IO) {
        val searchBody = httpClient.get(filesEndpoint) {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            parameter("q", "name='$BACKUP_FOLDER_NAME' and mimeType='$FOLDER_MIME_TYPE' and trashed=false")
            parameter("fields", "files(id,name)")
            parameter("spaces", "drive")
        }.body<String>()

        val existing = json.decodeFromString<DriveFilesListDto>(searchBody).files.firstOrNull()
        if (existing != null) return@withContext existing.id

        val createdBody = httpClient.post(filesEndpoint) {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            parameter("fields", "id,name")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(CreateFolderRequestDto(name = BACKUP_FOLDER_NAME)))
        }.body<String>()

        json.decodeFromString<DriveFileDto>(createdBody).id
    }

    /**
     * Uploads a compressed world zip archive using a resumable Google Drive upload session.
     */
    suspend fun uploadWorldArchive(
        archiveFile: File,
        remoteFileName: String,
        minecraftVersion: String? = null,
        onProgress: (Float) -> Unit = {}
    ): CloudWorldBackup = withContext(Dispatchers.IO) {
        require(archiveFile.isFile && archiveFile.length() > 0L) {
            "World archive does not exist or is empty: ${archiveFile.absolutePath}"
        }
        val token = requireToken()
        val folderId = ensureBackupsFolder(token)
        val totalBytes = archiveFile.length()

        val appProps = buildMap {
            put("apex_backup_kind", "minecraft_world")
            minecraftVersion?.takeIf { it.isNotBlank() }?.let { put("apex_mc_version", it) }
        }
        val metadataJson = json.encodeToString(
            UploadMetadataDto(
                name = remoteFileName,
                parents = listOf(folderId),
                appProperties = appProps
            )
        )

        val initResponse = httpClient.post(uploadEndpoint) {
            expectSuccess = false
            header(HttpHeaders.Authorization, "Bearer $token")
            header("X-Upload-Content-Type", "application/zip")
            header("X-Upload-Content-Length", totalBytes.toString())
            parameter("uploadType", "resumable")
            parameter("fields", "id,name,size,modifiedTime,appProperties")
            contentType(ContentType.Application.Json)
            setBody(metadataJson)
        }
        if (initResponse.status.value !in 200..299) {
            error("Failed to start Google Drive resumable upload (${initResponse.status})")
        }
        val sessionUri = initResponse.headers[HttpHeaders.Location]
            ?: error("Google Drive did not return a resumable upload Location header")

        var uploadedFile: DriveFileDto? = null
        RandomAccessFile(archiveFile, "r").use { raf ->
            var offset = 0L
            while (offset < totalBytes) {
                val len = min(chunkSizeBytes.toLong(), totalBytes - offset).toInt()
                val chunk = ByteArray(len)
                raf.seek(offset)
                raf.readFully(chunk)
                val endByte = offset + len - 1L

                val putResponse = httpClient.put(sessionUri) {
                    expectSuccess = false
                    header(HttpHeaders.ContentRange, "bytes $offset-$endByte/$totalBytes")
                    setBody(ByteArrayContent(chunk, ContentType.Application.Zip))
                }
                offset += len
                onProgress((offset.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))

                if (putResponse.status.value in 200..299) {
                    val bodyText = putResponse.body<String>()
                    uploadedFile = json.decodeFromString<DriveFileDto>(bodyText)
                    break
                } else if (putResponse.status.value != 308) {
                    error("Unexpected resumable upload status: ${putResponse.status}")
                }
            }
        }

        uploadedFile?.toDomain()
            ?: error("Google Drive resumable upload finished without returning file metadata")
    }

    /**
     * Lists backed-up world archives inside `ApexLauncherBackups`.
     */
    suspend fun listBackups(): List<CloudWorldBackup> = withContext(Dispatchers.IO) {
        val token = requireToken()
        val folderId = ensureBackupsFolder(token)
        val body = httpClient.get(filesEndpoint) {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("q", "'$folderId' in parents and trashed=false")
            parameter("fields", "files(id,name,size,modifiedTime,appProperties)")
            parameter("orderBy", "modifiedTime desc")
            parameter("pageSize", 100)
        }.body<String>()

        json.decodeFromString<DriveFilesListDto>(body).files.map { it.toDomain() }
    }

    /**
     * Downloads a backed-up zip archive into [destinationFile].
     */
    suspend fun downloadBackup(
        fileId: String,
        destinationFile: File,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        val token = requireToken()
        destinationFile.parentFile?.mkdirs()
        val tempFile = File(destinationFile.parentFile, "${destinationFile.name}.tmp")
        if (tempFile.exists()) tempFile.delete()

        httpClient.prepareGet("$filesEndpoint/$fileId") {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("alt", "media")
        }.execute { response ->
            val total = response.contentLength() ?: -1L
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L

            FileOutputStream(tempFile).use { output ->
                while (true) {
                    val read = channel.readAvailable(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (total > 0L) {
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
        }

        if (!tempFile.renameTo(destinationFile)) {
            tempFile.copyTo(destinationFile, overwrite = true)
            tempFile.delete()
        }
        destinationFile
    }

    /**
     * Deletes a remote backup archive by Drive [fileId].
     */
    suspend fun deleteBackup(fileId: String) = withContext(Dispatchers.IO) {
        val token = requireToken()
        httpClient.delete("$filesEndpoint/$fileId") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        Unit
    }

    private suspend fun requireToken(): String =
        tokenProvider()?.takeIf { it.isNotBlank() }
            ?: error("Sign in with Google first to access Google Drive world backups.")

    companion object {
        const val DRIVE_FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
        const val DRIVE_UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"
        private const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
        const val BACKUP_FOLDER_NAME = "ApexLauncherBackups"
        private const val DEFAULT_CHUNK_SIZE_BYTES = 512 * 1024
    }
}
