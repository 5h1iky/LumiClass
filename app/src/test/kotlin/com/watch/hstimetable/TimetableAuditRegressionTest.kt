package com.watch.hstimetable

import com.watch.hstimetable.data.TimetableJsonCodec
import com.watch.hstimetable.data.TimetableRepository
import com.watch.hstimetable.domain.DailyTimelineRow
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.domain.LivePhase
import com.watch.hstimetable.domain.PeriodScheduleHelper
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchClockInfo
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.CourseCell
import com.watch.hstimetable.model.DaySection
import com.watch.hstimetable.model.ExamCountdownConfig
import com.watch.hstimetable.model.PeriodSlot
import com.watch.hstimetable.model.ReminderConfig
import com.watch.hstimetable.net.AnnounceService
import com.watch.hstimetable.net.UpdateChecker
import com.watch.hstimetable.reminder.ClassReminderScheduler
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableAuditRegressionTest {

  private val shanghaiTz: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")

  private fun epochMillisAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
    Calendar.getInstance(shanghaiTz).apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  // =========================================================
  // 1. ClassReminderScheduler：双休跳过、6天制、调休与提前量
  // =========================================================
  @Test
  fun reminderSkipsWeekendInFiveDayModeEvenWhenDemoSaturdayExists() {
    // 2026-12-04 是周五；demoSchedule 默认含周六课，但 5 天双休模式绝不能在周六震动
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val state = DefaultHighSchoolPresets.createDefaultState().copy(
      semesterStartEpochDay = monEpoch,
      weekDaysCount = 5,
      enableOddEvenWeek = false,
      reminderConfig = ReminderConfig(enabled = true, leadMinutes = 2, doublePulse = false),
      schedule = DefaultHighSchoolPresets.demoSchedule(includeSaturday = true),
    )

    // 周五晚上 22:00 后查找下一次提醒，应直接跳过周六/周日，落到下周一 (2026-12-07) 早读 07:00 - 2min = 06:58
    val friNight = epochMillisAt(2026, 12, 4, 22, 0)
    val nextMillis = ClassReminderScheduler.findNextTriggerMillis(state, friNight, shanghaiTz)
    assertNotNull(nextMillis)
    val expectedMonMorning = epochMillisAt(2026, 12, 7, 6, 58)
    assertEquals(expectedMonMorning, nextMillis)
  }

  @Test
  fun reminderTriggersOnSaturdayInSixDayModeOrWhenTempSwapped() {
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val satEpoch = WatchTimeUtils.epochDayOf(2026, 12, 5)
    val base = DefaultHighSchoolPresets.createDefaultState().copy(
      semesterStartEpochDay = monEpoch,
      enableOddEvenWeek = false,
      reminderConfig = ReminderConfig(enabled = true, leadMinutes = 3, doublePulse = true),
      schedule = DefaultHighSchoolPresets.demoSchedule(includeSaturday = true),
    )

    // 6 天制：周五晚 22:00 后应触发周六 07:00 - 3min = 06:57
    val friNight = epochMillisAt(2026, 12, 4, 22, 0)
    val sixDayNext = ClassReminderScheduler.findNextTriggerMillis(base.copy(weekDaysCount = 6), friNight, shanghaiTz)
    assertEquals(epochMillisAt(2026, 12, 5, 6, 57), sixDayNext)

    // 5 天制但周六被临时调休为按周一课表上课：周六 06:30 应触发 06:57
    val swappedFiveDay = base.copy(
      weekDaysCount = 5,
      tempOverrideEpochDay = satEpoch,
      tempOverrideTargetDayOfWeek = 1,
    )
    val satEarly = epochMillisAt(2026, 12, 5, 6, 30)
    val swapNext = ClassReminderScheduler.findNextTriggerMillis(swappedFiveDay, satEarly, shanghaiTz)
    assertEquals(epochMillisAt(2026, 12, 5, 6, 57), swapNext)

    // 空课表返回 null
    val emptyNext = ClassReminderScheduler.findNextTriggerMillis(base.copy(schedule = emptyMap()), friNight, shanghaiTz)
    assertNull(emptyNext)
  }

  // =========================================================
  // 2. 同类课自动同步：仅改备忘绝不破坏特殊教室（如实验室）
  // =========================================================
  @Test
  fun editingOnlyNoteTagDoesNotOverwriteOtherCellsSpecialRoom() {
    val base = DefaultHighSchoolPresets.createDefaultState().copy(
      autoSyncSubjectMeta = true,
      schedule = mapOf(
        1 to mapOf(
          5 to CourseCell(primarySubjectId = "chem", room = "205走班", teacher = "", noteTag = ""),
        ),
        2 to mapOf(
          4 to CourseCell(primarySubjectId = "chem", room = "化学实验室", teacher = "实验员", noteTag = "实验"),
        ),
      ),
    )

    // 1. 打开周一第 5 节化学（默认回填教室="205走班"、老师="郑老师"），仅添加备忘并保存
    val res1 = base.applyCourseCellEditDetailed(
      dayOfWeek = 1,
      periodId = 5,
      cell = CourseCell(primarySubjectId = "chem", room = "205走班", teacher = "郑老师", noteTag = "带实验报告"),
    )
    assertFalse(res1.syncedMeta)
    assertEquals(0, res1.syncedOtherCells)
    assertEquals("化学实验室", res1.state.schedule[2]?.get(4)?.room)
    assertEquals("实验员", res1.state.schedule[2]?.get(4)?.teacher)
    assertEquals("带实验报告", res1.state.schedule[1]?.get(5)?.noteTag)

    // 2. 打开周二第 4 节化学实验室，仅改备忘，周一第 5 节仍保留 "205走班"
    val res2 = res1.state.applyCourseCellEditDetailed(
      dayOfWeek = 2,
      periodId = 4,
      cell = CourseCell(primarySubjectId = "chem", room = "化学实验室", teacher = "实验员", noteTag = "穿实验服"),
    )
    assertFalse(res2.syncedMeta)
    assertEquals("205走班", res2.state.schedule[1]?.get(5)?.room)

    // 3. 明确修改周一第 5 节教室为 "308走班"（不改老师）：只同步教室，不覆盖周二第 4 节的老师和备忘
    val res3 = res2.state.applyCourseCellEditDetailed(
      dayOfWeek = 1,
      periodId = 5,
      cell = CourseCell(primarySubjectId = "chem", room = "308走班", teacher = "郑老师", noteTag = "带实验报告"),
    )
    assertTrue(res3.syncedMeta)
    assertEquals(1, res3.syncedOtherCells)
    assertEquals("308走班", res3.state.schedule[2]?.get(4)?.room)
    assertEquals("实验员", res3.state.schedule[2]?.get(4)?.teacher)
    assertEquals("穿实验服", res3.state.schedule[2]?.get(4)?.noteTag)
    assertEquals("308走班", res3.state.subjectById("chem")?.defaultRoom)
  }

  // =========================================================
  // 3. 作息调整与每日分组列表：跨时段交错绝不产生重复 LazyColumn Key
  // =========================================================
  @Test
  fun interleavedPeriodSectionsStillProduceUniqueLazyColumnKeys() {
    val base = DefaultHighSchoolPresets.createDefaultState()
    // 故意把下午第 5 节（id=6, AFTERNOON）的开始时间调到上午 09:45（夹在 MORNING 之间）
    val movedPeriods = PeriodScheduleHelper.adjustPeriods(
      periods = base.periods,
      periodId = 6,
      newStartMinute = 9 * 60 + 45,
      newEndMinute = 10 * 60 + 5,
      cascadeFollowing = false,
    )
    val state = base.copy(periods = movedPeriods)
    val rows = PeriodScheduleHelper.buildDailyRows(state, dayOfWeek = 1, isEvenWeek = false, currentMinuteOfDay = 9 * 60)

    val headers = rows.filterIsInstance<DailyTimelineRow.Header>()
    // 出现至少两个 MORNING 分组头
    assertTrue(headers.count { it.section == DaySection.MORNING } >= 2)
    // 所有行 stableKey 必须全局唯一
    val keys = rows.map { it.stableKey }
    assertEquals(keys.size, keys.toSet().size)
  }

  @Test
  fun nextAvailablePeriodLabelAvoidsDuplicateAfterDeletingMiddleSlot() {
    val periods = listOf(
      PeriodSlot(10, "晚1", "晚1", DaySection.EVENING, 18 * 60 + 40, 19 * 60 + 25),
      PeriodSlot(12, "晚3", "晚3", DaySection.EVENING, 20 * 60 + 30, 21 * 60 + 20),
    )
    val (label, tag) = PeriodScheduleHelper.nextAvailableLabel(periods, DaySection.EVENING)
    assertFalse(label in periods.map { it.label })
    assertFalse(tag in periods.map { it.shortTag })
  }

  // =========================================================
  // 4. 持久化原子写入、.bak 自愈恢复与脏 JSON 清洗
  // =========================================================
  @Test
  fun repositoryAtomicSaveAndBackupRecoveryWork() {
    val tempDir = File(System.getProperty("java.io.tmpdir"), "lumiclass_repo_test_${System.nanoTime()}")
    try {
      val repo = TimetableRepository(tempDir)
      // 初次加载无文件 -> 返回未完成引导初始态
      assertFalse(repo.load().onboardingCompleted)

      val stateV1 = DefaultHighSchoolPresets.createDefaultState(onboardingCompleted = true).copy(weekDaysCount = 6)
      val stateV2 = stateV1.copy(weekDaysCount = 7)
      repo.save(stateV1)
      repo.save(stateV2)

      assertEquals(7, repo.load().weekDaysCount)

      // 模拟主文件写入损坏 -> 自动从 .bak (stateV1) 恢复，绝不丢课表
      val primaryFile = File(tempDir, TimetableRepository.FILE_NAME)
      primaryFile.writeText("{corrupted_json_truncated", Charsets.UTF_8)
      val recovered = repo.load()
      assertTrue(recovered.onboardingCompleted)
      assertEquals(6, recovered.weekDaysCount)

      // 模拟主文件与 .bak 同时损坏 -> 保留 .corrupted 现场文件并安全回退
      primaryFile.writeText("broken1", Charsets.UTF_8)
      File(tempDir, "${TimetableRepository.FILE_NAME}.bak").writeText("broken2", Charsets.UTF_8)
      val fallback = repo.load()
      assertFalse(fallback.onboardingCompleted)
      assertTrue(File(tempDir, "${TimetableRepository.FILE_NAME}.corrupted").exists())
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun jsonCodecSanitizesMalformedPeriodsAndExamDate() {
    val dirty = DefaultHighSchoolPresets.createDefaultState().copy(
      weekDaysCount = 99,
      periods = listOf(
        PeriodSlot(1, "", "", DaySection.MORNING, 8 * 60, 7 * 60), // end < start
        PeriodSlot(1, "重复ID", "重", DaySection.MORNING, 9 * 60, 9 * 60 + 45), // duplicate id
      ),
      examConfig = ExamCountdownConfig(enabled = true, title = "高考", targetYear = 2026, targetMonth = 2, targetDay = 31),
    )
    val encoded = TimetableJsonCodec.encode(dirty)
    val decoded = TimetableJsonCodec.decode(encoded).getOrThrow()
    assertEquals(7, decoded.weekDaysCount)
    assertEquals(1, decoded.periods.size)
    assertTrue(decoded.periods.first().endMinute > decoded.periods.first().startMinute)
    assertEquals(28, decoded.examConfig.targetDay)
  }

  // =========================================================
  // 5. 公告防校园网 HTML 劫持 + 限流读取上限 + 更新语义化版本比对
  // =========================================================
  @Test
  fun announceServiceDistinguishesInvalidCaptivePortalFromDisabled() {
    val htmlPortal = "<html><head><title>Campus WiFi Login</title></head><body>Please login</body></html>"
    assertEquals(AnnounceService.ParseStatus.INVALID, AnnounceService.parseOutcome(htmlPortal).status)
    assertEquals(AnnounceService.ParseStatus.INVALID, AnnounceService.parseGithubContentsOutcome(htmlPortal).status)

    val ghRateLimit = """{"message":"API rate limit exceeded","documentation_url":"https://docs.github.com"}"""
    assertEquals(AnnounceService.ParseStatus.INVALID, AnnounceService.parseGithubContentsOutcome(ghRateLimit).status)

    val disabled = """{"enabled":false,"id":"a1","title":"停用公告"}"""
    assertEquals(AnnounceService.ParseStatus.EMPTY_OR_DISABLED, AnnounceService.parseOutcome(disabled).status)

    val expired = """{"enabled":true,"id":"a2","title":"过期公告","showUntil":1000}"""
    assertEquals(AnnounceService.ParseStatus.EMPTY_OR_DISABLED, AnnounceService.parseOutcome(expired, nowMillis = 2000L).status)

    val active = """{"enabled":true,"id":"a3","title":"有效公告","showUntil":0}"""
    val activeOutcome = AnnounceService.parseOutcome(active, nowMillis = 2000L)
    assertEquals(AnnounceService.ParseStatus.ACTIVE, activeOutcome.status)
    assertEquals("a3", activeOutcome.announcement?.id)

    // readTextCapped 限制最大读取字节
    val huge = "a".repeat(200)
    val capped = AnnounceService.readTextCapped(ByteArrayInputStream(huge.toByteArray()), maxBytes = 64)
    assertEquals(64, capped.length)
  }

  @Test
  fun updateCheckerSemVerAndRedirectFallbackWork() {
    assertTrue(UpdateChecker.isNewer("1.1.2", "1.1.1"))
    assertTrue(UpdateChecker.isNewer("1.2.0", "1.2.0-beta.1"))
    assertFalse(UpdateChecker.isNewer("1.2-rc1", "1.2.0"))
    assertFalse(UpdateChecker.isNewer("1.2.0-beta.1", "1.2.0"))
    assertTrue(UpdateChecker.isNewer("1.2.0-beta.2", "1.2.0-beta.1"))
    assertTrue(UpdateChecker.isNewer("1.1.1.1", "1.1.1"))
    assertFalse(UpdateChecker.isNewer("v1.1.2", "1.1.2"))

    val redirectInfo = UpdateChecker.parseTagFromRedirectLocation("https://github.com/5h1iky/LumiClass/releases/tag/v1.1.2")
    assertNotNull(redirectInfo)
    assertEquals("1.1.2", redirectInfo!!.version)
    assertEquals("https://github.com/5h1iky/LumiClass/releases/tag/v1.1.2", redirectInfo.htmlUrl)
    assertNull(UpdateChecker.parseTagFromRedirectLocation("https://github.com/5h1iky/LumiClass/releases"))
    assertNull(UpdateChecker.parseTagFromRedirectLocation("https://evil.example.com/login"))
  }

  // =========================================================
  // 6. 时间工具与秒级插值计算
  // =========================================================
  @Test
  fun watchTimeUtilsLeapYearCrossYearAndLiveInterpolationWork() {
    assertEquals(29, WatchTimeUtils.maxDaysInMonth(2028, 2))
    assertEquals(28, WatchTimeUtils.maxDaysInMonth(2026, 2))

    val dec30 = WatchTimeUtils.epochDayOf(2026, 12, 30)
    assertEquals(3, WatchTimeUtils.daysUntilDate(dec30, 2027, 1, 2))
    assertEquals("07:05", WatchTimeUtils.formatMinuteOfDay(7 * 60 + 5))
    assertEquals("05:09", WatchTimeUtils.formatMmSs(309L))

    // 验证秒级插值与精确时钟计算完全一致
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val state = DefaultHighSchoolPresets.createDefaultState().copy(semesterStartEpochDay = monEpoch)
    val minuteStartClock = WatchClockInfo(monEpoch, 1, 8 * 60 + 22, 0, 2026, 11, 30, 8, 22)
    val snap = TimetableStatusEngine.computeDashboardFromClock(state, minuteStartClock)
    val inClass = snap.phase as LivePhase.InClass
    val (remSec, prog) = TimetableStatusEngine.liveInClassMetrics(inClass, elapsedSecondsSinceSnapshot = 30L)
    assertEquals(22 * 60L + 30L, remSec)
    assertEquals(0.5f, prog, 0.005f)
  }
}
