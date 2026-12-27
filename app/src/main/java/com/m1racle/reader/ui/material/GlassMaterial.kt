package com.m1racle.reader.ui.material

import com.m1racle.reader.design.RadixColors
import com.m1racle.reader.ui.theme.ReaderUiHairlinePx
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpFloat
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow as LibraryShadow
import com.m1racle.reader.data.settings.GlassMode

/**
 * Semantic material roles. Components own geometry; the engine owns every
 * visual material parameter (tint, alpha, blur, lens, highlight and shadow).
 */
enum class GlassMaterialRole {
    Control,
    Dock,
    Capsule,
    /** Compact selected lens over segmented labels. */
    SelectionLens,
    /** Navigation pickup with an independent rim and a captured rail surface. */
    DockLens,
    Menu,
    ExpandedMenu,
    SettingsCard,
    ProgressiveChrome,
    Dialog,
}

internal enum class DockLensLayer { Page, Rail }

internal enum class GlassBackdropLayer {
    Root,
    RootAndMenu,
}

/** Rendering activity used to keep idle material resources stable. */
internal enum class GlassRenderState {
    IDLE,
    INTERACTION,
}

/** Fully resolved, theme-aware recipe consumed by both Backdrop and plate paths. */
@Immutable
class GlassMaterialSpec internal constructor(
    val family: GlassOpticalFamily,
    val surfaceColor: Color,
    val blur: Dp,
    val lensEnabled: Boolean,
    val lensHeight: Dp,
    val lensAmount: Dp,
    val shadow: Dp,
    val shadowColor: Color,
    val highlightWidth: Dp,
    val highlightColor: Color,
    val contentDividerAlpha: Float,
    val contentMutedAlpha: Float,
    val foreground: GlassForegroundPolicy,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val depthEffect: Boolean,
    val scale: Float,
    val contentPressedOverlayAlpha: Float,
    val vibrancy: Boolean,
    val chromaticAberration: Boolean,
    /** Press-only rim drawn with the library's unmodified Highlight.Default. */
    val libraryHighlight: Boolean,
    /** Drop shadow drawn with the library's default Shadow. */
    val libraryShadow: Boolean,
    val innerShadow: Dp,
    val environment: GlassEnvironment,
    val capability: GlassCapability,
    val interaction: GlassInteractionState,
    internal val renderState: GlassRenderState,
    internal val backdropLayer: GlassBackdropLayer,
    internal val exportsForSettingsCard: Boolean,
    /** QA 档 3: run vibrancy before colorControls so compression is the last color step. */
    val compressAfterVibrancy: Boolean = false,
)

@Immutable
private data class GlassRecipe(
    val family: GlassOpticalFamily,
    val lightTint: Color = RadixColors.Gray2,
    val lightShadowAlpha: Float = 0.10f,
    val darkShadowAlpha: Float = 0.46f,
    // Optical night plate. Neutral near-black.
    val darkTint: Color = RadixColors.GrayDark1,
    val lightBrightness: Float = 0f,
    val darkBrightness: Float = 0f,
    val lightContrast: Float = 1f,
    val darkContrast: Float = 1f,
    val compressAfterVibrancy: Boolean = false,
    val saturation: Float = 1f,
    val lightSurfaceAlpha: Float,
    val darkSurfaceAlpha: Float,
    val blur: Dp,
    val lensHeight: Dp,
    val lensAmount: Dp,
    val shadow: Dp,
    val highlightWidth: Dp,
    val lightHighlightAlpha: Float,
    val darkHighlightAlpha: Float,
    val contentDividerAlpha: Float = 0.06f,
    val lightContentMutedAlpha: Float = 0.58f,
    val darkContentMutedAlpha: Float = 0.75f,
    val depthEffect: Boolean,
    val pressedScale: Float = 1f,
    val vibrancy: Boolean = false,
    val chromaticAberration: Boolean = false,
    val libraryHighlight: Boolean = false,
    val libraryShadow: Boolean = false,
    val innerShadow: Dp = 0.dp,
    val pressedLensHeight: Dp? = null,
    val pressedLensAmount: Dp? = null,
    val pressedInnerShadow: Dp? = null,
    val pressedSurfaceAlpha: Float? = null,
    val pressedDarkTint: Color? = null,
    val pressedHighlightAlpha: Float? = null,
    /** Press boosts; production defaults. QA variant 2 overrides them. */
    val pressedSurfaceAlphaBoost: Float = 0.04f,
    val pressedHighlightAlphaBoost: Float = 0.10f,
    val lensEnabled: Boolean = false,
    val backdropLayer: GlassBackdropLayer = GlassBackdropLayer.Root,
    val exportsForSettingsCard: Boolean = false,
)

/**
 * The sole recipe registry for M1racleReader glass.
 *
 * Floating surfaces share the production liquid recipe. Settings cards sample
 * above their parent menu. Optical families share physical direction; roles
 * retain their own density and geometry-independent endpoints.
 * Dialogs use the same family but render as a soft plate because they live in
 * a separate platform window and cannot safely sample the app backdrop.
 */
object GlassMaterialEngine {
    // Press boosts (production +0.04 surface / +0.10 rim) live on GlassRecipe.
    private const val LightPressedContentOverlayAlpha = 0.04f
    private const val DarkPressedContentOverlayAlpha = 0.05f

    /** Shared physical response for material and material-content presses. */
    internal val PressSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMedium,
        visibilityThreshold = 0.001f,
    )

    // Surface defaults shared by the floating recipes below.
    private val regularFrost = GlassRecipe(
        family = GlassOpticalFamily.CONTENT,
        lightTint = RadixColors.Gray3,
        lightShadowAlpha = 0.14f,
        darkShadowAlpha = 0.28f,
        darkTint = RadixColors.Black,
        lightSurfaceAlpha = 0.62f,
        darkSurfaceAlpha = 0.58f,
        blur = 18.dp,
        lensHeight = 0.dp,
        lensAmount = 0.dp,
        shadow = 6.dp,
        highlightWidth = 0.dp,
        lightHighlightAlpha = 0f,
        darkHighlightAlpha = 0f,
        depthEffect = false,
        vibrancy = true,
        lensEnabled = false,
    )

    private fun liquidRecipe(role: GlassMaterialRole): GlassRecipe {
        val light = liquidGlassStyle(role, false)
        val dark = liquidGlassStyle(role, true)
        return regularFrost.copy(
            lightTint = light.tint.copy(alpha = 1f),
            darkTint = dark.tint.copy(alpha = 1f),
            lightSurfaceAlpha = light.tint.alpha,
            darkSurfaceAlpha = dark.tint.alpha,
            blur = light.blur,
            lensHeight = light.lensHeight,
            lensAmount = light.lensAmount,
            lensEnabled = light.lensAmount > 0.dp,
            shadow = light.shadow,
            lightShadowAlpha = light.shadowAlpha,
            darkShadowAlpha = dark.shadowAlpha,
            highlightWidth = light.highlightWidth,
            lightHighlightAlpha = light.highlightAlpha,
            darkHighlightAlpha = dark.highlightAlpha,
        )
    }

    private val fallbackPlate = GlassRecipe(
        family = GlassOpticalFamily.FALLBACK,
        // Dialogs live in a separate platform window, so their soft plate
        // cannot sample the reader backdrop. Keep a small amount of
        // translucency for the glass edge while making body copy beneath
        // the dialog visually unreadable.
        lightSurfaceAlpha = 0.97f,
        darkSurfaceAlpha = 0.97f,
        blur = 18.dp,
        lensHeight = regularFrost.lensHeight,
        lensAmount = regularFrost.lensAmount,
        shadow = 18.dp,
        highlightWidth = 0.5.dp,
        lightHighlightAlpha = 0.30f,
        darkHighlightAlpha = 0.38f,
        depthEffect = false,
        lensEnabled = false,
    )

    private val selectionLens = liquidRecipe(GlassMaterialRole.SelectionLens).copy(
        vibrancy = false,
        depthEffect = true,
        pressedScale = 1f,
        pressedLensHeight = 4.dp,
        pressedLensAmount = 6.dp,
        pressedSurfaceAlpha = 0f,
        pressedHighlightAlpha = 0.48f,
        pressedInnerShadow = 3.dp,
    )

    private val dockOptics = liquidRecipe(GlassMaterialRole.Dock).copy(
        depthEffect = true,
        chromaticAberration = false,
        pressedSurfaceAlphaBoost = 0f,
        pressedHighlightAlpha = 1f,
    )

    private val recipes = mapOf(
        GlassMaterialRole.Dock to dockOptics,
        GlassMaterialRole.Control to liquidRecipe(GlassMaterialRole.Control).copy(
            family = GlassOpticalFamily.INTERACTIVE,
            pressedScale = 1.085f,
            pressedSurfaceAlpha = 0.72f,
            pressedDarkTint = RadixColors.GrayDark5,
        ),
        GlassMaterialRole.Capsule to liquidRecipe(GlassMaterialRole.Capsule).copy(
            pressedScale = 1.075f,
            pressedSurfaceAlpha = 0.72f,
            pressedDarkTint = RadixColors.GrayDark5,
        ),
        GlassMaterialRole.SelectionLens to selectionLens,
        // The selection samples the already refracted rail. Refracting the full
        // page by another 32 dp here would duplicate edges under the labels.
        GlassMaterialRole.DockLens to liquidRecipe(GlassMaterialRole.DockLens).copy(
            blur = dockOptics.blur,
            lensEnabled = true,
            pressedLensHeight = 5.dp,
            pressedLensAmount = 3.dp,
            depthEffect = true,
            chromaticAberration = false,
            vibrancy = false,
            highlightWidth = 0.5.dp,
            pressedHighlightAlpha = 0.48f,
            pressedSurfaceAlphaBoost = 0f,
            lightShadowAlpha = .10f,
            darkShadowAlpha = .10f,
        ),
        GlassMaterialRole.Menu to liquidRecipe(GlassMaterialRole.Menu).copy(
            depthEffect = true,
            chromaticAberration = false,
            exportsForSettingsCard = true,
        ),
        GlassMaterialRole.ExpandedMenu to liquidRecipe(GlassMaterialRole.ExpandedMenu),
        GlassMaterialRole.SettingsCard to liquidRecipe(GlassMaterialRole.SettingsCard).copy(
            backdropLayer = GlassBackdropLayer.RootAndMenu,
        ),
        GlassMaterialRole.ProgressiveChrome to regularFrost.copy(
            lightSurfaceAlpha = 0.24f,
            darkSurfaceAlpha = 0.52f,
            blur = 24.dp,
            shadow = 0.dp,
            vibrancy = false,
        ),
        GlassMaterialRole.Dialog to fallbackPlate.copy(family = GlassOpticalFamily.PANEL),
    )

    fun rolesWithConsumers(): Set<GlassMaterialRole> = recipes.keys

    fun resolve(
        role: GlassMaterialRole,
        dark: Boolean,
        pressed: Boolean = false,
        interaction: Boolean = false,
        qa: QaGlassSelection = QaGlass.selection,
    ): GlassMaterialSpec = resolve(
        role = role,
        environment = GlassEnvironment.app(dark),
        capability = GlassCapability.FULL_OPTICAL,
        interaction = when {
            pressed -> GlassInteractionState.PRESSED
            interaction -> GlassInteractionState.EXPANDED
            else -> GlassInteractionState.IDLE
        },
        qa = qa,
    )

    fun resolve(
        role: GlassMaterialRole,
        environment: GlassEnvironment,
        capability: GlassCapability = GlassCapability.FULL_OPTICAL,
        interaction: GlassInteractionState = GlassInteractionState.IDLE,
        qa: QaGlassSelection = QaGlass.selection,
        mode: GlassMode = GlassMode.Auto,
    ): GlassMaterialSpec {
        val effectiveCapability = GlassCapabilityProbe.forMode(capability, mode)
        val baseRecipe = recipes.getValue(role)
        // PDF controls can sit over both a black scan and a white page. Keep
        // sampled luminance in the range where the reader palette is legible.
        val roleRecipe = if (
            (environment == GlassEnvironment.READER_LIGHT || environment == GlassEnvironment.READER_DARK) &&
            (role == GlassMaterialRole.Control || role == GlassMaterialRole.Capsule)
        ) {
            baseRecipe.copy(
                lightBrightness = 0.22f,
                lightContrast = 0.56f,
                darkBrightness = -0.26f,
                darkContrast = 0.44f,
                compressAfterVibrancy = true,
            )
        } else {
            baseRecipe
        }.withQaOverride(qaGlassOverride(role, qa))
        val recipe = if (effectiveCapability == GlassCapability.SOLID_FALLBACK &&
            roleRecipe.family != GlassOpticalFamily.FALLBACK
        ) {
            val plate = fallbackPlate
            roleRecipe.copy(
                family = GlassOpticalFamily.FALLBACK,
                lightTint = plate.lightTint,
                darkTint = plate.darkTint,
                lightSurfaceAlpha = plate.lightSurfaceAlpha,
                darkSurfaceAlpha = plate.darkSurfaceAlpha,
                highlightWidth = plate.highlightWidth,
                lightHighlightAlpha = plate.lightHighlightAlpha,
                darkHighlightAlpha = plate.darkHighlightAlpha,
                pressedSurfaceAlpha = null,
                pressedDarkTint = null,
            )
        } else {
            roleRecipe
        }
        val dark = environment.isDark
        val pressed = interaction == GlassInteractionState.PRESSED ||
            interaction == GlassInteractionState.DRAGGING
        val idleSurfaceAlpha = if (dark) recipe.darkSurfaceAlpha else recipe.lightSurfaceAlpha
        val interactionAlpha = if (pressed) {
            recipe.pressedSurfaceAlpha ?: (idleSurfaceAlpha + recipe.pressedSurfaceAlphaBoost)
        } else {
            idleSurfaceAlpha
        }
        val surfaceAlpha = when {
            mode == GlassMode.Off -> 1f
            mode == GlassMode.ReducedTransparency &&
                role != GlassMaterialRole.DockLens && role != GlassMaterialRole.SelectionLens ->
                interactionAlpha.coerceIn(0.94f, 0.98f)
            else -> interactionAlpha.coerceIn(0f, 0.98f)
        }
        val highlightBoost = if (pressed && recipe.highlightWidth > 0.dp) recipe.pressedHighlightAlphaBoost else 0f
        val highlightAlpha = if (pressed && recipe.pressedHighlightAlpha != null) recipe.pressedHighlightAlpha else (
            if (dark) recipe.darkHighlightAlpha else recipe.lightHighlightAlpha
            ) + highlightBoost
        val brightness = if (dark) recipe.darkBrightness else recipe.lightBrightness
        val muted = if (dark) recipe.darkContentMutedAlpha else recipe.lightContentMutedAlpha
        val lensOn = recipe.lensEnabled && effectiveCapability == GlassCapability.FULL_OPTICAL
        val blur = if (effectiveCapability == GlassCapability.SOLID_FALLBACK) 0.dp else recipe.blur
        return GlassMaterialSpec(
            family = recipe.family,
            surfaceColor = (if (dark) {
                if (pressed) recipe.pressedDarkTint ?: recipe.darkTint else recipe.darkTint
            } else recipe.lightTint).copy(
                alpha = surfaceAlpha,
            ),
            blur = blur,
            lensEnabled = lensOn,
            lensHeight = if (lensOn) {
                if (pressed) recipe.pressedLensHeight ?: recipe.lensHeight else recipe.lensHeight
            } else {
                0.dp
            },
            lensAmount = if (lensOn) {
                if (pressed) recipe.pressedLensAmount ?: recipe.lensAmount else recipe.lensAmount
            } else {
                0.dp
            },
            shadow = recipe.shadow,
            shadowColor = RadixColors.Black.copy(
                alpha = if (dark) recipe.darkShadowAlpha else recipe.lightShadowAlpha,
            ),
            highlightWidth = recipe.highlightWidth,
            highlightColor = RadixColors.White.copy(alpha = highlightAlpha.coerceIn(0f, 1f)),
            contentDividerAlpha = recipe.contentDividerAlpha,
            contentMutedAlpha = muted,
            foreground = GlassForegroundPolicy(
                contentAlpha = 1f,
                mutedAlpha = muted,
            ),
            brightness = brightness,
            contrast = if (dark) recipe.darkContrast else recipe.lightContrast,
            saturation = recipe.saturation,
            depthEffect = recipe.depthEffect && lensOn,
            scale = if (pressed) recipe.pressedScale else 1f,
            contentPressedOverlayAlpha = if (dark) {
                DarkPressedContentOverlayAlpha
            } else {
                LightPressedContentOverlayAlpha
            },
            vibrancy = recipe.vibrancy && effectiveCapability != GlassCapability.SOLID_FALLBACK,
            chromaticAberration = recipe.chromaticAberration && lensOn && !dark &&
                mode != GlassMode.ReducedTransparency,
            libraryHighlight = recipe.libraryHighlight && lensOn,
            libraryShadow = recipe.libraryShadow && lensOn,
            innerShadow = when {
                !lensOn -> 0.dp
                pressed -> recipe.pressedInnerShadow ?: recipe.innerShadow
                else -> recipe.innerShadow
            },
            environment = environment,
            capability = effectiveCapability,
            interaction = interaction,
            renderState = if (interaction == GlassInteractionState.IDLE ||
                interaction == GlassInteractionState.HOVER
            ) {
                GlassRenderState.IDLE
            } else {
                GlassRenderState.INTERACTION
            },
            backdropLayer = recipe.backdropLayer,
            exportsForSettingsCard = recipe.exportsForSettingsCard,
            compressAfterVibrancy = recipe.compressAfterVibrancy,
        )
    }
}

private fun GlassRecipe.withQaOverride(o: QaGlassOverride?): GlassRecipe = if (o == null) this else copy(
    lightTint = o.lightTint ?: lightTint,
    lightSurfaceAlpha = o.lightAlpha ?: lightSurfaceAlpha,
    darkTint = o.darkTint ?: darkTint,
    darkSurfaceAlpha = o.darkAlpha ?: darkSurfaceAlpha,
    blur = o.blur ?: blur,
    highlightWidth = o.highlightWidth ?: highlightWidth,
    lightHighlightAlpha = o.lightHighlightAlpha ?: lightHighlightAlpha,
    darkHighlightAlpha = o.darkHighlightAlpha ?: darkHighlightAlpha,
    shadow = o.shadow ?: shadow,
    lightShadowAlpha = o.lightShadowAlpha ?: lightShadowAlpha,
    darkShadowAlpha = o.darkShadowAlpha ?: darkShadowAlpha,
    pressedSurfaceAlpha = if (o.clearPressedTint) null else pressedSurfaceAlpha,
    pressedDarkTint = if (o.clearPressedTint) null else pressedDarkTint,
    pressedScale = o.pressedScale ?: pressedScale,
    pressedSurfaceAlphaBoost = o.pressedSurfaceAlphaBoost ?: pressedSurfaceAlphaBoost,
    pressedHighlightAlphaBoost = o.pressedHighlightAlphaBoost ?: pressedHighlightAlphaBoost,
    pressedHighlightAlpha = if (o.pressedHighlightAlphaBoost != null) null else pressedHighlightAlpha,
    lightBrightness = o.lightBrightness ?: lightBrightness,
    darkBrightness = o.darkBrightness ?: darkBrightness,
    lightContrast = o.lightContrast ?: lightContrast,
    darkContrast = o.darkContrast ?: darkContrast,
    lightContentMutedAlpha = o.mutedAlpha ?: lightContentMutedAlpha,
    darkContentMutedAlpha = o.mutedAlpha ?: darkContentMutedAlpha,
    compressAfterVibrancy = o.compressAfterVibrancy ?: compressAfterVibrancy,
)

/** Theme-aware secondary content alpha from the selected material recipe. */
@Composable
fun glassMutedContentAlpha(role: GlassMaterialRole): Float = GlassMaterialEngine.resolve(
    role = role,
    environment = LocalGlassEnvironment.current,
).contentMutedAlpha

/** Theme-aware restrained overlay used by rows inside a glass surface. */
@Composable
fun glassPressedContentOverlayAlpha(role: GlassMaterialRole): Float =
    GlassMaterialEngine.resolve(
        role = role,
        environment = LocalGlassEnvironment.current,
    ).contentPressedOverlayAlpha

/** Root content capture plus the exported menu material used by stacked cards. */
@Immutable
data class GlassBackdropHost(
    val root: LayerBackdrop,
    val menuExport: LayerBackdrop,
)

val LocalGlassBackdropHost = staticCompositionLocalOf<GlassBackdropHost?> { null }

/**
 * The only rendering entry for glass surfaces.
 *
 * [sampleBackdrop] must be false in Popup/Dialog windows and for surfaces
 * inside their own captured layer; those cases use the same resolved recipe
 * as a translucent plate with the same highlight and shadow.
 */
@Composable
internal fun Modifier.glassMaterial(
    role: GlassMaterialRole,
    shape: Shape,
    sampleBackdrop: Boolean = true,
    pressed: Boolean = false,
    interaction: Boolean = false,
    sourceBackdrop: Backdrop? = null,
    exportBackdrop: LayerBackdrop? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    interactionProgress: State<Float>? = null,
    expandedRole: GlassMaterialRole? = null,
    foregroundBackdrop: Backdrop? = null,
    dockLensLayer: DockLensLayer? = null,
): Modifier {
    val environment = LocalGlassEnvironment.current
    val mode = LocalGlassMode.current
    val host = LocalGlassBackdropHost.current
    val capability = GlassCapabilityProbe.forSurface(
        device = LocalGlassCapability.current,
        sampleBackdrop = sampleBackdrop,
        hasBackdrop = host != null,
        supportsLens = supportsGlassLens(shape),
    )
    val interactionState = if (interaction) {
        GlassInteractionState.EXPANDED
    } else {
        GlassInteractionState.IDLE
    }
    // Stable endpoint specs prevent unrelated parent recompositions from
    // replacing the renderer's effect lambdas and invalidating its draw cache.
    // QA glass selection is a key so a QA switch re-resolves live; constant elsewhere.
    val qa = QaGlass.selection
    val idleSpec = remember(role, environment, capability, interactionState, qa, mode) {
        GlassMaterialEngine.resolve(
            role = role,
            environment = environment,
            capability = capability,
            interaction = interactionState,
            qa = qa,
            mode = mode,
        )
    }
    val pressedSpec = remember(role, expandedRole, environment, capability, qa, mode) {
        GlassMaterialEngine.resolve(
            role = expandedRole ?: role,
            environment = environment,
            capability = capability,
            interaction = if (expandedRole == null) GlassInteractionState.PRESSED else GlassInteractionState.EXPANDED,
            qa = qa,
            mode = mode,
        )
    }
    val floatingControl = role == GlassMaterialRole.Control || role == GlassMaterialRole.Capsule
    val pressProgress = interactionProgress ?: animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = when {
            // QA variant 2: 120ms decelerate in, spring 0.7 / 500 out.
            floatingControl && qa.coolapk -> if (pressed) {
                tween(QaCoolapk.PressInMillis, easing = LinearOutSlowInEasing)
            } else {
                spring(QaCoolapk.ReleaseDampingRatio, QaCoolapk.ReleaseStiffness, .001f)
            }
            // Match the dock pickup spring: refraction and rim must settle with
            // the silhouette rather than fading out before its elastic rebound.
            role == GlassMaterialRole.SelectionLens || role == GlassMaterialRole.DockLens ->
                spring(.55f, 450f, visibilityThreshold = .001f)
            floatingControl -> spring(dampingRatio = .55f, stiffness = 450f, visibilityThreshold = .001f)
            else -> GlassMaterialEngine.PressSpring
        },
        label = "glassMaterialPress",
    )
    val moving = remember(pressProgress) { derivedStateOf { kotlin.math.abs(pressProgress.value) > 0.001f } }
    val pressLayerActive = idleSpec.scale != pressedSpec.scale && (pressed || moving.value)
    val canSample = sampleBackdrop &&
        host != null &&
        capability != GlassCapability.SOLID_FALLBACK
    if (!canSample) {
        return then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier).then(
            softGlassPlate(
                shape = shape,
                idleSpec = idleSpec,
                pressedSpec = pressedSpec,
                pressProgress = pressProgress,
                pressLayerActive = pressLayerActive,
            ),
        )
    }
    return drawGlassMaterial(
        modifier = this,
        role = role,
        host = host,
        shape = shape,
        idleSpec = idleSpec,
        pressedSpec = pressedSpec,
        pressProgress = pressProgress,
        pressLayerActive = pressLayerActive,
        sourceBackdrop = sourceBackdrop,
        exportBackdrop = exportBackdrop,
        layerBlock = layerBlock,
        foregroundBackdrop = foregroundBackdrop,
        dockLensLayer = dockLensLayer,
    )
}

/** Both sampled glass and popup plates use a direct shadow, not elevation lighting.
 * Draw before the plate's clip so the complete rounded silhouette can cast outward.
 */
internal fun Modifier.frostShadow(shape: Shape, spec: GlassMaterialSpec): Modifier =
    if (spec.shadow <= 0.dp) this else dropShadow(
        shape = shape,
        shadow = Shadow(
            radius = spec.shadow,
            color = spec.shadowColor,
            offset = DpOffset(0.dp, spec.shadow / 3f),
        ),
    )

@Composable
private fun softGlassPlate(
    shape: Shape,
    idleSpec: GlassMaterialSpec,
    pressedSpec: GlassMaterialSpec,
    pressProgress: State<Float>,
    pressLayerActive: Boolean,
): Modifier = remember(
    shape,
    idleSpec,
    pressedSpec,
    pressProgress,
    pressLayerActive,
) {
    val scaleModifier = if (pressLayerActive) {
        Modifier.graphicsLayer {
            val progress = if (pressedSpec.scale > idleSpec.scale)
                pressProgress.value.coerceIn(-.3f, 1.3f) else pressProgress.value.coerceIn(0f, 1f)
            val scale = idleSpec.scale + (pressedSpec.scale - idleSpec.scale) * progress
            scaleX = scale
            scaleY = scale
        }
    } else {
        Modifier
    }
    scaleModifier
        .frostShadow(shape, idleSpec)
        .clip(shape)
        .drawWithContent {
            val progress = pressProgress.value.coerceIn(0f, 1f)
            val outline = shape.createOutline(size, layoutDirection, this)
            drawOutline(
                outline = outline,
                color = lerp(idleSpec.surfaceColor, pressedSpec.surfaceColor, progress),
            )
            drawContent()
            // A zero-width Stroke means a device hairline, not an absent border.
            if (idleSpec.highlightWidth > 0.dp) {
                drawOutline(
                    outline = outline,
                    color = lerp(idleSpec.highlightColor, pressedSpec.highlightColor, progress),
                    style = Stroke(width = ReaderUiHairlinePx),
                )
            }
        }
}

@Composable
private fun drawGlassMaterial(
    modifier: Modifier,
    role: GlassMaterialRole,
    host: GlassBackdropHost,
    shape: Shape,
    idleSpec: GlassMaterialSpec,
    pressedSpec: GlassMaterialSpec,
    pressProgress: State<Float>,
    pressLayerActive: Boolean,
    sourceBackdrop: Backdrop? = null,
    exportBackdrop: LayerBackdrop? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    foregroundBackdrop: Backdrop? = null,
    dockLensLayer: DockLensLayer? = null,
): Modifier {
    val density = LocalDensity.current
    // An explicit processed source replaces the page source. Adding raw page
    // pixels underneath it reintroduces sharp detail through translucent glass.
    val backdrop = sourceBackdrop ?: when (idleSpec.backdropLayer) {
        GlassBackdropLayer.Root -> host.root
        GlassBackdropLayer.RootAndMenu -> rememberCombinedBackdrop(host.root, host.menuExport)
    }
    val exportedBackdrop = exportBackdrop ?: if (idleSpec.exportsForSettingsCard) host.menuExport else null
    require(exportedBackdrop == null || exportedBackdrop !== backdrop) {
        "A glass surface cannot export into its own sampling source"
    }
    val dispersionLimit = if (idleSpec.chromaticAberration) {
        val window = LocalWindowInfo.current.containerSize
        window.width.toFloat() * window.height * 0.30f
    } else 0f
    val opticsChange = idleSpec.blur != pressedSpec.blur ||
        idleSpec.lensHeight != pressedSpec.lensHeight || idleSpec.lensAmount != pressedSpec.lensAmount
    val softenedCapsule = role == GlassMaterialRole.Capsule &&
        idleSpec.capability == GlassCapability.FULL_OPTICAL &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val innerShadowEnabled = idleSpec.innerShadow > 0.dp || pressedSpec.innerShadow > 0.dp
    val paintSurface = dockLensLayer != DockLensLayer.Page
    val projectingRail = dockLensLayer == DockLensLayer.Rail
    val overlayCoordinates = if (foregroundBackdrop != null) {
        remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    } else null

    // drawBackdrop owns one GraphicsLayer per modifier node and releases it on
    // detach. Remembering the complete modifier keeps that node and its
    // RenderEffect alive across idle recompositions. A real material/state or
    // geometry change updates the node once; detach releases its owned layers.
    val resourceModifier = remember(
        backdrop,
        exportedBackdrop,
        shape,
        idleSpec,
        pressedSpec,
        pressProgress,
        pressLayerActive,
        density,
        role,
        dispersionLimit,
        layerBlock,
        foregroundBackdrop,
        dockLensLayer,
        overlayCoordinates,
    ) {
        val shadowModifier = if (!paintSurface || idleSpec.libraryShadow) Modifier else Modifier.frostShadow(shape, idleSpec)
        shadowModifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = effects@{
                // Backdrop observes effects on attach, before its first draw
                // supplies a size. Subscribe to moving endpoints at that point.
                val progress = if (opticsChange) pressProgress.value.coerceIn(0f, 1f) else 0f
                if (!size.isSpecified || size.isEmpty()) return@effects
                val shortEdge = size.minDimension
                val referenceDp = if (role == GlassMaterialRole.DockLens) 48f else 56f
                val opticalScale = glassOpticalScale(shortEdge.toDp().value, referenceDp)
                // Kyant LiquidBottomTabs does not lift, crush, or oversaturate
                // the sampled backdrop. Skip identity colorControls.
                val colorStep = glassColorStep(idleSpec)
                // QA 档 3 (spec §3.1): vibrancy first, compression last, so the
                // backdrop always ends inside the compressed luminance band.
                if (idleSpec.compressAfterVibrancy) {
                    if (idleSpec.vibrancy) vibrancy()
                    if (colorStep) colorControls(
                        brightness = idleSpec.brightness,
                        contrast = idleSpec.contrast,
                        saturation = idleSpec.saturation,
                    )
                } else {
                    if (colorStep) colorControls(
                        brightness = idleSpec.brightness,
                        contrast = idleSpec.contrast,
                        saturation = idleSpec.saturation,
                    )
                    if (idleSpec.vibrancy) vibrancy()
                }
                val blur = androidx.compose.ui.unit.lerp(idleSpec.blur, pressedSpec.blur, progress)
                if (!projectingRail) blur((blur * opticalScale).coerceAtMost(GlassMaxBlur).toPx())
                if (idleSpec.lensEnabled) {
                    val useDispersion = idleSpec.chromaticAberration &&
                        size.width * size.height <= dispersionLimit
                    val amount = lerpFloat(idleSpec.lensAmount.toPx(), pressedSpec.lensAmount.toPx(), progress)
                    // The projected rail is already blurred. Keep the second
                    // ray displacement within its clearance from the outer rim.
                    lens(
                        refractionHeight = (lerpFloat(idleSpec.lensHeight.toPx(),
                            pressedSpec.lensHeight.toPx(), progress) * opticalScale)
                            .coerceAtMost(shortEdge / 2f),
                        refractionAmount = (if (projectingRail) amount.coerceAtMost(4.dp.toPx() * progress)
                            else amount) * opticalScale,
                        depthEffect = idleSpec.depthEffect,
                        chromaticAberration = useDispersion,
                    )
                }
                if (softenedCapsule) {
                    // Fade the sampled blur toward the lower edge of the pill.
                    // The tint and sharp foreground are composed after the effect.
                    runtimeShaderEffect("ReaderCapsuleBlurFade", CapsuleBlurFade, "content") {
                        setFloatUniform("top", padding)
                        setFloatUniform("height", size.height)
                    }
                }
            },
            // Backdrop applies the inverse of this transform while sampling.
            // Scaling an outer graphicsLayer cannot provide that compensation.
            layerBlock = if (pressLayerActive || layerBlock != null) {
                {
                    layerBlock?.invoke(this)
                    val progress = if (pressedSpec.scale > idleSpec.scale)
                        pressProgress.value.coerceIn(-.3f, 1.3f) else pressProgress.value.coerceIn(0f, 1f)
                    val scale = idleSpec.scale +
                        (pressedSpec.scale - idleSpec.scale) * progress
                    scaleX *= scale
                    scaleY *= scale
                }
            } else {
                null
            },
            highlight = when {
                !paintSurface -> null
                idleSpec.libraryHighlight -> ({
                    Highlight.Default.copy(alpha = pressProgress.value.coerceIn(0f, 1f))
                })
                idleSpec.highlightWidth > 0.dp -> ({
                    val progress = pressProgress.value.coerceIn(0f, 1f)
                    val rim = if (idleSpec.capability == GlassCapability.FULL_OPTICAL) {
                        Highlight.Default
                    } else {
                        Highlight.Plain
                    }
                    rim.copy(
                        width = with(density) { ReaderUiHairlinePx.toDp() },
                        alpha = idleSpec.highlightColor.alpha +
                            (pressedSpec.highlightColor.alpha - idleSpec.highlightColor.alpha) * progress,
                    )
                })
                else -> null
            },
            shadow = if (idleSpec.libraryShadow && paintSurface) {
                {
                    if (role == GlassMaterialRole.Dock) LibraryShadow.Default
                    else LibraryShadow.Default.copy(alpha = pressProgress.value.coerceIn(0f, 1f))
                }
            } else {
                null
            },
            innerShadow = if (innerShadowEnabled) {
                {
                    val progress = pressProgress.value.coerceIn(0f, 1f)
                    InnerShadow.Default.copy(
                        radius = androidx.compose.ui.unit.lerp(
                            idleSpec.innerShadow,
                            pressedSpec.innerShadow,
                            progress,
                        ),
                        alpha = if (idleSpec.innerShadow > 0.dp) 1f else progress,
                    )
                }
            } else {
                null
            },
            exportedBackdrop = exportedBackdrop,
            onDrawSurface = if (paintSurface) {
                {
                    val progress = pressProgress.value.coerceIn(0f, 1f)
                    drawRect(lerp(idleSpec.surfaceColor, pressedSpec.surfaceColor, progress))
                }
            } else null,
            onDrawFront = if (foregroundBackdrop != null && overlayCoordinates != null) {
                {
                    val coordinates = overlayCoordinates.value
                    if (coordinates?.isAttached == true) {
                        val density = this
                        with(foregroundBackdrop) {
                            drawBackdrop(density, coordinates, layerBlock)
                        }
                    }
                }
            } else null,
        )
    }
    val overlayPosition = if (overlayCoordinates == null) Modifier else {
        Modifier.onGloballyPositioned { overlayCoordinates.value = it }
    }
    return modifier.then(resourceModifier).then(overlayPosition)
}

private const val CapsuleBlurFade = """
    uniform shader content;
    uniform float top;
    uniform float height;

    half4 main(float2 coord) {
        float fade = smoothstep(0.5, 1.0, (coord.y - top) / height);
        return content.eval(coord) * (1.0 - 0.15 * fade);
    }
"""

/** Whether colorControls runs; identity brightness / contrast / saturation is skipped. */
internal fun glassColorStep(spec: GlassMaterialSpec): Boolean =
    spec.brightness != 0f || spec.contrast != 1f || spec.saturation != 1f

/** Effect order the renderer uses, for tests: "vibrancy" / "colorControls". */
internal fun glassColorEffectOrder(spec: GlassMaterialSpec): List<String> {
    val v = if (spec.vibrancy) listOf("vibrancy") else emptyList()
    val c = if (glassColorStep(spec)) listOf("colorControls") else emptyList()
    return if (spec.compressAfterVibrancy) v + c else c + v
}

/** Lens supports Compose corner shapes and Kyant's rounded rectangle only. */
fun supportsGlassLens(shape: Shape): Boolean {
    if (shape is CornerBasedShape) return true
    return shape.javaClass.name == "com.kyant.shapes.RoundedRectangularShape"
}
