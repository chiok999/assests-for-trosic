// SPDX-License-Identifier: AGPL-3.0-only
// Spring solver adapted from the upstream MIT-credited github.com/pushkine/ solver.
package com.app.lyrics

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal data class SpringParameters(val mass: Double, val damping: Double, val stiffness: Double)

internal object LyricPhysics {
    val scale = SpringParameters(2.0, 25.0, 100.0)
    fun position(seeking: Boolean, interlude: Boolean, interval: Long?, ended: Boolean): SpringParameters {
        if (seeking || interlude || (!ended && interval == null)) return SpringParameters(0.9, 15.0, 90.0)
        if (ended) return SpringParameters(0.9, 22.0, 140.0)
        val ratio = (1.0 - (interval!!.coerceIn(100L, 800L) - 100.0) / 700.0).pow(0.2)
        val stiffness = 170.0 + ratio * 50.0
        return SpringParameters(0.9, sqrt(stiffness) * 2.2, stiffness)
    }

    fun stagger(index: Int, firstVisible: Int, focus: Int): Long {
        var delay = 0.0
        var step = 50.0
        for (i in firstVisible until index) {
            delay += step
            if (i >= focus) step /= 1.05
        }
        return delay.toLong()
    }

    fun blur(index: Int, focus: LyricFocus, active: Boolean, manual: Boolean, narrow: Boolean): Float {
        if (manual || active) return 0f
        val distance = if (index < focus.index) abs(focus.index - index) + 1 else abs(index - focus.latest)
        return (1 + distance) * if (narrow) 0.8f else 1f
    }
}

internal class LyricSpring(initial: Float, private var parameters: SpringParameters) {
    var value = initial
        private set
    private var velocity = 0.0
    private var target = initial.toDouble()
    private var pending: Pair<Double, Double>? = null

    fun snap(position: Float) {
        value = position
        target = position.toDouble()
        velocity = 0.0
        pending = null
    }

    fun retarget(position: Float, params: SpringParameters = parameters, delayMs: Long = 0L) {
        parameters = params
        if (abs(position - (pending?.first ?: target)) < 0.001) return
        if (delayMs > 0) pending = position.toDouble() to delayMs / 1000.0
        else { pending = null; target = position.toDouble() }
    }

    fun step(seconds: Double): Float {
        val dt = seconds.coerceIn(0.0, 0.1)
        advance(dt)
        pending?.let { (next, remaining) ->
            if (remaining <= dt) { target = next; pending = null }
            else pending = next to remaining - dt
        }
        if (pending == null && abs(target - value) < 0.01 && abs(velocity) < 0.01 &&
            abs((-parameters.stiffness * (value - target) - parameters.damping * velocity) / parameters.mass) < 0.01
        ) snap(target.toFloat())
        return value
    }

    private fun advance(dt: Double) {
        val (mass, damping, stiffness) = parameters
        val delta = target - value
        if (damping / (2.0 * sqrt(stiffness * mass)) >= 1.0) {
            // Upstream deliberately uses its critical solver for every overdamped spring.
            val frequency = -sqrt(stiffness / mass)
            val leftover = -frequency * delta - velocity
            val decay = exp(dt * frequency)
            value = (target - (delta + dt * leftover) * decay).toFloat()
            velocity = -(leftover + frequency * (delta + dt * leftover)) * decay
        } else {
            val frequency = sqrt(4.0 * mass * stiffness - damping * damping)
            val leftover = (damping * delta - 2.0 * mass * velocity) / frequency
            val oscillation = 0.5 * frequency / mass
            val attenuation = -0.5 * damping / mass
            val c = cos(dt * oscillation)
            val s = sin(dt * oscillation)
            val envelope = exp(dt * attenuation)
            val displacement = c * delta + s * leftover
            value = (target - displacement * envelope).toFloat()
            velocity = -envelope * (attenuation * displacement + oscillation * (-s * delta + c * leftover))
        }
    }
}
