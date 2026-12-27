package com.m1racle.reader.ui.material

import com.m1racle.reader.testing.ProductionSource
import androidx.compose.ui.unit.dp
import com.m1racle.reader.data.settings.GlassMode
import org.junit.Assert.*
import org.junit.Test

class GlassOpticalPolicyTest {
    @Test
    fun `production uses soft glass authority`() {
        // User requested promotion of the settings liquid material on 2026-09-25.
        val expectedLight = mapOf(
            GlassMaterialRole.ProgressiveChrome to 0.24f,
            GlassMaterialRole.Control to 0.62f,
            GlassMaterialRole.SelectionLens to 0.06f,
            GlassMaterialRole.DockLens to .08f,
            GlassMaterialRole.Menu to 0.72f,
            GlassMaterialRole.ExpandedMenu to 0.80f,
            GlassMaterialRole.SettingsCard to 0.82f,
            GlassMaterialRole.Dialog to 0.97f,
        )
        for ((role, alpha) in expectedLight) {
            val spec = GlassMaterialEngine.resolve(role, GlassEnvironment.READER_LIGHT)
            assertEquals("production light $role", alpha, spec.surfaceColor.alpha, 0.004f)
        }
        // Shared liquid role colors also apply in dark mode.
        val expectedDark = mapOf(
            GlassMaterialRole.ProgressiveChrome to 0.52f,
            GlassMaterialRole.Control to 0.56f,
            GlassMaterialRole.SelectionLens to 0.06f,
            GlassMaterialRole.DockLens to .18f,
            GlassMaterialRole.Menu to 0.78f,
            GlassMaterialRole.ExpandedMenu to 0.84f,
            GlassMaterialRole.SettingsCard to 0.84f,
            GlassMaterialRole.Dialog to 0.97f,
        )
        for ((role, alpha) in expectedDark) {
            val spec = GlassMaterialEngine.resolve(role, GlassEnvironment.READER_DARK)
            assertEquals("production dark $role", alpha, spec.surfaceColor.alpha, 0.004f)
        }
        // Controls and readable panels retain distinct liquid blur radii.
        for (role in listOf(
            GlassMaterialRole.Control,
            GlassMaterialRole.SelectionLens,
            GlassMaterialRole.DockLens,
            GlassMaterialRole.Menu,
            GlassMaterialRole.ExpandedMenu,
            GlassMaterialRole.SettingsCard,
        )) {
            assertEquals("production blur $role", when (role) {
                GlassMaterialRole.Menu -> 20.dp
                GlassMaterialRole.DockLens -> 5.dp
                GlassMaterialRole.ExpandedMenu -> 22.dp
                GlassMaterialRole.SettingsCard -> 14.dp
                GlassMaterialRole.SelectionLens -> 0.dp
                else -> 16.dp
            },
                GlassMaterialEngine.resolve(role, GlassEnvironment.READER_LIGHT).blur)
        }
    }

    @Test
    fun `renderer selects capability before resolving and measures its optical effects`() {
        val material = ProductionSource.text("com/m1racle/reader/ui/material/GlassMaterial.kt")
        val modifier = material.substring(material.indexOf("fun Modifier.glassMaterial("))
        assertTrue(modifier.indexOf("GlassCapabilityProbe.forSurface(") <
            modifier.indexOf("GlassMaterialEngine.resolve("))
        assertTrue(modifier.contains("sampleBackdrop = sampleBackdrop"))
        assertTrue(modifier.contains("supportsLens = supportsGlassLens(shape)"))
        assertTrue(modifier.contains("glassOpticalScale(shortEdge.toDp().value, referenceDp)"))
        assertTrue(modifier.contains("size.width * size.height <= dispersionLimit"))
        val progressRead = modifier.indexOf("val progress = if (opticsChange)")
        assertTrue("changing optics must subscribe before the first measurement",
            progressRead >= 0 && progressRead < modifier.indexOf("if (!size.isSpecified"))
        val gradient = ProductionSource.text("com/m1racle/reader/ui/viewer/ReaderGradient.kt")
        assertTrue(gradient.contains("GlassCapability.SOLID_FALLBACK) Modifier"))
        assertTrue(gradient.contains("if (spec.vibrancy) vibrancy()"))
    }

    @Test
    fun `window and unsupported shape select capability before resolving recipe`() {
        for (device in GlassCapability.entries) {
            assertEquals(GlassCapability.SOLID_FALLBACK,
                GlassCapabilityProbe.forSurface(device, false, true, true))
            assertEquals(GlassCapability.SOLID_FALLBACK,
                GlassCapabilityProbe.forSurface(device, true, false, true))
        }
        assertEquals(GlassCapability.BLUR_ONLY, GlassCapabilityProbe.forSurface(
            GlassCapability.FULL_OPTICAL, true, true, false))
        assertEquals(GlassCapability.FULL_OPTICAL, GlassCapabilityProbe.forSurface(
            GlassCapability.FULL_OPTICAL, true, true, true))
        assertEquals(GlassCapability.BLUR_ONLY, GlassCapabilityProbe.forSurface(
            GlassCapability.BLUR_ONLY, true, true, true))
    }

    @Test
    fun `unavailable sampling isolates text instead of reusing optical tint`() {
        for (role in GlassMaterialRole.entries) for (env in GlassEnvironment.entries) {
            val optical = GlassMaterialEngine.resolve(role, env)
            val plate = GlassMaterialEngine.resolve(role, env, GlassCapability.SOLID_FALLBACK)
            assertEquals(GlassOpticalFamily.FALLBACK, plate.family)
            assertTrue("$role/$env must isolate text without blur", plate.surfaceColor.alpha >= .96f)
            assertTrue(plate.surfaceColor.alpha >= optical.surfaceColor.alpha)
            assertEquals(0.dp, plate.blur)
            assertFalse(plate.lensEnabled)
            assertEquals(0.dp, plate.lensHeight)
            assertEquals(0.dp, plate.lensAmount)
            assertFalse(plate.vibrancy)
            assertFalse(plate.depthEffect)
            assertFalse(plate.chromaticAberration)
            assertEquals(1f, plate.foreground.contentAlpha, 0f)
        }
    }

    @Test
    fun `families preserve role semantics across both environments and themes`() {
        val expected = mapOf(
            GlassMaterialRole.ProgressiveChrome to GlassOpticalFamily.CONTENT,
            GlassMaterialRole.Control to GlassOpticalFamily.INTERACTIVE,
            GlassMaterialRole.SelectionLens to GlassOpticalFamily.CONTENT,
            GlassMaterialRole.DockLens to GlassOpticalFamily.CONTENT,
            GlassMaterialRole.Menu to GlassOpticalFamily.CONTENT,
            GlassMaterialRole.ExpandedMenu to GlassOpticalFamily.CONTENT,
            GlassMaterialRole.SettingsCard to GlassOpticalFamily.CONTENT,
            GlassMaterialRole.Dialog to GlassOpticalFamily.PANEL,
            GlassMaterialRole.Dock to GlassOpticalFamily.CONTENT,
        )
        for ((role, family) in expected) for (env in GlassEnvironment.entries) {
            val full = GlassMaterialEngine.resolve(role, env)
            val blur = GlassMaterialEngine.resolve(role, env, GlassCapability.BLUR_ONLY)
            assertEquals(family, full.family)
            assertEquals(family, blur.family)
            assertEquals(full.blur, blur.blur)
            assertEquals(full.surfaceColor, blur.surfaceColor)
            assertFalse(blur.lensEnabled)
            assertEquals(0.dp, blur.lensAmount)
            assertEquals(false,
                full.chromaticAberration)
            assertEquals(1f, full.foreground.contentAlpha, 0f)
            if (family == GlassOpticalFamily.PANEL) assertFalse(full.lensEnabled)
        }
    }

    @Test
    fun `platform and saved display mode use the strongest supported tier`() {
        fun detect(sdk: Int, lowRam: Boolean = false, powerSave: Boolean = false, mode: GlassMode = GlassMode.Auto) =
            GlassCapabilityProbe.detect(sdk, lowRam, powerSave, mode)

        assertEquals(GlassCapability.SOLID_FALLBACK, detect(30))
        assertEquals(GlassCapability.BLUR_ONLY, detect(31))
        assertEquals(GlassCapability.BLUR_ONLY, detect(32))
        assertEquals(GlassCapability.FULL_OPTICAL, detect(33))
        assertEquals(GlassCapability.BLUR_ONLY, detect(36, lowRam = true))
        assertEquals(GlassCapability.BLUR_ONLY, detect(36, powerSave = true))
        assertEquals(GlassCapability.BLUR_ONLY, detect(36, mode = GlassMode.BlurOnly))
        assertEquals(GlassCapability.FULL_OPTICAL, detect(36, mode = GlassMode.ReducedTransparency))
        assertEquals(GlassCapability.SOLID_FALLBACK, detect(36, mode = GlassMode.Off))

        val reduced = GlassMaterialEngine.resolve(GlassMaterialRole.Menu, GlassEnvironment.READER_LIGHT,
            mode = GlassMode.ReducedTransparency)
        assertEquals(0.94f, reduced.surfaceColor.alpha, 0.004f)
        assertTrue(reduced.lensEnabled)
        assertFalse(reduced.chromaticAberration)
        for (role in GlassMaterialRole.entries) {
            val off = GlassMaterialEngine.resolve(role, GlassEnvironment.READER_DARK, mode = GlassMode.Off)
            assertEquals(GlassCapability.SOLID_FALLBACK, off.capability)
            assertEquals(1f, off.surfaceColor.alpha, 0f)
            assertEquals(0.dp, off.blur)
            assertFalse(off.lensEnabled)
        }
        assertEquals(GlassMode.Auto, GlassMode.fromStorage(null))
        assertEquals(GlassMode.Auto, GlassMode.fromStorage("unknown-mode"))
        GlassMode.entries.forEach { assertEquals(it, GlassMode.fromStorage(it.name)) }
    }
}
