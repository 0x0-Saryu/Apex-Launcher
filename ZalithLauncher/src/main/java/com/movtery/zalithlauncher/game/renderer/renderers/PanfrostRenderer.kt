/*
 * Zalith Launcher 2 / Apex Launcher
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

package com.movtery.zalithlauncher.game.renderer.renderers

import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.renderer.ConfigurableRenderer
import com.movtery.zalithlauncher.game.renderer.config.ChoiceOption
import com.movtery.zalithlauncher.game.renderer.config.ConfigScalar
import com.movtery.zalithlauncher.game.renderer.config.ConfigTarget
import com.movtery.zalithlauncher.game.renderer.config.ConfigText
import com.movtery.zalithlauncher.game.renderer.config.SingleChoiceEntry
import com.movtery.zalithlauncher.game.renderer.config.rendererConfigSpec

object PanfrostRenderer : ConfigurableRenderer {
    override val configSpec = rendererConfigSpec {
        fixedEnv(
            "GALLIUM_DRIVER" to "panfrost",
            "MESA_ANDROID_NO_KMS_SWRAST" to "1",
        )
        switch(
            id = "sfpewLayer",
            title = R.string.renderer_config_mg_sfpew_title,
            description = R.string.renderer_config_mg_sfpew_desc,
            default = false,
            target = ConfigTarget.SfpewLayer,
        )
        switch(
            id = "panSingleFileCache",
            title = R.string.renderer_config_panfrost_single_cache_title,
            description = R.string.renderer_config_panfrost_single_cache_desc,
            default = true,
            target = ConfigTarget.Environment("MESA_DISK_CACHE_SINGLE_FILE"),
        )
        entry(
            SingleChoiceEntry(
                id = "panMesaDebug",
                title = ConfigText.Resource(R.string.renderer_config_panfrost_debug_title),
                description = ConfigText.Resource(R.string.renderer_config_panfrost_debug_desc),
                options = listOf(
                    ChoiceOption(ConfigScalar.StringValue("gl3"), ConfigText.Dynamic("gl3 (OpenGL 3.3+)")),
                    ChoiceOption(ConfigScalar.StringValue("gl3,noafbc"), ConfigText.Dynamic("gl3,noafbc (Mali artifact fix)")),
                    ChoiceOption(ConfigScalar.StringValue("noafbc"), ConfigText.Dynamic("noafbc")),
                    ChoiceOption(ConfigScalar.StringValue("gl3,sync"), ConfigText.Dynamic("gl3,sync (diagnostic)")),
                    ChoiceOption(ConfigScalar.StringValue(""), ConfigText.Dynamic("Default (none)")),
                ),
                defaultValue = ConfigScalar.StringValue("gl3"),
                target = ConfigTarget.Environment("PAN_MESA_DEBUG"),
            )
        )
        entry(
            SingleChoiceEntry(
                id = "panGlVersion",
                title = ConfigText.Resource(R.string.renderer_config_panfrost_gl_version_title),
                description = ConfigText.Resource(R.string.renderer_config_panfrost_gl_version_desc),
                options = listOf(
                    ChoiceOption(ConfigScalar.StringValue("4.3"), ConfigText.Dynamic("OpenGL 4.3")),
                    ChoiceOption(ConfigScalar.StringValue("4.5"), ConfigText.Dynamic("OpenGL 4.5")),
                    ChoiceOption(ConfigScalar.StringValue("3.3"), ConfigText.Dynamic("OpenGL 3.3")),
                ),
                defaultValue = ConfigScalar.StringValue("4.3"),
                target = ConfigTarget.Environment("MESA_GL_VERSION_OVERRIDE"),
            )
        )
    }

    override fun getRendererId(): String = "gallium_panfrost"

    override fun getUniqueIdentifier(): String = "9b2808c4-11af-4c72-a9c6-94c940396475"

    override val mesaBased: Boolean = true

    override fun getRendererName(): String = "Panfrost (Mali DRM)"

    override fun getRendererSummary(): String = "Mesa Panfrost (requires /dev/dri kernel support)"

    override fun getMaxMCVersion(): String = "1.21.4"

    override fun getDlopenLibrary(): Lazy<List<String>> = lazy { emptyList() }

    override fun getRendererLibrary(): String = "libOSMesa_2300d.so"
}
