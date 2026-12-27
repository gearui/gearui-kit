package com.gearui.components.timeline

/** The offset is the number of pixels clipped from the first row, not its screen Y. */
internal data class TimelineSample(val key: Any, val index: Int, val height: Int)
internal data class TimelineCorrection(val index: Int, val offset: Int)

/** One instance per list and geometry. Measurements are observations, never size constraints. */
internal class TimelineMeasurements(private val limit: Int = 256) {
    private val samples = linkedMapOf<Any, TimelineSample>()
    private var anchor: TimelineSample? = null
    private var clipped = 0
    internal val count get() = samples.size

    init { require(limit > 0) }

    fun sample(key: Any, index: Int, height: Int): TimelineSample {
        val cached = samples[key]
        if (cached != null && cached.index == index && cached.height == height) return cached
        return TimelineSample(key, index, height)
    }

    fun reset() {
        samples.clear()
        anchor = null
    }

    fun observe(rows: List<TimelineSample>, offset: Int): TimelineCorrection? {
        val old = anchor
        val first = rows.firstOrNull()
        var resized = false
        for (row in rows) {
            val previous = samples[row.key]
            if (previous === row) continue
            if (previous != null && previous.height != row.height) resized = true
            samples[row.key] = row
            if (samples.size > limit) samples.remove(samples.keys.first())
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
