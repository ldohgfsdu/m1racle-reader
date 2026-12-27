package com.m1racle.reader.ui.material

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class LiquidGlassStyleTest {
    @Test
    fun `visible dock uses its own press refraction before capture`() {
        for (dark in listOf(false, true)) {
            val env = GlassEnvironment.app(dark)
            val dock = GlassMaterialEngine.resolve(GlassMaterialRole.Dock, env)
            val held = GlassMaterialEngine.resolve(GlassMaterialRole.Dock, env,
                interaction = GlassInteractionState.PRESSED)
            assertEquals(dock.surfaceColor, held.surfaceColor)
            assertEquals(dock.blur, held.blur)
            assertEquals(16.dp, dock.lensHeight)
            assertEquals(32.dp, dock.lensAmount)
            assertEquals(16.dp, held.lensHeight)
            assertEquals(32.dp, held.lensAmount)
            assertTrue(held.depthEffect)
            assertFalse(held.chromaticAberration)
            assertFalse(dock.libraryHighlight)
            assertEquals(Color.White.copy(alpha = if (dark) .78f else .96f), dock.highlightColor)
            assertEquals(Color.White, held.highlightColor)
            assertTrue(dock.vibrancy)
            assertFalse(GlassMaterialEngine.resolve(GlassMaterialRole.SelectionLens, env).vibrancy)
            assertFalse(GlassMaterialRole.entries.any { it.name == "DockLensContent" })
        }
    }

    @Test
    fun `dock optics use their own blur and rim while preserving pdf control transmission`() {
        for (dark in listOf(false, true)) {
            val env = GlassEnvironment.app(dark)
            val dock = GlassMaterialEngine.resolve(GlassMaterialRole.Dock, env)
            val selection = GlassMaterialEngine.resolve(GlassMaterialRole.SelectionLens, env)
            val control = GlassMaterialEngine.resolve(GlassMaterialRole.Control, env)
            val capsule = GlassMaterialEngine.resolve(GlassMaterialRole.Capsule, env)
            assertEquals(5.dp, dock.blur)
            assertEquals(Color(if (dark) 0xFF000000 else 0xFFF5F5F5).copy(alpha = if (dark) .30f else .42f), dock.surfaceColor)
            assertEquals(16.dp, dock.lensHeight)
            assertEquals(32.dp, dock.lensAmount)
            assertEquals(Color.White.copy(alpha = if (dark) .78f else .96f), dock.highlightColor)
            assertEquals(0.5.dp, dock.highlightWidth)
            assertEquals(12.dp, dock.shadow)
            assertEquals(0.10f, dock.shadowColor.alpha, 0.004f)
            assertFalse(dock.libraryShadow)
            assertEquals(control.vibrancy, dock.vibrancy)
            assertEquals(0.dp, selection.blur)
            assertEquals(16.dp, control.blur)
            assertEquals(control.blur, capsule.blur)
            assertEquals(control.surfaceColor, capsule.surfaceColor)
            assertEquals(if (dark) 0.56f else 0.62f, control.surfaceColor.alpha, 1f / 255f)
            for (state in GlassInteractionState.entries) {
                assertEquals(dock.blur, GlassMaterialEngine.resolve(
                    GlassMaterialRole.Dock, env, interaction = state).blur)
                assertEquals(0.dp, GlassMaterialEngine.resolve(
                    GlassMaterialRole.SelectionLens, env, interaction = state).blur)
            }
        }
    }

    @Test
    fun `pdf capsule shares control optics without becoming a selection lens`() {
        for (env in GlassEnvironment.entries) {
            for (state in GlassInteractionState.entries) {
                val capsule = GlassMaterialEngine.resolve(GlassMaterialRole.Capsule, env,
                    interaction = state)
                val control = GlassMaterialEngine.resolve(GlassMaterialRole.Control, env,
                    interaction = state)
                assertEquals(control.blur, capsule.blur)
                assertEquals(control.surfaceColor, capsule.surfaceColor)
                assertEquals(control.lensHeight, capsule.lensHeight)
                assertEquals(control.lensAmount, capsule.lensAmount)
                assertEquals(control.highlightColor, capsule.highlightColor)
                assertEquals(control.shadow, capsule.shadow)
                assertEquals(0.dp, capsule.innerShadow)
                assertEquals(control.innerShadow, capsule.innerShadow)
                assertFalse(capsule.chromaticAberration)
                assertTrue(capsule.highlightColor.alpha > 0f)
                assertTrue(capsule.lensAmount > 0.dp)
            }
        }
    }

    @Test
    fun `selection is quiet at rest and becomes a clear optical lens during press or drag`() {
        for (dark in listOf(false, true)) {
            val env = GlassEnvironment.app(dark)
            val idle = GlassMaterialEngine.resolve(GlassMaterialRole.SelectionLens, env)
            assertEquals(0.06f, idle.surfaceColor.alpha, 0.004f)
            assertEquals(0.dp, idle.blur)
            assertEquals(2.dp, idle.lensHeight)
            assertEquals(4.dp, idle.lensAmount)
            assertTrue(idle.depthEffect)
            assertFalse(idle.chromaticAberration)
            assertEquals(0.dp, idle.shadow)
            assertEquals(0f, idle.highlightColor.alpha, 0f)
            for (state in listOf(GlassInteractionState.PRESSED, GlassInteractionState.DRAGGING)) {
                val pressed = GlassMaterialEngine.resolve(GlassMaterialRole.SelectionLens, env,
                    interaction = state)
                assertEquals(0f, pressed.surfaceColor.alpha, 0f)
                assertEquals(4.dp, pressed.lensHeight)
                assertEquals(6.dp, pressed.lensAmount)
                assertEquals(Color.White.copy(alpha = .48f), pressed.highlightColor)
                assertEquals(3.dp, pressed.innerShadow)
                assertEquals(1f, pressed.scale, 0f) // pickup has one owner in GlassDock
                for (capability in listOf(GlassCapability.BLUR_ONLY, GlassCapability.SOLID_FALLBACK)) {
                    val limited = GlassMaterialEngine.resolve(GlassMaterialRole.SelectionLens, env,
                        capability, state)
                    assertFalse(limited.lensEnabled)
                    assertFalse(limited.chromaticAberration)
                    assertEquals(0.dp, limited.lensAmount)
                    assertEquals(1f, limited.foreground.contentAlpha, 0f)
                }
            }
        }
    }
    @Test
    fun `dock pickup has a shallow optical rim without changing compact segmented lenses`() {
        for (dark in listOf(false, true)) {
            val env = GlassEnvironment.app(dark)
            val idle = GlassMaterialEngine.resolve(GlassMaterialRole.DockLens, env)
            assertEquals(5.dp, idle.blur)
            assertEquals(0.dp, idle.lensHeight)
            assertEquals(Color.White.copy(alpha = 0f), idle.highlightColor)
            val held = GlassMaterialEngine.resolve(GlassMaterialRole.DockLens, env,
                interaction = GlassInteractionState.PRESSED)
            assertEquals(5.dp, held.lensHeight)
            assertEquals(3.dp, held.lensAmount)
            assertEquals(0.dp, held.innerShadow)
            assertTrue(held.depthEffect)
            assertEquals(idle.surfaceColor.alpha, held.surfaceColor.alpha, 0f)
            assertFalse(held.vibrancy)
            assertFalse(held.chromaticAberration)
        }
    }

    @Test
    fun `dock avoids dispersion even with refraction support`() {
        for (dark in listOf(false, true)) {
            val env = GlassEnvironment.app(dark)
            for (state in listOf(GlassInteractionState.PRESSED, GlassInteractionState.DRAGGING)) {
                val lens = GlassMaterialEngine.resolve(GlassMaterialRole.DockLens, env, interaction = state)
                assertFalse(lens.chromaticAberration)
            }
            val limited = GlassMaterialEngine.resolve(GlassMaterialRole.DockLens, env,
                GlassCapability.BLUR_ONLY, GlassInteractionState.PRESSED)
            assertFalse(limited.chromaticAberration)
            assertEquals(0.dp, limited.lensAmount)
        }
    }

    @Test
    fun `production liquid controls and panels retain distinct optical roles in both themes`() {
        for (dark in listOf(false, true)) {
            val control = liquidGlassStyle(GlassMaterialRole.Control, dark)
            val panel = liquidGlassStyle(GlassMaterialRole.ExpandedMenu, dark)
            assertEquals(16.dp, control.blur)
            assertEquals(4.dp, control.lensHeight)
            assertEquals(3.dp, control.lensAmount)
            assertEquals(22.dp, panel.blur)
            assertEquals(4.dp, panel.lensHeight)
            assertEquals(2.dp, panel.lensAmount)
            assertTrue(panel.tint.alpha > control.tint.alpha)
            assertEquals(if (dark) 0.84f else 0.80f, panel.tint.alpha, 1f / 255f)
            assertTrue(control.shadowAlpha > 0f)
            assertTrue(panel.shadowAlpha > 0f)
        }
        val light = liquidGlassStyle(GlassMaterialRole.Control, false)
        val dark = liquidGlassStyle(GlassMaterialRole.Control, true)
        assertNotEquals(light.tint, dark.tint)
        assertEquals(light.blur, dark.blur)
        assertEquals(light.lensAmount, dark.lensAmount)
        assertEquals(light, liquidGlassStyle(GlassMaterialRole.Control, false))
    }

    @Test
    fun `measured controls keep the same proportion of rim at common sizes`() {
        val height = liquidGlassStyle(GlassMaterialRole.Control, false).lensHeight.value
        val referenceRatio = height / 56f
        for (size in listOf(32f, 56f, 72f)) {
            val ratio = height * glassOpticalScale(size) / size
            assertEquals(referenceRatio, ratio, referenceRatio * 0.05f + 1e-6f)
        }
        assertEquals(0.6f, glassOpticalScale(16f), 0f)
        assertEquals(1.8f, glassOpticalScale(220f), 0f)
        assertEquals(1f, glassOpticalScale(48f, 48f), 0f)
    }

}
