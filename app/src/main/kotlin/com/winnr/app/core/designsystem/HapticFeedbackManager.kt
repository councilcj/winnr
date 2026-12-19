package com.winnr.app.core.designsystem

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi
import androidx.compose.runtime.staticCompositionLocalOf
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class BreathPhase { INHALE, HOLD, EXHALE }

val LocalHaptics = staticCompositionLocalOf<HapticFeedbackManager?> { null }

/**
 * Haptic choreography. Uses [VibrationEffect.Composition] primitives on API 31+ devices that support them
 * and falls back to amplitude waveforms (or plain one-shots) everywhere else.
 */
@Singleton
class HapticFeedbackManager @Inject constructor(@ApplicationContext context: Context) {

    @Volatile var enabled: Boolean = true

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    private val hasPrimitives: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && vibrator?.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_TICK,
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
            VibrationEffect.Composition.PRIMITIVE_CLICK,
            VibrationEffect.Composition.PRIMITIVE_THUD,
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            VibrationEffect.Composition.PRIMITIVE_SLOW_RISE,
            VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
        ) == true

    fun cancel() {
        vibrator?.cancel()
    }

    /** Hold-to-pledge: ~10 escalating ticks across ~1.5 s. Call [cancel] if the finger lifts early. */
    fun pledgeRamp() {
        if (!enabled || vibrator?.hasVibrator() != true) return
        if (hasPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            composition {
                for (i in 0 until 10) {
                    val gap = if (i == 0) 0 else 165 - i * 9
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.15f + i * 0.085f, gap)
                }
            }
        } else {
            val timings = ArrayList<Long>()
            val amps = ArrayList<Int>()
            for (i in 0 until 10) {
                timings += if (i == 0) 0L else (150L - i * 8L); amps += 0
                timings += 25L; amps += (40 + i * 22).coerceAtMost(255)
            }
            waveform(timings.toLongArray(), amps.toIntArray())
        }
    }

    /** Heavy confirmation thud when the pledge ring completes. */
    fun pledgeConfirm() {
        if (!enabled || vibrator?.hasVibrator() != true) return
        if (hasPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            composition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1f, 0)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f, 70)
            }
        } else {
            waveform(longArrayOf(0, 90, 50, 60), intArrayOf(0, 255, 0, 200))
        }
    }

    fun breathe(phase: BreathPhase) {
        if (!enabled || vibrator?.hasVibrator() != true) return
        if (hasPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            composition {
                when (phase) {
                    BreathPhase.INHALE -> addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 0.9f, 0)
                    BreathPhase.HOLD -> addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.5f, 0)
                    BreathPhase.EXHALE -> addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.8f, 0)
                }
            }
        } else {
            when (phase) {
                BreathPhase.INHALE -> waveform(longArrayOf(0, 40, 40, 60, 40, 90), intArrayOf(0, 60, 0, 110, 0, 170))
                BreathPhase.HOLD -> waveform(longArrayOf(0, 20), intArrayOf(0, 70))
                BreathPhase.EXHALE -> waveform(longArrayOf(0, 90, 40, 60, 40, 40), intArrayOf(0, 170, 0, 110, 0, 60))
            }
        }
    }

    /** Crisp click for popping sensory bubbles. */
    fun bubblePop() {
        if (!enabled || vibrator?.hasVibrator() != true) return
        if (hasPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            composition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f, 0) }
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(14, 180))
        }
    }

    fun tick() {
        if (!enabled || vibrator?.hasVibrator() != true) return
        if (hasPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            composition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f, 0) }
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(10, 120))
        }
    }

    /** Rank unlock fanfare: rise, click, thud, double tick. */
    fun rankUnlock() {
        if (!enabled || vibrator?.hasVibrator() != true) return
        if (hasPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            composition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 1f, 0)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 60)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1f, 90)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.8f, 120)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 1f, 80)
            }
        } else {
            waveform(longArrayOf(0, 60, 60, 80, 60, 140, 80, 40, 60, 40), intArrayOf(0, 100, 0, 180, 0, 255, 0, 160, 0, 220))
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private inline fun composition(build: VibrationEffect.Composition.() -> Unit) {
        val composition = VibrationEffect.startComposition()
        composition.build()
        vibrator?.vibrate(composition.compose())
    }

    private fun waveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        val effect = if (v.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
        v.vibrate(effect)
    }
}
