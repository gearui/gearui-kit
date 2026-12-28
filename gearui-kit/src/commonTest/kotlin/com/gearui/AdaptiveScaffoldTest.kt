package com.gearui

import com.gearui.components.scaffold.PanePlan
import com.gearui.components.scaffold.panePlan
import com.gearui.runtime.WindowRuntime
import com.tencent.kuikly.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlin.test.Test
import kotlin.test.assertEquals

class AdaptiveScaffoldTest {
    @Test
    fun breakpointsAreReversible() {
        repeat(100) {
            for (width in listOf(719, 720, 721, 1039, 1040, 1041, 1040, 1039, 721, 720, 719)) {
                val w = width.toFloat()
                assertEquals(PanePlan(true, width >= 720, false), panePlan(w, false, true))
                assertEquals(PanePlan(width >= 720, true, false), panePlan(w, true, false))
                assertEquals(PanePlan(width >= 720, true, width >= 1040), panePlan(w, true, true))
            }
        }
    }

    @Test
    fun disposedWindowIgnoresLateMeasurements() {
        val a = WindowRuntime(CoroutineScope(Job()))
        val b = WindowRuntime(CoroutineScope(Job()))
        a.resize(390.dp, 800.dp)
        b.resize(1200.dp, 900.dp)
        a.listScroll.started()
        assertEquals(1, a.listScroll.count)
        assertEquals(0, b.listScroll.count)
        a.scope.cancel()
        a.resize(800.dp, 390.dp)
        assertEquals(390.dp, a.width)
        assertEquals(1200.dp, b.width)
        b.resize(720.dp, 500.dp)
        assertEquals(500.dp, b.height)
        b.scope.cancel()
    }
}
