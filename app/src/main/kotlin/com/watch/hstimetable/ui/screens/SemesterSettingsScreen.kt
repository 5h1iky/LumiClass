package com.watch.hstimetable.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchStepperRow
import com.watch.hstimetable.ui.theme.WatchTogglePill

@Composable
fun SemesterSettingsScreen(
  weekDaysCount: Int,
  enableOddEvenWeek: Boolean,
  snapshot: LiveDashboardSnapshot,
  onSetWeekNumber: (Int) -> Unit,
  onSetWeekDaysCount: (Int) -> Unit,
  onSetEnableOddEven: (Boolean) -> Unit,
  onApplyGradePreset: (weekDays: Int, enableOddEven: Boolean, title: String) -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val accent = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor("iris")

  GestureSubScreenContainer(
    title = "学期周次与单双周",
    accentPaletteKey = "iris",
    onBack = onBack,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(start = 5.dp, end = 7.dp, top = 2.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        // 快捷年级模式预设（双休高一高二 vs 单休高三）
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = "年级周休快捷方案",
              color = WatchColors.TextPrimary,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              val isDoubleRest = weekDaysCount == 5 && !enableOddEvenWeek
              val isSeniorSix = weekDaysCount == 6 && enableOddEvenWeek
              PresetModeTile(
                title = "高一/高二",
                desc = "双休·无单双周",
                selected = isDoubleRest,
                modifier = Modifier.weight(1f),
                onClick = { onApplyGradePreset(5, false, "高一/高二双休模式") },
              )
              PresetModeTile(
                title = "高三单休",
                desc = "周六·开单双周",
                selected = isSeniorSix,
                modifier = Modifier.weight(1f),
                onClick = { onApplyGradePreset(6, true, "高三单休模式") },
              )
            }
          }
        }

        // 单双周独立总开关
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 12.dp,
          accentPalette = if (enableOddEvenWeek) accent else null,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
              Text(
                text = "启用单双周轮换课表",
                color = WatchColors.TextPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (enableOddEvenWeek) {
                  "已开启 · 当前第${snapshot.weekNumber}周（${if (snapshot.isEvenWeek) "双周" else "单周"}）"
                } else {
                  "已关闭 · 界面隐藏单双周，已填数据保留"
                },
                color = WatchColors.TextSecondary,
                fontSize = 8.5.sp,
              )
            }
            WatchTogglePill(
              checked = enableOddEvenWeek,
              onCheckedChange = onSetEnableOddEven,
              palette = accent,
            )
          }
        }

        WatchStepperRow(
          title = "当前学期周次",
          subtitle = if (enableOddEvenWeek) {
            "当前为${if (snapshot.isEvenWeek) "双周" else "单周"}，调整后自动推算下周"
          } else {
            "仅记录本学期进度，每周一自动 +1"
          },
          valueText = "第${snapshot.weekNumber}周",
          accentPalette = accent,
          onDecrement = { onSetWeekNumber((snapshot.weekNumber - 1).coerceAtLeast(1)) },
          onIncrement = { onSetWeekNumber((snapshot.weekNumber + 1).coerceAtMost(30)) },
        )

        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = "每周上课天数（星期制）",
              color = WatchColors.TextPrimary,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "影响「全周总览」显示的列数与双休日判定",
              color = WatchColors.TextSecondary,
              fontSize = 8.5.sp,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              listOf(5 to "5天制\n双休", 6 to "6天制\n含周六", 7 to "7天制\n含周日").forEach { (days, label) ->
                val sel = weekDaysCount == days
                val shape = RoundedCornerShape(10.dp)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (sel) accent.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
                    .border(0.7.dp, Color.White.copy(alpha = if (sel) 0.38f else 0.12f), shape)
                    .clickable { onSetWeekDaysCount(days) }
                    .padding(vertical = 6.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = label,
                    color = if (sel) theme.onBrandFill else WatchColors.TextSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }

      WatchSlimScrollbar(
        scrollState = scrollState,
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}

@Composable
private fun PresetModeTile(
  title: String,
  desc: String,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val shape = RoundedCornerShape(10.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(if (selected) brand.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
      .border(0.75.dp, Color.White.copy(alpha = if (selected) 0.42f else 0.14f), shape)
      .clickable(onClick = onClick)
      .padding(horizontal = 6.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = title,
        color = if (selected) theme.onBrandFill else WatchColors.TextPrimary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = desc,
        color = if (selected) theme.onBrandFill.copy(alpha = 0.85f) else WatchColors.TextSecondary,
        fontSize = 8.sp,
      )
    }
  }
}
