/*
 * Apex Launcher (derivative of Zalith Launcher 2)
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Additional Terms: see APEX_LICENSE.md (GPL-3.0 Section 7).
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

package com.movtery.zalithlauncher.utils.string

private const val VISIBLE_LOCAL_PREFIX_LONG = 2
private const val VISIBLE_LOCAL_PREFIX_SHORT = 1
private const val MASK_STARS = "***"

/**
 * Masks an email address so screenshots do not leak full user addresses on Home.
 */
fun maskEmailAddress(email: String): String {
    val trimmed = email.trim()
    if (trimmed.isEmpty()) return ""
    val atIndex = trimmed.indexOf('@')
    if (atIndex <= 0) {
        val visible = trimmed.take(VISIBLE_LOCAL_PREFIX_LONG)
        return "$visible$MASK_STARS"
    }
    val local = trimmed.substring(0, atIndex)
    val domain = trimmed.substring(atIndex + 1)
    val visibleCount = if (local.length <= VISIBLE_LOCAL_PREFIX_LONG) {
        VISIBLE_LOCAL_PREFIX_SHORT
    } else {
        VISIBLE_LOCAL_PREFIX_LONG
    }
    val prefix = local.take(visibleCount)
    return if (domain.isNotEmpty()) {
        "$prefix$MASK_STARS@$domain"
    } else {
        "$prefix$MASK_STARS"
    }
}
