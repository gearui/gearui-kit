package com.gearui.navigation

import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private sealed interface PushRoute : NavRoute {
    data object Home : PushRoute { override val routeName = "home" }
    data object Chat : PushRoute { override val routeName = "chat" }
    data object Profile : PushRoute { override val routeName = "profile" }
}

/**
 * The enter animation of a push, held at its first frame: the scope is attached but
 * never advanced, so what is asserted is the state the page is composed in.
 */
class NavigatorPushTransitionTest {
    private fun attached(): NavigatorState<PushRoute> {
        val s = NavigatorState<PushRoute>(PushRoute.Home)
        s.attach(saveable = {}, onEntryRemovedRef = {}, animScope = TestScope(StandardTestDispatcher()))
        return s
    }

    @Test
    fun aPushedPageArrivesFromOffScreenOverThePreviousOne() {
        val s = attached()
        s.push(PushRoute.Chat)
        assertEquals(PushRoute.Chat, s.movingEntry?.route, "the new page is the moving layer")
        assertEquals(1f, s.transitionFraction, "first frame off-screen right, not covering then jumping")
        assertEquals(listOf(NavLayerRole.Below, NavLayerRole.Moving), s.visibleLayers().map { it.role })
        assertEquals(PushRoute.Home, s.visibleLayers().first().entry.route)
        assertTrue(s.isTransitioning)
        assertFalse(s.canPop, "no swipe or pop starts against a page still arriving")
    }

    @Test
    fun aSecondPushDuringTheEnterIsNotDropped() {
        val s = attached()
        s.push(PushRoute.Chat)
        s.push(PushRoute.Profile)
        assertEquals(listOf(PushRoute.Home, PushRoute.Chat, PushRoute.Profile), s.entriesForTest.map { it.route })
        assertEquals(PushRoute.Profile, s.movingEntry?.route)
        assertEquals(1f, s.transitionFraction)
    }

    @Test
    fun backDuringTheEnterLeavesInsteadOfBeingIgnored() {
        val s = attached()
        s.push(PushRoute.Chat)
        assertTrue(s.pop(), "the arriving page settles and then leaves")
        assertEquals(PushRoute.Chat, s.movingEntry?.route, "now as the leaving layer")
    }

    @Test
    fun replaceDuringTheEnterIsNotRefused() {
        val s = attached()
        s.push(PushRoute.Chat)
        s.replace(PushRoute.Profile)
        assertEquals(listOf(PushRoute.Home, PushRoute.Profile), s.entriesForTest.map { it.route })
    }

    @Test
    fun withoutAnAnimationScopeAPushIsImmediate() {
        val s = NavigatorState<PushRoute>(PushRoute.Home)
        s.push(PushRoute.Chat)
        assertEquals(null, s.movingEntry)
        assertTrue(s.canPop)
    }

    @Test
    fun resetDuringExitDoesNotClearTheNextPush() {
        val dispatcher = StandardTestDispatcher()
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(dispatcher + clock)
        val removed = mutableListOf<String>()
        val s = NavigatorState<PushRoute>(PushRoute.Home)
        s.push(PushRoute.Chat)
        s.attach({}, { removed += it.key }, scope)
        try {
            assertTrue(s.pop())
            assertFalse(s.pop())
            dispatcher.scheduler.runCurrent()
            s.resetTo(PushRoute.Home)
            s.push(PushRoute.Profile)
            dispatcher.scheduler.runCurrent()
            assertEquals(PushRoute.Profile, s.movingEntry?.route)
            assertEquals(2, removed.distinct().size)
            assertEquals(2, removed.size)
            repeat(12) { frame ->
                clock.sendFrame(frame * 100_000_000L)
                dispatcher.scheduler.runCurrent()
            }
            assertFalse(s.isTransitioning)
            assertTrue(s.canPop)
            assertEquals(PushRoute.Profile, s.current.route)
        } finally {
            scope.cancel()
        }
    }
    @Test
    fun detachBeforeFirstFrameSettlesOnlyCommittedExits() {
        val dispatcher = StandardTestDispatcher()
        val scope = CoroutineScope(dispatcher + BroadcastFrameClock())
        val s = NavigatorState<PushRoute>(PushRoute.Home)
        val removed = mutableListOf<PushRoute>()
        fun attachHost() = s.attach({}, { removed += it.route }, scope)
        try {
            s.push(PushRoute.Chat)
            attachHost()
            s.beginSwipe()
            s.cancelSwipe()
            s.detach()
            assertTrue(s.canPop)
            assertTrue(removed.isEmpty())
            attachHost()
            assertTrue(s.pop())
            s.detach()
            dispatcher.scheduler.runCurrent()
            assertEquals(listOf<PushRoute>(PushRoute.Chat), removed)
            assertEquals(PushRoute.Home, s.current.route)
            attachHost()
            s.push(PushRoute.Profile)
            s.detach()
            assertTrue(s.canPop)
            assertEquals(PushRoute.Profile, s.current.route)
        } finally {
            scope.cancel()
        }
    }
}
