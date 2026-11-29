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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.domain.PeriodScheduleHelper
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.DaySection
import com.watch.hstimetable.model.PeriodSlot
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchTogglePill

@Composable
fun PeriodScheduleScreen(
  state: TimetableState,
  onUpdatePeriod: (periodId: Int, startMinute: Int, endMinute: Int, cascade: Boolean) -> Unit,
  onAddPeriod: (DaySection) -> Unit,
  onRemovePeriod: (Int) -> Unit,
  onApplyPreset: (List<PeriodSlot>, String) -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val jade = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor("jade")
  val dangerPalette = theme.paletteFor("coral")
  var cascadeFollowing by remember { mutableStateOf(true) }
  var editingPeriodId by remember { mutableIntStateOf(state.periods.firstOrNull()?.id ?: -1) }

  val sortedPeriods = remember(state.periods) { state.periods.sortedBy { it.startMinute } }

  GestureSubScreenContainer(
    title = "作息时间管理",
    accentPaletteKey = "jade",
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
        // 一键模板与自动顺延开关
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "改时间自动顺延后续节次",
                color = WatchColors.TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
              )
              WatchTogglePill(
                checked = cascadeFollowing,
                onCheckedChange = { cascadeFollowing = it },
                palette = jade,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              PresetBtn(
                label = "住校 12 节",
                modifier = Modifier.weight(1f),
                onClick = { onApplyPreset(DefaultHighSchoolPresets.standard12Periods(), "住校12节作息") },
              )
              PresetBtn(
                label = "走读 9 节",
                modifier = Modifier.weight(1f),
                onClick = { onApplyPreset(DefaultHighSchoolPresets.daySchool9Periods(), "走读9节作息") },
              )
            }
          }
        }

        // 各节次列表（点击展开免打字步进器）
        sortedPeriods.forEach { slot ->
          val expanded = editingPeriodId == slot.id
          TexturedGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 11.dp,
            accentPalette = if (expanded) jade else null,
            onClick = { editingPeriodId = if (expanded) -1 else slot.id },
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = PeriodScheduleHelper.formatSlotTitle(slot),
                  color = WatchColors.TextPrimary,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${WatchTimeUtils.formatMinuteOfDay(slot.startMinute)} - ${WatchTimeUtils.formatMinuteOfDay(slot.endMinute)}",
                  color = if (expanded) jade.softTextColor else WatchColors.TextSecondary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              if (expanded) {
                TimeStepLine(
                  label = "开始",
                  value = WatchTimeUtils.formatMinuteOfDay(slot.startMinute),
                  onDelta = { d ->
                    onUpdatePeriod(slot.id, slot.startMinute + d, slot.endMinute + d, cascadeFollowing)
                  },
                )
                TimeStepLine(
                  label = "结束",
                  value = WatchTimeUtils.formatMinuteOfDay(slot.endMinute),
                  onDelta = { d ->
                    onUpdatePeriod(slot.id, slot.startMinute, slot.endMinute + d, cascadeFollowing)
                  },
                )
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (theme.isMonochrome) theme.pillBgBrush else dangerPalette.subtleCardFill())
                    .border(
                      0.6.dp,
                      if (theme.isMonochrome) theme.glassBorderBrush else dangerPalette.subtleBorderBrush(),
                      RoundedCornerShape(8.dp),
                    )
                    .clickable { onRemovePeriod(slot.id) }
                    .padding(vertical = 4.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "删除此节次",
                    color = dangerPalette.softTextColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // 新增节次快捷条
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "新增节次",
              color = WatchColors.TextSecondary,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              DaySection.entries.forEach { sec ->
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (theme.isMonochrome) theme.pillBgBrush else jade.subtleCardFill())
                    .border(
                      0.6.dp,
                      if (theme.isMonochrome) theme.glassBorderBrush else jade.subtleBorderBrush(),
                      RoundedCornerShape(8.dp),
                    )
                    .clickable { onAddPeriod(sec) }
                    .padding(vertical = 5.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "+${sec.displayName.take(2)}",
                    color = jade.softTextColor,
                    fontSize = 8.5.sp,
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
private fun PresetBtn(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val shape = RoundedCornerShape(8.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(WatchColors.PillBgBrush)
      .border(0.6.dp, Color.White.copy(alpha = 0.14f), shape)
      .clickable(onClick = onClick)
      .padding(vertical = 5.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = WatchColors.TextPrimary,
      fontSize = 9.sp,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun TimeStepLine(
  label: String,
  value: String,
  onDelta: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = "$label $value",
      color = WatchColors.TextSecondary,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.Medium,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
      listOf("-5" to -5, "-1" to -1, "+1" to 1, "+5" to 5).forEach { (text, delta) ->
        val shape = RoundedCornerShape(7.dp)
        Box(
          modifier = Modifier
            .clip(shape)
            .background(WatchColors.PillBgBrush)
            .border(0.5.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable { onDelta(delta) }
            .padding(horizontal = 6.dp, vertical = 3.5.dp),
        ) {
          Text(
            text = text,
            color = WatchColors.TextPrimary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
