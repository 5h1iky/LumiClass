package com.watch.hstimetable.ui.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.watch.hstimetable.domain.DailyTimelineRow
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.domain.LivePhase
import com.watch.hstimetable.domain.PeriodScheduleHelper
import com.watch.hstimetable.domain.ResolvedCourseEntry
import com.watch.hstimetable.domain.SlotProgressState
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.LayoutMode
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.SubScreenRoute
import com.watch.hstimetable.ui.screens.ThemePreviewCard
import com.watch.hstimetable.ui.theme.GradientIconBadge
import com.watch.hstimetable.ui.theme.GradientSubjectBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.LuminousProgressBar
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.ThemeTemplateRegistry
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchTogglePill
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.StateFlow

// ==========================================
// 1. 手机原生大屏 · 此刻看板
// ==========================================
@Composable
fun PhoneNowPage(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  minuteStartMillis: Long,
  nowMillisFlow: StateFlow<Long>,
  onOpenEditor: (dayOfWeek: Int, periodId: Int) -> Unit,
  onJumpToDaily: () -> Unit,
  onOpenRoute: (SubScreenRoute) -> Unit,
) {
  val theme = LocalWatchTheme.current
  val scrollState = rememberScrollState()

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 顶部状态胶囊行
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val weekTag = if (snapshot.enableOddEvenWeek) {
        "第 ${snapshot.weekNumber} 周 · ${if (snapshot.isEvenWeek) "双周" else "单周"}"
      } else {
        "第 ${snapshot.weekNumber} 周"
      }
      PhoneMetaTag(text = weekTag, paletteKey = "slate", onClick = { onOpenRoute(SubScreenRoute.SemesterSettings) })

      if (snapshot.examDaysLeft != null && !snapshot.examTitle.isNullOrBlank()) {
        val label = when {
          snapshot.examDaysLeft > 0 -> "${snapshot.examTitle} 还有 ${snapshot.examDaysLeft} 天"
          snapshot.examDaysLeft == 0 -> "${snapshot.examTitle} 就是今天!"
          else -> "${snapshot.examTitle} 已结束"
        }
        PhoneMetaTag(text = label, paletteKey = "gold", onClick = { onOpenRoute(SubScreenRoute.ExamCountdown) })
      }
    }

    if (snapshot.isTempSwapped) {
      val amber = theme.paletteFor("terracotta")
      TexturedGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        accentPalette = amber,
        onClick = { onOpenRoute(SubScreenRoute.TempSwap) },
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "临时调休生效中 · 今日按${WatchTimeUtils.dayOfWeekShort(snapshot.effectiveDayOfWeek)}课表上课",
            color = amber.softTextColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(text = "管理 ›", color = WatchColors.TextSecondary, fontSize = 12.sp)
        }
      }
    }

    // 核心大主卡（秒级倒计时仅在 InClass / BreakTime 卡片局部订阅）
    when (val phase = snapshot.phase) {
      is LivePhase.InClass -> {
        PhoneInClassHeroCard(
          phase = phase,
          minuteStartMillis = minuteStartMillis,
          nowMillisFlow = nowMillisFlow,
          onClick = { onOpenEditor(snapshot.effectiveDayOfWeek, phase.current.period.id) },
        )
      }

      is LivePhase.BreakTime -> {
        PhoneBreakHeroCard(
          phase = phase,
          minuteStartMillis = minuteStartMillis,
          nowMillisFlow = nowMillisFlow,
          onClick = { onOpenEditor(snapshot.effectiveDayOfWeek, phase.next.period.id) },
        )
      }

      is LivePhase.AfterSchool -> {
        val p = phase.tomorrowPreview.firstOrNull()?.let { theme.paletteFor(it.subject.paletteKey) }
          ?: theme.brandPaletteSpec
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 22.dp,
          accentPalette = p,
          onClick = onJumpToDaily,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (phase.hadClassesToday) "今日课程已全部结束" else "今日休息 · 暂无排课",
                color = WatchColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(text = "好好休息", color = p.softTextColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            val tomorrowLabel = buildString {
              append(WatchTimeUtils.dayOfWeekShort(phase.tomorrowDayOfWeek))
              if (snapshot.enableOddEvenWeek) {
                append(if (phase.tomorrowIsEvenWeek) " · 双周" else " · 单周")
              }
            }
            Text(
              text = if (phase.tomorrowPreview.isEmpty()) "明日（$tomorrowLabel）无排课" else "明日早课预告（$tomorrowLabel）",
              color = WatchColors.TextSecondary,
              fontSize = 13.sp,
            )
            phase.tomorrowPreview.forEach { entry ->
              PhoneCourseRowStrip(
                entry = entry,
                onClick = { onOpenEditor(phase.tomorrowDayOfWeek, entry.period.id) },
              )
            }
          }
        }
      }
    }

    // 快捷操作栏（充分发挥手机端顺手操作优势）
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      PhoneQuickActionChip(
        icon = Icons.Rounded.SwapHoriz,
        label = "临时调休",
        modifier = Modifier.weight(1f),
        onClick = { onOpenRoute(SubScreenRoute.TempSwap) },
      )
      PhoneQuickActionChip(
        icon = Icons.Rounded.Palette,
        label = ThemeTemplateRegistry.byId(state.displayConfig.themeTemplateId).name,
        modifier = Modifier.weight(1f),
        onClick = { onOpenRoute(SubScreenRoute.ThemeSettings) },
      )
      PhoneQuickActionChip(
        icon = Icons.Rounded.Schedule,
        label = "作息时间",
        modifier = Modifier.weight(1f),
        onClick = { onOpenRoute(SubScreenRoute.PeriodSchedule) },
      )
    }

    // 今日剩余全部课程清单
    if (snapshot.upcomingToday.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "今日后续课程（${snapshot.upcomingToday.size} 节）",
          color = WatchColors.TextPrimary,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "完整时间流 ›",
          color = WatchColors.AccentText,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.clickable(onClick = onJumpToDaily),
        )
      }
      snapshot.upcomingToday.forEach { entry ->
        PhoneCourseRowStrip(
          entry = entry,
          onClick = { onOpenEditor(snapshot.effectiveDayOfWeek, entry.period.id) },
        )
      }
    }
  }
}

@Composable
private fun PhoneInClassHeroCard(
  phase: LivePhase.InClass,
  minuteStartMillis: Long,
  nowMillisFlow: StateFlow<Long>,
  onClick: () -> Unit,
) {
  val liveNowMillis by nowMillisFlow.collectAsStateWithLifecycle()
  val elapsedSec = ((liveNowMillis - minuteStartMillis) / 1_000L).coerceIn(0L, 60L)
  val (remainingSeconds, progress) = TimetableStatusEngine.liveInClassMetrics(phase, elapsedSec)
  val theme = LocalWatchTheme.current
  val p = theme.paletteFor(phase.current.subject.paletteKey)

  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 22.dp,
    accentPalette = p,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(if (theme.isMonochrome) theme.brandPaletteSpec.horizontalBrush() else p.horizontalBrush(0.95f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Text(
            text = "正在上课 · ${phase.current.period.label}",
            color = if (theme.isMonochrome) theme.onBrandFill else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text = "${WatchTimeUtils.formatMinuteOfDay(phase.current.period.startMinute)} - ${WatchTimeUtils.formatMinuteOfDay(phase.current.period.endMinute)}",
          color = WatchColors.TextSecondary,
          fontSize = 13.sp,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          GradientSubjectBadge(
            shortName = phase.current.subject.shortName,
            palette = p,
            size = 46.dp,
            fontSize = 20.sp,
            cornerRadius = 14.dp,
          )
          Column {
            Text(
              text = phase.current.subject.fullName,
              color = WatchColors.TextPrimary,
              fontSize = 24.sp,
              fontWeight = FontWeight.ExtraBold,
            )
            val sub = listOfNotNull(
              phase.current.room.takeIf { it.isNotBlank() },
              phase.current.teacher.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (sub.isNotBlank()) {
              Text(text = sub, color = p.softTextColor, fontSize = 13.sp)
            }
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = WatchTimeUtils.formatMmSs(remainingSeconds),
            color = WatchColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(text = "距离下课", color = WatchColors.TextSecondary, fontSize = 11.5.sp)
        }
      }

      if (phase.current.noteTag.isNotBlank()) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
          Text(text = "备忘：${phase.current.noteTag}", color = p.softTextColor, fontSize = 12.5.sp)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LuminousProgressBar(progress = progress, palette = p, modifier = Modifier.weight(1f), height = 7.dp)
        Text(
          text = "${(progress * 100).roundToInt()}%",
          color = p.softTextColor,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun PhoneBreakHeroCard(
  phase: LivePhase.BreakTime,
  minuteStartMillis: Long,
  nowMillisFlow: StateFlow<Long>,
  onClick: () -> Unit,
) {
  val liveNowMillis by nowMillisFlow.collectAsStateWithLifecycle()
  val elapsedSec = ((liveNowMillis - minuteStartMillis) / 1_000L).coerceIn(0L, 60L)
  val secondsToStart = TimetableStatusEngine.liveBreakSecondsToStart(phase, elapsedSec)
  val theme = LocalWatchTheme.current
  val p = theme.paletteFor(phase.next.subject.paletteKey)

  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 22.dp,
    accentPalette = p,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (phase.isBeforeFirstClass) "晨间准备 · 即将开课" else "课间休息 · 下一节预告",
          color = p.softTextColor,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${phase.next.period.label} · ${WatchTimeUtils.formatMinuteOfDay(phase.next.period.startMinute)}",
          color = WatchColors.TextSecondary,
          fontSize = 12.5.sp,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          GradientSubjectBadge(phase.next.subject.shortName, p, size = 44.dp, fontSize = 19.sp, cornerRadius = 14.dp)
          Column {
            Text(
              text = phase.next.subject.fullName,
              color = WatchColors.TextPrimary,
              fontSize = 22.sp,
              fontWeight = FontWeight.ExtraBold,
            )
            val sub = listOfNotNull(
              phase.next.room.takeIf { it.isNotBlank() },
              phase.next.noteTag.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (sub.isNotBlank()) {
              Text(text = sub, color = WatchColors.TextSecondary, fontSize = 13.sp)
            }
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = WatchTimeUtils.formatCountdownSmart(secondsToStart),
            color = p.softTextColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(text = "后上课", color = WatchColors.TextSecondary, fontSize = 11.5.sp)
        }
      }
    }
  }
}

@Composable
private fun PhoneMetaTag(text: String, paletteKey: String, onClick: () -> Unit) {
  val theme = LocalWatchTheme.current
  val p = theme.paletteFor(paletteKey)
  val shape = RoundedCornerShape(12.dp)
  Box(
    modifier = Modifier
      .clip(shape)
      .background(if (theme.isMonochrome) theme.pillBgBrush else p.subtleCardFill())
      .border(0.75.dp, if (theme.isMonochrome) theme.glassBorderBrush else p.subtleBorderBrush(), shape)
      .clickable(onClick = onClick)
      .padding(horizontal = 11.dp, vertical = 6.dp),
  ) {
    Text(text = text, color = p.softTextColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun PhoneQuickActionChip(
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  TexturedGlassCard(modifier = modifier, cornerRadius = 14.dp, onClick = onClick) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 11.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = WatchColors.AccentText,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        color = WatchColors.TextPrimary,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PhoneCourseRowStrip(
  entry: ResolvedCourseEntry,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val p = theme.paletteFor(entry.subject.paletteKey)
  TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp, onClick = onClick) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 13.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      GradientSubjectBadge(entry.subject.shortName, p, size = 34.dp, fontSize = 14.sp, cornerRadius = 10.dp)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.subject.fullName,
          color = WatchColors.TextPrimary,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
        )
        val info = listOfNotNull(
          entry.period.label,
          entry.room.takeIf { it.isNotBlank() },
          entry.noteTag.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        Text(text = info, color = WatchColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = WatchTimeUtils.formatMinuteOfDay(entry.period.startMinute),
          color = WatchColors.TextPrimary,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = WatchTimeUtils.formatMinuteOfDay(entry.period.endMinute),
          color = WatchColors.TextMuted,
          fontSize = 11.sp,
        )
      }
    }
  }
}

// ==========================================
// 2. 手机原生大屏 · 今日时间流（顶部直选星期条）
// ==========================================
@Composable
fun PhoneDailyPage(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  onEditCell: (dayOfWeek: Int, periodId: Int) -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val maxDays = state.weekDaysCount.coerceIn(5, 7)
  var selectedDow by remember(snapshot.effectiveDayOfWeek, maxDays) {
    mutableIntStateOf(snapshot.effectiveDayOfWeek.coerceIn(1, maxDays))
  }
  val isViewingToday = selectedDow == snapshot.effectiveDayOfWeek
  val currentMin = if (isViewingToday) snapshot.clock.minuteOfDay else null
  val rows = remember(state, selectedDow, snapshot.isEvenWeek, currentMin) {
    PeriodScheduleHelper.buildDailyRows(state, selectedDow, snapshot.isEvenWeek, currentMin)
  }
  val listState = rememberLazyListState()

  LaunchedEffect(selectedDow) {
    if (isViewingToday) {
      val idx = rows.indexOfFirst {
        it is DailyTimelineRow.SlotRow && it.progressState != SlotProgressState.FINISHED
      }
      if (idx > 0) listState.scrollToItem((idx - 1).coerceAtLeast(0))
    } else {
      listState.scrollToItem(0)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 顶部横排直选星期条
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(if (maxDays >= 7) 4.dp else 6.dp),
    ) {
      (1..maxDays).forEach { dow ->
        val sel = selectedDow == dow
        val isToday = dow == snapshot.effectiveDayOfWeek
        val shape = RoundedCornerShape(12.dp)
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(shape)
            .background(if (sel) brand.horizontalBrush(0.96f) else WatchColors.PillBgBrush)
            .border(
              width = if (sel || isToday) 1.dp else 0.6.dp,
              color = when {
                sel -> Color.White.copy(alpha = 0.45f)
                isToday -> brand.softTextColor.copy(alpha = 0.65f)
                else -> Color.White.copy(alpha = 0.12f)
              },
              shape = shape,
            )
            .clickable { selectedDow = dow }
            .padding(vertical = 9.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = if (maxDays >= 7) WatchTimeUtils.dayOfWeekSingleChar(dow) else WatchTimeUtils.dayOfWeekShort(dow),
              color = if (sel) theme.onBrandFill else WatchColors.TextPrimary,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
            )
            if (isToday) {
              Box(
                modifier = Modifier
                  .padding(top = 2.dp)
                  .size(4.dp)
                  .clip(CircleShape)
                  .background(if (sel) theme.onBrandFill else brand.softTextColor),
              )
            }
          }
        }
      }
    }

    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(rows, key = { it.stableKey }) { row ->
        when (row) {
          is DailyTimelineRow.Header -> {
            Text(
              text = row.section.displayName,
              color = WatchColors.TextMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
          }
          is DailyTimelineRow.SlotRow -> {
            val isOngoing = row.progressState == SlotProgressState.ONGOING
            val isFinished = row.progressState == SlotProgressState.FINISHED
            val palette = row.paletteKey?.let { theme.paletteFor(it) }
            val period = row.period

            TexturedGlassCard(
              modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isFinished) 0.50f else 1f),
              cornerRadius = 16.dp,
              accentPalette = if (isOngoing) palette else null,
              onClick = { onEditCell(selectedDow, period.id) },
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Column(modifier = Modifier.width(50.dp), horizontalAlignment = Alignment.Start) {
                    Text(
                      text = WatchTimeUtils.formatMinuteOfDay(period.startMinute),
                      color = if (isOngoing && palette != null) palette.softTextColor else WatchColors.TextPrimary,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = WatchTimeUtils.formatMinuteOfDay(period.endMinute),
                      color = WatchColors.TextMuted,
                      fontSize = 11.sp,
                    )
                  }

                  if (palette != null && row.subjectShort != null && row.subjectFull != null) {
                    GradientSubjectBadge(row.subjectShort, palette, size = 36.dp, fontSize = 15.sp, cornerRadius = 11.dp)
                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = row.subjectFull,
                          color = WatchColors.TextPrimary,
                          fontSize = 16.sp,
                          fontWeight = FontWeight.Bold,
                        )
                        if (isOngoing) {
                          Text(text = "上课中", color = palette.softTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (state.enableOddEvenWeek && row.isEvenVariant) {
                          Text(text = "双周课", color = palette.softTextColor, fontSize = 11.sp)
                        }
                      }
                      val detail = listOfNotNull(
                        row.room.takeIf { it.isNotBlank() },
                        row.teacher.takeIf { it.isNotBlank() },
                        row.noteTag.takeIf { it.isNotBlank() },
                      ).joinToString(" · ")
                      if (detail.isNotBlank()) {
                        Text(text = detail, color = WatchColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                    }
                    Icon(
                      imageVector = Icons.Rounded.Edit,
                      contentDescription = "编辑",
                      tint = WatchColors.TextMuted,
                      modifier = Modifier.size(16.dp),
                    )
                  } else {
                    Text(
                      text = "${period.label} · 空堂（点此排课）",
                      color = WatchColors.TextMuted,
                      fontSize = 13.5.sp,
                      modifier = Modifier.weight(1f),
                    )
                  }
                }

                if (isOngoing && palette != null) {
                  LuminousProgressBar(progress = row.progressFraction, palette = palette, height = 5.dp)
                }
              }
            }
          }
        }
      }
    }
  }
}

// ==========================================
// 3. 手机原生大屏 · 全周大课表（含科目名 + 教室）
// ==========================================
@Composable
fun PhoneWeeklyPage(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  onEditCell: (dayOfWeek: Int, periodId: Int) -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  var previewEven by remember(snapshot.isEvenWeek, state.enableOddEvenWeek) {
    mutableStateOf(state.enableOddEvenWeek && snapshot.isEvenWeek)
  }
  val effectiveEven = state.enableOddEvenWeek && previewEven
  val days = (1..state.weekDaysCount.coerceIn(5, 7)).toList()
  val sortedPeriods = remember(state.periods) { state.periods.sortedBy { it.startMinute } }
  val ongoingPeriodId = (snapshot.phase as? LivePhase.InClass)?.current?.period?.id

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // 顶部控制条（关闭单双周时自动精简）
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (state.enableOddEvenWeek) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PhoneSegPill("单周课表", !previewEven) { previewEven = false }
          PhoneSegPill("双周课表", previewEven) { previewEven = true }
        }
      } else {
        Text(
          text = "全周总览 · ${state.weekDaysCount}天制",
          color = WatchColors.TextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
        )
      }
      Text(text = "点击任意格子排课", color = WatchColors.TextMuted, fontSize = 11.5.sp)
    }

    // 星期表头
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.Center) {
        Text(text = "节次", color = WatchColors.TextMuted, fontSize = 10.5.sp)
      }
      days.forEach { dow ->
        val isToday = dow == snapshot.effectiveDayOfWeek
        val shape = RoundedCornerShape(9.dp)
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(shape)
            .background(if (isToday) brand.horizontalBrush(0.96f) else WatchColors.PillBgBrush)
            .border(0.6.dp, Color.White.copy(alpha = if (isToday) 0.4f else 0.1f), shape)
            .padding(vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (days.size >= 7) WatchTimeUtils.dayOfWeekSingleChar(dow) else WatchTimeUtils.dayOfWeekShort(dow),
            color = if (isToday) theme.onBrandFill else WatchColors.TextSecondary,
            fontSize = if (days.size >= 7) 11.5.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }

    // 大屏全周表格（双行展示科目 + 教室）
    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(bottom = 14.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      items(sortedPeriods, key = { it.id }) { period ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.width(38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = period.shortTag,
              color = if (period.id == ongoingPeriodId) brand.softTextColor else WatchColors.TextPrimary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = WatchTimeUtils.formatMinuteOfDay(period.startMinute),
              color = WatchColors.TextMuted,
              fontSize = 9.sp,
            )
          }

          days.forEach { dow ->
            val cell = state.schedule[dow]?.get(period.id)
            val subId = state.activeSubjectIdFor(cell, effectiveEven)
            val subject = state.subjectById(subId)
            val isOngoing = dow == snapshot.effectiveDayOfWeek && period.id == ongoingPeriodId
            val cellShape = RoundedCornerShape(10.dp)

            if (subject != null && cell != null) {
              val palette = theme.paletteFor(subject.paletteKey)
              val invertMono = theme.isMonochrome && isOngoing
              val resolvedRoom = cell.room.ifBlank { subject.defaultRoom }
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .clip(cellShape)
                  .background(
                    if (invertMono) Brush.linearGradient(listOf(Color.White, Color(0xFFE5E5E5)))
                    else palette.diagonalBrush(0.95f),
                  )
                  .then(
                    if (!theme.isMonochrome) {
                      Modifier.drawBehind {
                        drawCircle(
                          brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.2f, size.height * 0.16f),
                            radius = size.maxDimension * 0.72f,
                          ),
                          center = Offset(size.width * 0.2f, size.height * 0.16f),
                          radius = size.maxDimension * 0.72f,
                        )
                      }
                    } else Modifier,
                  )
                  .border(
                    width = if (isOngoing) 1.5.dp else 0.7.dp,
                    color = Color.White.copy(alpha = if (isOngoing) 0.95f else 0.28f),
                    shape = cellShape,
                  )
                  .clickable { onEditCell(dow, period.id) }
                  .padding(horizontal = 2.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = if (days.size >= 7) subject.fullName.take(2) else subject.fullName.take(3),
                    style = TextStyle(
                      color = if (invertMono) Color.Black else Color.White,
                      fontSize = if (days.size >= 7) 11.5.sp else 12.5.sp,
                      fontWeight = FontWeight.ExtraBold,
                      shadow = if (theme.isMonochrome) null else Shadow(Color(0x55000000), Offset(0f, 1f), 2f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                  )
                  if (resolvedRoom.isNotBlank() && resolvedRoom != "本班") {
                    Text(
                      text = resolvedRoom.take(4),
                      color = if (invertMono) Color(0xCC000000) else Color.White.copy(alpha = 0.82f),
                      fontSize = 8.5.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Clip,
                    )
                  }
                }
                if (state.enableOddEvenWeek && cell.splitOddEven) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(2.dp)
                      .size(4.5.dp)
                      .clip(CircleShape)
                      .background(if (invertMono) Color.Black else Color.White.copy(alpha = 0.92f)),
                  )
                }
              }
            } else {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .clip(cellShape)
                  .background(Color.White.copy(alpha = 0.03f))
                  .border(0.6.dp, Color.White.copy(alpha = 0.09f), cellShape)
                  .clickable { onEditCell(dow, period.id) },
                contentAlignment = Alignment.Center,
              ) {
                Text(text = "+", color = WatchColors.TextMuted, fontSize = 13.sp)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PhoneSegPill(label: String, selected: Boolean, onClick: () -> Unit) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val shape = RoundedCornerShape(10.dp)
  Box(
    modifier = Modifier
      .clip(shape)
      .background(if (selected) brand.horizontalBrush(0.96f) else WatchColors.PillBgBrush)
      .border(0.7.dp, Color.White.copy(alpha = if (selected) 0.40f else 0.14f), shape)
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    Text(
      text = label,
      color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

// ==========================================
// 4. 手机原生大屏 · 外观模板画廊与设置中心
// ==========================================
@Composable
fun PhoneSettingsPage(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  versionName: String,
  hasAnnouncement: Boolean,
  onSelectTheme: (String) -> Unit,
  onSelectLayoutMode: (LayoutMode) -> Unit,
  onToggleAutoSync: (Boolean) -> Unit,
  onNavigate: (SubScreenRoute) -> Unit,
  onReopenOnboarding: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val scrollState = rememberScrollState()
  val scalePct = (state.displayConfig.uiScale * 100).roundToInt()

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 主题皮肤画廊（支持未来不断扩充）
    Text(
      text = "视觉主题模板",
      color = WatchColors.TextPrimary,
      fontSize = 15.sp,
      fontWeight = FontWeight.Bold,
    )
    ThemeTemplateRegistry.all.chunked(2).forEach { rowSpecs ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        rowSpecs.forEach { spec ->
          ThemePreviewCard(
            spec = spec,
            selected = state.displayConfig.themeTemplateId == spec.id,
            onClick = { onSelectTheme(spec.id) },
            modifier = Modifier.weight(1f),
          )
        }
        if (rowSpecs.size == 1) {
          Box(modifier = Modifier.weight(1f))
        }
      }
    }

    // 设备运行形态卡片
    TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "设备界面形态",
          color = WatchColors.TextPrimary,
          fontSize = 14.5.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "自动模式会在手机进原生大屏 UI、手表进 372×430 界面；切至「手表版」可预览手表实机框",
          color = WatchColors.TextSecondary,
          fontSize = 12.sp,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LayoutMode.entries.forEach { mode ->
            val sel = state.displayConfig.layoutMode == mode
            val shape = RoundedCornerShape(11.dp)
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(shape)
                .background(if (sel) brand.horizontalBrush(0.96f) else WatchColors.PillBgBrush)
                .border(0.75.dp, Color.White.copy(alpha = if (sel) 0.42f else 0.14f), shape)
                .clickable { onSelectLayoutMode(mode) }
                .padding(vertical = 9.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = mode.shortLabel,
                color = if (sel) theme.onBrandFill else WatchColors.TextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    Text(
      text = "课表与工具配置",
      color = WatchColors.TextPrimary,
      fontSize = 15.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(top = 2.dp),
    )

    PhoneSettingRow(
      icon = Icons.Rounded.CalendarMonth,
      title = "学期周次与单双周开关",
      subtitle = "第 ${snapshot.weekNumber} 周 · ${if (state.enableOddEvenWeek) "单双周已开启" else "单双周已关闭"} · ${state.weekDaysCount}天制",
      paletteKey = "iris",
      onClick = { onNavigate(SubScreenRoute.SemesterSettings) },
    )
    PhoneSettingRow(
      icon = Icons.Rounded.AspectRatio,
      title = "全局界面缩放与字号",
      subtitle = "缩放 $scalePct% · 字号 ${(state.displayConfig.fontScale * 100).roundToInt()}% · 安全边距 ${state.displayConfig.safePaddingDp}dp",
      paletteKey = "coral",
      onClick = { onNavigate(SubScreenRoute.ScaleSettings) },
    )
    PhoneSettingRow(
      icon = Icons.Rounded.SwapHoriz,
      title = "临时调休换课",
      subtitle = if (snapshot.isTempSwapped) "生效中：今日按${WatchTimeUtils.dayOfWeekShort(snapshot.effectiveDayOfWeek)}" else "今日正常（${WatchTimeUtils.dayOfWeekShort(snapshot.originalDayOfWeek)}）",
      paletteKey = "terracotta",
      onClick = { onNavigate(SubScreenRoute.TempSwap) },
    )
    PhoneSettingRow(
      icon = Icons.Rounded.Schedule,
      title = "作息时间管理",
      subtitle = "共 ${state.periods.size} 节课 · 支持步进调时与顺延",
      paletteKey = "jade",
      onClick = { onNavigate(SubScreenRoute.PeriodSchedule) },
    )
    PhoneSettingRow(
      icon = Icons.Rounded.EmojiEvents,
      title = "考试倒计时设置",
      subtitle = if (state.examConfig.enabled) "${state.examConfig.title} · 剩 ${snapshot.examDaysLeft ?: 0} 天" else "已隐藏",
      paletteKey = "gold",
      onClick = { onNavigate(SubScreenRoute.ExamCountdown) },
    )
    PhoneSettingRow(
      icon = Icons.Rounded.Vibration,
      title = "课堂静音轻震提醒",
      subtitle = if (state.reminderConfig.enabled) "课前 ${state.reminderConfig.leadMinutes} 分钟轻震" else "已关闭（默认无声）",
      paletteKey = "sage",
      onClick = { onNavigate(SubScreenRoute.VibrationReminder) },
    )
    // 同类课自动同步教室与老师开关（大屏独立开关卡）
    TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
      val syncPalette = theme.paletteFor("jade")
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        GradientIconBadge(
          icon = Icons.Rounded.Sync,
          contentDescription = "同类课自动同步",
          palette = syncPalette,
          size = 36.dp,
          iconSize = 20.dp,
          cornerRadius = 11.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "同类课自动同步教室与老师",
            color = WatchColors.TextPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (state.autoSyncSubjectMeta) {
              "已开启 · 修改任一节的教室或老师，自动同步到全周同科"
            } else {
              "已关闭 · 仅保存当前单个课格的教室与老师"
            },
            color = WatchColors.TextSecondary,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        WatchTogglePill(
          checked = state.autoSyncSubjectMeta,
          onCheckedChange = onToggleAutoSync,
          palette = syncPalette,
          large = true,
        )
      }
    }

    PhoneSettingRow(
      icon = Icons.Rounded.Backup,
      title = "JSON 课表导入导出与备份",
      subtitle = "手机编好导出 JSON 一键分享给手表",
      paletteKey = "slate",
      onClick = { onNavigate(SubScreenRoute.BackupManage) },
    )
    PhoneSettingRow(
      icon = Icons.Rounded.AutoFixHigh,
      title = "重新运行新手引导",
      subtitle = "重新向导式配置缩放、主题、双休与作息",
      paletteKey = "mist_blue",
      onClick = onReopenOnboarding,
    )
    PhoneSettingRow(
      icon = Icons.Rounded.Campaign,
      title = "公告与检查更新",
      subtitle = if (hasAnnouncement) "有最新公告 · 当前版本 v$versionName" else "当前版本 v$versionName · 检查 GitHub 最新版",
      paletteKey = "amber",
      onClick = { onNavigate(SubScreenRoute.UpdateCheck) },
    )
    PhoneSettingRow(
      icon = Icons.Rounded.Person,
      title = "关于作者",
      subtitle = "@5h1iky · GitHub 仓库 · 个人主页 · B 站 · v$versionName",
      paletteKey = "brand",
      onClick = { onNavigate(SubScreenRoute.AboutAuthor) },
    )
  }
}

@Composable
private fun PhoneSettingRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  paletteKey: String,
  onClick: () -> Unit,
) {
  val palette = LocalWatchTheme.current.paletteFor(paletteKey)
  TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, onClick = onClick) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      GradientIconBadge(
        icon = icon,
        contentDescription = title,
        palette = palette,
        size = 36.dp,
        iconSize = 20.dp,
        cornerRadius = 11.dp,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = WatchColors.TextPrimary,
          fontSize = 14.5.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = subtitle,
          color = WatchColors.TextSecondary,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = WatchColors.TextMuted,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
