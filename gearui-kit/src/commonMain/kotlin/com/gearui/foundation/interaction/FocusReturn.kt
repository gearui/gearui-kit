package com.gearui.foundation.interaction

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.gearui.i18n.currentEpochMillis
import com.tencent.kuikly.compose.extension.nativeRef
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.core.base.DeclarativeBaseView

/**
 * Where screen-reader focus goes back to when an overlay closes: the control that opened
 * it (GearUI spec, Overlay family: "ownership and focus restoration"; what UIKit does for
 * a dismissed modal).
 *
 * The controls that usually open overlays — Button, field triggers, Cell, PressableFeedback
 * — mark themselves when tapped; an overlay shown right after takes that control as its
 * return target, and when the last overlay is gone, focus is moved back with KuiklyUI's
 * `accessibilityFocus()` (VoiceOver: screen-changed on the view; TalkBack: accessibility
 * focus). Without a screen reader running this posts an event nobody reads.
 */
internal class ActivationTracker(private val recent: LastActivated<DeclarativeBaseView<*, *>>) {
    var view: DeclarativeBaseView<*, *>? = null

    fun mark() {
        view?.let(recent::mark)
    }
}

internal class LastActivated<T : Any>(private val clock: () -> Long = ::currentEpochMillis) {
    private var target: T? = null
    private var at = 0L

    fun mark(view: T) {
        target = view
        at = clock()
    }

    fun clear() { target = null }

    fun forget(view: T?) {
        if (target === view) target = null
    }

    fun takeRecent(): T? {
        val current = target ?: return null
        target = null
        return current.takeIf { clock() - at in 0L until 1_000L }
    }
}

internal val LocalLastActivated =
    androidx.compose.runtime.staticCompositionLocalOf<LastActivated<DeclarativeBaseView<*, *>>?> { null }

@Composable
internal fun rememberActivationTracker(): ActivationTracker {
    val recent = LocalLastActivated.current ?: remember { LastActivated<DeclarativeBaseView<*, *>>() }
    val tracker = remember(recent) { ActivationTracker(recent) }
    // Leaving the composition (a popped page) drops the view, here and as the last tap,
    // so neither keeps a page's native tree alive.
    DisposableEffect(tracker) {
        onDispose {
            recent.forget(tracker.view)
            tracker.view = null
        }
    }
    return tracker
}

/** Registers this node's native view as the control [tracker] marks. */
internal fun Modifier.activationTarget(tracker: ActivationTracker): Modifier =
    nativeRef { tracker.view = this }
