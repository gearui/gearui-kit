package com.gearui.components.approval

import androidx.compose.runtime.Composable
import com.gearui.components.button.Button
import com.gearui.components.button.ButtonSize
import com.gearui.components.button.ButtonTheme
import com.gearui.components.button.ButtonType
import com.gearui.foundation.layout.Spacing
import com.gearui.foundation.primitives.Text
import com.gearui.primitives.composite.Card
import com.gearui.theme.Theme
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.unit.dp

/** Only supplied for an actionable request. Null handlers disable individual choices.
 * The host confirms and revalidates the request before submitting a decision.
 */
class ApprovalActions(
    val rejectLabel: String,
    val approveLabel: String,
    val onReject: (() -> Unit)?,
    val onApprove: (() -> Unit)?,
)

/** Keeps request details and warnings visible above the choices, including in narrow windows. */
@Composable
fun ApprovalCard(
    title: String,
    modifier: Modifier = Modifier,
    actions: ApprovalActions? = null,
    nested: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fill = if (nested) Theme.colors.muted else null
    Card(modifier.fillMaxWidth(), containerColor = fill, borderColor = fill) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(text = title, style = Theme.typography.titleSmall)
            content()
            if (actions != null) BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth < 280.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Choice(actions.rejectLabel, actions.onReject, true, Modifier.fillMaxWidth())
                        Choice(actions.approveLabel, actions.onApprove, false, Modifier.fillMaxWidth())
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Choice(actions.rejectLabel, actions.onReject, true, Modifier.weight(1f))
                        Choice(actions.approveLabel, actions.onApprove, false, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(label: String, handler: (() -> Unit)?, reject: Boolean, modifier: Modifier) {
    if (reject) {
        Button(text = label, modifier = modifier, theme = ButtonTheme.DANGER, type = ButtonType.OUTLINE,
            size = ButtonSize.SMALL, disabled = handler == null, onClick = { handler?.invoke() })
    } else {
        Button(text = label, modifier = modifier, size = ButtonSize.SMALL,
            disabled = handler == null, onClick = { handler?.invoke() })
    }
}
