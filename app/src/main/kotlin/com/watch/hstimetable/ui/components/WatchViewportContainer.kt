package com.watch.hstimetable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.SimulatorPreset
import com.watch.hstimetable.ui.theme.SubjectPalettes
import com.watch.hstimetable.ui.theme.WatchColors
import kotlin.math.min
import kotlin.math.roundToInt

private const val DESIGN_BASE_WIDTH_DP = 224f

@Composable
fun WatchViewportContainer(
  config: DisplayScaleConfig,
  onSelectPreset: (SimulatorPreset) -> Unit,
  content: @Composable () -> Unit,
) {
  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF060608)),
  ) {
    val hostDensity = LocalDensity.current
    val hostWidthPx = with(hostDensity) { maxWidth.toPx() }
    val hostHeightPx = with(hostDensity) { maxHeight.toPx() }
    val hostShortPx = min(hostWidthPx, hostHeightPx)

    val effectivePreset = when (config.simulatorPreset) {
      SimulatorPreset.AUTO -> {
        if (hostShortPx <= 640f) SimulatorPreset.FULLSCREEN else SimulatorPreset.WATCH_372x430
      }
      else -> config.simulatorPreset
    }

    val isSimulated = effectivePreset != SimulatorPreset.FULLSCREEN && hostShortPx > 640f
    val roundVisual = config.isRoundWatch || effectivePreset.isRound

    if (!isSimulated) {
      val baseDensity = (hostShortPx / DESIGN_BASE_WIDTH_DP).coerceAtLeast(1.0f)
      val scaledDensity = Density(
        density = baseDensity * config.uiScale.coerceIn(0.70f, 1.40f),
        fontScale = config.fontScale.coerceIn(0.80f, 1.30f),
      )
      val extraRoundPad = if (roundVisual) 10.dp else 0.dp
      val safePad = config.safePaddingDp.coerceIn(0, 20).dp

      CompositionLocalProvider(LocalDensity provides scaledDensity) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .then(if (roundVisual) Modifier.clip(CircleShape) else Modifier)
            .padding(
              start = safePad,
              end = safePad,
              top = safePad + extraRoundPad,
              bottom = safePad + extraRoundPad,
            ),
        ) {
          content()
        }
      }
    } else {
      val targetW = effectivePreset.widthPx.toFloat().coerceAtLeast(320f)
      val targetH = effectivePreset.heightPx.toFloat().coerceAtLeast(320f)
      val maxAvailW = hostWidthPx * 0.84f
      val maxAvailH = hostHeightPx * 0.68f
      val fitScale = min(maxAvailW / targetW, maxAvailH / targetH).coerceIn(0.8f, 2.5f)
      val boxWidthPx = targetW * fitScale
      val boxHeightPx = targetH * fitScale

      val boxWidthDp = with(hostDensity) { boxWidthPx.toDp() }
      val boxHeightDp = with(hostDensity) { boxHeightPx.toDp() }

      val baseDensity = (min(boxWidthPx, boxHeightPx) / DESIGN_BASE_WIDTH_DP).coerceAtLeast(1.0f)
      val scaledDensity = Density(
        density = baseDensity * config.uiScale.coerceIn(0.70f, 1.40f),
        fontScale = config.fontScale.coerceIn(0.80f, 1.30f),
      )
      val watchShape = if (roundVisual) CircleShape else RoundedCornerShape(30.dp)
      val bezelShape = if (roundVisual) CircleShape else RoundedCornerShape(36.dp)
      val safePad = config.safePaddingDp.coerceIn(0, 20).dp
      val extraRoundPad = if (roundVisual) 10.dp else 0.dp
      val brand = SubjectPalettes.brandDefault

      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // 顶部仿真提示条（暖珍珠白与暖灰，无冷蓝）
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "手表实机预览 · ${effectivePreset.displayName}",
            color = WatchColors.TextPrimary.copy(alpha = 0.90f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "缩放 ${(config.uiScale * 100).roundToInt()}% · 字号 ${(config.fontScale * 100).roundToInt()}% · 安全边距 ${config.safePaddingDp}dp",
            color = WatchColors.TextSecondary,
            fontSize = 11.sp,
          )
        }

        // 暖钛金拉丝表壳框
        Box(
          modifier = Modifier
            .shadow(26.dp, bezelShape)
            .clip(bezelShape)
            .background(
              Brush.linearGradient(
                colors = listOf(Color(0xFF332E2D), Color(0xFF171518), Color(0xFF282325)),
              ),
            )
            .border(
              width = 1.5.dp,
              brush = Brush.linearGradient(
                colors = listOf(Color(0x45FFF1E0), Color(0x12FFFFFF), Color(0x2EF2B888)),
              ),
              shape = bezelShape,
            )
            .padding(10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(width = boxWidthDp, height = boxHeightDp)
              .clip(watchShape)
              .background(WatchColors.ObsidianTop)
              .border(0.8.dp, Color(0x28FFF6EC), watchShape),
          ) {
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(
                    start = safePad,
                    end = safePad,
                    top = safePad + extraRoundPad,
                    bottom = safePad + extraRoundPad,
                  ),
              ) {
                content()
              }
            }
          }
        }

        // 底部仿真表盘切换条（落霞多色流光选中态）
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
          listOf(
            SimulatorPreset.WATCH_372x430,
            SimulatorPreset.WATCH_320x380,
            SimulatorPreset.WATCH_410x502,
            SimulatorPreset.ROUND_466x466,
            SimulatorPreset.FULLSCREEN,
          ).forEach { preset ->
            val selected = effectivePreset == preset
            val shape = RoundedCornerShape(12.dp)
            Box(
              modifier = Modifier
                .clip(shape)
                .background(
                  if (selected) brand.horizontalBrush(0.95f) else WatchColors.PillBgBrush,
                )
                .border(
                  width = 0.85.dp,
                  color = if (selected) Color(0x55FFF0E0) else Color.White.copy(alpha = 0.12f),
                  shape = shape,
                )
                .clickable { onSelectPreset(preset) }
                .padding(horizontal = 9.dp, vertical = 6.dp),
            ) {
              Text(
                text = preset.shortLabel,
                color = if (selected) Color.White else WatchColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }
      }
    }
  }
}
