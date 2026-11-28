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
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.WatchColors
import kotlin.math.min
import kotlin.math.roundToInt

private const val DESIGN_BASE_WIDTH_DP = 224f

@Composable
fun WatchViewportContainer(
  config: DisplayScaleConfig,
  onSelectPreset: (SimulatorPreset) -> Unit,
  onReturnToPhoneUi: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val theme = LocalWatchTheme.current

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(theme.outerBackdrop),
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
      val maxAvailH = hostHeightPx * 0.66f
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
      val brand = theme.brandPaletteSpec

      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // 顶部预览条 + 一键返回手机大屏版按钮
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "手表预览 · ${effectivePreset.displayName}",
              color = theme.textPrimary.copy(alpha = 0.92f),
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "${theme.name} · 缩放 ${(config.uiScale * 100).roundToInt()}% · 边距 ${config.safePaddingDp}dp",
              color = theme.textSecondary,
              fontSize = 11.sp,
            )
          }
          if (onReturnToPhoneUi != null) {
            val btnShape = RoundedCornerShape(12.dp)
            Box(
              modifier = Modifier
                .clip(btnShape)
                .background(theme.pillBgBrush)
                .border(0.8.dp, theme.cardBorderHigh, btnShape)
                .clickable(onClick = onReturnToPhoneUi)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
              Text(
                text = "返回手机版",
                color = theme.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        // 金属表壳框
        Box(
          modifier = Modifier
            .shadow(26.dp, bezelShape)
            .clip(bezelShape)
            .background(
              Brush.linearGradient(listOf(theme.bezelTop, theme.bezelMid, theme.bezelBottom)),
            )
            .border(
              width = 1.5.dp,
              brush = Brush.linearGradient(
                listOf(theme.bezelBorderHigh, Color(0x10FFFFFF), theme.bezelBorderLow),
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
              .background(theme.bgTop)
              .border(0.8.dp, theme.cardBorderHigh, watchShape),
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

        // 底部仿真尺寸切换条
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
                .background(if (selected) brand.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
                .border(
                  width = 0.85.dp,
                  color = if (selected) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                  shape = shape,
                )
                .clickable { onSelectPreset(preset) }
                .padding(horizontal = 9.dp, vertical = 6.dp),
            ) {
              Text(
                text = preset.shortLabel,
                color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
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
