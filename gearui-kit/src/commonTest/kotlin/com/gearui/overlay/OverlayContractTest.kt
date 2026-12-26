package com.gearui.overlay

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The overlay dismissal contract (docs/BEHAVIOR_CONTRACT.md §2): which event closes
 * which overlay, and when and how often the caller hears about it.
 */
class OverlayContractTest {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test fun positionIsObservedOnlyWhileADropdownCanDismiss() = runTest {
        val offset = mutableStateOf(0)
        var reads = 0
        var closed = 0
        fun flush() {
            Snapshot.sendApplyNotifications()
            testScheduler.runCurrent()
        }
        val job = backgroundScope.launch {
            OverlayManager.observeScroll { reads++; 0 to offset.value }
        }
        try {
            flush()
            val (host, modal) = controllerWith(OverlayDismissPolicy.Modal)
            OverlayManager.bind(host)
            flush()
            offset.value++
            flush()
            assertEquals(0, reads)
            repeat(2) { cycle ->
                host.show(options = OverlayOptions(dismissPolicy = OverlayDismissPolicy.Dropdown),
                    onDismiss = { closed++ }) {}
                flush()
                assertEquals(cycle, closed)
                offset.value++
                flush()
                assertEquals(cycle + 1, closed)
                flush()
                val idle = reads
                offset.value++
                flush()
                assertEquals(idle, reads)
            }
            assertEquals(0, modal.single())
        } finally {
            job.cancel()
            OverlayManager.unbind()
        }
    }

    private fun controllerWith(vararg policies: OverlayDismissPolicy): Pair<OverlayController, IntArray> {
        val controller = OverlayController()
        val calls = IntArray(policies.size)
        policies.forEachIndexed { i, policy ->
            controller.show(options = OverlayOptions(dismissPolicy = policy), onDismiss = { calls[i]++ }) {}
        }
        return controller to calls
    }

    @Test
    fun onDismissFiresOnceAndAtOnce() {
        val (controller, calls) = controllerWith(OverlayDismissPolicy.Modal)
        val id = controller.items.single().id
        controller.dismiss(id)
        // Immediately — the caller's `visible` flag flips before the exit animation.
        assertEquals(1, calls[0])
        // Still mounted while it animates out, and a second dismissal is a no-op.
        assertTrue(controller.items.single().exiting.value)
        controller.dismiss(id)
        controller.dispatchEvent(OverlayEvent.BackPress)
        controller.dismissAll()
        assertEquals(1, calls[0])
        // Unmounting after the animation does not report again.
        controller.remove(id)
        assertEquals(1, calls[0])
        assertTrue(controller.items.isEmpty())
    }

    @Test
    fun eachEventClosesOnlyWhatItsPolicyAllows() {
        val (controller, calls) = controllerWith(
            OverlayDismissPolicy.Dropdown,  // 0: outside, scroll, back, anchor
            OverlayDismissPolicy.Sheet,     // 1: outside, back
            OverlayDismissPolicy.Modal,     // 2: back only
            OverlayDismissPolicy.toast(),   // 3: timeout only
        )
        val ids = controller.items.map { it.id }
        controller.dispatchEvent(OverlayEvent.Scroll)
        controller.dispatchEvent(OverlayEvent.OutsideClick)
        assertEquals(listOf(0, 0, 0, 0), calls.toList())
        controller.dispatchEvent(OverlayEvent.BackPress)
        assertEquals(listOf(0, 0, 1, 0), calls.toList())
        controller.remove(ids[2])
        controller.dispatchEvent(OverlayEvent.OutsideClick)
        assertEquals(listOf(0, 1, 1, 0), calls.toList())
        controller.remove(ids[1])
        controller.dispatchEvent(OverlayEvent.Scroll)
        assertEquals(listOf(1, 1, 1, 0), calls.toList())
        controller.dispatchEvent(OverlayEvent.Timeout)
        assertEquals(listOf(1, 1, 1, 1), calls.toList())
    }

    @Test
    fun aModalIgnoresOutsideTapsAndScrollUnlessAsked() {
        val (controller, calls) = controllerWith(
            OverlayDismissPolicy.Modal,
            OverlayDismissPolicy.Modal.copy(outsideClick = true),
        )
        controller.dispatchEvent(OverlayEvent.Scroll)
        controller.dispatchEvent(OverlayEvent.OutsideClick)
        assertEquals(listOf(0, 1), calls.toList())
    }

    @Test
    fun aToastSurvivesNavigationAndBack() {
        val (controller, calls) = controllerWith(OverlayDismissPolicy.toast())
        controller.dispatchEvent(OverlayEvent.RouteChange)
        controller.dispatchEvent(OverlayEvent.BackPress)
        controller.dispatchEvent(OverlayEvent.OutsideClick)
        controller.dispatchEvent(OverlayEvent.Scroll)
        assertEquals(0, calls[0])
    }

    @Test
    fun aRouteChangeClosesEveryInteractiveOverlay() {
        val (controller, calls) = controllerWith(
            OverlayDismissPolicy.Dropdown,
            OverlayDismissPolicy.Sheet,
            OverlayDismissPolicy.Modal,
        )
        controller.dispatchEvent(OverlayEvent.RouteChange)
        assertEquals(listOf(1, 1, 1), calls.toList())
    }

    @Test
    fun anAnchorLeavingClosesOnlyAnchoredPanels() {
        val (controller, calls) = controllerWith(OverlayDismissPolicy.Dropdown, OverlayDismissPolicy.Modal)
        controller.dispatchEvent(OverlayEvent.AnchorDetached)
        assertEquals(listOf(1, 0), calls.toList())
    }

    @Test
    fun aCallerCloseDoesNotReportBack() {
        // The caller set visible = false after its own confirm: no second outcome.
        val (controller, calls) = controllerWith(OverlayDismissPolicy.Modal)
        val id = controller.items.single().id
        controller.close(id)
        assertEquals(0, calls[0])
        assertTrue(controller.items.single().exiting.value)
        // Already leaving: a later event does not report either.
        controller.dispatchEvent(OverlayEvent.BackPress)
        controller.dismiss(id)
        assertEquals(0, calls[0])
    }

    @Test
    fun backOneLayer() {
        val (controller, calls) = controllerWith(
            OverlayDismissPolicy.Sheet, OverlayDismissPolicy.Modal, OverlayDismissPolicy.toast()
        )
        controller.dispatchEvent(OverlayEvent.BackPress)
        assertEquals(listOf(0, 1, 0), calls.toList())
        controller.dispatchEvent(OverlayEvent.BackPress)
        assertEquals(listOf(0, 1, 0), calls.toList())
        controller.remove(controller.items[1].id)
        controller.dispatchEvent(OverlayEvent.BackPress)
        assertEquals(listOf(1, 1, 0), calls.toList())
    }

    @Test
    fun manualOverlayBlocksBackToSheet() {
        val (controller, calls) = controllerWith(OverlayDismissPolicy.Sheet, OverlayDismissPolicy.Manual)
        controller.dispatchEvent(OverlayEvent.BackPress)
        assertEquals(listOf(0, 0), calls.toList())
    }

    @Test
    fun backUsesVisualOrderEvenWhenASheetMountsLater() {
        val controller = OverlayController()
        val calls = mutableListOf<String>()
        controller.show(
            options = OverlayOptions(zIndex = 2f, dismissPolicy = OverlayDismissPolicy.Modal),
            onDismiss = { calls += "dialog" },
        ) {}
        controller.show(
            options = OverlayOptions(dismissPolicy = OverlayDismissPolicy.Sheet),
            onDismiss = { calls += "sheet" },
        ) {}
        controller.dispatchEvent(OverlayEvent.BackPress)
        assertEquals(listOf("dialog"), calls)
    }

    @Test
    fun dialogReturnsFocusOnlyToItsExposedParent() {
        val (controller, _) = controllerWith(OverlayDismissPolicy.Sheet, OverlayDismissPolicy.Modal)
        val (sheet, dialog) = controller.items.toList()
        controller.dismiss(dialog.id)
        controller.remove(dialog.id)
        assertTrue(controller.canRestoreFocus(dialog))
        controller.show(options = OverlayOptions(dismissPolicy = OverlayDismissPolicy.Modal)) {}
        assertFalse(controller.canRestoreFocus(dialog))
        controller.dismissAll()
        assertFalse(controller.canRestoreFocus(dialog))
        assertTrue(controller.canRestoreFocus(sheet))
        controller.dispatchEvent(OverlayEvent.RouteChange)
        assertFalse(controller.canRestoreFocus(sheet))
    }
}
