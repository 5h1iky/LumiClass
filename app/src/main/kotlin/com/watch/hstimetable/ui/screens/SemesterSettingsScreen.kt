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
import com.watch.hstimetable.ui.theme.SubjectPalettes
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchStepperRow

@Composable
fun SemesterSettingsScreen(
  weekDaysCount: Int,
  snapshot: LiveDashboardSnapshot,
  onSetWeekNumber: (Int) -> Unit,
  onSetWeekDaysCount: (Int) -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val iris = SubjectPalettes.of("iris")

  GestureSubScreenContainer(
    title = "学期周次与星期制",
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
        WatchStepperRow(
          title = "当前学期周次",
          subtitle = "当前为${if (snapshot.isEvenWeek) "双周" else "单周"}，调整后自动推算下周",
          valueText = "第${snapshot.weekNumber}周",
          accentPalette = iris,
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
              text = "影响「全周总览」显示的列数与周末翻页范围",
              color = WatchColors.TextSecondary,
              fontSize = 8.5.sp,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              listOf(5 to "5天制\n周一~五", 6 to "6天制\n含周六", 7 to "7天制\n含周日").forEach { (days, label) ->
                val sel = weekDaysCount == days
                val shape = RoundedCornerShape(10.dp)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (sel) iris.horizontalBrush(0.88f) else WatchColors.PillBgBrush)
                    .border(0.7.dp, Color.White.copy(alpha = if (sel) 0.28f else 0.12f), shape)
                    .clickable { onSetWeekDaysCount(days) }
                    .padding(vertical = 6.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = label,
                    color = if (sel) Color.White else WatchColors.TextSecondary,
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
