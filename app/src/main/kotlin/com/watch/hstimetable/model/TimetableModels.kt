package com.watch.hstimetable.model

import kotlinx.serialization.Serializable

@Serializable
enum class DaySection(val displayName: String) {
  MORNING_READ("早读"),
  MORNING("上午"),
  AFTERNOON("下午"),
  EVENING("晚自习"),
}

@Serializable
enum class SimulatorPreset(
  val displayName: String,
  val shortLabel: String,
  val widthPx: Int,
  val heightPx: Int,
  val isRound: Boolean = false,
) {
  AUTO("自动适配", "自动", 0, 0, false),
  WATCH_372x430("方表 372×430", "372×430", 372, 430, false),
  WATCH_320x380("小方表 320×380", "320×380", 320, 380, false),
  WATCH_410x502("大方表 410×502", "410×502", 410, 502, false),
  ROUND_466x466("圆表 466×466", "466圆表", 466, 466, true),
  FULLSCREEN("全屏铺满", "全屏", 0, 0, false),
}

@Serializable
data class DisplayScaleConfig(
  val uiScale: Float = 1.0f,
  val fontScale: Float = 1.0f,
  val safePaddingDp: Int = 6,
  val isRoundWatch: Boolean = false,
  val simulatorPreset: SimulatorPreset = SimulatorPreset.AUTO,
)

@Serializable
data class SubjectItem(
  val id: String,
  val shortName: String,
  val fullName: String,
  val paletteKey: String,
  val defaultRoom: String = "本班",
  val defaultTeacher: String = "",
)

@Serializable
data class PeriodSlot(
  val id: Int,
  val label: String,
  val shortTag: String,
  val section: DaySection,
  val startMinute: Int,
  val endMinute: Int,
)

@Serializable
data class CourseCell(
  val primarySubjectId: String,
  val evenWeekSubjectId: String? = null,
  val splitOddEven: Boolean = false,
  val room: String = "",
  val teacher: String = "",
  val noteTag: String = "",
)

@Serializable
data class ExamCountdownConfig(
  val enabled: Boolean = true,
  val title: String = "期末考",
  val targetYear: Int = 2027,
  val targetMonth: Int = 1,
  val targetDay: Int = 20,
)

@Serializable
data class ReminderConfig(
  val enabled: Boolean = false,
  val leadMinutes: Int = 2,
  val doublePulse: Boolean = false,
)

@Serializable
data class TimetableState(
  val schemaVersion: Int = 1,
  val subjects: List<SubjectItem> = emptyList(),
  val periods: List<PeriodSlot> = emptyList(),
  // Key 1: dayOfWeek (1 = Mon .. 7 = Sun), Key 2: periodId
  val schedule: Map<Int, Map<Int, CourseCell>> = emptyMap(),
  val weekDaysCount: Int = 6,
  val semesterStartEpochDay: Long = 0L,
  val tempOverrideEpochDay: Long? = null,
  val tempOverrideTargetDayOfWeek: Int? = null,
  val displayConfig: DisplayScaleConfig = DisplayScaleConfig(),
  val examConfig: ExamCountdownConfig = ExamCountdownConfig(),
  val reminderConfig: ReminderConfig = ReminderConfig(),
) {
  fun subjectById(id: String?): SubjectItem? =
    if (id == null) null else subjects.firstOrNull { it.id == id }

  fun activeSubjectIdFor(cell: CourseCell?, isEvenWeek: Boolean): String? {
    if (cell == null) return null
    return if (cell.splitOddEven && isEvenWeek && !cell.evenWeekSubjectId.isNullOrBlank()) {
      cell.evenWeekSubjectId
    } else {
      cell.primarySubjectId
    }
  }
}
