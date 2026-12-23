package com.agon.app.graphics

import android.content.Context
import android.provider.Settings

/**
 * Decides whether the player backdrop may run its ambient drift animation.
 *
 * The backdrop animates only while music is playing, the Player is actually on screen (and the
 * window is resumed), the user has not asked for a static background and the system has not
 * reduced motion (animator duration scale = 0, which is also what "Remove animations" sets).
 */
object BackdropMotion {
    fun shouldAnimate(
        playing: Boolean,
        visible: Boolean,
        staticBackground: Boolean,
        reducedMotion: Boolean,
    ): Boolean = playing && visible && !staticBackground && !reducedMotion

    /** Pure helper so the system preference can be unit tested without a device. */
    fun isReducedMotion(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

    fun readReducedMotion(context: Context): Boolean = runCatching {
        isReducedMotion(
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f),
        )
    }.getOrDefault(false)
}
