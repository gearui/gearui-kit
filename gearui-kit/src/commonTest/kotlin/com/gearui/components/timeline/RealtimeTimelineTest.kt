package com.gearui.components.timeline

import kotlin.test.*

class RealtimeTimelineTest {
    private fun page(range: IntRange) = TimelinePage(range.toList()) { it }

    @Test fun stableAnchorAcrossBothEndsAndDensityChange() {
        val anchor = page(100..10099).position(4321, 37, 2f)
        assertEquals(4421, page(0..10099).resolve(anchor))
        assertEquals(4421, page(0..10199).resolve(anchor))
        assertEquals(37, anchor.offsetAt(2f))
        assertEquals(56, anchor.offsetAt(3f))
    }

    @Test fun pendingPageCannotAccidentallyJumpToAnotherRow() {
        val anchor = page(0..20).position(15, 0, 1f)
        assertNull(page(0..10).resolve(anchor))
        assertNull(page(1..0).resolve(anchor, allowFallback = true))
        assertEquals(10, page(0..10).resolve(anchor, allowFallback = true))
        assertFailsWith<IllegalArgumentException> { TimelinePage(listOf(1, 1)) { it } }
        assertFailsWith<IllegalArgumentException> { anchor.offsetAt(Float.NaN) }
    }

    @Test fun pauseWinsEvenWithinThresholdAndDuringResize() {
        val policy = TimelineFollow()
        assertTrue(policy.shouldFollow(true, false))
        assertFalse(policy.shouldFollow(false, false))
        assertFalse(policy.shouldFollow(true, true))
        policy.userScrolled(false, 1f)
        repeat(100) { assertFalse(policy.shouldFollow(true, false)) }
        policy.userScrolled(true, 25f)
        assertFalse(policy.following)
        policy.userScrolled(true, 24f)
        assertTrue(policy.following)
        policy.userScrolled(false, 200f)
        policy.returnToEnd()
        assertTrue(policy.following)
    }
}
