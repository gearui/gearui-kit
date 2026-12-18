package com.gearui.foundation.primitives

import androidx.compose.runtime.staticCompositionLocalOf
import com.gearui.components.icon.vectorPath
import com.tencent.kuikly.compose.ui.graphics.Path

/** Share read-only geometry across repeated icons within a single App composition.
 * Tint is applied by Canvas at draw time. Never retain paths across hosts.
 */
internal val LocalIconPaths = staticCompositionLocalOf<IconPathCache?> { null }

internal class IconPathCache {
    private data class Key(val commands: String, val viewport: Float, val pixels: Float)
    private val paths = LinkedHashMap<Key, Path>()

    fun resolve(commands: String, viewport: Float, pixels: Float): Path {
        // Packs may supply large, single-use SVGs. Only retain small icon paths.
        if (commands.length > 4096) return vectorPath(commands, viewport, pixels)
        val key = Key(commands, viewport, pixels)
        paths[key]?.let { return it }
        val path = vectorPath(commands, viewport, pixels)
        if (paths.size >= 64) paths.remove(paths.keys.first())
        paths[key] = path
        return path
    }
}
