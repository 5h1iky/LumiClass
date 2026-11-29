package com.watch.hstimetable.domain

import com.watch.hstimetable.model.DaySection
import com.watch.hstimetable.model.PeriodSlot
import com.watch.hstimetable.model.TimetableState

sealed interface DailyTimelineRow {
  val stableKey: String

  data class Header(
    val section: DaySection,
    val anchorPeriodId: Int,
  ) : DailyTimelineRow {
    override val stableKey: String = "h_${section.name}_$anchorPeriodId"
  }

  data class SlotRow(
    val dayOfWeek: Int,
    val period: PeriodSlot,
    val subjectShort: String?,
    val subjectFull: String?,
    val paletteKey: String?,
    val room: String,
    val teacher: String,
    val noteTag: String,
    val isEvenVariant: Boolean,
    val progressState: SlotProgressState,
    val progressFraction: Float,
  ) : DailyTimelineRow {
    override val stableKey: String = "s_${dayOfWeek}_${period.id}"
  }
}

object PeriodScheduleHelper {
  const val MIN_START_MINUTE = 5 * 60
  const val MAX_START_MINUTE = 23 * 60
  const val MAX_END_MINUTE = 23 * 60 + 50
  const val MAX_CASCADE_START_MINUTE = 23 * 60 + 40
  const val MAX_CASCADE_END_MINUTE = 23 * 60 + 55

  /**
   * 统一调整指定节次的起止时间（供设置页与新手引导共用），保证结果合法并按开始时间升序排列。
   */
  fun adjustPeriods(
    periods: List<PeriodSlot>,
    periodId: Int,
    newStartMinute: Int,
    newEndMinute: Int,
    cascadeFollowing: Boolean,
  ): List<PeriodSlot> {
    val sorted = periods.sortedBy { it.startMinute }
    val idx = sorted.indexOfFirst { it.id == periodId }
    if (idx == -1) return sorted
    val old = sorted[idx]
    val clampedStart = newStartMinute.coerceIn(MIN_START_MINUTE, MAX_START_MINUTE)
    val clampedEnd = newEndMinute.coerceIn(clampedStart + 10, MAX_END_MINUTE)
    val deltaEnd = clampedEnd - old.endMinute
    return sorted.mapIndexed { i, slot ->
      when {
        i == idx -> slot.copy(startMinute = clampedStart, endMinute = clampedEnd)
        cascadeFollowing && i > idx -> {
          val s = (slot.startMinute + deltaEnd).coerceIn(MIN_START_MINUTE, MAX_CASCADE_START_MINUTE)
          val e = (slot.endMinute + deltaEnd).coerceIn(s + 10, MAX_CASCADE_END_MINUTE)
          slot.copy(startMinute = s, endMinute = e)
        }
        else -> slot
      }
    }.sortedBy { it.startMinute }
  }

  /**
   * 为指定时段生成不与现有节次重名的递增标签（避免删除中间节次后再新增时出现重名如两个“晚3”）。
   */
  fun nextAvailableLabel(periods: List<PeriodSlot>, section: DaySection): Pair<String, String> {
    val existingLabels = periods.map { it.label }.toSet()
    val existingTags = periods.map { it.shortTag }.toSet()
    var n = periods.count { it.section == section } + 1
    while (true) {
      val candidate = when (section) {
        DaySection.MORNING_READ -> "早读$n" to "早$n"
        DaySection.MORNING -> "上午$n" to "上$n"
        DaySection.AFTERNOON -> "下午$n" to "下$n"
        DaySection.EVENING -> "晚$n" to "晚$n"
      }
      if (candidate.first !in existingLabels && candidate.second !in existingTags) {
        return candidate
      }
      n++
    }
  }

  /** 避免“早读 · 早读”这类重复显示 */
  fun formatSlotTitle(slot: PeriodSlot): String =
    if (slot.label == slot.section.displayName) slot.label else "${slot.label} · ${slot.section.displayName}"

  /**
   * 纯函数构建每日时间流分组列表（手表端与手机端共用），确保每个 Header 与 Slot 拥有全局唯一 stableKey，
   * 即使跨时段调时出现同一 DaySection 多次分段也绝不触发 LazyColumn 重复 key 崩溃或标题错乱。
   */
  fun buildDailyRows(
    state: TimetableState,
    dayOfWeek: Int,
    isEvenWeek: Boolean,
    currentMinuteOfDay: Int?,
  ): List<DailyTimelineRow> {
    val sortedPeriods = state.periods.sortedBy { it.startMinute }
    val resolvedByPeriod = TimetableStatusEngine
      .resolveDayEntries(state, dayOfWeek, isEvenWeek, currentMinuteOfDay)
      .associateBy { it.period.id }

    return buildList {
      var lastSection: DaySection? = null
      for (period in sortedPeriods) {
        if (period.section != lastSection) {
          add(DailyTimelineRow.Header(section = period.section, anchorPeriodId = period.id))
          lastSection = period.section
        }
        val entry = resolvedByPeriod[period.id]
        if (entry != null) {
          add(
            DailyTimelineRow.SlotRow(
              dayOfWeek = dayOfWeek,
              period = period,
              subjectShort = entry.subject.shortName,
              subjectFull = entry.subject.fullName,
              paletteKey = entry.subject.paletteKey,
              room = entry.room,
              teacher = entry.teacher,
              noteTag = entry.noteTag,
              isEvenVariant = entry.isEvenWeekVariant,
              progressState = entry.progressState,
              progressFraction = entry.progressFraction,
            ),
          )
        } else {
          val slotState = when {
            currentMinuteOfDay == null -> SlotProgressState.UPCOMING
            currentMinuteOfDay >= period.endMinute -> SlotProgressState.FINISHED
            currentMinuteOfDay >= period.startMinute -> SlotProgressState.ONGOING
            else -> SlotProgressState.UPCOMING
          }
          add(
            DailyTimelineRow.SlotRow(
              dayOfWeek = dayOfWeek,
              period = period,
              subjectShort = null,
              subjectFull = null,
              paletteKey = null,
              room = "",
              teacher = "",
              noteTag = "",
              isEvenVariant = false,
              progressState = slotState,
              progressFraction = 0f,
            ),
          )
        }
      }
    }
  }
}
