package com.watch.hstimetable.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.watch.hstimetable.data.TimetableRepository

/**
 * 设备重启、系统校时、切换时区或应用覆盖升级后自动重新注册下一次课前轻震提醒。
 */
class ReminderBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (
      action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      val repo = TimetableRepository(context.applicationContext)
      val state = repo.load()
      ClassReminderScheduler.sync(context.applicationContext, state)
    }
  }
}
