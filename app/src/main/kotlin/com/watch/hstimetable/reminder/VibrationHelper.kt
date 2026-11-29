package com.watch.hstimetable.reminder

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object VibrationHelper {
  fun vibrateGentle(context: Context, doublePulse: Boolean) {
    runCatching {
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          val attrs = VibrationAttributes.Builder()
            .setUsage(VibrationAttributes.USAGE_ALARM)
            .build()
          vibrator.vibrate(effect, attrs)
        } else {
          @Suppress("DEPRECATION")
          val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
          @Suppress("DEPRECATION")
          vibrator.vibrate(effect, audioAttrs)
        }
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
}
