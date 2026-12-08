package com.movtery.zalithlauncher.utils.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GpuDetectorTest {
    @Test
    fun detectsMaliMidgardArchitecture() {
        val info = parseGpuInfo("ARM", "Mali-T880", "OpenGL ES 3.2 v1.r28p0")
        assertEquals(GpuVendor.MALI, info.vendor)
        assertTrue(info.isMali)
        assertFalse(info.isAdreno)
        assertEquals(MaliArchitecture.MIDGARD, info.maliArchitecture)
        assertEquals(880, info.maliModelNumber)
    }

    @Test
    fun detectsMaliBifrostArchitecture() {
        val info = parseGpuInfo("ARM", "Mali-G76 MC4", "OpenGL ES 3.2 v1.r32p1")
        assertEquals(GpuVendor.MALI, info.vendor)
        assertEquals(MaliArchitecture.BIFROST, info.maliArchitecture)
        assertEquals(76, info.maliModelNumber)
    }

    @Test
    fun detectsMaliValhallArchitecture() {
        val g78 = parseGpuInfo("ARM", "Mali-G78")
        val g610 = parseGpuInfo("ARM", "Mali-G610 MC6")
        assertEquals(MaliArchitecture.VALHALL, g78.maliArchitecture)
        assertEquals(MaliArchitecture.VALHALL, g610.maliArchitecture)
    }

    @Test
    fun detectsMaliFifthGenAndImmortalis() {
        val immortalis = parseGpuInfo("ARM", "Immortalis-G715 MC11")
        val g925 = parseGpuInfo("ARM", "Immortalis-G925 MC12")
        val g720 = parseGpuInfo("ARM", "Mali-G720-Immortalis MC12")
        assertEquals(GpuVendor.MALI, immortalis.vendor)
        assertEquals(MaliArchitecture.FIFTH_GEN, immortalis.maliArchitecture)
        assertEquals(MaliArchitecture.FIFTH_GEN, g925.maliArchitecture)
        assertEquals(MaliArchitecture.FIFTH_GEN, g720.maliArchitecture)
    }

    @Test
    fun detectsAdrenoAndOtherVendors() {
        val adreno = parseGpuInfo("Qualcomm", "Adreno (TM) 740")
        val xclipse = parseGpuInfo("Samsung", "Samsung Xclipse 940")
        val powervr = parseGpuInfo("Imagination Technologies", "PowerVR Rogue GE8320")
        assertEquals(GpuVendor.ADRENO, adreno.vendor)
        assertTrue(adreno.isAdreno)
        assertEquals(GpuVendor.XCLIPSE, xclipse.vendor)
        assertEquals(GpuVendor.POWERVR, powervr.vendor)
    }
}
