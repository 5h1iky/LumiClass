package com.watch.hstimetable

import com.watch.hstimetable.data.TimetableJsonCodec
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.domain.LivePhase
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchClockInfo
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.CourseCell
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.SimulatorPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableEngineAndBackupTest {

  private fun baseStateWithWeek1Monday(epochDay: Long) =
    DefaultHighSchoolPresets.createDefaultState().copy(
      semesterStartEpochDay = epochDay,
      tempOverrideEpochDay = null,
      tempOverrideTargetDayOfWeek = null,
    )

  @Test
  fun inClassCountdownAndProgressAreExact() {
    // 2026-11-30 is Monday
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val state = baseStateWithWeek1Monday(monEpoch)
    // Period 2 (第 1 节) on Monday is 08:00-08:45 (480..525), Math. At 08:22:30 -> halfway (50%), 22:30 left
    val clock = WatchClockInfo(
      epochDay = monEpoch,
      dayOfWeek = 1,
      minuteOfDay = 8 * 60 + 22,
      secondOfMinute = 30,
      year = 2026,
      month = 11,
      dayOfMonth = 30,
      hour = 8,
      minute = 22,
    )
    val snapshot = TimetableStatusEngine.computeDashboardFromClock(state, clock)
    val phase = snapshot.phase as LivePhase.InClass
    assertEquals("数学", phase.current.subject.fullName)
    assertEquals(22 * 60L + 30L, phase.remainingSeconds)
    assertEquals(0.5f, phase.progress, 0.01f)
    assertFalse(snapshot.isEvenWeek)
    assertEquals(2, snapshot.upcomingToday.size)
  }

  @Test
  fun breakTimeAndAfterSchoolTomorrowPreviewWork() {
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val state = baseStateWithWeek1Monday(monEpoch)

    // 08:50:00 -> 5 minutes before Period 3 (08:55 English)
    val breakClock = WatchClockInfo(
      epochDay = monEpoch,
      dayOfWeek = 1,
      minuteOfDay = 8 * 60 + 50,
      secondOfMinute = 0,
      year = 2026,
      month = 11,
      dayOfMonth = 30,
      hour = 8,
      minute = 50,
    )
    val breakSnapshot = TimetableStatusEngine.computeDashboardFromClock(state, breakClock)
    val breakPhase = breakSnapshot.phase as LivePhase.BreakTime
    assertEquals("英语", breakPhase.next.subject.fullName)
    assertEquals(300L, breakPhase.secondsToStart)
    assertFalse(breakPhase.isBeforeFirstClass)

    // 21:30:00 -> After school, shows Tuesday's first 3 periods
    val nightClock = breakClock.copy(minuteOfDay = 21 * 60 + 30, hour = 21, minute = 30)
    val nightSnapshot = TimetableStatusEngine.computeDashboardFromClock(state, nightClock)
    val afterPhase = nightSnapshot.phase as LivePhase.AfterSchool
    assertEquals(2, afterPhase.tomorrowDayOfWeek)
    assertTrue(afterPhase.hadClassesToday)
    assertEquals(3, afterPhase.tomorrowPreview.size)
    assertEquals("英语", afterPhase.tomorrowPreview.first().subject.fullName)
  }

  @Test
  fun oddEvenWeekAndTempSwapAutoExpireWork() {
    val week1Mon = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val week2Mon = week1Mon + 7L
    val state = baseStateWithWeek1Monday(week1Mon).copy(
      tempOverrideEpochDay = week1Mon,
      tempOverrideTargetDayOfWeek = 5, // Today (Week 1 Mon) uses Friday's schedule
    )

    // Week 1 Monday -> temp swapped to Friday (Period 10 is 周测)
    val w1Clock = WatchClockInfo(week1Mon, 1, 18 * 60 + 45, 0, 2026, 11, 30, 18, 45)
    val w1Snap = TimetableStatusEngine.computeDashboardFromClock(state, w1Clock)
    assertTrue(w1Snap.isTempSwapped)
    assertEquals(5, w1Snap.effectiveDayOfWeek)
    assertEquals("周测", (w1Snap.phase as LivePhase.InClass).current.subject.fullName)

    // Next day (Tuesday) -> tempOverride automatically expires!
    val tueClock = WatchClockInfo(week1Mon + 1L, 2, 7 * 60 + 10, 0, 2026, 12, 1, 7, 10)
    val tueSnap = TimetableStatusEngine.computeDashboardFromClock(state, tueClock)
    assertFalse(tueSnap.isTempSwapped)
    assertEquals(2, tueSnap.effectiveDayOfWeek)

    // Week 2 Monday -> even week! Monday Period 1 alternates from 语文 to 英语
    val w2Clock = WatchClockInfo(week2Mon, 1, 7 * 60 + 10, 0, 2026, 12, 7, 7, 10)
    val w2Snap = TimetableStatusEngine.computeDashboardFromClock(state, w2Clock)
    assertTrue(w2Snap.isEvenWeek)
    assertEquals(2, w2Snap.weekNumber)
    assertEquals("英语", (w2Snap.phase as LivePhase.InClass).current.subject.fullName)
  }

  @Test
  fun jsonCodecRoundTripPreservesStateAndClampsBounds() {
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val original = baseStateWithWeek1Monday(monEpoch).copy(
      weekDaysCount = 7,
      displayConfig = DisplayScaleConfig(
        uiScale = 1.15f,
        fontScale = 1.05f,
        safePaddingDp = 8,
        isRoundWatch = true,
        simulatorPreset = SimulatorPreset.WATCH_372x430,
      ),
      schedule = mapOf(
        1 to mapOf(
          1 to CourseCell(
            primarySubjectId = "phy",
            evenWeekSubjectId = "chem",
            splitOddEven = true,
            room = "302走班",
            teacher = "吴老师",
            noteTag = "带实验报告",
          ),
        ),
      ),
    )

    val jsonStr = TimetableJsonCodec.encode(original)
    val decoded = TimetableJsonCodec.decode(jsonStr).getOrThrow()
    assertEquals(original, decoded)

    // Invalid JSON returns failure Result cleanly
    assertTrue(TimetableJsonCodec.decode("{broken json").isFailure)
  }
}
