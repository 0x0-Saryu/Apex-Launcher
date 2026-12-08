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

import kotlinx.serialization.Serializable

/**
 * Domain model for a downloadable Java runtime archive.
 */
data class JreArtifact(
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
)

/**
 * Domain model describing an official on-demand Java runtime package.
 */
data class RemoteJreEntry(
    val id: String,
    val jreName: String,
    val majorVersion: Int,
    val version: String,
    val universal: JreArtifact,
    val archBins: Map<String, JreArtifact>,
)

@Serializable
internal data class JreManifestDto(
    val schemaVersion: Int = 1,
    val runtimes: List<RemoteJreEntryDto> = emptyList(),
)

@Serializable
internal data class RemoteJreEntryDto(
    val id: String,
    val jreName: String,
    val majorVersion: Int,
    val version: String,
    val universal: JreArtifactDto,
    val archBins: Map<String, JreArtifactDto> = emptyMap(),
)

@Serializable
internal data class JreArtifactDto(
    val url: String,
    val sha256: String,
    val sizeBytes: Long = 0L,
)

internal fun JreManifestDto.toDomain(): List<RemoteJreEntry> =
    runtimes.mapNotNull { dto ->
        if (dto.id.isBlank() || dto.jreName.isBlank() || dto.universal.url.isBlank()) {
            null
        } else {
            RemoteJreEntry(
                id = dto.id,
                jreName = dto.jreName,
                majorVersion = dto.majorVersion,
                version = dto.version,
                universal = dto.universal.toDomain(),
                archBins = dto.archBins.mapValues { it.value.toDomain() },
            )
        }
    }

private fun JreArtifactDto.toDomain(): JreArtifact = JreArtifact(
    url = url,
    sha256 = sha256.lowercase(),
    sizeBytes = sizeBytes,
)
