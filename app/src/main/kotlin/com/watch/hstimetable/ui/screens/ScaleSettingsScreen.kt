package com.watch.hstimetable.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.SimulatorPreset
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.GradientSubjectBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.LuminousProgressBar
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchStepperRow
import com.watch.hstimetable.ui.theme.WatchTogglePill
import kotlin.math.roundToInt

@Composable
fun ScaleSettingsScreen(
  config: DisplayScaleConfig,
  onUpdateConfig: ((DisplayScaleConfig) -> DisplayScaleConfig) -> Unit,
  onResetDefault: () -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val primary = theme.brandPaletteSpec
  val iris = theme.paletteFor("iris")
  val uiPct = (config.uiScale * 100).roundToInt()
  val fontPct = (config.fontScale * 100).roundToInt()

  GestureSubScreenContainer(
    title = "界面缩放适配",
    accentPaletteKey = "brand",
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
        // 实时缩放预览卡
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 13.dp,
          accentPalette = primary,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                GradientSubjectBadge("语", primary, size = 22.dp, fontSize = 10.sp)
                Column {
                  Text(
                    text = "语文 · 实时预览",
                    color = WatchColors.TextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                  )
                  Text(
                    text = "本班 · 剩余 14:32",
                    color = primary.softTextColor,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                  )
                }
              }
              Text(
                text = "$uiPct%",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
              )
            }
            LuminousProgressBar(
              progress = 0.68f,
              palette = primary,
              height = 4.5.dp,
            )
          }
        }

        // 快捷倍率档位
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf("紧凑 85%" to 0.85f, "标准 100%" to 1.00f, "舒适 115%" to 1.15f).forEach { (label, v) ->
            val selected = (config.uiScale - v).let { kotlin.math.abs(it) < 0.02f }
            val shape = RoundedCornerShape(9.dp)
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(shape)
                .background(if (selected) primary.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
                .border(0.65.dp, Color.White.copy(alpha = if (selected) 0.34f else 0.12f), shape)
                .clickable { onUpdateConfig { it.copy(uiScale = v) } }
                .padding(vertical = 5.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = label,
                color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        // 1. 全局控件缩放
        WatchStepperRow(
          title = "全局控件缩放",
          subtitle = "卡片/按钮/字号同步等比缩放",
          valueText = "$uiPct%",
          accentPalette = primary,
          onDecrement = {
            onUpdateConfig { it.copy(uiScale = ((it.uiScale * 100).roundToInt() - 5) / 100f) }
          },
          onIncrement = {
            onUpdateConfig { it.copy(uiScale = ((it.uiScale * 100).roundToInt() + 5) / 100f) }
          },
        )

        // 2. 字号独立微调
        WatchStepperRow(
          title = "文字大小微调",
          subtitle = "不改卡片尺寸仅调文字",
          valueText = "$fontPct%",
          accentPalette = iris,
          onDecrement = {
            onUpdateConfig { it.copy(fontScale = ((it.fontScale * 100).roundToInt() - 5) / 100f) }
          },
          onIncrement = {
            onUpdateConfig { it.copy(fontScale = ((it.fontScale * 100).roundToInt() + 5) / 100f) }
          },
        )

        // 3. 四角安全内边距
        WatchStepperRow(
          title = "四角安全边距",
          subtitle = "防大圆角表盘裁切边缘",
          valueText = "${config.safePaddingDp}dp",
          accentPalette = theme.paletteFor("jade"),
          onDecrement = {
            onUpdateConfig { it.copy(safePaddingDp = (it.safePaddingDp - 2).coerceAtLeast(0)) }
          },
          onIncrement = {
            onUpdateConfig { it.copy(safePaddingDp = (it.safePaddingDp + 2).coerceAtMost(20)) }
          },
        )

        // 4. 圆形表盘模式
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "圆形表盘安全留白",
                color = WatchColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "圆表上下自动内收防裁切",
                color = WatchColors.TextSecondary,
                fontSize = 8.5.sp,
              )
            }
            WatchTogglePill(
              checked = config.isRoundWatch,
              onCheckedChange = { checked -> onUpdateConfig { it.copy(isRoundWatch = checked) } },
            )
          }
        }

        // 5. 画布尺寸预设（方便手机端调试其他手表分辨率）
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = "画布尺寸模式（手机端预览可用）",
              color = WatchColors.TextPrimary,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
            )
            val presets = SimulatorPreset.entries
            presets.chunked(3).forEach { rowPresets ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                rowPresets.forEach { preset ->
                  val sel = config.simulatorPreset == preset
                  val shape = RoundedCornerShape(8.dp)
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(shape)
                      .background(if (sel) primary.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
                      .border(0.6.dp, Color.White.copy(alpha = if (sel) 0.25f else 0.1f), shape)
                      .clickable { onUpdateConfig { it.copy(simulatorPreset = preset) } }
                      .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = preset.shortLabel,
                      color = if (sel) theme.onBrandFill else WatchColors.TextSecondary,
                      fontSize = 8.5.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        }

        // 恢复默认 + 防锁死说明
        val resetPalette = theme.paletteFor("coral")
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (theme.isMonochrome) theme.pillBgBrush else resetPalette.subtleCardFill())
            .border(
              0.7.dp,
              if (theme.isMonochrome) theme.glassBorderBrush else resetPalette.subtleBorderBrush(),
              RoundedCornerShape(11.dp),
            )
            .clickable(onClick = onResetDefault)
            .padding(vertical = 7.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "恢复 100% 默认缩放（主顶栏长按 2.5 秒亦可重置）",
            color = resetPalette.softTextColor,
            fontSize = 9.sp,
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
