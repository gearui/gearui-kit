package com.gearui.components.aicomposer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.gearui.i18n.I18n
import com.gearui.components.button.Button
import com.gearui.components.button.ButtonShape
import com.gearui.components.button.ButtonSize
import com.gearui.components.button.ButtonTheme
import com.gearui.components.icon.*
import com.gearui.components.suggestion.Suggestion
import com.gearui.components.suggestion.SuggestionChips
import com.gearui.components.textarea.AutoResizeTextarea
import com.gearui.foundation.border.BorderWidth
import com.gearui.foundation.field.FieldVariant
import com.gearui.foundation.layout.Spacing
import com.gearui.foundation.primitives.Text
import com.gearui.foundation.material.LocalSurfaceShadowStyles
import com.gearui.foundation.material.surfaceShadowStyles
import com.gearui.theme.Theme
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.border
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.draw.clip
import com.tencent.kuikly.compose.ui.focus.FocusRequester
import com.tencent.kuikly.compose.ui.unit.dp

/** The host owns the draft and decides when a running task can be stopped or resumed. */
@Composable
fun AIComposer(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    sendLabel: String,
    stopLabel: String,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    showStop: Boolean = false,
    sending: Boolean = false,
    stopping: Boolean = false,
    sendEnabled: Boolean = true,
    maxLength: Int? = null,
    maxLines: Int = 6,
    focusRequester: FocusRequester? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    showLengthHint: Boolean = false,
    suggestions: List<Suggestion> = emptyList(),
    /** Set only while resubmitting the same failed draft. The host owns idempotency. */
    retryLabel: String? = null,
    /** Full-width context inside the field, e.g. selected files or suggested replies. */
    contextContent: (@Composable () -> Unit)? = null,
    stopIcon: IconSource = Icons.stop.filled,
    hasAttachment: Boolean = false,
    leadingAction: (@Composable () -> Unit)? = null,
) {
    val inputFocus = focusRequester ?: remember { FocusRequester() }
    val selected = remember { mutableStateOf<String?>(null) }
    val available = remember(suggestions, maxLength) { composerSuggestions(suggestions, maxLength) }
    val unchanged = isSuggestedDraft(value, selected.value, available)
    // A delayed chip tap must not overwrite edits or restart a turn after recovery.
    val select = rememberUpdatedState<(Suggestion) -> Unit> { choice ->
        if (canSuggest(value, sendEnabled, sending, stopping, showStop) && choice in available) {
            selected.value = choice.prompt
            onValueChange(choice.prompt)
        }
    }
    // Focus only after the host has accepted the draft and the field has recomposed.
    LaunchedEffect(unchanged) {
        if (unchanged && !sending && !stopping && !showStop && sendEnabled) inputFocus.requestFocus()
        else selected.value = null
    }
    val shape = RoundedCornerShape(20.dp)
    val colors = Theme.colors
    Column(modifier.fillMaxWidth().clip(shape).background(colors.surface)
        .border(BorderWidth.thin, colors.border, shape).padding(Spacing.xs)) {
        contextContent?.invoke()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.Bottom) {
            leadingAction?.invoke()
            Column(Modifier.weight(1f)) {
                if (suggestions.isNotEmpty() && canSuggest(value, sendEnabled, sending, stopping, showStop)) {
                    if (available.isNotEmpty()) {
                        SuggestionChips(available, onSelect = { select.value(it) },
                            modifier = Modifier.padding(bottom = Spacing.xs))
                    }
                }
                CompositionLocalProvider(LocalSurfaceShadowStyles provides surfaceShadowStyles().copy(field = emptyList())) {
                    AutoResizeTextarea(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(),
                        variant = FieldVariant.PRIMARY, outlined = false, maxLines = maxLines, enabled = !sending,
                        placeholder = placeholder, maxLength = maxLength, focusRequester = inputFocus,
                        onFocusChanged = onFocusChanged, minHeight = 36.dp)
                }
                if (showLengthHint && maxLength != null && composerNearLimit(value.length, maxLength)) {
                    Text("${value.length} / $maxLength", modifier = Modifier.align(Alignment.End),
                        style = Theme.typography.bodyExtraSmall, maxLines = 1,
                        color = if (value.length >= maxLength) colors.destructive else colors.mutedForeground)
                }
            }
            if (unchanged && !sending && !stopping && !showStop && sendEnabled) {
                Button(icon = Icons.x, shape = ButtonShape.CIRCLE, size = ButtonSize.SMALL,
                    theme = ButtonTheme.DEFAULT, contentDescription = I18n.strings.field.clear,
                    onClick = { selected.value = null; onValueChange("") })
            }
            val enabled = composerActionEnabled(value, showStop, sending, stopping, sendEnabled, maxLength, hasAttachment)
            if (showStop) {
                Button(icon = stopIcon, shape = ButtonShape.CIRCLE, size = ButtonSize.SMALL,
                    theme = ButtonTheme.DEFAULT, contentDescription = stopLabel, disabled = !enabled,
                    loading = stopping, onClick = { if (enabled) onStop() })
            } else {
                Button(icon = if (retryLabel == null) Icons.arrowUp else Icons.arrowClockwise, shape = ButtonShape.CIRCLE, size = ButtonSize.SMALL,
                    contentDescription = retryLabel ?: sendLabel, disabled = !enabled, loading = sending,
                    onClick = { if (enabled) onSend() })
            }
        }
    }
}

internal fun composerActionEnabled(value: String, stop: Boolean, sending: Boolean, stopping: Boolean,
    sendEnabled: Boolean, maxLength: Int?, hasAttachment: Boolean = false): Boolean =
    !sending && !stopping && (stop || (sendEnabled && (value.isNotBlank() || hasAttachment) && (maxLength == null || value.length <= maxLength)))

/** Show the final tenth, capped at 200 UTF-16 units to match the field limit. */
internal fun composerNearLimit(length: Int, limit: Int): Boolean =
    limit > 0 && length >= limit - minOf(200, limit / 10)

internal fun canSuggest(draft: String, enabled: Boolean, sending: Boolean, stopping: Boolean, showStop: Boolean) =
    draft.isEmpty() && enabled && !sending && !stopping && !showStop

/** Keep stable keys and omit prompts the field would truncate. */
internal fun composerSuggestions(items: List<Suggestion>, limit: Int?): List<Suggestion> =
    items.distinctBy { it.id }.filter {
        it.id.isNotBlank() && it.label.isNotBlank() && it.prompt.isNotBlank() &&
            (limit == null || it.prompt.length <= limit)
    }

internal fun isSuggestedDraft(value: String, selected: String?, suggestions: List<Suggestion>): Boolean =
    selected != null && selected == value && suggestions.any { it.prompt == selected }
