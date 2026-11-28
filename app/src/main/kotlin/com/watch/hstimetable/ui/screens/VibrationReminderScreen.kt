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
import com.watch.hstimetable.model.ReminderConfig
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchTogglePill

@Composable
fun VibrationReminderScreen(
  config: ReminderConfig,
  onUpdate: (ReminderConfig) -> Unit,
  onTestVibration: () -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val sage = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor("sage")

  GestureSubScreenContainer(
    title = "静音轻震提醒",
    accentPaletteKey = "sage",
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
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 12.dp,
          accentPalette = if (config.enabled) sage else null,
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
                text = "课前轻震提醒（绝对无声）",
                color = WatchColors.TextPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "仅马达轻震提醒走班，绝不发声响铃",
                color = WatchColors.TextSecondary,
                fontSize = 8.5.sp,
              )
            }
            WatchTogglePill(
              checked = config.enabled,
              onCheckedChange = { onUpdate(config.copy(enabled = it)) },
              palette = sage,
            )
          }
        }

        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = "提前提醒时间",
              color = WatchColors.TextPrimary,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf(1, 2, 3, 5).forEach { min ->
                val sel = config.leadMinutes == min
                val shape = RoundedCornerShape(8.dp)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (sel) sage.horizontalBrush(0.88f) else WatchColors.PillBgBrush)
                    .border(0.6.dp, Color.White.copy(alpha = if (sel) 0.28f else 0.1f), shape)
                    .clickable { onUpdate(config.copy(leadMinutes = min)) }
                    .padding(vertical = 5.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "${min}分",
                    color = if (sel) theme.onBrandFill else WatchColors.TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "双脉冲轻震",
                color = WatchColors.TextPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "开启后轻震两下，关闭为单下",
                color = WatchColors.TextSecondary,
                fontSize = 8.5.sp,
              )
            }
            WatchTogglePill(
              checked = config.doublePulse,
              onCheckedChange = { onUpdate(config.copy(doublePulse = it)) },
              palette = sage,
            )
          }
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(sage.horizontalBrush(0.85f))
            .border(0.7.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(11.dp))
            .clickable(onClick = onTestVibration)
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "立即测试轻震手感",
            color = theme.onBrandFill,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      WatchSlimScrollbar(
        scrollState = scrollState,
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}
