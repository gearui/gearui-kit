package com.gearui.components.timeline

import androidx.compose.runtime.*
import com.gearui.overlay.LocalWindowOverlays
import com.tencent.kuikly.compose.ui.layout.onSizeChanged
import com.tencent.kuikly.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.collect
import com.gearui.foundation.primitives.GearLazyColumn
import com.tencent.kuikly.compose.foundation.lazy.LazyListState
import com.tencent.kuikly.compose.ui.Modifier
import kotlin.math.roundToInt

/** Immutable page snapshot. Build on page changes, never on scroll or on each streamed token. */
class TimelinePage<T, K : Any>(items: List<T>, key: (T) -> K) {
    internal val rows = items.toList()
    internal val keys = rows.map(key)
    private val indices = keys.withIndex().associate { it.value to it.index }
    init { require(indices.size == rows.size) { "Timeline keys must be unique" } }

    fun position(index: Int, offsetPx: Int, density: Float): TimelineAnchor<K> {
        require(density.isFinite() && density > 0 && offsetPx >= 0)
        return TimelineAnchor(keys[index], index, offsetPx / density)
    }

    /** Missing keys may still be paging in. Only fall back after the host confirms deletion. */
    fun resolve(position: TimelineAnchor<K>, allowFallback: Boolean = false): Int? =
        indices[position.key] ?: if (allowFallback && rows.isNotEmpty())
            position.index.coerceIn(rows.indices) else null
}

data class TimelineAnchor<K : Any>(val key: K, val index: Int, val offsetDp: Float) {
    init { require(index >= 0 && offsetDp.isFinite() && offsetDp >= 0) }
    fun offsetAt(density: Float): Int {
        require(density.isFinite() && density > 0)
        return (offsetDp * density).roundToInt()
    }
}

/** Only direct user movement changes intent. Layout and streaming updates never resume following. */
class TimelineFollow(private val thresholdDp: Float = 24f) {
    init { require(thresholdDp.isFinite() && thresholdDp >= 0) }
    var following = true
        private set

    fun userScrolled(towardEnd: Boolean, remainingDp: Float) {
        require(remainingDp.isFinite() && remainingDp >= 0)
        following = towardEnd && remainingDp <= thresholdDp
    }

    fun returnToEnd() { following = true }

    fun shouldFollow(windowFocused: Boolean, gestureActive: Boolean): Boolean =
        following && windowFocused && !gestureActive
}

/** Lazy, oldest-first overload. The caller owns paging, list state and row content. */
@Composable
fun <T, K : Any> Timeline(
    page: TimelinePage<T, K>,
    state: LazyListState,
    modifier: Modifier = Modifier,
    avoidKeyboard: Boolean = true,
    row: @Composable (T) -> Unit
) {
    Timeline(page, state, modifier, avoidKeyboard, footer = null) { _, item -> row(item) }
}

/** The optional trailing item does not participate in message keys or position restoration. */
@Composable
fun <T, K : Any> Timeline(
    page: TimelinePage<T, K>,
    state: LazyListState,
    modifier: Modifier = Modifier,
    avoidKeyboard: Boolean = true,
    footer: (@Composable () -> Unit)?,
    row: @Composable (Int, T) -> Unit
) {
    val window = LocalWindowOverlays.current
    val density = LocalDensity.current
    val measurements = remember(state, window, density.density, density.fontScale) { TimelineMeasurements() }
    val latest by rememberUpdatedState(page)
    var width by remember { mutableStateOf(0) }
    LaunchedEffect(measurements, width, window.gestureEpoch, window.focused) {
        measurements.reset()
        if (!window.focused || width <= 0) return@LaunchedEffect
        snapshotFlow {
            if (state.isScrollInProgress) null else state.layoutInfo
        }.collect { layout ->
            if (layout == null || state.isScrollInProgress || !window.focused) {
                measurements.reset()
                return@collect
            }
            val rows = layout.visibleItemsInfo.mapNotNull { item ->
                val key = latest.keys.getOrNull(item.index) ?: return@mapNotNull null
                if (key != item.key) return@collect // still laying out the previous snapshot
                TimelineSample(key, item.index, item.size)
            }
            val move = measurements.observe(rows, state.firstVisibleItemScrollOffset) ?: return@collect
            if (state.layoutInfo === layout && !state.isScrollInProgress && window.focused) {
                state.scrollToItem(move.index, move.offset)
            }
        }
    }
    GearLazyColumn(modifier = modifier.onSizeChanged { width = it.width }, state = state, avoidKeyboard = avoidKeyboard) {
        items(count = page.rows.size, key = { page.keys[it] }) { index -> row(index, page.rows[index]) }
        if (footer != null) item { footer() }
    }
}
