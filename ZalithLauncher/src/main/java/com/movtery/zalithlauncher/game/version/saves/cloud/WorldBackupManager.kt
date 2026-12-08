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

import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.Task
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.game.version.saves.SaveData
import com.movtery.zalithlauncher.game.version.saves.unpackSaveZip
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.utils.file.zipDirectory
import kotlinx.coroutines.Dispatchers
import org.apache.commons.io.FileUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Coordinates world compression/unpacking with [GoogleDriveBackupRepository] via [TaskSystem].
 */
object WorldBackupManager {
    private val repository by lazy { GoogleDriveBackupRepository() }

    /**
     * Compresses [saveData] into a temporary zip and uploads it to Google Drive.
     */
    fun submitBackupWorldTask(
        saveData: SaveData,
        minecraftVersion: String,
        onCompleted: (CloudWorldBackup) -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        val worldDirName = saveData.saveFile.name
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val archiveName = "${worldDirName}_${minecraftVersion}_$timestamp.zip"
        val tempZip = File(PathManager.DIR_CACHE_SAVE_EXPORTER, archiveName)

        var uploaded: CloudWorldBackup? = null
        val task = Task.runTask(
            id = "Apex.DriveBackup.$worldDirName",
            dispatcher = Dispatchers.IO,
            task = { task ->
                try {
                    PathManager.DIR_CACHE_SAVE_EXPORTER.mkdirs()
                    FileUtils.deleteQuietly(tempZip)
                    task.updateProgress(-1f)
                    task.updateMessage(androidText(R.string.apex_drive_compressing_world, worldDirName))
                    zipDirectory(saveData.saveFile, tempZip)

                    task.updateProgress(0f)
                    task.updateMessage(androidText(R.string.apex_drive_uploading_world, archiveName))
                    uploaded = repository.uploadWorldArchive(
                        archiveFile = tempZip,
                        remoteFileName = archiveName,
                        minecraftVersion = minecraftVersion,
                        onProgress = { task.updateProgress(it) }
                    )
                } finally {
                    FileUtils.deleteQuietly(tempZip)
                }
            },
            onError = { th -> onError(th) },
            onFinally = {
                uploaded?.let(onCompleted)
            }
        )
        TaskSystem.submitTask(task)
    }

    /**
     * Downloads [backup] from Google Drive and safely extracts it into [savesDir] via [unpackSaveZip].
     */
    fun submitRestoreBackupTask(
        backup: CloudWorldBackup,
        savesDir: File,
        onCompleted: () -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        val tempZip = File(PathManager.DIR_CACHE_SAVE_EXPORTER, "restore_${backup.fileId}.zip")
        var restored = false

        val task = Task.runTask(
            id = "Apex.DriveRestore.${backup.fileId}",
            dispatcher = Dispatchers.IO,
            task = { task ->
                try {
                    PathManager.DIR_CACHE_SAVE_EXPORTER.mkdirs()
                    FileUtils.deleteQuietly(tempZip)
                    task.updateProgress(0f)
                    task.updateMessage(androidText(R.string.apex_drive_downloading_backup, backup.fileName))
                    repository.downloadBackup(
                        fileId = backup.fileId,
                        destinationFile = tempZip,
                        onProgress = { task.updateProgress(it) }
                    )

                    task.updateProgress(-1f)
                    task.updateMessage(androidText(R.string.apex_drive_extracting_backup, backup.fileName))
                    unpackSaveZip(tempZip, savesDir)
                    restored = true
                } finally {
                    FileUtils.deleteQuietly(tempZip)
                }
            },
            onError = { th -> onError(th) },
            onFinally = {
                if (restored) onCompleted()
            }
        )
        TaskSystem.submitTask(task)
    }

    suspend fun listBackups(): List<CloudWorldBackup> = repository.listBackups()

    suspend fun deleteBackup(fileId: String) = repository.deleteBackup(fileId)
}
