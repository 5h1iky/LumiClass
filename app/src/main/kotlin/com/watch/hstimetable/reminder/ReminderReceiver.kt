package com.watch.hstimetable.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.watch.hstimetable.data.TimetableRepository

class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val repo = TimetableRepository(context)
    val state = repo.load()
    if (state.reminderConfig.enabled) {
      val doublePulse = intent?.getBooleanExtra(
        ClassReminderScheduler.EXTRA_DOUBLE_PULSE,
        state.reminderConfig.doublePulse,
      ) ?: state.reminderConfig.doublePulse
      VibrationHelper.vibrateGentle(context, doublePulse)
      ClassReminderScheduler.sync(context, state)
    }
  }
}
