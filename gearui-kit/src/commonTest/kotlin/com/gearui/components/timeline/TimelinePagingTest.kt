package com.gearui.components.timeline

import com.gearui.components.timeline.TimelineDirection.*
import kotlin.test.*

class TimelinePagingTest {
    @Test fun duplicateViewportSignalsDoNotRestartRequests() {
        val pages = TimelinePaging<Int>()
        val a = assertNotNull(pages.begin(Older, 5))
        val b = assertNotNull(pages.begin(Newer, 5))
        assertNull(pages.begin(Older, 5))
        assertNull(pages.begin(Older, 4))
        assertTrue(pages.finish(a, true))
        assertNull(pages.begin(Older, 5))
        assertNotNull(pages.begin(Older, 4))
        assertTrue(pages.finish(b, false))
        assertNull(pages.begin(Newer, 6))
    }

    @Test fun staleTicketsCannotExhaustOrCancelNewRequests() {
        val pages = TimelinePaging<Long>()
        val old = assertNotNull(pages.begin(Newer, 7))
        pages.reset()
        val current = assertNotNull(pages.begin(Newer, 7))
        assertFalse(pages.finish(old, false))
        pages.cancel(old)
        assertNull(pages.begin(Newer, 7))
        pages.cancel(current)
        assertNotNull(pages.begin(Newer, 7))
    }
}
