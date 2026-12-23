package com.agon.app.ui.components

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

/** Optional haptics for key player actions. Respects the user's Player preference. */
internal class PlayerHaptics(private val enabled: Boolean, private val feedback: HapticFeedback) {
    /** A firm confirmation for play/pause, skip, shuffle, repeat, selection and artwork actions. */
    fun confirm() {
        if (enabled) feedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** A light tick for continuous gestures such as seeking. */
    fun tick() {
        if (enabled) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
}

@Composable
internal fun rememberPlayerHaptics(enabled: Boolean): PlayerHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(enabled, feedback) { PlayerHaptics(enabled, feedback) }
}

/** Polite TalkBack announcement for user-initiated actions. */
@Composable
internal fun rememberAnnouncer(): (String) -> Unit {
    val view = LocalView.current
    return remember(view) { { message -> announce(view, message) } }
}

@Suppress("DEPRECATION")
internal fun announce(view: View, message: String) {
    if (message.isNotEmpty()) view.announceForAccessibility(message)
}
