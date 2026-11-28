package com.watch.hstimetable.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.SubScreenRoute
import com.watch.hstimetable.ui.theme.GradientIconBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.ThemeTemplateRegistry
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchTogglePill
import kotlin.math.roundToInt

@Composable
fun SettingsHubPage(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  versionName: String,
  hasAnnouncement: Boolean,
  onToggleAutoSync: (Boolean) -> Unit,
  onNavigate: (SubScreenRoute) -> Unit,
  onReopenOnboarding: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val scalePct = (state.displayConfig.uiScale * 100).roundToInt()
  val fontPct = (state.displayConfig.fontScale * 100).roundToInt()
  val themeName = ThemeTemplateRegistry.byId(state.displayConfig.themeTemplateId).name

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(start = 4.dp, end = 7.dp, top = 2.dp, bottom = 8.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      SettingEntryCard(
        icon = Icons.Rounded.Palette,
        title = "主题模板与形态",
        subtitle = "$themeName · ${state.displayConfig.layoutMode.shortLabel}",
        paletteKey = "brand",
        onClick = { onNavigate(SubScreenRoute.ThemeSettings) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.AspectRatio,
        title = "界面缩放与屏幕适配",
        subtitle = "控件 $scalePct% · 字号 $fontPct% · 边距 ${state.displayConfig.safePaddingDp}dp",
        paletteKey = "coral",
        onClick = { onNavigate(SubScreenRoute.ScaleSettings) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.CalendarMonth,
        title = "学期周次与单双周",
        subtitle = buildString {
          append("第 ${snapshot.weekNumber} 周")
          if (state.enableOddEvenWeek) {
            append(" (${if (snapshot.isEvenWeek) "双周" else "单周"})")
          } else {
            append(" · 单双周关")
          }
          append(" · ${state.weekDaysCount}天制")
        },
        paletteKey = "iris",
        onClick = { onNavigate(SubScreenRoute.SemesterSettings) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.SwapHoriz,
        title = "临时调休换课",
        subtitle = if (snapshot.isTempSwapped) {
          "生效中：今日按${WatchTimeUtils.dayOfWeekShort(snapshot.effectiveDayOfWeek)}"
        } else {
          "今日正常（${WatchTimeUtils.dayOfWeekShort(snapshot.originalDayOfWeek)}）"
        },
        paletteKey = "terracotta",
        onClick = { onNavigate(SubScreenRoute.TempSwap) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.Schedule,
        title = "作息时间管理",
        subtitle = "共 ${state.periods.size} 节课 · 步进调时/模板",
        paletteKey = "jade",
        onClick = { onNavigate(SubScreenRoute.PeriodSchedule) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.EmojiEvents,
        title = "考试倒计时设置",
        subtitle = if (state.examConfig.enabled) {
          "${state.examConfig.title} · 剩 ${snapshot.examDaysLeft ?: 0} 天"
        } else {
          "已隐藏"
        },
        paletteKey = "gold",
        onClick = { onNavigate(SubScreenRoute.ExamCountdown) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.Vibration,
        title = "课堂静音轻震提醒",
        subtitle = if (state.reminderConfig.enabled) {
          "已开启 · 课前 ${state.reminderConfig.leadMinutes} 分钟轻震"
        } else {
          "已关闭（默认绝对静音）"
        },
        paletteKey = "sage",
        onClick = { onNavigate(SubScreenRoute.VibrationReminder) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.Backup,
        title = "课表导入导出与重置",
        subtitle = "JSON 备份 · 恢复高中演示课表",
        paletteKey = "slate",
        onClick = { onNavigate(SubScreenRoute.BackupManage) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.AutoFixHigh,
        title = "重新运行新手引导",
        subtitle = "一步步快速重设模板、双休与作息",
        paletteKey = "mist_blue",
        onClick = onReopenOnboarding,
      )

      // 同类课程自动同步教室与老师开关
      TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
        val syncPalette = LocalWatchTheme.current.paletteFor("jade")
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          GradientIconBadge(
            icon = Icons.Rounded.Sync,
            contentDescription = "同类课自动同步",
            palette = syncPalette,
            size = 25.dp,
            iconSize = 14.5.dp,
            cornerRadius = 8.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "同类课同步教室与老师",
              color = WatchColors.TextPrimary,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = if (state.autoSyncSubjectMeta) "已开启 · 改一节自动同步全周同科" else "已关闭 · 仅改单节课程",
              color = WatchColors.TextSecondary,
              fontSize = 8.2.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          WatchTogglePill(
            checked = state.autoSyncSubjectMeta,
            onCheckedChange = onToggleAutoSync,
            palette = syncPalette,
          )
        }
      }

      SettingEntryCard(
        icon = Icons.Rounded.Campaign,
        title = "公告与检查更新",
        subtitle = if (hasAnnouncement) "有最新公告 · 当前 v$versionName" else "查看公告 · 检查 v$versionName 更新",
        paletteKey = "amber",
        onClick = { onNavigate(SubScreenRoute.UpdateCheck) },
      )

      SettingEntryCard(
        icon = Icons.Rounded.Person,
        title = "关于作者",
        subtitle = "@5h1iky · GitHub · 主页 · B 站",
        paletteKey = "brand",
        onClick = { onNavigate(SubScreenRoute.AboutAuthor) },
      )
    }

    WatchSlimScrollbar(
      scrollState = scrollState,
      modifier = Modifier.align(Alignment.CenterEnd),
    )
  }
}

@Composable
private fun SettingEntryCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  paletteKey: String,
  onClick: () -> Unit,
) {
  val palette = LocalWatchTheme.current.paletteFor(paletteKey)
  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 12.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      GradientIconBadge(
        icon = icon,
        contentDescription = title,
        palette = palette,
        size = 25.dp,
        iconSize = 14.5.dp,
        cornerRadius = 8.dp,
      )

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = WatchColors.TextPrimary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          color = WatchColors.TextSecondary,
          fontSize = 8.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = WatchColors.TextMuted,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
