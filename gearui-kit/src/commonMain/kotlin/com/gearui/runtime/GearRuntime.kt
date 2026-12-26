package com.gearui.runtime

import androidx.compose.runtime.*
import com.gearui.overlay.LocalWindowOverlays
import com.gearui.overlay.WindowOverlays
import com.gearui.foundation.primitives.ListScroll
import com.gearui.foundation.primitives.LocalListScroll
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.fillMaxSize
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.layout.onSizeChanged
import com.tencent.kuikly.compose.ui.platform.LocalDensity
import com.tencent.kuikly.compose.ui.unit.Dp
import com.tencent.kuikly.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive

/** One identity and cancellation scope per mounted window. Access on its UI thread. */
class GearRuntime internal constructor(val scope: CoroutineScope, val insets: WindowInsetsState = WindowInsetsState()) {
    val overlays = WindowOverlays()
    internal val listScroll = ListScroll()
    var width: Dp by mutableStateOf(0.dp)
        private set
    var height: Dp by mutableStateOf(0.dp)
        private set

    internal fun resize(width: Dp, height: Dp) {
        if (!scope.isActive) return
        if (this.width != width || this.height != height) overlays.invalidateGestures(com.gearui.overlay.InteractionReason.Resize)
        this.width = width
        this.height = height
    }
}

val LocalGearRuntime = staticCompositionLocalOf<GearRuntime> {
    error("Mount GearWindow at the window root")
}

/** Key the host by window identity if a composition can be reused for another window. */
@Composable
fun GearWindow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    GearWindow(remember { WindowInsetsState() }, modifier, content)
}

/** Pass the same per-window instance to the native insets listener. */
@Composable
fun GearWindow(insets: WindowInsetsState, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    key(insets) { WindowContent(insets, modifier, content) }
}

@Composable
private fun WindowContent(insets: WindowInsetsState, modifier: Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val runtime = remember(scope) { GearRuntime(scope, insets) }
    val density = LocalDensity.current
    DisposableEffect(runtime) {
        onDispose { runtime.overlays.clear() }
    }
    CompositionLocalProvider(
        LocalWindowInsets provides insets,
        LocalWindowOverlays provides runtime.overlays,
        LocalGearRuntime provides runtime,
        LocalListScroll provides runtime.listScroll,
    ) {
        Box(modifier.fillMaxSize().onSizeChanged {
            with(density) { runtime.resize(it.width.toDp(), it.height.toDp()) }
        }) { content() }
    }
}
