package com.gearui.components.timeline

/** The offset is the number of pixels clipped from the first row, not its screen Y. */
internal data class TimelineSample(val key: Any, val index: Int, val height: Int)
internal data class TimelineCorrection(val index: Int, val offset: Int)

/** One instance per list and geometry. Measurements are observations, never size constraints. */
internal class TimelineMeasurements(private val limit: Int = 256) {
    private val heights = linkedMapOf<Any, Int>()
    private var anchor: TimelineSample? = null
    private var clipped = 0
    internal val count get() = heights.size

    init { require(limit > 0) }

    fun reset() {
        heights.clear()
        anchor = null
    }

    fun observe(rows: List<TimelineSample>, offset: Int): TimelineCorrection? {
        val old = anchor
        val first = rows.firstOrNull()
        var resized = false
        for (row in rows) {
            val previous = heights.remove(row.key)
            if (previous != null && previous != row.height) resized = true
            heights[row.key] = row.height
            if (heights.size > limit) heights.remove(heights.keys.first())
        }
        val prior = if (old == null) null else rows.firstOrNull { it.key == old.key }
        // Only repair a measured residual. The lazy list usually maintains the key itself.
        // Never pull an absent anchor back into view after a jump.
        if (old != null && prior != null && prior.height > 0 &&
            (prior.index != old.index || resized)) {
            val target = clipped.coerceAtMost(prior.height - 1)
            if (prior != first || offset != target) {
                anchor = null
                return TimelineCorrection(prior.index, target)
            }
        }
        anchor = first
        clipped = offset.coerceAtLeast(0)
        return null
    }
}
