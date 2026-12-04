/*
 * Backdrop / lens-refraction approach adapted from Kyant0/AndroidLiquidGlass ("backdrop"),
 * Copyright 2025 Kyant, licensed under the Apache License, Version 2.0
 * (http://www.apache.org/licenses/LICENSE-2.0). Reworked to run on Compose 1.7.
 */
package com.shinemusic.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Real "liquid glass".
 *
 *  - [backdropSource] records everything the glass floats above (screens, aurora) into a layer.
 *  - [liquidBackdrop] (used by `Modifier.glass` when a [LocalBackdrop] exists) redraws that layer
 *    behind the surface with: colour boost -> blur -> lens refraction at the edge (AGSL, Android 13+).
 *
 * Blur needs Android 12+, refraction Android 13+. Older versions use the frosted fallback in `glass`.
 */
@Stable
class Backdrop internal constructor(internal val graphicsLayer: GraphicsLayer) {
    internal var layerCoordinates: LayoutCoordinates? by mutableStateOf(null)
}

/** Provide only to surfaces that sit ABOVE the [backdropSource], never inside it. */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

val liquidGlassSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

// ---------------------------------------------------------------------------------------------
//  Source: records its content (and still draws it normally)
// ---------------------------------------------------------------------------------------------

fun Modifier.backdropSource(backdrop: Backdrop): Modifier = this then BackdropSourceElement(backdrop)

private data class BackdropSourceElement(val backdrop: Backdrop) : ModifierNodeElement<BackdropSourceNode>() {
    override fun create() = BackdropSourceNode(backdrop)
    override fun update(node: BackdropSourceNode) {
        node.backdrop = backdrop
        node.invalidateDraw()
    }
    override fun InspectorInfo.inspectableProperties() { name = "backdropSource" }
}

private class BackdropSourceNode(var backdrop: Backdrop) :
    DrawModifierNode, GlobalPositionAwareModifierNode, Modifier.Node() {

    override fun ContentDrawScope.draw() {
        drawContent()
        val self = this
        backdrop.graphicsLayer.record(
            density = self,
            layoutDirection = layoutDirection,
            size = IntSize(size.width.roundToInt(), size.height.roundToInt())
        ) { self.drawContent() }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) backdrop.layerCoordinates = coordinates
    }

    override fun onDetach() { backdrop.layerCoordinates = null }
}

// ---------------------------------------------------------------------------------------------
//  Glass surface: clipped, offscreen layer that shows the processed backdrop behind its content
// ---------------------------------------------------------------------------------------------

internal fun Modifier.liquidBackdrop(
    backdrop: Backdrop,
    shape: Shape,
    blur: Dp = 12.dp,
    saturation: Float = 1.45f,
    lensHeight: Dp = 16.dp,
    lensAmount: Dp = 30.dp
): Modifier = this then LiquidBackdropElement(backdrop, shape, blur, saturation, lensHeight, lensAmount)

private data class LiquidBackdropElement(
    val backdrop: Backdrop,
    val shape: Shape,
    val blur: Dp,
    val saturation: Float,
    val lensHeight: Dp,
    val lensAmount: Dp
) : ModifierNodeElement<LiquidBackdropNode>() {
    override fun create() = LiquidBackdropNode(backdrop, shape, blur, saturation, lensHeight, lensAmount)
    override fun update(node: LiquidBackdropNode) {
        node.backdrop = backdrop
        node.shape = shape
        node.blur = blur
        node.saturation = saturation
        node.lensHeight = lensHeight
        node.lensAmount = lensAmount
        node.invalidateEffect()
    }
    override fun InspectorInfo.inspectableProperties() { name = "liquidBackdrop" }
}

private class LiquidBackdropNode(
    var backdrop: Backdrop,
    var shape: Shape,
    var blur: Dp,
    var saturation: Float,
    var lensHeight: Dp,
    var lensAmount: Dp
) : LayoutModifierNode, DrawModifierNode, GlobalPositionAwareModifierNode, Modifier.Node() {

    private var layer: GraphicsLayer? = null
    private var coords: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())
    private var shader: RuntimeShader? = null
    private var lastSize: Size = Size.Unspecified
    private var lastDensity: Float = -1f

    // clip to the glass shape and render offscreen, so everything inside (veil, rim, content) is cut cleanly
    private val layerBlock: GraphicsLayerScope.() -> Unit = {
        clip = true
        shape = this@LiquidBackdropNode.shape
        compositingStrategy = CompositingStrategy.Offscreen
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(IntOffset.Zero, layerBlock = layerBlock)
        }
    }

    override fun ContentDrawScope.draw() {
        val l = layer
        if (l != null) {
            refreshEffect(l, this)
            l.record(
                density = this,
                layoutDirection = layoutDirection,
                size = IntSize(size.width.roundToInt(), size.height.roundToInt())
            ) {
                val mine = coords
                val source = backdrop.layerCoordinates
                if (mine != null && source != null && mine.isAttached && source.isAttached) {
                    val o = try {
                        source.localPositionOf(mine, Offset.Zero)
                    } catch (_: Exception) {
                        mine.positionInWindow() - source.positionInWindow()
                    }
                    translate(-o.x, -o.y) { drawLayer(backdrop.graphicsLayer) }
                }
            }
            drawLayer(l)
        }
        drawContent()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) coords = coordinates
    }

    override fun onAttach() {
        layer = requireGraphicsContext().createGraphicsLayer()
    }

    override fun onDetach() {
        layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        layer = null
        shader = null
        coords = null
    }

    fun invalidateEffect() {
        lastSize = Size.Unspecified
        invalidateDraw()
    }

    private fun refreshEffect(l: GraphicsLayer, scope: DrawScope) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (scope.size == lastSize && scope.density == lastDensity) return
        lastSize = scope.size
        lastDensity = scope.density
        l.renderEffect = try {
            buildEffect(scope).asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun buildEffect(scope: DrawScope): RenderEffect {
        val blurPx = with(scope) { blur.toPx() }
        val cm = ColorMatrix().apply { setSaturation(saturation) }
        var effect: RenderEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
        if (blurPx > 0f) {
            effect = RenderEffect.createBlurEffect(blurPx, blurPx, effect, Shader.TileMode.CLAMP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lensEffect(scope)?.let { effect = RenderEffect.createChainEffect(it, effect) }
        }
        return effect
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun lensEffect(scope: DrawScope): RenderEffect? {
        val h = with(scope) { lensHeight.toPx() }
        val amount = with(scope) { lensAmount.toPx() }
        if (h <= 0f || amount <= 0f) return null
        val radii = cornerRadii(scope) ?: return null
        return try {
            val sh = shader ?: RuntimeShader(RefractionShader).also { shader = it }
            sh.setFloatUniform("size", scope.size.width, scope.size.height)
            sh.setFloatUniform("offset", 0f, 0f)
            sh.setFloatUniform("cornerRadii", radii)
            sh.setFloatUniform("refractionHeight", h)
            sh.setFloatUniform("refractionAmount", -amount)
            sh.setFloatUniform("depthEffect", 0f)
            RenderEffect.createRuntimeShaderEffect(sh, "content")
        } catch (_: Throwable) {
            null   // shader problem -> just blur, never crash
        }
    }

    private fun cornerRadii(scope: DrawScope): FloatArray? {
        val s = shape as? CornerBasedShape ?: return null
        val size = scope.size
        val max = size.minDimension / 2f
        val ltr = scope.layoutDirection == LayoutDirection.Ltr
        return with(scope) {
            val tl = (if (ltr) s.topStart else s.topEnd).toPx(size, this)
            val tr = (if (ltr) s.topEnd else s.topStart).toPx(size, this)
            val br = (if (ltr) s.bottomEnd else s.bottomStart).toPx(size, this)
            val bl = (if (ltr) s.bottomStart else s.bottomEnd).toPx(size, this)
            floatArrayOf(tl.coerceAtMost(max), tr.coerceAtMost(max), br.coerceAtMost(max), bl.coerceAtMost(max))
        }
    }
}

// ---------------------------------------------------------------------------------------------
//  AGSL: rounded-rect lens refraction (from Kyant0/AndroidLiquidGlass, Apache-2.0)
// ---------------------------------------------------------------------------------------------

private const val RoundedRectSDF = """
float radiusAt(float2 coord, float4 radii) {
    if (coord.x >= 0.0) {
        if (coord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (coord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * normalize(max(cornerCoord, 0.0));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}"""

private const val RefractionShader = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;

$RoundedRectSDF

float circleMap(float x) {
    return 1.0 - sqrt(1.0 - x * x);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(coord, cornerRadii);

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);

    float d = circleMap(1.0 - -sd / refractionHeight) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * normalize(centeredCoord));

    float2 refractedCoord = coord + d * grad;
    return content.eval(refractedCoord);
}"""
