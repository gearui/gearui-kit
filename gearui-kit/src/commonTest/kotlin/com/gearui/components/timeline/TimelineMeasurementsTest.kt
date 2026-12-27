package com.gearui.components.timeline

import kotlin.test.*

class TimelineMeasurementsTest {
    private fun row(index: Int, height: Int = 64) = TimelineSample("photo", index, height)

    @Test fun lazyListCompensationIsNotAppliedTwice() {
        val cache = TimelineMeasurements()
        assertNull(cache.observe(listOf(row(100)), 17))
        assertNull(cache.observe(listOf(row(200)), 17))
        assertNull(cache.observe(listOf(row(200, 180)), 17))
        assertNull(cache.observe(listOf(row(200, 180)), 19))
    }

    @Test fun insertionAndImageReflowRepairOnlyResidualOnce() {
        val cache = TimelineMeasurements()
        cache.observe(listOf(row(100)), 17)
        assertEquals(TimelineCorrection(200, 17), cache.observe(listOf(row(200)), 0))
        assertNull(cache.observe(listOf(row(200)), 17))
        assertEquals(TimelineCorrection(200, 17), cache.observe(listOf(row(200, 180)), 34))
        assertNull(cache.observe(listOf(row(200, 180)), 17))
        assertEquals(TimelineCorrection(200, 9), cache.observe(listOf(row(200, 10)), 3))
    }

    @Test fun jumpAndGeometryInvalidationDoNotRewind() {
        val cache = TimelineMeasurements(16)
        repeat(10000) { assertNull(cache.observe(listOf(TimelineSample(it, it, 32 + it % 5)), 8)) }
        assertEquals(16, cache.count)
        cache.reset()
        assertEquals(0, cache.count)
        assertNull(cache.observe(listOf(TimelineSample(9999, 10099, 180)), 0))
    }
}
