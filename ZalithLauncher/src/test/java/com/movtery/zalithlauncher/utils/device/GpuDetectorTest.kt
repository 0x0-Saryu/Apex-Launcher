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
    fun detectsPanvkAndFifthGenG1VariantsAndGenerations() {
        val g1Ultra = parseGpuInfo("ARM", "Mali-G1-Ultra", hasMaliDeviceNode = true)
        assertEquals(GpuVendor.MALI, g1Ultra.vendor)
        assertEquals(1, g1Ultra.maliModelNumber)
        assertEquals(MaliArchitecture.FIFTH_GEN, g1Ultra.maliArchitecture)
        assertEquals(MaliGeneration.FIFTH_GEN, g1Ultra.maliGeneration)
        assertTrue(g1Ultra.supportsPanvk)

        val panvkBifrost = parseGpuInfo("Mesa", "PanVK-G76 MC4", hasMaliDeviceNode = true)
        assertEquals(GpuVendor.MALI, panvkBifrost.vendor)
        assertEquals(MaliArchitecture.BIFROST, panvkBifrost.maliArchitecture)
        assertEquals(MaliGeneration.BIFROST, panvkBifrost.maliGeneration)
        assertTrue(panvkBifrost.maliGeneration.requiresExperimentalPanvkFlag)

        val valhallJm = parseGpuInfo("ARM", "Mali-G57 MC2")
        assertEquals(MaliGeneration.VALHALL_JM, valhallJm.maliGeneration)
        assertTrue(valhallJm.supportsPanvk)

        val valhallCsf = parseGpuInfo("ARM", "Mali-G610 MC6")
        assertEquals(MaliGeneration.VALHALL_CSF, valhallCsf.maliGeneration)
        assertFalse(valhallCsf.maliGeneration.requiresExperimentalPanvkFlag)

        val midgardV4 = parseGpuInfo("ARM", "Mali-T720")
        assertEquals(MaliGeneration.MIDGARD_V4, midgardV4.maliGeneration)
        assertFalse(midgardV4.supportsPanvk)
        assertFalse(midgardV4.maliGeneration.supportsPanfrostGl3)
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

    @Test
    fun parsesSpaceSeparatedMaliAndAngleStrings() {
        val spaceMali = parseGpuInfo("ARM", "Mali G78 MC14")
        assertEquals(GpuVendor.MALI, spaceMali.vendor)
        assertEquals(MaliArchitecture.VALHALL, spaceMali.maliArchitecture)
        assertEquals(78, spaceMali.maliModelNumber)

        val angleImmortalis = parseGpuInfo("Google Inc. (ARM)", "ANGLE (ARM, Immortalis-G720 MC12, OpenGL ES 3.2)")
        assertEquals(GpuVendor.MALI, angleImmortalis.vendor)
        assertEquals(MaliArchitecture.FIFTH_GEN, angleImmortalis.maliArchitecture)
        assertEquals(720, angleImmortalis.maliModelNumber)
    }
}
