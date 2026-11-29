package com.watch.hstimetable.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.domain.LivePhase
import com.watch.hstimetable.domain.ResolvedCourseEntry
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.ui.theme.GradientSubjectBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.LuminousProgressBar
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.StateFlow

@Composable
fun NowDashboardPage(
  snapshot: LiveDashboardSnapshot,
  minuteStartMillis: Long,
  nowMillisFlow: StateFlow<Long>,
  onOpenEditor: (dayOfWeek: Int, periodId: Int) -> Unit,
  onJumpToDaily: () -> Unit,
  onOpenExamSettings: () -> Unit,
  onOpenTempSwap: () -> Unit,
) {
  val scrollState = rememberScrollState()

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(start = 4.dp, end = 7.dp, top = 2.dp, bottom = 6.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      // 1. 顶部元信息胶囊条：周次(可选单双周) + 考试倒计时 + 调休标签
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val weekTag = if (snapshot.enableOddEvenWeek) {
          "第${snapshot.weekNumber}周·${if (snapshot.isEvenWeek) "双周" else "单周"}"
        } else {
          "第${snapshot.weekNumber}周"
        }
        MetaPill(
          text = weekTag,
          paletteKey = "slate",
        )

        if (snapshot.isTempSwapped) {
          MetaPill(
            text = "调休按${WatchTimeUtils.dayOfWeekShort(snapshot.effectiveDayOfWeek)}",
            paletteKey = "amber",
            onClick = onOpenTempSwap,
          )
        } else if (snapshot.examDaysLeft != null && !snapshot.examTitle.isNullOrBlank()) {
          val daysText = when {
            snapshot.examDaysLeft > 0 -> "${snapshot.examTitle} ${snapshot.examDaysLeft}天"
            snapshot.examDaysLeft == 0 -> "${snapshot.examTitle} 今天!"
            else -> "${snapshot.examTitle} 已过"
          }
          MetaPill(
            text = daysText,
            paletteKey = "coral",
            onClick = onOpenExamSettings,
          )
        }
      }

      // 2. 核心此刻主卡（秒级倒计时仅在 InClass / BreakTime 内部局部订阅）
      when (val phase = snapshot.phase) {
        is LivePhase.InClass -> {
          InClassHeroCard(
            phase = phase,
            minuteStartMillis = minuteStartMillis,
            nowMillisFlow = nowMillisFlow,
            onClick = { onOpenEditor(snapshot.effectiveDayOfWeek, phase.current.period.id) },
          )
        }
        is LivePhase.BreakTime -> {
          BreakHeroCard(
            phase = phase,
            minuteStartMillis = minuteStartMillis,
            nowMillisFlow = nowMillisFlow,
            onClick = { onOpenEditor(snapshot.effectiveDayOfWeek, phase.next.period.id) },
          )
        }
        is LivePhase.AfterSchool -> {
          AfterSchoolHeroCard(
            phase = phase,
            showOddEven = snapshot.enableOddEvenWeek,
            onJumpToDaily = onJumpToDaily,
          )
        }
      }

      // 3. 接下来预告列表（上课中 / 课间时展示后续最多 2 节）
      if (snapshot.upcomingToday.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "接下来",
            color = WatchColors.TextSecondary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "查看今日 ›",
            color = WatchColors.AccentText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable(onClick = onJumpToDaily),
          )
        }

        snapshot.upcomingToday.take(2).forEach { entry ->
          UpcomingCompactStrip(
            entry = entry,
            onClick = { onOpenEditor(snapshot.effectiveDayOfWeek, entry.period.id) },
          )
        }
      }
    }

    WatchSlimScrollbar(
      scrollState = scrollState,
      modifier = Modifier.align(Alignment.CenterEnd),
    )
  }
}

@Composable
private fun MetaPill(
  text: String,
  paletteKey: String,
  onClick: (() -> Unit)? = null,
) {
  val theme = LocalWatchTheme.current
  val palette = theme.paletteFor(paletteKey)
  val shape = RoundedCornerShape(9.dp)
  val mod = Modifier
    .clip(shape)
    .background(if (theme.isMonochrome) theme.pillBgBrush else palette.subtleCardFill())
    .border(0.6.dp, if (theme.isMonochrome) theme.glassBorderBrush else palette.subtleBorderBrush(), shape)
    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    .padding(horizontal = 6.dp, vertical = 2.5.dp)

  Box(modifier = mod) {
    Text(
      text = text,
      color = palette.softTextColor,
      fontSize = 9.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun InClassHeroCard(
  phase: LivePhase.InClass,
  minuteStartMillis: Long,
  nowMillisFlow: StateFlow<Long>,
  onClick: () -> Unit,
) {
  val liveNowMillis by nowMillisFlow.collectAsStateWithLifecycle()
  val elapsedSec = ((liveNowMillis - minuteStartMillis) / 1_000L).coerceIn(0L, 60L)
  val (remainingSeconds, progress) = TimetableStatusEngine.liveInClassMetrics(phase, elapsedSec)
  val entry = phase.current
  val theme = LocalWatchTheme.current
  val palette = theme.paletteFor(entry.subject.paletteKey)
  val statusPillBrush = if (theme.isMonochrome) theme.brandPaletteSpec.horizontalBrush(0.95f) else palette.horizontalBrush(0.9f)

  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 15.dp,
    accentPalette = palette,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      // 状态行
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(statusPillBrush)
              .padding(horizontal = 5.dp, vertical = 1.5.dp),
          ) {
            Text(
              text = "上课中 · ${entry.period.label}",
              color = if (theme.isMonochrome) theme.onBrandFill else Color.White,
              fontSize = 8.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
          if (entry.isEvenWeekVariant) {
            Text(
              text = "双周",
              color = palette.softTextColor,
              fontSize = 8.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        Text(
          text = "${WatchTimeUtils.formatMinuteOfDay(entry.period.startMinute)}-${WatchTimeUtils.formatMinuteOfDay(entry.period.endMinute)}",
          color = WatchColors.TextSecondary,
          fontSize = 8.5.sp,
        )
      }

      // 科目大字 + 倒计时
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          modifier = Modifier.weight(1f),
        ) {
          GradientSubjectBadge(
            shortName = entry.subject.shortName,
            palette = palette,
            size = 28.dp,
            fontSize = 13.sp,
            cornerRadius = 9.dp,
          )
          Column {
            Text(
              text = entry.subject.fullName,
              color = WatchColors.TextPrimary,
              fontSize = 16.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
              entry.room.takeIf { it.isNotBlank() },
              entry.teacher.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
              Text(
                text = meta,
                color = palette.softTextColor,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = WatchTimeUtils.formatMmSs(remainingSeconds),
            color = WatchColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "距下课",
            color = WatchColors.TextSecondary,
            fontSize = 8.sp,
          )
        }
      }

      // 备注标签（若有）
      if (entry.noteTag.isNotBlank()) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
          Text(
            text = "备忘：${entry.noteTag}",
            color = palette.softTextColor,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // 发光多色流光进度条
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        LuminousProgressBar(
          progress = progress,
          palette = palette,
          modifier = Modifier.weight(1f),
          height = 5.dp,
        )
        Text(
          text = "${(progress * 100).roundToInt()}%",
          color = palette.softTextColor,
          fontSize = 8.5.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun BreakHeroCard(
  phase: LivePhase.BreakTime,
  minuteStartMillis: Long,
  nowMillisFlow: StateFlow<Long>,
  onClick: () -> Unit,
) {
  val liveNowMillis by nowMillisFlow.collectAsStateWithLifecycle()
  val elapsedSec = ((liveNowMillis - minuteStartMillis) / 1_000L).coerceIn(0L, 60L)
  val secondsToStart = TimetableStatusEngine.liveBreakSecondsToStart(phase, elapsedSec)
  val next = phase.next
  val theme = LocalWatchTheme.current
  val palette = theme.paletteFor(next.subject.paletteKey)

  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 15.dp,
    accentPalette = palette,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(theme.pillBgBrush)
            .border(
              width = 0.6.dp,
              brush = if (theme.isMonochrome) theme.glassBorderBrush else palette.subtleBorderBrush(0.6f),
              shape = CircleShape,
            )
            .padding(horizontal = 6.dp, vertical = 1.5.dp),
        ) {
          Text(
            text = if (phase.isBeforeFirstClass) "晨间准备" else "课间休息",
            color = palette.softTextColor,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text = "${next.period.label} · ${WatchTimeUtils.formatMinuteOfDay(next.period.startMinute)}",
          color = WatchColors.TextSecondary,
          fontSize = 8.5.sp,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          modifier = Modifier.weight(1f),
        ) {
          GradientSubjectBadge(
            shortName = next.subject.shortName,
            palette = palette,
            size = 28.dp,
            fontSize = 13.sp,
            cornerRadius = 9.dp,
          )
          Column {
            Text(
              text = "下节 ${next.subject.fullName}",
              color = WatchColors.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
              next.room.takeIf { it.isNotBlank() },
              next.noteTag.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
              Text(
                text = meta,
                color = palette.softTextColor,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = WatchTimeUtils.formatCountdownSmart(secondsToStart),
            color = palette.softTextColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "后上课",
            color = WatchColors.TextSecondary,
            fontSize = 8.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun AfterSchoolHeroCard(
  phase: LivePhase.AfterSchool,
  showOddEven: Boolean,
  onJumpToDaily: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val firstPalette = phase.tomorrowPreview.firstOrNull()?.let { theme.paletteFor(it.subject.paletteKey) }
    ?: theme.brandPaletteSpec
  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 15.dp,
    accentPalette = firstPalette,
    onClick = onJumpToDaily,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (phase.hadClassesToday) "今日课程已结束" else "今日暂无排课",
          color = WatchColors.TextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "好好休息",
          color = firstPalette.softTextColor,
          fontSize = 9.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }

      val tomorrowLabel = buildString {
        append(WatchTimeUtils.dayOfWeekShort(phase.tomorrowDayOfWeek))
        if (showOddEven) {
          append(if (phase.tomorrowIsEvenWeek) " · 双周" else " · 单周")
        }
      }
      Text(
        text = if (phase.tomorrowPreview.isEmpty()) {
          "明日（$tomorrowLabel）无排课"
        } else {
          "明日早课预告（$tomorrowLabel）"
        },
        color = WatchColors.TextSecondary,
        fontSize = 9.5.sp,
      )

      phase.tomorrowPreview.take(3).forEach { entry ->
        val p = theme.paletteFor(entry.subject.paletteKey)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 7.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          GradientSubjectBadge(
            shortName = entry.subject.shortName,
            palette = p,
            size = 18.dp,
            fontSize = 9.5.sp,
            cornerRadius = 6.dp,
          )
          Text(
            text = entry.subject.fullName,
            color = WatchColors.TextPrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = WatchTimeUtils.formatMinuteOfDay(entry.period.startMinute),
            color = WatchColors.TextSecondary,
            fontSize = 9.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun UpcomingCompactStrip(
  entry: ResolvedCourseEntry,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val palette = theme.paletteFor(entry.subject.paletteKey)
  val barPalette = if (theme.isMonochrome) theme.brandPaletteSpec else palette
  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 11.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .width(3.dp)
          .height(18.dp)
          .clip(CircleShape)
          .background(barPalette.diagonalBrush()),
      )
      Text(
        text = WatchTimeUtils.formatMinuteOfDay(entry.period.startMinute),
        color = WatchColors.TextSecondary,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = entry.subject.fullName,
        color = WatchColors.TextPrimary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      val tail = entry.noteTag.ifBlank { entry.room }
      if (tail.isNotBlank()) {
        Text(
          text = tail,
          color = palette.softTextColor,
          fontSize = 9.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
