package com.watch.hstimetable.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.domain.SlotProgressState
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.DaySection
import com.watch.hstimetable.model.PeriodSlot
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.theme.GradientSubjectBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.LuminousProgressBar
import com.watch.hstimetable.ui.theme.SubjectPalettes
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimLazyScrollbar

private sealed interface DailyRowItem {
  data class Header(val section: DaySection) : DailyRowItem
  data class SlotRow(
    val period: PeriodSlot,
    val subjectShort: String?,
    val subjectFull: String?,
    val paletteKey: String?,
    val room: String,
    val noteTag: String,
    val isEvenVariant: Boolean,
    val progressState: SlotProgressState,
    val progressFraction: Float,
  ) : DailyRowItem
}

@Composable
fun DailyTimelinePage(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  onEditCell: (dayOfWeek: Int, periodId: Int) -> Unit,
) {
  val todayActualDow = snapshot.clock.dayOfWeek
  var selectedDow by remember(snapshot.effectiveDayOfWeek) {
    mutableIntStateOf(snapshot.effectiveDayOfWeek)
  }
  val isViewingToday = selectedDow == snapshot.effectiveDayOfWeek
  val isEvenWeek = snapshot.isEvenWeek
  val currentMin = if (isViewingToday) snapshot.clock.minuteOfDay else null

  val resolvedByPeriod = remember(state, selectedDow, isEvenWeek, currentMin) {
    TimetableStatusEngine.resolveDayEntries(state, selectedDow, isEvenWeek, currentMin)
      .associateBy { it.period.id }
  }

  val sortedPeriods = remember(state.periods) {
    state.periods.sortedBy { it.startMinute }
  }

  val rows = remember(sortedPeriods, resolvedByPeriod, currentMin) {
    buildList {
      var lastSection: DaySection? = null
      for (period in sortedPeriods) {
        if (period.section != lastSection) {
          add(DailyRowItem.Header(period.section))
          lastSection = period.section
        }
        val entry = resolvedByPeriod[period.id]
        if (entry != null) {
          add(
            DailyRowItem.SlotRow(
              period = period,
              subjectShort = entry.subject.shortName,
              subjectFull = entry.subject.fullName,
              paletteKey = entry.subject.paletteKey,
              room = entry.room,
              noteTag = entry.noteTag,
              isEvenVariant = entry.isEvenWeekVariant,
              progressState = entry.progressState,
              progressFraction = entry.progressFraction,
            ),
          )
        } else {
          val slotState = when {
            currentMin == null -> SlotProgressState.UPCOMING
            currentMin >= period.endMinute -> SlotProgressState.FINISHED
            currentMin >= period.startMinute -> SlotProgressState.ONGOING
            else -> SlotProgressState.UPCOMING
          }
          add(
            DailyRowItem.SlotRow(
              period = period,
              subjectShort = null,
              subjectFull = null,
              paletteKey = null,
              room = "",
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

  val listState = rememberLazyListState()
  LaunchedEffect(selectedDow) {
    if (isViewingToday) {
      val focusIdx = rows.indexOfFirst {
        it is DailyRowItem.SlotRow && it.progressState != SlotProgressState.FINISHED
      }
      if (focusIdx > 0) {
        listState.scrollToItem((focusIdx - 1).coerceAtLeast(0))
      }
    } else {
      listState.scrollToItem(0)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 4.dp),
  ) {
    // 顶部日期切换栏
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      DayArrowButton(
        isNext = false,
        onClick = {
          selectedDow = if (selectedDow <= 1) state.weekDaysCount else selectedDow - 1
        },
      )

      val theme = LocalWatchTheme.current
      val brand = theme.brandPaletteSpec
      val titleText = buildString {
        append(WatchTimeUtils.dayOfWeekShort(selectedDow))
        if (isViewingToday) {
          append(if (snapshot.isTempSwapped) " · 今日调休" else " · 今天")
        }
        if (state.enableOddEvenWeek) {
          append(if (isEvenWeek) " (双)" else " (单)")
        }
      }
      Box(
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 4.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(
            when {
              isViewingToday && theme.isMonochrome -> brand.horizontalBrush(0.95f)
              isViewingToday -> brand.subtleCardFill()
              else -> WatchColors.PillBgBrush
            },
          )
          .border(
            width = 0.7.dp,
            brush = if (isViewingToday) brand.subtleBorderBrush(0.75f) else WatchColors.GlassBorderBrush,
            shape = RoundedCornerShape(10.dp),
          )
          .clickable { selectedDow = snapshot.effectiveDayOfWeek }
          .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = titleText,
          color = when {
            isViewingToday && theme.isMonochrome -> theme.onBrandFill
            isViewingToday -> brand.softTextColor
            else -> WatchColors.TextPrimary
          },
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      DayArrowButton(
        isNext = true,
        onClick = {
          selectedDow = if (selectedDow >= state.weekDaysCount) 1 else selectedDow + 1
        },
      )
    }

    if (snapshot.isTempSwapped && selectedDow == snapshot.effectiveDayOfWeek && selectedDow != todayActualDow) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 3.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(SubjectPalettes.of("amber").subtleCardFill())
          .padding(horizontal = 8.dp, vertical = 3.dp),
      ) {
        Text(
          text = "调休生效中：今日按${WatchTimeUtils.dayOfWeekShort(selectedDow)}课表上课",
          color = SubjectPalettes.of("amber").softTextColor,
          fontSize = 8.5.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .padding(end = 5.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        items(
          items = rows,
          key = { row ->
            when (row) {
              is DailyRowItem.Header -> "h_${row.section.name}"
              is DailyRowItem.SlotRow -> "s_${selectedDow}_${row.period.id}"
            }
          },
        ) { row ->
          when (row) {
            is DailyRowItem.Header -> {
              Text(
                text = row.section.displayName,
                color = WatchColors.TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 2.dp, top = 3.dp),
              )
            }
            is DailyRowItem.SlotRow -> {
              DailySlotCard(
                row = row,
                onClick = { onEditCell(selectedDow, row.period.id) },
              )
            }
          }
        }
      }
      WatchSlimLazyScrollbar(
        listState = listState,
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}

@Composable
private fun DayArrowButton(isNext: Boolean, onClick: () -> Unit) {
  val shape = RoundedCornerShape(9.dp)
  Box(
    modifier = Modifier
      .size(width = 28.dp, height = 24.dp)
      .clip(shape)
      .background(WatchColors.PillBgBrush)
      .border(0.7.dp, Color.White.copy(alpha = 0.16f), shape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = if (isNext) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
      contentDescription = if (isNext) "后一天" else "前一天",
      tint = WatchColors.TextPrimary,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun DailySlotCard(
  row: DailyRowItem.SlotRow,
  onClick: () -> Unit,
) {
  val palette = row.paletteKey?.let { SubjectPalettes.of(it) }
  val isFinished = row.progressState == SlotProgressState.FINISHED
  val isOngoing = row.progressState == SlotProgressState.ONGOING

  TexturedGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (isFinished) 0.48f else 1f),
    cornerRadius = 11.dp,
    accentPalette = if (isOngoing) palette else null,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 7.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        // 节次 + 双行时间
        Column(
          modifier = Modifier.width(30.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = row.period.shortTag,
            color = if (isOngoing && palette != null) palette.softTextColor else WatchColors.TextSecondary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = WatchTimeUtils.formatMinuteOfDay(row.period.startMinute),
            color = WatchColors.TextMuted,
            fontSize = 7.5.sp,
          )
        }

        if (palette != null && row.subjectShort != null && row.subjectFull != null) {
          GradientSubjectBadge(
            shortName = row.subjectShort,
            palette = palette,
            size = 22.dp,
            fontSize = 10.sp,
            cornerRadius = 7.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = row.subjectFull,
                color = WatchColors.TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (isOngoing) {
                Text(
                  text = "进行中",
                  color = palette.softTextColor,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.Bold,
                )
              } else if (row.isEvenVariant) {
                Text(
                  text = "双",
                  color = palette.softTextColor,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            val subInfo = listOfNotNull(
              row.room.takeIf { it.isNotBlank() },
              row.noteTag.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (subInfo.isNotBlank()) {
              Text(
                text = subInfo,
                color = WatchColors.TextSecondary,
                fontSize = 8.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        } else {
          // 空节次占位，可直接点选排课
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(7.dp))
              .background(Color.White.copy(alpha = 0.04f))
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = "空堂 · 点此排课",
              color = WatchColors.TextMuted,
              fontSize = 9.5.sp,
            )
          }
        }
      }

      if (isOngoing && palette != null) {
        LuminousProgressBar(
          progress = row.progressFraction,
          palette = palette,
          height = 3.5.dp,
        )
      }
    }
  }
}
