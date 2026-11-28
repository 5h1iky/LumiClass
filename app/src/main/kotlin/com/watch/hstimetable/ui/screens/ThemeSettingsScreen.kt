package com.watch.hstimetable.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.LayoutMode
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.ThemeTemplateRegistry
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchThemeSpec

@Composable
fun ThemeSettingsScreen(
  config: DisplayScaleConfig,
  onSelectTheme: (String) -> Unit,
  onSelectLayoutMode: (LayoutMode) -> Unit,
  onBack: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val currentTheme = LocalWatchTheme.current

  GestureSubScreenContainer(
    title = "主题模板与形态",
    accentPaletteKey = "brand",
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
        Text(
          text = "视觉皮肤模板（手表/手机同步生效）",
          color = WatchColors.TextSecondary,
          fontSize = 9.sp,
          fontWeight = FontWeight.SemiBold,
        )

        ThemeTemplateRegistry.all.forEach { spec ->
          val selected = config.themeTemplateId == spec.id
          ThemePreviewCard(
            spec = spec,
            selected = selected,
            onClick = { onSelectTheme(spec.id) },
          )
        }

        // 设备形态模式切换
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = "界面形态模式",
              color = WatchColors.TextPrimary,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "自动模式：手机进大屏 UI，手表进 372×430 界面",
              color = WatchColors.TextSecondary,
              fontSize = 8.5.sp,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              LayoutMode.entries.forEach { mode ->
                val sel = config.layoutMode == mode
                val shape = RoundedCornerShape(9.dp)
                val brand = currentTheme.brandPaletteSpec
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (sel) brand.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
                    .border(0.7.dp, Color.White.copy(alpha = if (sel) 0.35f else 0.12f), shape)
                    .clickable { onSelectLayoutMode(mode) }
                    .padding(vertical = 5.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = mode.shortLabel,
                    color = if (sel) currentTheme.onBrandFill else WatchColors.TextSecondary,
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

@Composable
fun ThemePreviewCard(
  spec: WatchThemeSpec,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isLargeCard: Boolean = false,
) {
  val shape = RoundedCornerShape(if (isLargeCard) 16.dp else 13.dp)
  val borderBrush = if (selected) {
    if (spec.isMonochrome) {
      Brush.linearGradient(listOf(Color.White, Color(0xFF999999), Color.White))
    } else {
      spec.brandPaletteSpec.subtleBorderBrush(0.90f)
    }
  } else {
    Brush.linearGradient(listOf(Color(0x28FFFFFF), Color(0x0CFFFFFF)))
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .background(Brush.verticalGradient(listOf(spec.bgTop, spec.cardTop, spec.bgBottom)))
      .border(width = if (selected) 1.4.dp else 0.75.dp, brush = borderBrush, shape = shape)
      .clickable(onClick = onClick)
      .padding(
        horizontal = if (isLargeCard) 14.dp else 9.dp,
        vertical = if (isLargeCard) 12.dp else 8.dp,
      ),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(if (isLargeCard) 10.dp else 6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = spec.name,
            color = spec.textPrimary,
            fontSize = if (isLargeCard) 15.5.sp else 11.5.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = spec.subtitle,
            color = spec.textSecondary,
            fontSize = if (isLargeCard) 12.sp else 8.5.sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
          )
        }
        if (selected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "已选中",
            tint = if (spec.isMonochrome) Color.White else spec.brandPaletteSpec.endColor,
            modifier = Modifier.size(if (isLargeCard) 20.dp else 16.dp),
          )
        }
      }

      // 正方圆角宝石课程块预览（告别扁长条，手表与手机均保持 1:1 精致比例）
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val tileSize = if (isLargeCard) {
          ((maxWidth - 36.dp) / 5f).coerceIn(38.dp, 50.dp)
        } else {
          ((maxWidth - 20.dp) / 5f).coerceIn(20.dp, 34.dp)
        }
        val tileRadius = (tileSize * 0.28f).coerceIn(6.dp, 13.dp)
        val tileFont = when {
          tileSize >= 42.dp -> 16.sp
          tileSize >= 32.dp -> 13.sp
          tileSize >= 24.dp -> 10.5.sp
          else -> 8.5.sp
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf("coral" to "语", "mist_blue" to "数", "amber" to "英", "iris" to "物", "jade" to "化").forEach { (k, ch) ->
            val p = spec.paletteFor(k)
            val tileShape = RoundedCornerShape(tileRadius)
            Box(
              modifier = Modifier
                .size(tileSize)
                .clip(tileShape)
                .background(p.diagonalBrush(0.96f))
                .border(0.75.dp, Color.White.copy(alpha = if (spec.isMonochrome) 0.42f else 0.28f), tileShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = ch,
                color = Color.White,
                fontSize = tileFont,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }
      }

      // 迷你进度条预览
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(if (isLargeCard) 5.dp else 3.5.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.14f)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(0.65f)
            .height(if (isLargeCard) 5.dp else 3.5.dp)
            .clip(CircleShape)
            .background(spec.brandPaletteSpec.horizontalBrush()),
        )
      }
    }
  }
}
