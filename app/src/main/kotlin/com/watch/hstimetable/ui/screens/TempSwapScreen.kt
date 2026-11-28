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
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar

@Composable
fun TempSwapScreen(
  snapshot: LiveDashboardSnapshot,
  onSelectDay: (Int?) -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val amber = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor("amber")
  val normalAccent = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor("jade")

  GestureSubScreenContainer(
    title = "临时调休换课",
    accentPaletteKey = "amber",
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
          cornerRadius = 11.dp,
          accentPalette = if (snapshot.isTempSwapped) amber else null,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = if (snapshot.isTempSwapped) {
                "当前生效：今日按${WatchTimeUtils.dayOfWeekShort(snapshot.effectiveDayOfWeek)}课表"
              } else {
                "当前正常：今天是${WatchTimeUtils.dayOfWeekShort(snapshot.originalDayOfWeek)}"
              },
              color = if (snapshot.isTempSwapped) amber.softTextColor else WatchColors.TextPrimary,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "调休仅在今天有效，过了今晚 24:00 将自动恢复正常星期课表，不会破坏正式排课。",
              color = WatchColors.TextSecondary,
              fontSize = 8.5.sp,
            )
          }
        }

        // 恢复正常按钮
        val normalSelected = !snapshot.isTempSwapped
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
              if (normalSelected) normalAccent.horizontalBrush(0.95f) else WatchColors.PillBgBrush,
            )
            .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
            .clickable {
              onSelectDay(null)
              onBack()
            }
            .padding(vertical = 7.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "恢复正常（今天是${WatchTimeUtils.dayOfWeekShort(snapshot.originalDayOfWeek)}）",
            color = if (normalSelected) theme.onBrandFill else WatchColors.TextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
          )
        }

        Text(
          text = "点选今日要套用的星期课表：",
          color = WatchColors.TextSecondary,
          fontSize = 9.sp,
          modifier = Modifier.padding(top = 2.dp),
        )

        (1..7).toList().chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            pair.forEach { dow ->
              val selected = snapshot.isTempSwapped && snapshot.effectiveDayOfWeek == dow
              val shape = RoundedCornerShape(10.dp)
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(shape)
                  .background(if (selected) amber.horizontalBrush(0.9f) else WatchColors.PillBgBrush)
                  .border(0.7.dp, Color.White.copy(alpha = if (selected) 0.3f else 0.12f), shape)
                  .clickable {
                    onSelectDay(dow)
                    onBack()
                  }
                  .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "按${WatchTimeUtils.dayOfWeekShort(dow)}上",
                  color = if (selected) theme.onBrandFill else WatchColors.TextPrimary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            if (pair.size == 1) {
              Box(modifier = Modifier.weight(1f))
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
