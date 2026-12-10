package com.movtery.zalithlauncher.utils.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SystemTelemetryTest {
    @Test
    fun `parseProcStatCpuLine parses valid aggregate cpu line`() {
        val sample = parseProcStatCpuLine("cpu  1000 100 500 8000 200 100 100 0 0 0")
        assertEquals(ProcStatSample(activeJiffies = 1800L, totalJiffies = 10000L), sample)
    }

    @Test
    fun `parseProcStatCpuLine returns null for malformed lines`() {
        assertNull(parseProcStatCpuLine(""))
        assertNull(parseProcStatCpuLine("cpu0 10 20 30 40"))
        assertNull(parseProcStatCpuLine("cpu bad data"))
    }

    @Test
    fun `computeProcStatCpuPercent calculates bounded utilization delta`() {
        val prev = ProcStatSample(activeJiffies = 1000L, totalJiffies = 10000L)
        val cur = ProcStatSample(activeJiffies = 1500L, totalJiffies = 11000L)
        assertEquals(50, computeProcStatCpuPercent(prev, cur))
        assertNull(computeProcStatCpuPercent(cur, prev))
        assertNull(computeProcStatCpuPercent(prev, prev))
    }

    @Test
    fun `computeSysfsFreqCpuPercent handles heterogeneous big LITTLE cores`() {
        val cores = listOf(
            CoreFreqReading(curKhz = 500_000L, minKhz = 500_000L, maxKhz = 2_000_000L),
            CoreFreqReading(curKhz = 2_000_000L, minKhz = 500_000L, maxKhz = 2_000_000L)
        )
        assertEquals(50, computeSysfsFreqCpuPercent(cores))
        assertNull(computeSysfsFreqCpuPercent(emptyList()))
        assertNull(computeSysfsFreqCpuPercent(listOf(CoreFreqReading(0L, 0L, 0L))))
    }

    @Test
    fun `snapshot ram ratios compute free and used proportions safely`() {
        val snapshot = SystemTelemetrySnapshot(
            freeRamBytes = 2_000L,
            totalRamBytes = 8_000L,
            isLowMemory = false,
            cpuUsagePercent = 35,
            cpuSource = CpuTelemetrySource.CPU_FREQUENCY,
            coreCount = 8
        )
        assertEquals(6_000L, snapshot.usedRamBytes)
        assertEquals(0.25f, snapshot.freeRamRatio, 0.001f)
        assertEquals(0.75f, snapshot.usedRamRatio, 0.001f)
    }
}
