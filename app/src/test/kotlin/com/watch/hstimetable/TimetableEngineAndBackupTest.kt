package com.watch.hstimetable

import com.watch.hstimetable.data.TimetableJsonCodec
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.domain.LivePhase
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchClockInfo
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.CourseCell
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.LayoutMode
import com.watch.hstimetable.model.SimulatorPreset
import com.watch.hstimetable.net.AnnounceService
import com.watch.hstimetable.net.UpdateChecker
import com.watch.hstimetable.ui.theme.ThemeTemplateRegistry
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableEngineAndBackupTest {

  private fun baseStateWithWeek1Monday(
    epochDay: Long,
    enableOddEven: Boolean = true,
    weekDaysCount: Int = 6,
  ) = DefaultHighSchoolPresets.createDefaultState().copy(
    semesterStartEpochDay = epochDay,
    enableOddEvenWeek = enableOddEven,
    weekDaysCount = weekDaysCount,
    tempOverrideEpochDay = null,
    tempOverrideTargetDayOfWeek = null,
  )

  @Test
  fun inClassCountdownAndProgressAreExact() {
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val state = baseStateWithWeek1Monday(monEpoch)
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
    assertTrue(snapshot.upcomingToday.size >= 2)
  }

  @Test
  fun breakTimeAndAfterSchoolTomorrowPreviewWork() {
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val state = baseStateWithWeek1Monday(monEpoch)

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

    val nightClock = breakClock.copy(minuteOfDay = 21 * 60 + 30, hour = 21, minute = 30)
    val nightSnapshot = TimetableStatusEngine.computeDashboardFromClock(state, nightClock)
    val afterPhase = nightSnapshot.phase as LivePhase.AfterSchool
    assertEquals(2, afterPhase.tomorrowDayOfWeek)
    assertTrue(afterPhase.hadClassesToday)
    assertTrue(afterPhase.tomorrowPreview.size >= 3)
    assertEquals("英语", afterPhase.tomorrowPreview.first().subject.fullName)
  }

  @Test
  fun oddEvenWeekToggleAndDoubleWeekendWork() {
    val week1Mon = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val week2Mon = week1Mon + 7L
    val satEpoch = week1Mon + 5L

    // 1. 开启单双周时，第 2 周周一早读自动切换为英语
    val enabledState = baseStateWithWeek1Monday(week1Mon, enableOddEven = true, weekDaysCount = 6)
    val w2Clock = WatchClockInfo(week2Mon, 1, 7 * 60 + 10, 0, 2026, 12, 7, 7, 10)
    val w2Enabled = TimetableStatusEngine.computeDashboardFromClock(enabledState, w2Clock)
    assertTrue(w2Enabled.isEvenWeek)
    assertEquals("英语", (w2Enabled.phase as LivePhase.InClass).current.subject.fullName)

    // 2. 关闭单双周时，第 2 周周一早读仍保持主课语文（不丢双周数据，仅不切换）
    val disabledState = baseStateWithWeek1Monday(week1Mon, enableOddEven = false, weekDaysCount = 5)
    val w2Disabled = TimetableStatusEngine.computeDashboardFromClock(disabledState, w2Clock)
    assertFalse(w2Disabled.isEvenWeek)
    assertFalse(w2Disabled.enableOddEvenWeek)
    assertEquals("语文", (w2Disabled.phase as LivePhase.InClass).current.subject.fullName)

    // 3. 高一/高二 5 天双休模式下，周六即使演示库里有课也默认按休息日处理
    val satClock = WatchClockInfo(satEpoch, 6, 8 * 60 + 15, 0, 2026, 12, 5, 8, 15)
    val satSnap = TimetableStatusEngine.computeDashboardFromClock(disabledState, satClock)
    assertTrue(satSnap.phase is LivePhase.AfterSchool)
    assertFalse((satSnap.phase as LivePhase.AfterSchool).hadClassesToday)
  }

  @Test
  fun tempSwapAutoExpiresNextDay() {
    val week1Mon = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val state = baseStateWithWeek1Monday(week1Mon).copy(
      tempOverrideEpochDay = week1Mon,
      tempOverrideTargetDayOfWeek = 5,
    )

    val w1Clock = WatchClockInfo(week1Mon, 1, 18 * 60 + 45, 0, 2026, 11, 30, 18, 45)
    val w1Snap = TimetableStatusEngine.computeDashboardFromClock(state, w1Clock)
    assertTrue(w1Snap.isTempSwapped)
    assertEquals(5, w1Snap.effectiveDayOfWeek)
    assertEquals("周测", (w1Snap.phase as LivePhase.InClass).current.subject.fullName)

    val tueClock = WatchClockInfo(week1Mon + 1L, 2, 7 * 60 + 10, 0, 2026, 12, 1, 7, 10)
    val tueSnap = TimetableStatusEngine.computeDashboardFromClock(state, tueClock)
    assertFalse(tueSnap.isTempSwapped)
    assertEquals(2, tueSnap.effectiveDayOfWeek)
  }

  @Test
  fun jsonCodecRoundTripAndThemeRegistryWork() {
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val original = baseStateWithWeek1Monday(monEpoch, enableOddEven = false, weekDaysCount = 5).copy(
      displayConfig = DisplayScaleConfig(
        uiScale = 1.15f,
        fontScale = 1.05f,
        safePaddingDp = 8,
        isRoundWatch = false,
        simulatorPreset = SimulatorPreset.WATCH_372x430,
        themeTemplateId = "mono",
        layoutMode = LayoutMode.PHONE,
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
    assertTrue(TimetableJsonCodec.decode("{broken json").isFailure)

    // 主题注册表解析与回退
    assertTrue(ThemeTemplateRegistry.byId("mono").isMonochrome)
    assertFalse(ThemeTemplateRegistry.byId("aurora").isMonochrome)
    assertEquals("aurora", ThemeTemplateRegistry.byId("unknown_future_id").id)
  }

  @Test
  fun sameSubjectAutoSyncPropagatesRoomAndTeacherWithoutTouchingNoteTag() {
    val monEpoch = WatchTimeUtils.epochDayOf(2026, 11, 30)
    val base = baseStateWithWeek1Monday(monEpoch).copy(
      autoSyncSubjectMeta = true,
      schedule = mapOf(
        1 to mapOf(
          1 to CourseCell(primarySubjectId = "math", room = "本班", teacher = "", noteTag = "带错题本"),
          2 to CourseCell(primarySubjectId = "eng", room = "本班", teacher = "陈老师", noteTag = "听力"),
        ),
        3 to mapOf(
          1 to CourseCell(primarySubjectId = "math", room = "旧教室", teacher = "旧老师", noteTag = "周测"),
        ),
      ),
    )

    // 1. 开启同类课同步：修改周一第 1 节数学的教室和老师，周三第 1 节数学自动同步但保留「周测」备忘，英语不受影响
    val synced = base.applyCourseCellEdit(
      dayOfWeek = 1,
      periodId = 1,
      cell = CourseCell(primarySubjectId = "math", room = "高二3班", teacher = "王老师", noteTag = "带错题本"),
    )
    val wedMath = synced.schedule[3]?.get(1)
    assertNotNull(wedMath)
    assertEquals("高二3班", wedMath!!.room)
    assertEquals("王老师", wedMath.teacher)
    assertEquals("周测", wedMath.noteTag)
    assertEquals("陈老师", synced.schedule[1]?.get(2)?.teacher)
    assertEquals("高二3班", synced.subjectById("math")?.defaultRoom)
    assertEquals("王老师", synced.subjectById("math")?.defaultTeacher)

    // 2. 关闭同类课同步：仅修改当前单个格子
    val noSyncBase = synced.copy(autoSyncSubjectMeta = false)
    val singleOnly = noSyncBase.applyCourseCellEdit(
      dayOfWeek = 1,
      periodId = 1,
      cell = CourseCell(primarySubjectId = "math", room = "阶梯教室", teacher = "代课李老师", noteTag = "公开课"),
    )
    assertEquals("阶梯教室", singleOnly.schedule[1]?.get(1)?.room)
    assertEquals("高二3班", singleOnly.schedule[3]?.get(1)?.room)
    assertEquals("王老师", singleOnly.schedule[3]?.get(1)?.teacher)
  }

  @Test
  fun announceServiceParsesContentsWhitelistAndReadState() {
    // 端点顺序锁死：gh-api（无 CDN 缓存）必须第一，其次 jsDelivr 兜底
    assertEquals("gh-api", AnnounceService.ENDPOINTS.first().name)
    assertTrue(AnnounceService.ENDPOINTS.size >= 3)

    val rawAnnounce = """
      {
        "enabled": true,
        "id": "2026-11-29-v1.1.0",
        "level": "warn",
        "title": "v1.1.0 发布",
        "text": "新增手机大屏与公告功能",
        "link": "https://github.com/5h1iky/wanshang-gaokebiao/releases/tag/v1.1.0",
        "showUntil": 2000000000000
      }
    """.trimIndent()
    val b64 = Base64.getEncoder().encodeToString(rawAnnounce.toByteArray(Charsets.UTF_8))
    val ghPayload = """{"encoding":"base64","content":"$b64"}"""

    val parsed = AnnounceService.parseGithubContents(ghPayload, nowMillis = 1700000000000L)
    assertNotNull(parsed)
    assertEquals("2026-11-29-v1.1.0", parsed!!.id)
    assertEquals(AnnounceService.LEVEL_WARN, parsed.level)
    assertEquals("https://github.com/5h1iky/wanshang-gaokebiao/releases/tag/v1.1.0", parsed.link)

    // 已读与过期判定
    assertTrue(AnnounceService.shouldShow(parsed, lastReadId = "", nowMillis = 1700000000000L))
    assertFalse(AnnounceService.shouldShow(parsed, lastReadId = "2026-11-29-v1.1.0", nowMillis = 1700000000000L))
    assertFalse(AnnounceService.shouldShow(parsed, lastReadId = "", nowMillis = 2000000000001L))

    // 停用公告不展示
    assertNull(AnnounceService.parse("""{"enabled":false,"id":"x","title":"t"}""", nowMillis = 1000L))

    // 外链白名单拦截非 https 及未知域名
    assertEquals("", AnnounceService.safeLink("http://github.com/5h1iky/wanshang-gaokebiao"))
    assertEquals("", AnnounceService.safeLink("javascript:alert(1)"))
    assertEquals("", AnnounceService.safeLink("https://evil.example.com/phish"))
    assertEquals("https://5h1iky.github.io/portfolio/", AnnounceService.safeLink("https://5h1iky.github.io/portfolio/"))
    assertEquals("https://space.bilibili.com/432122433", AnnounceService.safeLink("https://space.bilibili.com/432122433"))
  }

  @Test
  fun updateCheckerParsesReleaseAndComparesVersions() {
    val releaseJson = """
      {
        "tag_name": "v1.1.0",
        "name": "腕上课表 v1.1.0",
        "body": "新增手机大屏 UI 与公告更新检查",
        "html_url": "https://github.com/5h1iky/wanshang-gaokebiao/releases/tag/v1.1.0",
        "assets": [
          {"name": "notes.txt", "browser_download_url": "https://github.com/5h1iky/wanshang-gaokebiao/releases/download/v1.1.0/notes.txt"},
          {"name": "wanshang-kebiao-v1.1.0.apk", "browser_download_url": "https://github.com/5h1iky/wanshang-gaokebiao/releases/download/v1.1.0/wanshang-kebiao-v1.1.0.apk"}
        ]
      }
    """.trimIndent()

    val info = UpdateChecker.parseRelease(releaseJson)
    assertNotNull(info)
    assertEquals("1.1.0", info!!.version)
    assertEquals(
      "https://github.com/5h1iky/wanshang-gaokebiao/releases/download/v1.1.0/wanshang-kebiao-v1.1.0.apk",
      info.apkUrl,
    )

    // 畸形/限流响应安全返回 null，不抛异常
    assertNull(UpdateChecker.parseRelease("""{"message":"API rate limit exceeded"}"""))
    assertNull(UpdateChecker.parseRelease("""{"tag_name":"v1.1.0","assets":"broken"}""")?.let {
      if (it.apkUrl.isEmpty()) null else it
    })

    // 语义化版本比对
    assertTrue(UpdateChecker.isNewer("1.1.0", "1.0.1"))
    assertTrue(UpdateChecker.isNewer("v1.2.0", "1.1.9"))
    assertFalse(UpdateChecker.isNewer("1.1.0", "1.1.0"))
    assertFalse(UpdateChecker.isNewer("1.0.1", "1.1.0"))
  }
}
