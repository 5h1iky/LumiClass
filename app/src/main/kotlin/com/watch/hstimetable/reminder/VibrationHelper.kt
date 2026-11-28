package com.watch.hstimetable.reminder

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object VibrationHelper {
  fun vibrateGentle(context: Context, doublePulse: Boolean) {
    val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      mgr?.defaultVibrator ?: return
    } else {
      @Suppress("DEPRECATION")
      (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator) ?: return
    }
    if (!vibrator.hasVibrator()) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val effect = if (doublePulse) {
        VibrationEffect.createWaveform(
          longArrayOf(0L, 70L, 85L, 90L),
          intArrayOf(0, 145, 0, 165),
          -1,
        )
      } else {
        VibrationEffect.createOneShot(90L, 145)
      }
      vibrator.vibrate(effect)
    } else {
      @Suppress("DEPRECATION")
      if (doublePulse) {
        vibrator.vibrate(longArrayOf(0L, 70L, 85L, 90L), -1)
      } else {
        vibrator.vibrate(90L)
      }
    }
  }
}
