package com.gearui.overlay

/** Diagnostic decisions only. Never capture view references, text, routes or account IDs. */
enum class InteractionReason {
    Resize, Background, RouteChange, SessionEnd, HostDisposed, HostChanged, NewLayer,
    BackInactive, BackKeyboard, BackLayer, BackBlocked, BackRow, BackNavigation,
    StaleRow, PointerBlocked, StaleTarget,
    FocusDeferred, FocusReplaced, FocusResumed, FocusDetached, FocusOwnerChanged,
    FocusRouteChanged, FocusRequested
}

/** Window-local, UI-thread only. The oldest entry is evicted after 64 decisions. */
class InteractionTrace internal constructor() {
    data class Entry(val sequence: Long, val reason: InteractionReason, val cancelledFocus: Boolean)
    private val entries = ArrayDeque<Entry>()
    private var sequence = 0L
    var enabled = false
        set(value) {
            field = value
            if (!value) entries.clear()
        }

    fun snapshot(): List<Entry> = entries.toList()

    internal fun record(reason: InteractionReason, cancelledFocus: Boolean = false) {
        if (!enabled) return
        if (entries.size == 64) entries.removeFirst()
        entries.addLast(Entry(++sequence, reason, cancelledFocus))
    }
}
