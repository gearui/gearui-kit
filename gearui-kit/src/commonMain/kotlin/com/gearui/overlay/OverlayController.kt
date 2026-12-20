package com.gearui.overlay

import com.tencent.kuikly.core.base.DeclarativeBaseView
import com.gearui.foundation.interaction.LastActivated
import androidx.compose.runtime.*
import com.tencent.kuikly.compose.ui.geometry.Rect

/**
 * Overlay event type
 *
 * Used by the Runtime for unified event dispatch
 */
enum class OverlayEvent {
    OutsideClick,
    Scroll,
    BackPress,
    RouteChange,
    Timeout,
    AnchorDetached, // the anchor left the composition
}

/**
 * OverlayController - core Overlay state manager
 *
 * The single source of truth for the Overlay system.
 * Every dismissal is declared through DismissPolicy and scheduled by the Runtime.
 */
@Stable
class OverlayController {
    internal var focusGate by mutableStateOf(FocusGate())
    private var routeGeneration = 0L
    internal val activation = LastActivated<DeclarativeBaseView<*, *>>()

    private val _items = mutableStateListOf<OverlayItem>()
    internal val items: List<OverlayItem> get() = _items

    private var nextId = 0L

    /**
     * Shows an Overlay
     *
     * @param anchorBounds anchor position; null means position by placement
     * @param options configuration, including dismissPolicy
     * @param onDismiss called when dismissed
     * @param passThroughBounds for a non-modal overlay, an area of the page (usually the
     *   trigger) whose touches reach the page instead of counting as an outside tap
     * @param content the content
     * @return the Overlay ID, usable with dismiss and [updateAnchor]
     */
    fun show(
        anchorBounds: Rect? = null,
        options: OverlayOptions = OverlayOptions(),
        onDismiss: (() -> Unit)? = null,
        passThroughBounds: Rect? = null,
        content: @Composable () -> Unit
    ): Long {
        if (options.holdsFocus) focusGate.cancel()
        val id = nextId++

        _items += OverlayItem(
            id = id,
            anchor = mutableStateOf(anchorBounds),
            // A toast or banner does not take focus, so it has none to give back.
            routeGeneration = routeGeneration,
            returnFocusOwner = if (options.holdsFocus) focusOwner() else null,
            returnFocus = if (options.holdsFocus) activation.takeRecent() else null,
            passThrough = mutableStateOf(passThroughBounds),
            options = options,
            content = content,
            onDismiss = onDismiss
        )

        return id
    }

    /**
     * Dismisses one Overlay
     *
     * 🔴 Dismissal starts the exit animation; it does not unmount anything.
     *
     * The item stays in the list with [OverlayItem.exiting] set, so the host can animate
     * it away, and [OverlayHost] calls [remove] once that finishes. Unmounting here
     * instead would make every exit instant, however carefully the animation is written:
     * content that is gone from the composition cannot animate.
     *
     * `onDismiss` still fires immediately. It is what flips the caller's `visible` flag,
     * and delaying it would leave the caller believing the overlay is still open for as
     * long as the animation runs.
     */
    fun dismiss(id: Long) {
        val item = _items.find { it.id == id } ?: return
        if (item.exiting.value) return
        item.exiting.value = true
        item.onDismiss?.invoke()
    }

    /**
     * Closes an Overlay because its caller said so — the caller set `visible = false`, or
     * the component left the composition. Plays the exit like [dismiss] but does not call
     * `onDismiss`: the caller already knows, and calling it would report a second outcome —
     * a confirmed dialog also reporting a cancel through `onDismiss = onCancel`.
     */
    fun close(id: Long) {
        val item = _items.find { it.id == id } ?: return
        if (item.exiting.value) return
        item.exiting.value = true
    }

    /**
     * Moves an open Overlay to a new anchor — its trigger moved (a resize, a scroll, the
     * keyboard) — without closing and reopening it.
     */
    fun updateAnchor(id: Long, anchorBounds: Rect?, passThroughBounds: Rect?) {
        val item = _items.find { it.id == id } ?: return
        item.anchor.value = anchorBounds
        item.passThrough.value = passThroughBounds
    }

    /**
     * Unmounts an Overlay whose exit animation has finished.
     *
     * Called by the host, not by components — components call [dismiss].
     */
    internal fun remove(id: Long) {
        val item = _items.find { it.id == id } ?: return
        _items.remove(item)
        // A dialog may have been opened by a sheet. Restore its trigger only
        // if that same sheet is exposed again, never through a newer modal.
        val target = item.returnFocus
        if (target != null && canRestoreFocus(item)) focusGate.restore {
            if (target.renderView != null && canRestoreFocus(item)) target.accessibilityFocus()
        }
    }

    private fun focusOwner(): Long? =
        topMatching { !it.exiting.value && it.options.holdsFocus }?.id

    internal fun canRestoreFocus(item: OverlayItem): Boolean =
        item.routeGeneration == routeGeneration && item.options.holdsFocus && item.returnFocusOwner == focusOwner()

    /**
     * Dismisses every Overlay
     */
    fun dismissAll() {
        _items.toList().forEach { dismiss(it.id) }
    }

    /**
     * Whether any Overlay is showing
     *
     * Exiting items are invisible to callers but still shield lower layers from Back until unmounted.
     */
    fun hasOverlay(): Boolean = _items.any { !it.exiting.value }

    // Keep an exiting layer in charge until unmount, including during rapid repeated Back.
    internal fun backTarget(): OverlayItem? =
        topMatching { it.options.holdsFocus || it.options.dismissPolicy.backPress }

    private inline fun topMatching(matches: (OverlayItem) -> Boolean): OverlayItem? {
        var top: OverlayItem? = null
        for (item in _items) {
            if (!matches(item)) continue
            if (top == null || item.options.zIndex >= top.options.zIndex) top = item
        }
        return top
    }

    /**
     * Dispatches an event; each Overlay dismisses or not according to its DismissPolicy
     *
     * This is the core method of the Overlay Runtime.
     * All dismissal logic lives here; component code must contain none of it.
     */
    fun dispatchEvent(event: OverlayEvent) {
        if (event == OverlayEvent.RouteChange) {
            routeGeneration++
            activation.clear()
            focusGate.cancel()
        }
        if (event == OverlayEvent.BackPress && !focusGate.active) return
        if (_items.isEmpty()) return
        if (event == OverlayEvent.BackPress) {
            val top = backTarget() ?: return
            if (top.options.dismissPolicy.backPress) dismiss(top.id)
            return
        }

        val itemsToRemove = _items.filter { item ->
            if (item.exiting.value) return@filter false
            val policy = item.options.dismissPolicy
            val shouldRemove = when (event) {
                OverlayEvent.OutsideClick -> policy.outsideClick
                OverlayEvent.Scroll -> policy.scroll
                OverlayEvent.BackPress -> false
                OverlayEvent.RouteChange -> policy.routeChange
                OverlayEvent.Timeout -> true // fired by the timer: always dismiss
                OverlayEvent.AnchorDetached -> policy.anchorDetached
            }
            shouldRemove
        }

        itemsToRemove.forEach { dismiss(it.id) }
    }

    /**
     * Dismisses Overlays matching a predicate
     *
     * For more flexible dismissal cases
     */
    fun dismissByPolicy(predicate: (OverlayDismissPolicy) -> Boolean) {
        _items.filter { !it.exiting.value && predicate(it.options.dismissPolicy) }
            .forEach { dismiss(it.id) }
    }
}

/**
 * Overlay item data
 */
internal data class OverlayItem(
    val id: Long,
    /** State, like [exiting], so a moved trigger moves the panel without a new item. */
    val anchor: MutableState<Rect?>,
    val passThrough: MutableState<Rect?>,
    /** The control that opened this overlay, for screen-reader focus when it closes. */
    val returnFocus: DeclarativeBaseView<*, *>? = null,
    val returnFocusOwner: Long? = null,
    val routeGeneration: Long = 0L,
    val options: OverlayOptions,
    val content: @Composable () -> Unit,
    val onDismiss: (() -> Unit)? = null,
    /**
     * Set the moment the overlay is dismissed; cleared only by unmounting.
     *
     * A MutableState rather than a field of the data class so that marking it does not
     * replace the item in the list — replacing it would give the content a new identity
     * and restart it from its enter animation, mid-exit.
     */
    val exiting: MutableState<Boolean> = mutableStateOf(false),
) {
    var keyboardHandled = false
    val anchorBounds: Rect? get() = anchor.value
}

/**
 * Global Overlay Controller, injected through a CompositionLocal
 */
val LocalOverlayController = staticCompositionLocalOf<OverlayController> {
    error("OverlayController not provided. Did you forget to wrap your app with OverlayRoot?")
}

/**
 * OverlayManager - global event notification entry point
 *
 * Static methods that let outside components (ScrollView and friends) notify the Overlay system.
 * Events originate in component code and are consumed by the Overlay Runtime.
 */
object OverlayManager {
    internal val legacy = WindowOverlays()
    internal fun bind(controller: OverlayController) = legacy.bind(controller)
    internal fun unbind() = legacy.clear()
    internal suspend fun observeScroll(position: () -> Pair<Int, Int>) = legacy.observeScroll(position)
    fun notifyScroll() = legacy.notifyScroll()
    fun notifyOutsideClick() = legacy.notifyOutsideClick()
    fun notifyBackPress() = legacy.notifyBackPress()
    fun notifyRouteChange() = legacy.notifyRouteChange()
    fun hasOverlay(): Boolean = legacy.hasOverlay()
}

internal val LocalWindowOverlays = staticCompositionLocalOf { OverlayManager.legacy }

/** Event target of one GearWindow. A disposed host cannot detach its replacement. */
class WindowOverlays internal constructor() {
    private var focused = true

    /** Only the top host may resume a pending accessibility focus return. */
    fun setWindowFocused(value: Boolean) {
        if (focused == value) return
        focused = value
        hosts.toList().forEach {
            if (it !== controller) it.focusGate.cancel()
            it.focusGate.update(value)
        }
    }

    private val hosts = mutableStateListOf<OverlayController>()
    private val controller get() = hosts.lastOrNull()

    // With no scroll-sensitive overlay, snapshotFlow tracks only the binding
    // and overlay stack. It does not subscribe to changes in the list position.
    internal suspend fun observeScroll(position: () -> Pair<Int, Int>) {
        var previous: OverlayController? = null
        snapshotFlow {
            controller?.takeIf { host ->
                host.items.any { it.options.dismissPolicy.scroll && !it.exiting.value }
            }?.let { it to position() }
        }.collect { sample ->
            val host = sample?.first
            // The first position after attaching a host or opening a dropdown
            // is the baseline. Only subsequent changes represent movement.
            if (host != null && host === previous) host.dispatchEvent(OverlayEvent.Scroll)
            previous = host
        }
    }

    /**
     * Internal: binds the Controller
     */
    internal fun bind(controller: OverlayController) {
        this.controller?.focusGate?.cancel()
        controller.focusGate = FocusGate(focused)
        hosts.add(controller)
    }

    /**
     * Internal: unbinds the Controller
     */
    internal fun unbind(host: OverlayController) {
        hosts.remove(host)
        host.focusGate.dispose()
        host.activation.clear()
    }

    internal fun clear() {
        hosts.forEach {
            it.focusGate.dispose()
            it.activation.clear()
        }
        hosts.clear()
    }

    /**
     * Notifies a scroll event
     *
     * Called by scrolling components such as ScrollView / LazyColumn
     */
    fun notifyScroll() {
        controller?.dispatchEvent(OverlayEvent.Scroll)
    }

    /**
     * Notifies a tap-outside event
     */
    fun notifyOutsideClick() {
        controller?.dispatchEvent(OverlayEvent.OutsideClick)
    }

    /**
     * Notifies a back-key event
     */
    fun notifyBackPress() {
        controller?.dispatchEvent(OverlayEvent.BackPress)
    }

    /**
     * Notifies a route change event
     */
    fun notifyRouteChange() {
        controller?.dispatchEvent(OverlayEvent.RouteChange)
    }

    /**
     * Whether any Overlay is showing
     */
    fun hasOverlay(): Boolean = controller?.hasOverlay() ?: false
}

/** Whether an overlay takes the user's attention (a dialog, a sheet, a menu), not a passing toast or banner. */
internal val OverlayOptions.holdsFocus: Boolean
    get() = !passThroughOutside && dismissPolicy.timeoutMillis == null

internal class FocusGate(initial: Boolean = true) {
    var active by mutableStateOf(initial)
        private set
    private var disposed = false
    private var pending: (() -> Unit)? = null

    fun restore(action: () -> Unit) {
        if (disposed) return
        if (active) action() else pending = action
    }

    fun update(value: Boolean) {
        if (disposed) return
        active = value
        if (!value) return
        val action = pending
        cancel()
        action?.invoke()
    }

    fun cancel() { pending = null }

    fun dispose() {
        disposed = true
        active = false
        cancel()
    }
}
