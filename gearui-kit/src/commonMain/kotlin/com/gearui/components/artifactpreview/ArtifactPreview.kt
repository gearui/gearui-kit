package com.gearui.components.artifactpreview

import androidx.compose.runtime.*
import com.gearui.foundation.disclosure.DisclosureBody
import com.gearui.foundation.disclosure.DisclosureHeader
import com.gearui.foundation.layout.Spacing
import com.gearui.foundation.primitives.Text
import com.gearui.theme.Theme
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.PaddingValues
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.text.style.TextOverflow

/** A read-only preview. References are text and never trigger a fetch or a navigation. */
@Composable
fun ArtifactPreview(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    var open by remember(title, text) { mutableStateOf(false) }
    val shown = expanded ?: open
    val summary = artifactSummary(title, text)
    Column(modifier.fillMaxWidth()) {
        DisclosureHeader(expanded = shown, enabled = text.isNotBlank(), label = summary,
            padding = PaddingValues(vertical = Spacing.sm), gap = Spacing.sm,
            onToggle = {
                if (expanded == null) open = !shown
                onExpandedChange?.invoke(!shown)
            }) {
            Text(summary, modifier = Modifier.weight(1f), style = Theme.typography.bodyMedium,
                color = Theme.colors.foreground, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        DisclosureBody(expanded = shown && text.isNotBlank(), padding = PaddingValues(bottom = Spacing.sm)) {
            Text(text, style = Theme.typography.bodySmall, color = Theme.colors.foreground)
        }
    }
}

internal fun artifactSummary(title: String, text: String): String {
    val first = text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
    return if (first == null || first == title) title else "$title · $first"
}
