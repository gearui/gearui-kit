package com.gearui.foundation.material

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.tencent.kuikly.compose.extension.MakeKuiklyComposeNode
import com.tencent.kuikly.compose.foundation.Canvas
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.geometry.Size
import com.tencent.kuikly.compose.ui.graphics.Outline
import com.tencent.kuikly.compose.ui.graphics.Shape
import com.tencent.kuikly.compose.ui.graphics.drawscope.DrawScope
import com.tencent.kuikly.compose.ui.layout.MeasurePolicy
import com.tencent.kuikly.compose.ui.platform.LocalConfiguration
import com.tencent.kuikly.compose.ui.platform.LocalDensity
import com.tencent.kuikly.compose.ui.platform.LocalLayoutDirection
import com.tencent.kuikly.compose.ui.unit.Dp
import com.tencent.kuikly.compose.ui.unit.IntSize
import com.tencent.kuikly.core.views.DivView
import kotlin.math.ceil

private class ShadowNode : DivView() {
    override fun viewName() = "GearShadowV1"
    override fun isRenderView() = true
}

private val shadowMeasure = MeasurePolicy { children, constraints ->
    val child = children.single().measure(constraints)
    layout(child.width, child.height) { child.place(0, 0) }
}

// V1 admits just the stock light surface. Its bands are bounded by the bleed.
// Keep a two-pixel straight strip between fixed corners, including at high density.
internal fun shadowTileSpec(size: IntSize, radius: Float, pad: Int, density: Float): String? {
    if (!radius.isFinite() || radius !in 0f..127f || pad !in 1..62) return null
    val cap = ceil(radius).toInt() + 2 * pad + 2
    if (cap > 127 || minOf(size.width, size.height) < 2 * (cap + 1 - pad)) return null
    return "$cap:$density:$radius:$pad"
}

// Only the host that registered the native wrapper advertises this capability.
// The child is still the original Kuikly Canvas, including the entire shadow bleed.
@Composable
internal fun StaticShadow(
    size: IntSize,
    shape: Shape,
    shadows: List<SurfaceShadow>,
    bleed: Dp,
    modifier: Modifier,
    draw: DrawScope.() -> Unit,
) {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val spec = remember(config, density, direction, size, shape, shadows, bleed) {
        if (!config.isAndroid || config.pageData.params.optString("gearuiShadowV1") != "nine" ||
            shadows != MaterialDefaults.lightSurface || shape !is RoundedCornerShape ||
            size.width <= 0 || size.height <= 0
        ) return@remember null
        val bounds = Size(size.width.toFloat(), size.height.toFloat())
        val rect = (shape.createOutline(bounds, direction, density) as? Outline.Rounded)?.roundRect
            ?: return@remember null
        val r = rect.topLeftCornerRadius
        if (r.x != r.y || r != rect.topRightCornerRadius || r != rect.bottomLeftCornerRadius ||
            r != rect.bottomRightCornerRadius
        ) return@remember null
        val pad = with(density) { ceil(bleed.toPx()).toInt() }
        shadowTileSpec(size, r.x, pad, density.density)
    }
    if (spec == null) {
        Canvas(modifier, draw)
    } else {
        MakeKuiklyComposeNode<ShadowNode>(
            factory = { ShadowNode() },
            modifier = modifier,
            content = { Canvas(Modifier, draw) },
            viewInit = { getViewAttr().apply { "shadowTile" with spec } },
            viewUpdate = { it.getViewAttr().apply { "shadowTile" with spec } },
            measurePolicy = shadowMeasure,
        )
    }
}
