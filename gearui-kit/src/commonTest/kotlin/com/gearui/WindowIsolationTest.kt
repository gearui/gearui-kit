package com.gearui

import com.gearui.foundation.interaction.LastActivated
import com.gearui.navigation.NavRoute
import com.gearui.navigation.NavigatorState
import com.gearui.overlay.OverlayController
import com.gearui.overlay.OverlayDismissPolicy
import com.gearui.overlay.OverlayOptions
import com.gearui.overlay.WindowOverlays
import com.gearui.runtime.SafeArea
import com.gearui.runtime.WindowInsetsState
import com.tencent.kuikly.compose.ui.unit.dp
import kotlin.test.*

class WindowIsolationTest {
    private data class Page(override val routeName: String) : NavRoute

    @Test
    fun simultaneousHostsDoNotConsumeEachOthersEvents() {
        val a = WindowOverlays()
        val b = WindowOverlays()
        val first = OverlayController()
        val second = OverlayController()
        assertNotSame(first.activation, second.activation)
        a.bind(first)
        b.bind(second)
        val dropdown = OverlayOptions(dismissPolicy = OverlayDismissPolicy.Dropdown)
        val events: List<(WindowOverlays) -> Unit> = listOf(
            { it.notifyScroll() }, { it.notifyOutsideClick() }, { it.notifyBackPress() },
            { NavigatorState(Page("list"), it).replace(Page("chat")) },
        )
        for (event in events) {
            var dismissed = 0
            first.show(options = dropdown, onDismiss = { dismissed++ }) {}
            second.show(options = dropdown, onDismiss = { dismissed++ }) {}
            event(a)
            assertFalse(a.hasOverlay())
            assertTrue(b.hasOverlay())
            assertEquals(1, dismissed)
            event(b)
            assertFalse(b.hasOverlay())
            assertEquals(2, dismissed)
        }
    }

    @Test
    fun detachingOldRootDoesNotUnbindReplacement() {
        val events = WindowOverlays()
        val old = OverlayController()
        val replacement = OverlayController()
        events.bind(old)
        events.bind(replacement)
        replacement.show {}
        events.unbind(old)
        assertTrue(events.hasOverlay())
        events.clear()
        events.notifyBackPress()
        assertTrue(replacement.hasOverlay())
        assertFalse(events.hasOverlay())
    }

    @Test
    fun focusIsLocalSingleUseAndExpires() {
        var now = 1L
        val a = LastActivated<Any> { now }
        val b = LastActivated<Any> { now }
        val x = Any()
        val y = Any()
        a.mark(x)
        b.mark(y)
        a.forget(y)
        assertSame(x, a.takeRecent())
        assertNull(a.takeRecent())
        assertSame(y, b.takeRecent())
        a.mark(x)
        a.forget(x)
        assertNull(a.takeRecent())
        b.mark(y)
        now += 1000
        assertNull(b.takeRecent())
    }

    @Test
    fun keyboardAndSafeAreaStayWithOwnerAcrossClear() {
        val a = WindowInsetsState()
        val b = WindowInsetsState()
        a.updateSafeArea(41.dp, 7.dp, 0.dp, 0.dp)
        b.updateSafeArea(18.dp, 9.dp, 0.dp, 0.dp)
        a.updateKeyboardHeight(311.dp)
        b.updateKeyboardHeight(211.dp)
        a.clear()
        assertEquals(0.dp, a.keyboardHeightOverride)
        assertEquals(211.dp, b.keyboardHeightOverride)
        assertEquals(18.dp, b.mergeWith(SafeArea()).top)
        assertEquals(9.dp, b.safeAreaOverride.bottom)
        b.updateKeyboardHeight((-1).dp)
        assertEquals(0.dp, b.keyboardHeightOverride)
    }

    @Test fun focusHandoffIsLocalAndSingleUse() {
        val a = WindowOverlays()
        val b = WindowOverlays()
        val first = OverlayController()
        val second = OverlayController()
        a.bind(first)
        b.bind(second)
        var calls = ""
        a.setWindowFocused(false)
        first.focusGate.restore { calls += "old" }
        first.focusGate.restore { calls += "A" }
        second.focusGate.restore { calls += "B" }
        b.setWindowFocused(false)
        assertEquals("B", calls)
        repeat(2) { a.setWindowFocused(true) }
        assertEquals("BA", calls)
        second.focusGate.restore { fail("route changed") }
        b.notifyRouteChange()
        b.setWindowFocused(true)
        b.setWindowFocused(false)
        second.focusGate.restore { fail("unbound") }
        b.unbind(second)
        second.focusGate.update(true)
    }
}
