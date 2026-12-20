package com.gearui.components.scaffold

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.gearui.foundation.a11y.AccessibilityLayer
import com.gearui.foundation.a11y.AccessibilityLayerBox
import com.gearui.foundation.interaction.consumeNativeTouches
import com.gearui.overlay.LocalEditorBlockedByModal
import com.gearui.overlay.LocalInputBlockedByOverlay
import com.gearui.overlay.OverlayDefaults
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.ui.platform.LocalFocusManager
import com.tencent.kuikly.compose.ui.platform.LocalSoftwareKeyboardController
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.platform.LocalDensity
import com.tencent.kuikly.compose.ui.semantics.clearAndSetSemantics
import com.tencent.kuikly.compose.ui.unit.dp

// Logical content minima from the conversation template (Adaptive Spec G4).
private const val SIDE_WIDTH = 320
private const val DETAIL_MIN = 400
private const val TWO_PANES = SIDE_WIDTH + DETAIL_MIN
private const val THREE_PANES = TWO_PANES + SIDE_WIDTH

internal data class PanePlan(val list: Boolean, val detail: Boolean, val docked: Boolean)

internal fun panePlan(width: Float, selected: Boolean, supporting: Boolean): PanePlan =
    PanePlan(!selected || width >= TWO_PANES, selected || width >= TWO_PANES,
        selected && supporting && width >= THREE_PANES)

/**
 * Uses the bounded content width after navigation and insets. Keep selection and list scroll
 * state in the caller. The detail and supporting slots retain their identity across breakpoints.
 * Supply an opaque supporting surface with its own close action.
 */
@Composable
fun AdaptiveScaffold(
    selected: Boolean,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supporting: (@Composable () -> Unit)? = null,
    onDismissSupporting: () -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = with(LocalDensity.current) { constraints.maxWidth.toDp() }
        val plan = panePlan(width.value, selected, supporting != null)
        val modal = selected && supporting != null && !plan.docked
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(modal) {
            if (modal) {
                focus.clearFocus(force = true)
                keyboard?.hide()
            }
        }

        // Keep the page in place. Native editors can still receive IME callbacks after blur.
        val parentBlock = LocalEditorBlockedByModal.current
        val covered = rememberUpdatedState(modal)
        val blocked = remember(parentBlock) { derivedStateOf { covered.value || parentBlock.value } }
        CompositionLocalProvider(
            LocalInputBlockedByOverlay provides (modal || LocalInputBlockedByOverlay.current),
            LocalEditorBlockedByModal provides blocked,
        ) {
            AccessibilityLayerBox(
                if (modal) AccessibilityLayer.Hidden else AccessibilityLayer.None,
                Modifier.fillMaxSize().then(if (modal) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                Row(Modifier.fillMaxSize().padding(end = if (plan.docked) SIDE_WIDTH.dp else 0.dp)) {
                    if (plan.list) {
                        val size = if (plan.detail) Modifier.width(SIDE_WIDTH.dp).fillMaxHeight()
                            else Modifier.fillMaxSize()
                        Box(size) { list() }
                    }
                    if (plan.detail) Box(Modifier.weight(1f).fillMaxHeight()) { detail() }
                }
            }
        }
        if (modal) {
            Box(Modifier.fillMaxSize().background(OverlayDefaults.scrimColor)
                .consumeNativeTouches().clickable(onClick = onDismissSupporting))
        }
        if (selected && supporting != null) {
            AccessibilityLayerBox(
                if (modal) AccessibilityLayer.Modal else AccessibilityLayer.None,
                Modifier.align(Alignment.CenterEnd).width(SIDE_WIDTH.dp).fillMaxHeight().consumeNativeTouches(),
                content = supporting,
            )
        }
    }
}
