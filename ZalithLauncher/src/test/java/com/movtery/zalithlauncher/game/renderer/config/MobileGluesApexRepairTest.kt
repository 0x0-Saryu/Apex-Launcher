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

package com.movtery.zalithlauncher.game.renderer.config

import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.renderer.mali.MaliRendererAdvisor
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.NGGL4ESRenderer
import com.movtery.zalithlauncher.library.libraryData
import com.movtery.zalithlauncher.path.URL_PROJECT
import com.movtery.zalithlauncher.path.URL_ZALITH_PROJECT
import com.movtery.zalithlauncher.utils.device.MaliArchitecture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class MobileGluesApexRepairTest {
    @Test
    fun mobileGluesDisplaysApexModificationNoteAndRepoLink() {
        val summary = MobileGluesRenderer.getRendererSummary()
        assertTrue(summary.contains("v2.0.1.1"))
        assertTrue(summary.contains("Modified by Apex Launcher"))
        assertEquals(R.string.renderer_config_mg_apex_note, MobileGluesRenderer.getRendererConfigNoteRes())
        assertEquals("https://github.com/apex-launcher-dev/Apex-Launcher", MobileGluesRenderer.getRendererConfigNoteUrl())
        assertEquals("https://github.com/apex-launcher-dev/Apex-Launcher", URL_PROJECT)
        assertEquals("https://github.com/ZalithLauncher/ZalithLauncher2", URL_ZALITH_PROJECT)
        assertNotNull(NGGL4ESRenderer.getRendererSummary())

        val mgLib = libraryData.firstOrNull { it.name == "MobileGlues (Modified by Apex Launcher)" }
        assertNotNull(mgLib)
        assertEquals(URL_PROJECT, mgLib?.webUrl)
    }

    @Test
    fun maxGlslCacheSizeEntryCoercesOutOfRangeValues() {
        val cacheEntry = MobileGluesRenderer.configSpec.entries
            .filterIsInstance<NumberEntry>()
            .first { it.id == "maxGlslCacheSize" }

        assertEquals(ConfigScalar.IntValue(128), cacheEntry.coerce(ConfigScalar.IntValue(128)))
        assertEquals(ConfigScalar.IntValue(32), cacheEntry.coerce(ConfigScalar.IntValue(99999)))
        assertEquals(ConfigScalar.IntValue(32), cacheEntry.coerce(ConfigScalar.IntValue(-50)))
    }

    @Test
    fun sanitizeConfigStringStripsControlCharsAndCapsLength() {
        val dirty = "ok\u0000\u0007\n" + "a".repeat(400)
        val clean = MobileGluesRenderer.sanitizeConfigString(dirty)
        assertEquals(256, clean.length)
        assertTrue(clean.startsWith("oka"))
    }

    @Test
    fun resolvePrivateMgDirStaysInsidePrivateRoot() {
        val tmpRoot = Files.createTempDirectory("apex_mg_root").toFile()
        try {
            val mgDir = MobileGluesRenderer.resolvePrivateMgDir(tmpRoot)
            assertTrue(mgDir.isDirectory)
            assertTrue(mgDir.canonicalPath.startsWith(tmpRoot.canonicalPath))
        } finally {
            tmpRoot.deleteRecursively()
        }
    }

    @Test
    fun maliStorageAwareGlslCacheScalesSafely() {
        assertEquals(48, MaliRendererAdvisor.recommendedGlslCacheSizeMb(MaliArchitecture.MIDGARD, null))
        assertEquals(96, MaliRendererAdvisor.recommendedGlslCacheSizeMb(MaliArchitecture.MIDGARD, 16_384L))
        assertEquals(256, MaliRendererAdvisor.recommendedGlslCacheSizeMb(MaliArchitecture.VALHALL, 32_768L))
    }
}
