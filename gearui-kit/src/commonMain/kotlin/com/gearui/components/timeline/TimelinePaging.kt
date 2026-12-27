package com.gearui.components.timeline

enum class TimelineDirection { Older, Newer }

/**
 * UI-thread request ownership for one list. Cursors are opaque and belong to the host.
 * Completion after a jump cannot consume a ticket from the replacement window.
 */
class TimelinePaging<K : Any> {
    class Ticket<K : Any> internal constructor(val direction: TimelineDirection, val cursor: K)
    private val running = mutableMapOf<TimelineDirection, Ticket<K>>()
    private val completed = mutableMapOf<TimelineDirection, K>()
    private val exhausted = mutableSetOf<TimelineDirection>()

    fun begin(direction: TimelineDirection, cursor: K): Ticket<K>? {
        if (direction in running || direction in exhausted || completed[direction] == cursor) return null
        return Ticket(direction, cursor).also { running[direction] = it }
    }

    fun finish(ticket: Ticket<K>, hasMore: Boolean): Boolean {
        if (running[ticket.direction] !== ticket) return false
        running.remove(ticket.direction)
        completed[ticket.direction] = ticket.cursor
        if (!hasMore) exhausted.add(ticket.direction)
        return true
    }

    /** A cancellation or failure permits a retry when the edge is entered again. */
    fun cancel(ticket: Ticket<K>) {
        if (running[ticket.direction] === ticket) running.remove(ticket.direction)
    }

    fun reset() {
        running.clear()
        completed.clear()
        exhausted.clear()
    }
}
