package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator

/** VoxelOS tactile feedback. Toggle via "voxelos_prefs": sound_enabled, haptic_enabled (default true). */
object VoxelSoundManager {
    fun click(context: Context) {
        val prefs = context.getSharedPreferences("voxelos_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("sound_enabled", true)) {
            try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.8f)
            } catch (_: Exception) {}
        }
        if (prefs.getBoolean("haptic_enabled", true)) {
            try {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (v != null && v.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v.vibrate(VibrationEffect.createOneShot(18, 90))
                    } else {
                        @Suppress("DEPRECATION") v.vibrate(18)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    fun setSound(context: Context, on: Boolean) =
        context.getSharedPreferences("voxelos_prefs", Context.MODE_PRIVATE).edit().putBoolean("sound_enabled", on).apply()

    fun setHaptic(context: Context, on: Boolean) =
        context.getSharedPreferences("voxelos_prefs", Context.MODE_PRIVATE).edit().putBoolean("haptic_enabled", on).apply()
}
