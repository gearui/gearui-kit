package com.gearui.overlay

import com.gearui.overlay.InteractionReason.*
import kotlin.test.*

class InteractionTraceTest {
    @Test fun cancellationHasACauseAndCannotReplay() {
        val window = WindowOverlays()
        val host = OverlayController()
        window.bind(host)
        window.trace.enabled = true
        window.setWindowFocused(false)
        host.focusGate.restore { fail() }
        window.notifyBackPress()
        window.notifyRouteChange()
        host.focusGate.restore { fail() }
        host.focusGate.restore {}
        window.setWindowFocused(true)
        window.setWindowFocused(true)
        val entries = window.trace.snapshot()
        assertEquals(listOf(Background, FocusDeferred, BackInactive, RouteChange, RouteChange,
            FocusDeferred, FocusReplaced, FocusResumed), entries.map { it.reason })
        assertEquals(listOf(RouteChange, FocusReplaced), entries.filter { it.cancelledFocus }.map { it.reason })
    }

    @Test fun decisionsAreBoundedOptInAndIsolated() {
        val window = WindowOverlays()
        val peer = WindowOverlays()
        val host = OverlayController()
        window.bind(host)
        window.notifyBackPress()
        assertTrue(window.trace.snapshot().isEmpty())
        window.trace.enabled = true
        peer.trace.enabled = true
        repeat(70) { window.dispatchBack(true, {}, { fail() }) }
        host.show {}
        window.notifyBackPress()
        window.notifyBackPress()
        val entries = window.trace.snapshot()
        assertEquals(64, entries.size)
        assertEquals(9L, entries.first().sequence)
        assertEquals(listOf(BackLayer, BackBlocked), entries.takeLast(2).map { it.reason })
        assertTrue(peer.trace.snapshot().isEmpty())
        window.trace.enabled = false
        assertTrue(window.trace.snapshot().isEmpty())
    }
}
