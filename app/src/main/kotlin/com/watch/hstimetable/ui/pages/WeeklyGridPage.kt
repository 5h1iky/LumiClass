package com.watch.hstimetable.ui.pages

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.domain.LivePhase
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimLazyScrollbar

@Composable
fun WeeklyGridPage(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  onEditCell: (dayOfWeek: Int, periodId: Int) -> Unit,
) {
  var previewEvenWeek by remember(snapshot.isEvenWeek, state.enableOddEvenWeek) {
    mutableStateOf(state.enableOddEvenWeek && snapshot.isEvenWeek)
  }
  val effectiveEven = state.enableOddEvenWeek && previewEvenWeek
  val days = (1..state.weekDaysCount.coerceIn(5, 7)).toList()
  val sortedPeriods = remember(state.periods) { state.periods.sortedBy { it.startMinute } }
  val ongoingPeriodId = (snapshot.phase as? LivePhase.InClass)?.current?.period?.id
  val listState = rememberLazyListState()
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 3.dp),
  ) {
    // 顶部控制栏：关闭单双周时自动隐藏单/双周胶囊，释放纵向空间给课表
    if (state.enableOddEvenWeek) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          WeekModeChip(
            label = "单周",
            selected = !previewEvenWeek,
            onClick = { previewEvenWeek = false },
          )
          WeekModeChip(
            label = "双周",
            selected = previewEvenWeek,
            onClick = { previewEvenWeek = true },
          )
        }
        Text(
          text = "点格改课",
          color = WatchColors.TextMuted,
          fontSize = 8.5.sp,
        )
      }
    }

    // 星期表头
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(end = 5.dp, top = 2.dp, bottom = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Box(
        modifier = Modifier.width(20.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "节",
          color = WatchColors.TextMuted,
          fontSize = 8.sp,
        )
      }
      days.forEach { dow ->
        val isToday = dow == snapshot.effectiveDayOfWeek
        val shape = RoundedCornerShape(6.dp)
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(shape)
            .background(
              if (isToday) brand.horizontalBrush(0.96f) else WatchColors.PillBgBrush,
            )
            .border(
              width = 0.6.dp,
              color = if (isToday) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
              shape = shape,
            )
            .padding(vertical = 2.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = WatchTimeUtils.dayOfWeekSingleChar(dow),
            color = if (isToday) theme.onBrandFill else WatchColors.TextSecondary,
            fontSize = 9.sp,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
          )
        }
      }
    }

    // 网格内容（支持多色流光与极简黑白灰双模板）
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .padding(end = 5.dp),
        contentPadding = PaddingValues(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        items(sortedPeriods, key = { it.id }) { period ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Box(
              modifier = Modifier.width(20.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = period.shortTag,
                color = if (period.id == ongoingPeriodId) brand.softTextColor else WatchColors.TextSecondary,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
              )
            }

            days.forEach { dow ->
              val cell = state.schedule[dow]?.get(period.id)
              val subId = state.activeSubjectIdFor(cell, effectiveEven)
              val subject = state.subjectById(subId)
              val isOngoingCell = (dow == snapshot.effectiveDayOfWeek && period.id == ongoingPeriodId)
              val cellShape = RoundedCornerShape(7.dp)

              if (subject != null && cell != null) {
                val palette = theme.paletteFor(subject.paletteKey)
                val invertMonoOngoing = theme.isMonochrome && isOngoingCell
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .clip(cellShape)
                    .background(
                      if (invertMonoOngoing) {
                        Brush.linearGradient(listOf(Color.White, Color(0xFFE6E6E6)))
                      } else {
                        palette.diagonalBrush(alpha = 0.95f)
                      },
                    )
                    .then(
                      if (!theme.isMonochrome) {
                        Modifier.drawBehind {
                          drawCircle(
                            brush = Brush.radialGradient(
                              colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                              center = Offset(size.width * 0.22f, size.height * 0.16f),
                              radius = size.maxDimension * 0.72f,
                            ),
                            center = Offset(size.width * 0.22f, size.height * 0.16f),
                            radius = size.maxDimension * 0.72f,
                          )
                        }
                      } else Modifier,
                    )
                    .border(
                      width = if (isOngoingCell) 1.4.dp else 0.65.dp,
                      brush = if (isOngoingCell) {
                        Brush.linearGradient(listOf(Color.White, Color(0xFFE5E5E5)))
                      } else {
                        Brush.linearGradient(
                          listOf(
                            Color.White.copy(alpha = if (theme.isMonochrome) 0.34f else 0.36f),
                            Color.White.copy(alpha = 0.08f),
                          ),
                        )
                      },
                      shape = cellShape,
                    )
                    .clickable { onEditCell(dow, period.id) },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = subject.shortName,
                    style = TextStyle(
                      color = if (invertMonoOngoing) Color(0xFF0A0A0A) else Color.White,
                      fontSize = if (days.size >= 7) 9.sp else 10.sp,
                      fontWeight = FontWeight.ExtraBold,
                      shadow = if (theme.isMonochrome) null else Shadow(
                        color = Color(0x66000000),
                        offset = Offset(0f, 1f),
                        blurRadius = 3f,
                      ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                  )
                  if (state.enableOddEvenWeek && cell.splitOddEven) {
                    Box(
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(
                          if (invertMonoOngoing) Color.Black else Color.White.copy(alpha = 0.92f),
                        ),
                    )
                  }
                }
              } else {
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .clip(cellShape)
                    .background(Color.White.copy(alpha = 0.03f))
                    .border(
                      width = if (isOngoingCell) 1.1.dp else 0.45.dp,
                      color = if (isOngoingCell) brand.softTextColor else Color.White.copy(alpha = 0.08f),
                      shape = cellShape,
                    )
                    .clickable { onEditCell(dow, period.id) },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "·",
                    color = WatchColors.TextMuted,
                    fontSize = 10.sp,
                  )
                }
              }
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
private fun WeekModeChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val shape = RoundedCornerShape(9.dp)
  val palette = theme.brandPaletteSpec
  Box(
    modifier = Modifier
      .clip(shape)
      .background(if (selected) palette.horizontalBrush(0.96f) else WatchColors.PillBgBrush)
      .border(0.65.dp, Color.White.copy(alpha = if (selected) 0.40f else 0.14f), shape)
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 3.dp),
  ) {
    Text(
      text = label,
      color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}
