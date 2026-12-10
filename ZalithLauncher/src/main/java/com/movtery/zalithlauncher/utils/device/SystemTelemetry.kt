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

package com.movtery.zalithlauncher.utils.device

import android.app.ActivityManager
import android.content.Context
import android.os.Process
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.File
import kotlin.math.roundToInt

private const val MAX_PERCENT = 100
private const val MIN_PERCENT = 0
private const val PERCENT_MULTIPLIER = 100f
private const val MIN_PROC_STAT_FIELDS = 5
private const val CPU_USER_IDX = 1
private const val CPU_NICE_IDX = 2
private const val CPU_SYSTEM_IDX = 3
private const val CPU_IDLE_IDX = 4
private const val CPU_IOWAIT_IDX = 5
private const val CPU_IRQ_IDX = 6
private const val CPU_SOFTIRQ_IDX = 7
private const val CPU_STEAL_IDX = 8
private const val DEFAULT_POLL_INTERVAL_MS = 2000L
private const val CPU_SYSFS_DIR = "/sys/devices/system/cpu"
private const val PROC_STAT_PATH = "/proc/stat"

enum class CpuTelemetrySource {
    PROC_STAT,
    CPU_FREQUENCY,
    PROCESS_CPU
}

data class ProcStatSample(
    val activeJiffies: Long,
    val totalJiffies: Long
)

data class CoreFreqReading(
    val curKhz: Long,
    val minKhz: Long,
    val maxKhz: Long
)

data class SystemTelemetrySnapshot(
    val freeRamBytes: Long,
    val totalRamBytes: Long,
    val isLowMemory: Boolean,
    val cpuUsagePercent: Int,
    val cpuSource: CpuTelemetrySource,
    val coreCount: Int
) {
    val usedRamBytes: Long
        get() = (totalRamBytes - freeRamBytes).coerceAtLeast(0L)

    val freeRamRatio: Float
        get() = if (totalRamBytes > 0L) {
            (freeRamBytes.toDouble() / totalRamBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

    val usedRamRatio: Float
        get() = if (totalRamBytes > 0L) {
            (1f - freeRamRatio).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Parses the aggregate `cpu ...` line from `/proc/stat` when readable on the kernel.
 */
fun parseProcStatCpuLine(line: String): ProcStatSample? {
    val tokens = line.trim().split(Regex("\\s+"))
    if (tokens.size < MIN_PROC_STAT_FIELDS || tokens[0] != "cpu") return null
    val user = tokens.getOrNull(CPU_USER_IDX)?.toLongOrNull() ?: return null
    val nice = tokens.getOrNull(CPU_NICE_IDX)?.toLongOrNull() ?: 0L
    val system = tokens.getOrNull(CPU_SYSTEM_IDX)?.toLongOrNull() ?: 0L
    val idle = tokens.getOrNull(CPU_IDLE_IDX)?.toLongOrNull() ?: 0L
    val iowait = tokens.getOrNull(CPU_IOWAIT_IDX)?.toLongOrNull() ?: 0L
    val irq = tokens.getOrNull(CPU_IRQ_IDX)?.toLongOrNull() ?: 0L
    val softirq = tokens.getOrNull(CPU_SOFTIRQ_IDX)?.toLongOrNull() ?: 0L
    val steal = tokens.getOrNull(CPU_STEAL_IDX)?.toLongOrNull() ?: 0L
    val idleTotal = idle + iowait
    val active = user + nice + system + irq + softirq + steal
    val total = active + idleTotal
    if (total <= 0L) return null
    return ProcStatSample(activeJiffies = active, totalJiffies = total)
}

/**
 * Computes CPU busy percentage between two `/proc/stat` snapshots.
 */
fun computeProcStatCpuPercent(prev: ProcStatSample, current: ProcStatSample): Int? {
    val totalDelta = current.totalJiffies - prev.totalJiffies
    val activeDelta = current.activeJiffies - prev.activeJiffies
    if (totalDelta <= 0L || activeDelta < 0L) return null
    return ((activeDelta.toDouble() / totalDelta.toDouble()) * PERCENT_MULTIPLIER)
        .roundToInt()
        .coerceIn(MIN_PERCENT, MAX_PERCENT)
}

/**
 * Estimates CPU load percentage from per-core cpufreq scaling frequencies when `/proc/stat` is
 * blocked by SELinux on Android 8+.
 */
fun computeSysfsFreqCpuPercent(cores: List<CoreFreqReading>): Int? {
    val ratios = cores.mapNotNull { core ->
        if (core.maxKhz <= 0L || core.curKhz <= 0L) return@mapNotNull null
        val boundedMin = core.minKhz.coerceIn(0L, core.maxKhz)
        if (core.maxKhz > boundedMin) {
            ((core.curKhz - boundedMin).toDouble() / (core.maxKhz - boundedMin).toDouble())
                .coerceIn(0.0, 1.0)
        } else {
            (core.curKhz.toDouble() / core.maxKhz.toDouble()).coerceIn(0.0, 1.0)
        }
    }
    if (ratios.isEmpty()) return null
    return (ratios.average() * PERCENT_MULTIPLIER).roundToInt().coerceIn(MIN_PERCENT, MAX_PERCENT)
}

/**
 * Samples Android available RAM and CPU load on background I/O threads with `/proc/stat` ->
 * cpufreq sysfs -> process CPU time fallbacks.
 */
class SystemTelemetryReader(
    context: Context,
    private val procStatFile: File = File(PROC_STAT_PATH),
    private val cpuSysfsRoot: File = File(CPU_SYSFS_DIR)
) {
    private val activityManager =
        context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val memoryInfo = ActivityManager.MemoryInfo()
    private val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

    private var prevProcStat: ProcStatSample? = null
    private var prevWallMs: Long = 0L
    private var prevProcessCpuMs: Long = 0L
    private var procStatDenied: Boolean = false
    private var cachedMaxMinFreqs: Map<String, Pair<Long, Long>>? = null

    fun observe(intervalMs: Long = DEFAULT_POLL_INTERVAL_MS): Flow<SystemTelemetrySnapshot> = flow {
        while (currentCoroutineContext().isActive) {
            emit(readOnce())
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    fun readOnce(): SystemTelemetrySnapshot {
        val (freeBytes, totalBytes, lowMem) = readMemoryInfo()
        val (cpuPercent, cpuSource) = readCpuPercent()
        return SystemTelemetrySnapshot(
            freeRamBytes = freeBytes,
            totalRamBytes = totalBytes,
            isLowMemory = lowMem,
            cpuUsagePercent = cpuPercent,
            cpuSource = cpuSource,
            coreCount = coreCount
        )
    }

    private fun readMemoryInfo(): Triple<Long, Long, Boolean> {
        val am = activityManager ?: return Triple(0L, 0L, false)
        return runCatching {
            am.getMemoryInfo(memoryInfo)
            Triple(memoryInfo.availMem.coerceAtLeast(0L), memoryInfo.totalMem.coerceAtLeast(0L), memoryInfo.lowMemory)
        }.getOrDefault(Triple(0L, 0L, false))
    }

    private fun readCpuPercent(): Pair<Int, CpuTelemetrySource> {
        if (!procStatDenied) {
            val sample = readProcStatSample()
            if (sample != null) {
                val previous = prevProcStat
                prevProcStat = sample
                if (previous != null) {
                    computeProcStatCpuPercent(previous, sample)?.let { pct ->
                        return pct to CpuTelemetrySource.PROC_STAT
                    }
                }
            }
        }

        val freqReadings = readSysfsCoreFreqs()
        computeSysfsFreqCpuPercent(freqReadings)?.let { pct ->
            return pct to CpuTelemetrySource.CPU_FREQUENCY
        }

        val nowWall = SystemClock.elapsedRealtime()
        val nowCpu = Process.getElapsedCpuTime()
        val pct = if (prevWallMs > 0L && nowWall > prevWallMs) {
            val wallDelta = (nowWall - prevWallMs).toDouble()
            val cpuDelta = (nowCpu - prevProcessCpuMs).coerceAtLeast(0L).toDouble()
            ((cpuDelta / (wallDelta * coreCount.toDouble())) * PERCENT_MULTIPLIER)
                .roundToInt()
                .coerceIn(MIN_PERCENT, MAX_PERCENT)
        } else {
            0
        }
        prevWallMs = nowWall
        prevProcessCpuMs = nowCpu
        return pct to CpuTelemetrySource.PROCESS_CPU
    }

    private fun readProcStatSample(): ProcStatSample? {
        return try {
            if (!procStatFile.canRead()) {
                procStatDenied = true
                return null
            }
            val firstLine = procStatFile.bufferedReader().use { it.readLine() } ?: return null
            parseProcStatCpuLine(firstLine)
        } catch (_: SecurityException) {
            procStatDenied = true
            null
        } catch (_: Throwable) {
            procStatDenied = true
            null
        }
    }

    private fun readSysfsCoreFreqs(): List<CoreFreqReading> {
        val bounds = cachedMaxMinFreqs ?: loadCoreFreqBounds().also { cachedMaxMinFreqs = it }
        if (bounds.isEmpty()) return emptyList()
        return bounds.entries.mapNotNull { (cpuName, minMax) ->
            val curFile = File(cpuSysfsRoot, "$cpuName/cpufreq/scaling_cur_freq")
            val cur = readLongFile(curFile) ?: return@mapNotNull null
            CoreFreqReading(
                curKhz = cur,
                minKhz = minMax.first,
                maxKhz = minMax.second
            )
        }
    }

    private fun loadCoreFreqBounds(): Map<String, Pair<Long, Long>> {
        val dirs = cpuSysfsRoot.listFiles { file ->
            file.isDirectory && CPU_DIR_REGEX.matches(file.name)
        } ?: return emptyMap()
        return buildMap {
            for (dir in dirs) {
                val maxFreq = readLongFile(File(dir, "cpufreq/cpuinfo_max_freq")) ?: continue
                if (maxFreq <= 0L) continue
                val minFreq = readLongFile(File(dir, "cpufreq/cpuinfo_min_freq")) ?: 0L
                put(dir.name, minFreq to maxFreq)
            }
        }
    }

    private fun readLongFile(file: File): Long? {
        return runCatching {
            if (!file.canRead()) return null
            file.readText().trim().toLongOrNull()
        }.getOrNull()
    }

    private companion object {
        val CPU_DIR_REGEX = Regex("^cpu\\d+$")
    }
}
