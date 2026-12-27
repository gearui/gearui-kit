package com.gearui.sample.examples.timeline

import androidx.compose.runtime.*
import com.gearui.components.navbar.NavBar
import com.gearui.components.scaffold.PageScaffold
import com.gearui.components.timeline.Timeline
import com.gearui.components.timeline.TimelinePage
import com.gearui.foundation.primitives.Text
import com.gearui.foundation.primitives.GearLazyColumn
import com.gearui.theme.Theme
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.foundation.lazy.rememberLazyListState
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.platform.LocalDensity
import com.tencent.kuikly.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Deterministic geometry probe. Delayed media sizing simulates reflow, not a network download. */
@Composable
fun TimelineBenchmark(onBack: () -> Unit, baseline: Boolean = false) {
    val state = rememberLazyListState()
    val density = LocalDensity.current.density
    var start by remember { mutableStateOf(100) }
    var expanded by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf("Preparing 10,000 rows") }
    val rows = remember(start) { (start until 10100).toList() }
    LaunchedEffect(state) {
        suspend fun settle() {
            repeat(4) { withFrameNanos { } }
            delay(350)
        }
        snapshotFlow { state.layoutInfo.totalItemsCount }.first { it == 10000 }
        state.scrollToItem(4900, 17)
        settle()
        fun y() = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == 5000 }?.offset
        val before = y()
        start = 0
        snapshotFlow { state.layoutInfo.totalItemsCount }.first { it == 10100 }
        settle()
        val inserted = y()
        expanded = true
        settle()
        val loaded = y()
        report = "Key 5000 · $before / $inserted / $loaded px"
        println("TimelineProbe density=$density before=$before insert=$inserted media=$loaded baseline=$baseline")
    }
    PageScaffold(backgroundColor = Theme.colors.background) {
        Column(Modifier.fillMaxSize()) {
            NavBar(title = "Timeline 10K", useDefaultBack = true, onBackClick = onBack)
            Text(report, modifier = Modifier.padding(12.dp))
            val content: @Composable (Int) -> Unit = { id ->
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text("Message $id")
                    Text("Mixed height message. ".repeat(1 + id % 6))
                    if (id % 5 == 0) {
                        Box(Modifier.fillMaxWidth().height(if (expanded) 126.dp else 32.dp)
                            .background(Theme.colors.surface))
                    }
                }
            }
            if (baseline) {
                GearLazyColumn(modifier = Modifier.fillMaxSize(), state = state) {
                    items(count = rows.size, key = { rows[it] }) { index -> content(rows[index]) }
                }
            } else {
                val page = remember(rows) { TimelinePage(rows) { it } }
                Timeline(page, state, Modifier.fillMaxSize(), row = content)
            }
        }
    }
}
