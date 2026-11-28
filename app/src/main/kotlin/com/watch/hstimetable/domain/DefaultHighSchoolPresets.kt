package com.watch.hstimetable.domain

import com.watch.hstimetable.model.CourseCell
import com.watch.hstimetable.model.DaySection
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.ExamCountdownConfig
import com.watch.hstimetable.model.PeriodSlot
import com.watch.hstimetable.model.ReminderConfig
import com.watch.hstimetable.model.SubjectItem
import com.watch.hstimetable.model.TimetableState

object DefaultHighSchoolPresets {

  fun defaultSubjects(): List<SubjectItem> = listOf(
    SubjectItem("chi", "语", "语文", "coral", "本班", "林老师"),
    SubjectItem("math", "数", "数学", "mist_blue", "本班", "陈老师"),
    SubjectItem("eng", "英", "英语", "amber", "本班", "周老师"),
    SubjectItem("phy", "物", "物理", "iris", "302走班", "吴老师"),
    SubjectItem("chem", "化", "化学", "jade", "205走班", "郑老师"),
    SubjectItem("bio", "生", "生物", "sage", "本班", "孙老师"),
    SubjectItem("pol", "政", "政治", "rose", "本班", "赵老师"),
    SubjectItem("his", "史", "历史", "bronze", "本班", "钱老师"),
    SubjectItem("geo", "地", "地理", "mountain", "401走班", "冯老师"),
    SubjectItem("tech", "技", "技术", "cyan_indigo", "机房", "刘老师"),
    SubjectItem("pe", "体", "体育", "terracotta", "操场", "张教练"),
    SubjectItem("art", "艺", "音乐美术", "lilac", "艺术楼", "许老师"),
    SubjectItem("psy", "心", "心理", "lilac", "心理室", "何老师"),
    SubjectItem("cls", "班", "班会", "coral", "本班", "班主任"),
    SubjectItem("study", "自", "自习", "slate", "本班", ""),
    SubjectItem("exam", "测", "周测", "gold", "本班", ""),
  )

  fun standard12Periods(): List<PeriodSlot> = listOf(
    PeriodSlot(1, "早读", "早", DaySection.MORNING_READ, 7 * 60 + 0, 7 * 60 + 40),
    PeriodSlot(2, "第 1 节", "1", DaySection.MORNING, 8 * 60 + 0, 8 * 60 + 45),
    PeriodSlot(3, "第 2 节", "2", DaySection.MORNING, 8 * 60 + 55, 9 * 60 + 40),
    PeriodSlot(4, "第 3 节", "3", DaySection.MORNING, 10 * 60 + 10, 10 * 60 + 55),
    PeriodSlot(5, "第 4 节", "4", DaySection.MORNING, 11 * 60 + 5, 11 * 60 + 50),
    PeriodSlot(6, "第 5 节", "5", DaySection.AFTERNOON, 14 * 60 + 0, 14 * 60 + 45),
    PeriodSlot(7, "第 6 节", "6", DaySection.AFTERNOON, 14 * 60 + 55, 15 * 60 + 40),
    PeriodSlot(8, "第 7 节", "7", DaySection.AFTERNOON, 15 * 60 + 55, 16 * 60 + 40),
    PeriodSlot(9, "第 8 节", "8", DaySection.AFTERNOON, 16 * 60 + 50, 17 * 60 + 35),
    PeriodSlot(10, "晚一", "晚1", DaySection.EVENING, 18 * 60 + 40, 19 * 60 + 25),
    PeriodSlot(11, "晚二", "晚2", DaySection.EVENING, 19 * 60 + 35, 20 * 60 + 20),
    PeriodSlot(12, "晚三", "晚3", DaySection.EVENING, 20 * 60 + 30, 21 * 60 + 20),
  )

  fun daySchool9Periods(): List<PeriodSlot> = listOf(
    PeriodSlot(1, "早读", "早", DaySection.MORNING_READ, 7 * 60 + 20, 7 * 60 + 50),
    PeriodSlot(2, "第 1 节", "1", DaySection.MORNING, 8 * 60 + 0, 8 * 60 + 45),
    PeriodSlot(3, "第 2 节", "2", DaySection.MORNING, 8 * 60 + 55, 9 * 60 + 40),
    PeriodSlot(4, "第 3 节", "3", DaySection.MORNING, 10 * 60 + 10, 10 * 60 + 55),
    PeriodSlot(5, "第 4 节", "4", DaySection.MORNING, 11 * 60 + 5, 11 * 60 + 50),
    PeriodSlot(6, "第 5 节", "5", DaySection.AFTERNOON, 13 * 60 + 50, 14 * 60 + 35),
    PeriodSlot(7, "第 6 节", "6", DaySection.AFTERNOON, 14 * 60 + 45, 15 * 60 + 30),
    PeriodSlot(8, "第 7 节", "7", DaySection.AFTERNOON, 15 * 60 + 45, 16 * 60 + 30),
    PeriodSlot(9, "第 8 节", "8", DaySection.AFTERNOON, 16 * 60 + 40, 17 * 60 + 25),
  )

  private fun c(
    sub: String,
    room: String = "",
    note: String = "",
    evenSub: String? = null,
    teacher: String = "",
  ) = CourseCell(
    primarySubjectId = sub,
    evenWeekSubjectId = evenSub,
    splitOddEven = evenSub != null,
    room = room,
    teacher = teacher,
    noteTag = note,
  )

  fun demoSchedule(includeSaturday: Boolean = true): Map<Int, Map<Int, CourseCell>> {
    val base = mutableMapOf(
      // 周一
      1 to mapOf(
        1 to c("chi", "本班", "背诵", evenSub = "eng"),
        2 to c("math", "本班"),
        3 to c("eng", "本班"),
        4 to c("phy", "302走班", "带卷子"),
        5 to c("chem", "205走班"),
        6 to c("chi", "本班"),
        7 to c("bio", "本班"),
        8 to c("pe", "操场"),
        9 to c("cls", "本班", "班会"),
        10 to c("math", "本班", "自习答疑"),
        11 to c("phy", "本班"),
        12 to c("study", "本班"),
      ),
      // 周二
      2 to mapOf(
        1 to c("eng", "本班", "听力"),
        2 to c("chi", "本班"),
        3 to c("math", "本班"),
        4 to c("chem", "化学实验室", "实验"),
        5 to c("bio", "本班"),
        6 to c("phy", "302走班"),
        7 to c("eng", "本班"),
        8 to c("tech", "机房"),
        9 to c("study", "本班"),
        10 to c("chi", "本班"),
        11 to c("chem", "本班"),
        12 to c("study", "本班"),
      ),
      // 周三
      3 to mapOf(
        1 to c("chi", "本班", evenSub = "eng"),
        2 to c("eng", "本班"),
        3 to c("math", "本班", "带错题本"),
        4 to c("bio", "生物实验室", "实验", evenSub = "psy"),
        5 to c("phy", "302走班"),
        6 to c("chi", "本班"),
        7 to c("chem", "205走班"),
        8 to c("pol", "本班"),
        9 to c("study", "本班"),
        10 to c("eng", "本班"),
        11 to c("bio", "本班"),
        12 to c("study", "本班"),
      ),
      // 周四
      4 to mapOf(
        1 to c("eng", "本班"),
        2 to c("math", "本班"),
        3 to c("phy", "302走班"),
        4 to c("chi", "本班"),
        5 to c("his", "本班"),
        6 to c("chem", "205走班", "交作业"),
        7 to c("pe", "操场"),
        8 to c("eng", "本班"),
        9 to c("math", "本班"),
        10 to c("phy", "本班"),
        11 to c("study", "本班"),
        12 to c("study", "本班"),
      ),
      // 周五
      5 to mapOf(
        1 to c("chi", "本班", evenSub = "eng"),
        2 to c("math", "本班"),
        3 to c("chem", "205走班"),
        4 to c("eng", "本班"),
        5 to c("bio", "本班"),
        6 to c("phy", "302走班"),
        7 to c("geo", "401走班"),
        8 to c("art", "艺术楼", evenSub = "tech"),
        9 to c("study", "本班"),
        10 to c("exam", "本班", "理综周测"),
        11 to c("exam", "本班", "理综周测"),
        12 to c("study", "本班"),
      ),
    )
    if (includeSaturday) {
      base[6] = mapOf(
        1 to c("eng", "本班"),
        2 to c("exam", "本班", "数学周测"),
        3 to c("exam", "本班", "数学周测"),
        4 to c("chi", "本班"),
        5 to c("phy", "302走班"),
        6 to c("study", "本班"),
        7 to c("study", "本班"),
      )
    }
    return base
  }

  fun createDefaultState(
    nowMillis: Long = System.currentTimeMillis(),
    onboardingCompleted: Boolean = true,
  ): TimetableState {
    val clock = WatchTimeUtils.fromEpochMillis(nowMillis)
    val startEpoch = WatchTimeUtils.semesterStartForCurrentWeek(clock.epochDay, currentWeek = 13)
    val futureEpoch = clock.epochDay + 53
    val futureDate = WatchTimeUtils.dateFromEpochDay(futureEpoch)
    return TimetableState(
      schemaVersion = 2,
      subjects = defaultSubjects(),
      periods = standard12Periods(),
      schedule = demoSchedule(includeSaturday = true),
      weekDaysCount = 5,
      enableOddEvenWeek = false,
      onboardingCompleted = onboardingCompleted,
      semesterStartEpochDay = startEpoch,
      tempOverrideEpochDay = null,
      tempOverrideTargetDayOfWeek = null,
      displayConfig = DisplayScaleConfig(),
      examConfig = ExamCountdownConfig(
        enabled = true,
        title = "期末考",
        targetYear = futureDate.year,
        targetMonth = futureDate.month,
        targetDay = futureDate.dayOfMonth,
      ),
      reminderConfig = ReminderConfig(enabled = false, leadMinutes = 2, doublePulse = false),
    )
  }

  /** 全新安装无本地记录时进入引导页 */
  fun createFirstLaunchState(nowMillis: Long = System.currentTimeMillis()): TimetableState =
    createDefaultState(nowMillis = nowMillis, onboardingCompleted = false)
}
