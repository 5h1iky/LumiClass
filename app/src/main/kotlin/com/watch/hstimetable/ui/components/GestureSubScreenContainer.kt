package com.watch.hstimetable.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.ui.theme.AuroraWatchBackground
import com.watch.hstimetable.ui.theme.WatchColors
import kotlinx.coroutines.launch

/**
 * 无物理返回键手表专用二级页容器：
 * 1. 左上角常驻大尺寸高对比度 `‹ 返回` 胶囊按钮；
 * 2. 支持页面任意位置向右滑动跟手返回（不影响内部纵向滚动）；
 * 3. 兼容系统 BackHandler。
 */
@Composable
fun GestureSubScreenContainer(
  title: String,
  accentPaletteKey: String = "coral",
  onBack: () -> Unit,
  rightAction: (@Composable RowScope.() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  var dismissed by remember { mutableStateOf(false) }
  val triggerBackOnce: () -> Unit = {
    if (!dismissed) {
      dismissed = true
      onBack()
    }
  }
  BackHandler(onBack = triggerBackOnce)

  val density = LocalDensity.current
  val triggerThresholdPx = with(density) { 54.dp.toPx() }
  val offsetX = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()

  AuroraWatchBackground(
    accentPaletteKey = accentPaletteKey,
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(onBack) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          if (dismissed) return@awaitEachGesture
          var totalDx = 0f
          val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
            if (over > 0f) {
              change.consume()
              totalDx = over
            }
          }
          if (dragStart != null && totalDx > 0f && !dismissed) {
            scope.launch { offsetX.snapTo(totalDx) }
            val completed = horizontalDrag(dragStart.id) { change ->
              if (dismissed) return@horizontalDrag
              val dx = change.positionChange().x
              if (dx != 0f) {
                change.consume()
                val next = (offsetX.value + dx).coerceAtLeast(0f)
                scope.launch { offsetX.snapTo(next) }
              }
            }
            if (completed && offsetX.value >= triggerThresholdPx) {
              triggerBackOnce()
            } else if (!dismissed) {
              scope.launch { offsetX.animateTo(0f, tween(160)) }
            }
          }
        }
      }
      .graphicsLayer {
        translationX = offsetX.value
        val progress = (offsetX.value / 400f).coerceIn(0f, 0.45f)
        alpha = 1f - progress
      },
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // 顶部导航条
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // 大热区 ‹ 返回 胶囊
        val backShape = RoundedCornerShape(12.dp)
        Box(
          modifier = Modifier
            .widthIn(min = 50.dp)
            .height(27.dp)
            .clip(backShape)
            .background(WatchColors.PillBgBrush)
            .border(0.8.dp, WatchColors.GlassBorderHigh, backShape)
            .clickable(onClick = triggerBackOnce)
            .padding(horizontal = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ArrowBackIosNew,
              contentDescription = "返回",
              tint = WatchColors.TextPrimary,
              modifier = Modifier.size(10.dp),
            )
            Text(
              text = "返回",
              color = WatchColors.TextPrimary,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }

        Text(
          text = title,
          color = WatchColors.TextPrimary,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 4.dp),
        )

        if (rightAction != null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = rightAction,
          )
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        content = content,
      )
    }
  }
}
