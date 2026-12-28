package com.gearui

import com.gearui.navigation.NavRoute
import com.gearui.navigation.NavigatorState
import com.gearui.overlay.*
import com.gearui.runtime.WindowRuntime
import com.tencent.kuikly.compose.ui.unit.dp
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class WindowInteractionsTest {
    private data class Page(override val routeName: String) : NavRoute

    @Test fun backHasOneOwnerIncludingDuringExit() {
        val window = WindowOverlays()
        val host = OverlayController()
        window.bind(host)
        val log = mutableListOf<String>()
        val row = Any()
        window.registerRow(row) { log += "close row" }
        val parent = host.show(options = OverlayOptions(dismissPolicy = OverlayDismissPolicy.Sheet),
            onDismiss = { log += "sheet" }) {}
        val child = host.show(options = OverlayOptions(dismissPolicy = OverlayDismissPolicy.Modal),
            onDismiss = { log += "dialog" }) {}
        fun back(ime: Boolean = false) = window.dispatchBack(ime, { log += "ime" }, { log += "route" })
        back(true)
        host.dismissFromPointer(parent, OverlayEvent.OutsideClick)
        window.notifyScroll()
        assertEquals(listOf("ime"), log)
        back()
        back()
        window.notifyOutsideClick()
        assertEquals(listOf("ime", "dialog"), log)
        host.remove(child)
        back()
        host.remove(parent)
        back()
        window.notifyBackPress()
        window.unregisterRow(row)
        back()
        assertEquals(listOf("ime", "dialog", "sheet", "close row", "route"), log)
    }

    @Test fun swipeDeleteCannotAlsoPopOrSurviveResizing() = runTest {
        val runtime = WindowRuntime(this)
        val window = runtime.overlays
        val nav = NavigatorState(Page("home"), window)
        nav.push(Page("inbox"))
        runtime.resize(400.dp, 800.dp)
        var closed = 0
        val row = Any()
        val epoch = window.gestureEpoch
        window.registerRow(row) { closed++ }
        nav.beginSwipe()
        assertNull(nav.movingEntry)
        window.dispatchBack(false, { fail() }, { fail() })
        window.runRowAction(row, epoch) { fail("late delete after Back") }
        assertEquals(1, closed)
        // Row keeps ownership until its closing animation unmounts.
        assertFalse(window.allowsPageDrag)
        runtime.resize(400.dp, 800.dp)
        assertTrue(window.hasRow)
        runtime.resize(800.dp, 400.dp)
        assertFalse(window.hasRow)
        assertEquals(1, closed)
        window.registerRow(row) { fail() }
        window.runRowAction(row, epoch) { fail("late delete after rotation") }
        var deleted = 0
        window.runRowAction(row, window.gestureEpoch) { deleted++ }
        assertEquals(1, deleted)
        window.unregisterRow(row)
        for ((width, height) in listOf(400 to 800, 200 to 800)) {
            nav.beginSwipe()
            assertNotNull(nav.movingEntry)
            runtime.resize(width.dp, height.dp)
            nav.commitSwipe()
            assertNull(nav.movingEntry)
            assertEquals(Page("inbox"), nav.current.route)
        }
    }

    @Test fun backgroundCancelsDragAndDefersOnlyTheCurrentFocusReturn() {
        val window = WindowOverlays()
        val host = OverlayController()
        window.bind(host)
        val nav = NavigatorState(Page("home"), window)
        nav.push(Page("edit"))
        nav.beginSwipe()
        var restored = 0
        window.setWindowFocused(false)
        host.focusGate.restore { restored++ }
        window.dispatchBack(true, { fail() }, { fail() })
        assertEquals(0, restored)
        window.setWindowFocused(true)
        window.setWindowFocused(true)
        assertEquals(1, restored)
        nav.commitSwipe()
        assertEquals(Page("edit"), nav.current.route)
        nav.beginSwipe()
        host.show {}
        nav.commitSwipe()
        assertEquals(Page("edit"), nav.current.route)
    }

    @Test fun logoutDropsOldCallbacksAndDoesNotDismissAnotherWindow() {
        val runtime = WindowOverlays()
        val other = WindowOverlays()
        val peer = OverlayController()
        other.bind(peer)
        peer.show {}
        val host = OverlayController()
        runtime.bind(host)
        val parent = host.show(onDismiss = { fail("old session callback") }) {}
        host.show(onDismiss = { fail("old child callback") }) {}
        val old = host.items.first()
        runtime.setWindowFocused(false)
        host.focusGate.restore { fail("stale focus") }
        runtime.endSession()
        runtime.setWindowFocused(true)
        host.remove(parent)
        assertFalse(host.canRestoreFocus(old))
        assertTrue(host.items.isEmpty())
        assertTrue(other.hasOverlay())
        host.show(options = OverlayOptions(modal = true,
            dismissPolicy = OverlayDismissPolicy.Modal.copy(backPress = false))) {}
        runtime.dispatchBack(false, { fail() }, { fail() })
        runtime.notifyOutsideClick()
        assertTrue(host.hasOverlay())
    }

    @Test fun staleTimerAndDetachedAnchorCannotDismissSiblings() {
        val host = OverlayController()
        val options = OverlayOptions(dismissPolicy = OverlayDismissPolicy.Dropdown.copy(timeoutMillis = 50))
        val first = host.show(options = options) {}
        val second = host.show(options = options) {}
        host.dispatchLocalEvent(first, OverlayEvent.Timeout)
        assertTrue(host.items.first().exiting.value)
        host.remove(first)
        host.dispatchLocalEvent(first, OverlayEvent.AnchorDetached)
        host.dispatchLocalEvent(first, OverlayEvent.Timeout)
        assertFalse(host.items.single().exiting.value)
        host.dispatchLocalEvent(second, OverlayEvent.AnchorDetached)
        assertTrue(host.items.single().exiting.value)
    }
}
