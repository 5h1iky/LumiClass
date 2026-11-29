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
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.ExamCountdownConfig
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchStepperRow
import com.watch.hstimetable.ui.theme.WatchTogglePill

@Composable
fun ExamCountdownScreen(
  config: ExamCountdownConfig,
  todayEpochDay: Long,
  onUpdate: (ExamCountdownConfig) -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val coral = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor("coral")
  val daysLeft = WatchTimeUtils.daysUntilDate(
    todayEpochDay,
    config.targetYear,
    config.targetMonth,
    config.targetDay,
  )

  GestureSubScreenContainer(
    title = "考试倒计时设置",
    accentPaletteKey = "coral",
    onBack = onBack,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(start = 5.dp, end = 7.dp, top = 2.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 12.dp,
          accentPalette = if (config.enabled) coral else null,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "首页显示考试倒计时",
                color = WatchColors.TextPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = when {
                  daysLeft > 0 -> "距${config.title}还有 $daysLeft 天"
                  daysLeft == 0 -> "${config.title} 就是今天!"
                  else -> "目标日期已过"
                },
                color = coral.softTextColor,
                fontSize = 9.sp,
              )
            }
            WatchTogglePill(
              checked = config.enabled,
              onCheckedChange = { onUpdate(config.copy(enabled = it)) },
              palette = coral,
            )
          }
        }

        // 快捷考试名称 + 自定义
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "目标考试名称",
              color = WatchColors.TextSecondary,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf("高考", "一模", "期末考", "月考").forEach { name ->
                val sel = config.title == name
                val shape = RoundedCornerShape(8.dp)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (sel) coral.horizontalBrush(0.88f) else WatchColors.PillBgBrush)
                    .border(0.6.dp, Color.White.copy(alpha = if (sel) 0.28f else 0.1f), shape)
                    .clickable { onUpdate(config.copy(title = name)) }
                    .padding(vertical = 4.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = name,
                    color = if (sel) theme.onBrandFill else WatchColors.TextSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
            WatchMiniInput(
              value = config.title,
              onValueChange = { onUpdate(config.copy(title = it.take(10))) },
              placeholder = "自定义考试名称",
            )
          }
        }

        // 年/月/日 步进调节
        WatchStepperRow(
          title = "目标年份",
          valueText = "${config.targetYear}年",
          accentPalette = coral,
          onDecrement = {
            val y = (config.targetYear - 1).coerceAtLeast(2025)
            val maxD = WatchTimeUtils.maxDaysInMonth(y, config.targetMonth)
            onUpdate(config.copy(targetYear = y, targetDay = config.targetDay.coerceAtMost(maxD)))
          },
          onIncrement = {
            val y = (config.targetYear + 1).coerceAtMost(2035)
            val maxD = WatchTimeUtils.maxDaysInMonth(y, config.targetMonth)
            onUpdate(config.copy(targetYear = y, targetDay = config.targetDay.coerceAtMost(maxD)))
          },
        )

        WatchStepperRow(
          title = "目标月份",
          valueText = "${config.targetMonth}月",
          accentPalette = coral,
          onDecrement = {
            val m = if (config.targetMonth <= 1) 12 else config.targetMonth - 1
            val maxD = WatchTimeUtils.maxDaysInMonth(config.targetYear, m)
            onUpdate(config.copy(targetMonth = m, targetDay = config.targetDay.coerceAtMost(maxD)))
          },
          onIncrement = {
            val m = if (config.targetMonth >= 12) 1 else config.targetMonth + 1
            val maxD = WatchTimeUtils.maxDaysInMonth(config.targetYear, m)
            onUpdate(config.copy(targetMonth = m, targetDay = config.targetDay.coerceAtMost(maxD)))
          },
        )

        WatchStepperRow(
          title = "目标日期",
          valueText = "${config.targetDay}日",
          accentPalette = coral,
          onDecrement = {
            val maxD = WatchTimeUtils.maxDaysInMonth(config.targetYear, config.targetMonth)
            val d = if (config.targetDay <= 1) maxD else config.targetDay - 1
            onUpdate(config.copy(targetDay = d))
          },
          onIncrement = {
            val maxD = WatchTimeUtils.maxDaysInMonth(config.targetYear, config.targetMonth)
            val d = if (config.targetDay >= maxD) 1 else config.targetDay + 1
            onUpdate(config.copy(targetDay = d))
          },
        )
      }

      WatchSlimScrollbar(
        scrollState = scrollState,
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}
