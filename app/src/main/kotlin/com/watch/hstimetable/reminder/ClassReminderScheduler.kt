package com.watch.hstimetable.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.TimetableState
import java.util.Calendar
import java.util.TimeZone

object ClassReminderScheduler {
  private const val REQUEST_CODE = 202601
  const val EXTRA_DOUBLE_PULSE = "extra_double_pulse"

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return alarmManager.canScheduleExactAlarms()
  }

  fun sync(context: Context, state: TimetableState, nowMillis: Long = System.currentTimeMillis()) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val baseIntent = Intent(context, ReminderReceiver::class.java).apply {
      putExtra(EXTRA_DOUBLE_PULSE, state.reminderConfig.doublePulse)
    }
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val pendingIntent = PendingIntent.getBroadcast(context, REQUEST_CODE, baseIntent, flags)

    if (!state.reminderConfig.enabled) {
      alarmManager.cancel(pendingIntent)
      return
    }

    val nextTriggerMillis = findNextTriggerMillis(state, nowMillis)
    if (nextTriggerMillis == null) {
      alarmManager.cancel(pendingIntent)
      return
    }

    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (alarmManager.canScheduleExactAlarms()) {
          alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMillis, pendingIntent)
        } else {
          // 未授予精确闹钟时使用 AllowWhileIdle 避免息屏 Doze 长时间延迟
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMillis, pendingIntent)
        }
      } else {
        // minSdk = 24 (>= Android M)，始终可用 setExactAndAllowWhileIdle
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMillis, pendingIntent)
      }
    }
  }

  /**
   * 计算下一次课前轻震提醒的毫秒时间戳（纯函数，支持 JVM 单元测试）：
   * - 严格遵循 [TimetableState.weekDaysCount]（双休日不触发隐藏演示课震动）
   * - 兼容临时调休（[TimetableStatusEngine.effectiveDayFor]）与单双周开关
   */
  internal fun findNextTriggerMillis(
    state: TimetableState,
    nowMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long? {
    val clock = WatchTimeUtils.fromEpochMillis(nowMillis, timeZone)
    val leadMin = state.reminderConfig.leadMinutes.coerceIn(1, 10)

    for (dayOffset in 0..14) {
      val targetEpoch = clock.epochDay + dayOffset
      val actualDow = WatchTimeUtils.dayOfWeekFromEpochDay(targetEpoch)
      val (effectiveDow, isTempSwapped) = TimetableStatusEngine.effectiveDayFor(state, targetEpoch, actualDow)
      if (effectiveDow > state.weekDaysCount && !isTempSwapped) continue

      val weekNum = WatchTimeUtils.computeWeekNumber(targetEpoch, state.semesterStartEpochDay)
      val isEven = if (state.enableOddEvenWeek) WatchTimeUtils.isEvenWeek(weekNum) else false
      val entries = TimetableStatusEngine.resolveDayEntries(state, effectiveDow, isEven)

      for (entry in entries) {
        val triggerMin = (entry.period.startMinute - leadMin).coerceAtLeast(0)
        val date = WatchTimeUtils.dateFromEpochDay(targetEpoch)
        val cal = Calendar.getInstance(timeZone).apply {
          set(Calendar.YEAR, date.year)
          set(Calendar.MONTH, date.month - 1)
          set(Calendar.DAY_OF_MONTH, date.dayOfMonth)
          set(Calendar.HOUR_OF_DAY, triggerMin / 60)
          set(Calendar.MINUTE, triggerMin % 60)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val millis = cal.timeInMillis
        if (millis > nowMillis + 5_000L) {
          return millis
        }
      }
    }
    return null
  }
}
