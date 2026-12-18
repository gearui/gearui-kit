package com.gearui.sample

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.LruCache
import android.view.View
import com.tencent.kuikly.core.render.android.expand.component.KRCanvasView
import com.tencent.kuikly.core.render.android.expand.component.KRView

// One cache per render host. Do not recycle evicted tiles: recorded display lists
// may still reference them. The cache itself retains no Views or Contexts.
internal class ShadowTiles : LruCache<String, Bitmap>(512 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
}

/** Host side of the optional GearShadowV1 node. Only wraps a static outer shadow. */
internal class ShadowView(context: Context, private val tiles: ShadowTiles) : KRView(context) {
    private var spec = ""
    private var cap = 0
    private var primed = false
    private var failed = false
    private val src = Rect()
    private val dst = Rect()
    private val paint = Paint(0)

    override fun setProp(propKey: String, propValue: Any): Boolean {
        if (propKey != "shadowTile") return super.setProp(propKey, propValue)
        val key = propValue.toString()
        if (key != spec) {
            spec = key
            cap = key.substringBefore(':').toIntOrNull() ?: 0
            primed = false
            failed = false
            invalidate()
        }
        return true
    }

    override fun resetProp(propKey: String): Boolean =
        if (propKey == "shadowTile") setProp(propKey, "") else super.resetProp(propKey)

    override fun dispatchDraw(canvas: Canvas) {
        val side = 2 * cap + 2
        val child = getChildAt(0)
        if (cap !in 1..127 || width < side || height < side || childCount != 1 ||
            child !is KRCanvasView || child.width != width || child.height != height ||
            child.left != 0 || child.top != 0
        ) {
            super.dispatchDraw(canvas)
            return
        }
        var tile = tiles.get(spec)
        if (tile == null) {
            // Kuikly can mount a canvas before its command batch arrives. Give it
            // one normal draw. Never requeue each frame if the batch stays empty.
            if (!primed || failed) {
                super.dispatchDraw(canvas)
                if (!primed) {
                    primed = true
                    postInvalidateOnAnimation()
                }
                return
            }
            tile = rasterize(child, side)
            if (tile == null) {
                failed = true
                super.dispatchDraw(canvas)
                return
            }
            tiles.put(spec, tile)
        }
        // Keep the four corners at 1:1. Stretch only the straight strips.
        for (y in 0..2) for (x in 0..2) {
            src.set(edge(x, side), edge(y, side), edge(x + 1, side), edge(y + 1, side))
            dst.set(edge(x, width), edge(y, height), edge(x + 1, width), edge(y + 1, height))
            canvas.drawBitmap(tile, src, dst, paint)
        }
    }

    private fun edge(i: Int, length: Int) = when (i) {
        0 -> 0
        1 -> cap
        2 -> length - cap
        else -> length
    }

    private fun rasterize(child: View, side: Int): Bitmap? {
        // Crop directly into four quadrants. Never allocate a full card bitmap.
        val tile = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val target = Canvas(tile)
        val half = side / 2
        for (y in 0..1) for (x in 0..1) {
            val save = target.save()
            target.clipRect(x * half, y * half, (x + 1) * half, (y + 1) * half)
            target.translate(x * (side - width).toFloat(), y * (side - height).toFloat())
            child.draw(target)
            target.restoreToCount(save)
        }
        // The default shadow always has a non-transparent bottom edge.
        return tile.takeIf { (half until side).any { y -> tile.getPixel(cap, y) ushr 24 != 0 } }
    }
}
