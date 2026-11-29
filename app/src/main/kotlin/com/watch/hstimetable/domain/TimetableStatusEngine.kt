package com.watch.hstimetable.domain

import com.watch.hstimetable.model.CourseCell
import com.watch.hstimetable.model.PeriodSlot
import com.watch.hstimetable.model.SubjectItem
import com.watch.hstimetable.model.TimetableState

enum class SlotProgressState {
  FINISHED,
  ONGOING,
  UPCOMING,
}

data class ResolvedCourseEntry(
  val period: PeriodSlot,
  val cell: CourseCell,
  val subject: SubjectItem,
  val room: String,
  val teacher: String,
  val noteTag: String,
  val isEvenWeekVariant: Boolean,
  val progressState: SlotProgressState = SlotProgressState.UPCOMING,
  val progressFraction: Float = 0f,
)

sealed interface LivePhase {
  data class InClass(
    val current: ResolvedCourseEntry,
    val remainingSeconds: Long,
    val progress: Float,
  ) : LivePhase

  data class BreakTime(
    val next: ResolvedCourseEntry,
    val secondsToStart: Long,
    val isBeforeFirstClass: Boolean,
  ) : LivePhase

  data class AfterSchool(
    val tomorrowDayOfWeek: Int,
    val tomorrowIsEvenWeek: Boolean,
    val tomorrowPreview: List<ResolvedCourseEntry>,
    val hadClassesToday: Boolean,
  ) : LivePhase
}

data class LiveDashboardSnapshot(
  val clock: WatchClockInfo,
  val weekNumber: Int,
  val isEvenWeek: Boolean,
  val enableOddEvenWeek: Boolean,
  val originalDayOfWeek: Int,
  val effectiveDayOfWeek: Int,
  val isTempSwapped: Boolean,
  val examDaysLeft: Int?,
  val examTitle: String?,
  val phase: LivePhase,
  val upcomingToday: List<ResolvedCourseEntry>,
  val accentPaletteKey: String,
)

object TimetableStatusEngine {

  fun resolveDayEntries(
    state: TimetableState,
    dayOfWeek: Int,
    isEvenWeek: Boolean,
    currentMinuteOfDay: Int? = null,
  ): List<ResolvedCourseEntry> {
    val effectiveEven = state.enableOddEvenWeek && isEvenWeek
    val dayMap = state.schedule[dayOfWeek].orEmpty()
    val sortedPeriods = state.periods.sortedBy { it.startMinute }
    return sortedPeriods.mapNotNull { period ->
      val cell = dayMap[period.id] ?: return@mapNotNull null
      val subId = state.activeSubjectIdFor(cell, effectiveEven) ?: return@mapNotNull null
      val subject = state.subjectById(subId) ?: return@mapNotNull null
      val resolvedRoom = cell.room.ifBlank { subject.defaultRoom }
      val resolvedTeacher = cell.teacher.ifBlank { subject.defaultTeacher }
      val isEvenVariant = state.enableOddEvenWeek &&
        cell.splitOddEven &&
        effectiveEven &&
        !cell.evenWeekSubjectId.isNullOrBlank()
      val (progressState, fraction) = if (currentMinuteOfDay == null) {
        SlotProgressState.UPCOMING to 0f
      } else {
        when {
          currentMinuteOfDay >= period.endMinute -> SlotProgressState.FINISHED to 1f
          currentMinuteOfDay < period.startMinute -> SlotProgressState.UPCOMING to 0f
          else -> {
            val total = (period.endMinute - period.startMinute).coerceAtLeast(1)
            val elapsed = currentMinuteOfDay - period.startMinute
            SlotProgressState.ONGOING to (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
          }
        }
      }
      ResolvedCourseEntry(
        period = period,
        cell = cell,
        subject = subject,
        room = resolvedRoom,
        teacher = resolvedTeacher,
        noteTag = cell.noteTag,
        isEvenWeekVariant = isEvenVariant,
        progressState = progressState,
        progressFraction = fraction,
      )
    }
  }

  fun effectiveDayFor(state: TimetableState, todayEpochDay: Long, actualDayOfWeek: Int): Pair<Int, Boolean> {
    val overrideDay = state.tempOverrideTargetDayOfWeek
    return if (
      state.tempOverrideEpochDay != null &&
      state.tempOverrideEpochDay == todayEpochDay &&
      overrideDay != null &&
      overrideDay in 1..7
    ) {
      overrideDay to (overrideDay != actualDayOfWeek)
    } else {
      actualDayOfWeek to false
    }
  }

  fun computeDashboard(
    state: TimetableState,
    nowMillis: Long = System.currentTimeMillis(),
  ): LiveDashboardSnapshot {
    val clock = WatchTimeUtils.fromEpochMillis(nowMillis)
    return computeDashboardFromClock(state, clock)
  }

  fun computeDashboardFromClock(
    state: TimetableState,
    clock: WatchClockInfo,
  ): LiveDashboardSnapshot {
    val weekNumber = WatchTimeUtils.computeWeekNumber(clock.epochDay, state.semesterStartEpochDay)
    val isEvenWeek = if (state.enableOddEvenWeek) WatchTimeUtils.isEvenWeek(weekNumber) else false
    val (effectiveDay, isTempSwapped) = effectiveDayFor(state, clock.epochDay, clock.dayOfWeek)

    val todayEntries = if (effectiveDay <= state.weekDaysCount || isTempSwapped) {
      resolveDayEntries(state, effectiveDay, isEvenWeek, clock.minuteOfDay)
    } else {
      // 双休日（不在 weekDaysCount 内）默认按休息处理，不把演示周六课强行塞入双休
      emptyList()
    }

    val currentSecondOfDay = clock.minuteOfDay * 60L + clock.secondOfMinute
    val ongoing = todayEntries.firstOrNull {
      clock.minuteOfDay >= it.period.startMinute && clock.minuteOfDay < it.period.endMinute
    }

    val phase: LivePhase
    val upcoming: List<ResolvedCourseEntry>
    val accentKey: String

    if (ongoing != null) {
      val startSec = ongoing.period.startMinute * 60L
      val endSec = ongoing.period.endMinute * 60L
      val remaining = (endSec - currentSecondOfDay).coerceAtLeast(0L)
      val totalSec = (endSec - startSec).coerceAtLeast(1L)
      val progress = ((currentSecondOfDay - startSec).toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
      val updatedCurrent = ongoing.copy(progressState = SlotProgressState.ONGOING, progressFraction = progress)
      phase = LivePhase.InClass(current = updatedCurrent, remainingSeconds = remaining, progress = progress)
      upcoming = todayEntries.filter { it.period.startMinute > ongoing.period.startMinute }
      accentKey = ongoing.subject.paletteKey
    } else {
      val nextToday = todayEntries.firstOrNull { it.period.startMinute > clock.minuteOfDay }
      if (nextToday != null) {
        val startSec = nextToday.period.startMinute * 60L
        val secondsToStart = (startSec - currentSecondOfDay).coerceAtLeast(0L)
        val firstStart = todayEntries.first().period.startMinute
        phase = LivePhase.BreakTime(
          next = nextToday,
          secondsToStart = secondsToStart,
          isBeforeFirstClass = clock.minuteOfDay < firstStart,
        )
        upcoming = todayEntries.filter { it.period.startMinute > nextToday.period.startMinute }
        accentKey = nextToday.subject.paletteKey
      } else {
        val tomorrowEpoch = clock.epochDay + 1L
        val tomorrowDow = WatchTimeUtils.dayOfWeekFromEpochDay(tomorrowEpoch)
        val tomorrowWeek = WatchTimeUtils.computeWeekNumber(tomorrowEpoch, state.semesterStartEpochDay)
        val tomorrowEven = if (state.enableOddEvenWeek) WatchTimeUtils.isEvenWeek(tomorrowWeek) else false
        val tomorrowEntries = if (tomorrowDow <= state.weekDaysCount) {
          resolveDayEntries(state, tomorrowDow, tomorrowEven).take(4)
        } else {
          emptyList()
        }
        phase = LivePhase.AfterSchool(
          tomorrowDayOfWeek = tomorrowDow,
          tomorrowIsEvenWeek = tomorrowEven,
          tomorrowPreview = tomorrowEntries,
          hadClassesToday = todayEntries.isNotEmpty(),
        )
        upcoming = emptyList()
        accentKey = tomorrowEntries.firstOrNull()?.subject?.paletteKey ?: "brand"
      }
    }

    val examDays = if (state.examConfig.enabled) {
      WatchTimeUtils.daysUntilDate(
        clock.epochDay,
        state.examConfig.targetYear,
        state.examConfig.targetMonth,
        state.examConfig.targetDay,
      )
    } else null

    return LiveDashboardSnapshot(
      clock = clock,
      weekNumber = weekNumber,
      isEvenWeek = isEvenWeek,
      enableOddEvenWeek = state.enableOddEvenWeek,
      originalDayOfWeek = clock.dayOfWeek,
      effectiveDayOfWeek = effectiveDay,
      isTempSwapped = isTempSwapped,
      examDaysLeft = examDays,
      examTitle = if (state.examConfig.enabled) state.examConfig.title else null,
      phase = phase,
      upcomingToday = upcoming,
      accentPaletteKey = accentKey,
    )
  }

  /**
   * 配合分钟级快照做零 Calendar 分配的秒级倒计时插值（仅用于上课中/课间卡片局部刷新）。
   */
  fun liveInClassMetrics(
    phase: LivePhase.InClass,
    elapsedSecondsSinceSnapshot: Long,
  ): Pair<Long, Float> {
    val delta = elapsedSecondsSinceSnapshot.coerceIn(0L, 60L)
    val remaining = (phase.remainingSeconds - delta).coerceAtLeast(0L)
    val totalSec = ((phase.current.period.endMinute - phase.current.period.startMinute) * 60L).coerceAtLeast(1L)
    val elapsed = (totalSec - remaining).coerceIn(0L, totalSec)
    val progress = (elapsed.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    return remaining to progress
  }

  fun liveBreakSecondsToStart(
    phase: LivePhase.BreakTime,
    elapsedSecondsSinceSnapshot: Long,
  ): Long {
    val delta = elapsedSecondsSinceSnapshot.coerceIn(0L, 60L)
    return (phase.secondsToStart - delta).coerceAtLeast(0L)
  }
}
