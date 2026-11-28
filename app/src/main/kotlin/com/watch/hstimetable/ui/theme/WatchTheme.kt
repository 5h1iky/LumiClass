package com.watch.hstimetable.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object WatchColors {
  // 暖炭曜石暗底（完全中性偏暖，零冷蓝偏色）
  val ObsidianTop = Color(0xFF0B0A0E)
  val ObsidianMid = Color(0xFF121016)
  val ObsidianBottom = Color(0xFF08070A)

  val GlassTop = Color(0xFF1D1B22)
  val GlassBottom = Color(0xFF131117)
  val GlassBorderHigh = Color(0x30FFF6EC)
  val GlassBorderLow = Color(0x0AFFFFFF)

  val InputBg = Color(0xFF110F15)
  val AccentText = Color(0xFFF6BE88)

  val TextPrimary = Color(0xFFF6F3EE)
  val TextSecondary = Color(0xFFA69E99)
  val TextMuted = Color(0xFF706965)

  val PillBgBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF26232B), Color(0xFF19171E)),
  )
  val GlassCardBrush = Brush.linearGradient(
    colors = listOf(GlassTop, GlassBottom),
    start = Offset.Zero,
    end = Offset(260f, 260f),
  )
  val GlassBorderBrush = Brush.linearGradient(
    colors = listOf(GlassBorderHigh, GlassBorderLow),
  )
}

private val WatchDarkColorScheme = darkColorScheme(
  primary = Color(0xFFEC6E4C),
  secondary = Color(0xFF2DA7BD),
  background = WatchColors.ObsidianTop,
  surface = WatchColors.GlassTop,
  onBackground = WatchColors.TextPrimary,
  onSurface = WatchColors.TextPrimary,
)

@Composable
fun WatchTimetableTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = WatchDarkColorScheme,
    content = content,
  )
}

/**
 * 多色极光辉光背景：
 * 在暖炭曜石暗底上叠加左上 startColor、右上/中右 endColor、左下 midColor 三重柔和径向辉光云，
 * 让背景随当前科目流淌出真实的跨色相呼吸光晕。
 */
@Composable
fun AuroraWatchBackground(
  accentPaletteKey: String,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = SubjectPalettes.of(accentPaletteKey)
  val animStart by animateColorAsState(palette.startColor, tween(700), label = "auroraStart")
  val animMid by animateColorAsState(palette.midColor, tween(700), label = "auroraMid")
  val animEnd by animateColorAsState(palette.endColor, tween(700), label = "auroraEnd")

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            WatchColors.ObsidianTop,
            WatchColors.ObsidianMid,
            WatchColors.ObsidianBottom,
          ),
        ),
      ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      // 左上角第一主色辉光云
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            animStart.copy(alpha = 0.30f),
            animStart.copy(alpha = 0.10f),
            Color.Transparent,
          ),
          center = Offset(w * 0.16f, h * 0.10f),
          radius = w * 0.82f,
        ),
        center = Offset(w * 0.16f, h * 0.10f),
        radius = w * 0.82f,
      )
      // 右上/中右第二异色辉光云
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            animEnd.copy(alpha = 0.26f),
            animEnd.copy(alpha = 0.08f),
            Color.Transparent,
          ),
          center = Offset(w * 0.90f, h * 0.28f),
          radius = w * 0.78f,
        ),
        center = Offset(w * 0.90f, h * 0.28f),
        radius = w * 0.78f,
      )
      // 左下角柔光反衬雾
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            animMid.copy(alpha = 0.15f),
            animMid.copy(alpha = 0.04f),
            Color.Transparent,
          ),
          center = Offset(w * 0.22f, h * 0.90f),
          radius = w * 0.72f,
        ),
        center = Offset(w * 0.22f, h * 0.90f),
        radius = w * 0.72f,
      )
    }
    content()
  }
}

/**
 * 熏黑流光玻璃卡片：
 * 传入 accentPalette 时在左上角与右下角对射双色内辉光，配 3 色流光边缘高光描边；
 * 常规态则呈现中性暖炭毛玻璃与珍珠微光细边。
 */
@Composable
fun TexturedGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 14.dp,
  accentPalette: SubjectPalette? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val borderWidth = if (accentPalette != null) 1.05.dp else 0.75.dp
  val borderBrush = accentPalette?.subtleBorderBrush(0.75f) ?: WatchColors.GlassBorderBrush
  val clickableMod = if (onClick != null) {
    Modifier.clickable(
      interactionSource = remember { MutableInteractionSource() },
      indication = null,
      onClick = onClick,
    )
  } else Modifier

  val glowModifier = if (accentPalette != null) {
    Modifier.drawBehind {
      val w = size.width
      val h = size.height
      // 左上角第一色相柔光漫射
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            accentPalette.startColor.copy(alpha = 0.30f),
            accentPalette.midColor.copy(alpha = 0.10f),
            Color.Transparent,
          ),
          center = Offset(w * 0.08f, h * 0.08f),
          radius = w * 0.85f,
        ),
        center = Offset(w * 0.08f, h * 0.08f),
        radius = w * 0.85f,
      )
      // 右下角第二色相辉光漫射
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            accentPalette.endColor.copy(alpha = 0.26f),
            accentPalette.midColor.copy(alpha = 0.08f),
            Color.Transparent,
          ),
          center = Offset(w * 0.94f, h * 0.92f),
          radius = w * 0.80f,
        ),
        center = Offset(w * 0.94f, h * 0.92f),
        radius = w * 0.80f,
      )
    }
  } else {
    Modifier.background(WatchColors.GlassCardBrush)
  }

  Box(
    modifier = modifier
      .clip(shape)
      .background(WatchColors.GlassBottom)
      .then(glowModifier)
      .border(width = borderWidth, brush = borderBrush, shape = shape)
      .then(clickableMod),
    content = content,
  )
}

/**
 * 发光宝石科目徽章：
 * 外层微弱双色辉光晕 + 三段跨色相斜向渐变 + 左上角镜面柔白高光点 + 清晰阴影文字。
 */
@Composable
fun GradientSubjectBadge(
  shortName: String,
  palette: SubjectPalette,
  size: Dp = 24.dp,
  fontSize: TextUnit = 11.sp,
  cornerRadius: Dp = 8.dp,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = Modifier
      .size(size)
      .drawBehind {
        // 徽章外溢柔光
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              palette.startColor.copy(alpha = 0.36f),
              palette.endColor.copy(alpha = 0.14f),
              Color.Transparent,
            ),
            center = center,
            radius = this.size.maxDimension * 0.82f,
          ),
          center = center,
          radius = this.size.maxDimension * 0.82f,
        )
      }
      .clip(shape)
      .background(palette.diagonalBrush(alpha = 0.96f))
      .drawBehind {
        // 左上镜面柔光高光，增强立体玻璃感
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(this.size.width * 0.22f, this.size.height * 0.18f),
            radius = this.size.maxDimension * 0.65f,
          ),
          center = Offset(this.size.width * 0.22f, this.size.height * 0.18f),
          radius = this.size.maxDimension * 0.65f,
        )
      }
      .border(0.75.dp, Color.White.copy(alpha = 0.32f), shape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = shortName,
      style = TextStyle(
        color = Color.White,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        shadow = Shadow(
          color = Color(0x66000000),
          offset = Offset(0f, 1.2f),
          blurRadius = 3f,
        ),
      ),
      maxLines = 1,
      overflow = TextOverflow.Clip,
    )
  }
}

/**
 * 系统矢量图标流光徽章：用于设置项、功能入口，带柔光外晕、三段跨色相渐变与镜面高光。
 */
@Composable
fun GradientIconBadge(
  icon: ImageVector,
  contentDescription: String?,
  palette: SubjectPalette,
  size: Dp = 25.dp,
  iconSize: Dp = 14.dp,
  cornerRadius: Dp = 8.dp,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = Modifier
      .size(size)
      .drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              palette.startColor.copy(alpha = 0.36f),
              palette.endColor.copy(alpha = 0.14f),
              Color.Transparent,
            ),
            center = center,
            radius = this.size.maxDimension * 0.84f,
          ),
          center = center,
          radius = this.size.maxDimension * 0.84f,
        )
      }
      .clip(shape)
      .background(palette.diagonalBrush(alpha = 0.96f))
      .drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(this.size.width * 0.22f, this.size.height * 0.18f),
            radius = this.size.maxDimension * 0.65f,
          ),
          center = Offset(this.size.width * 0.22f, this.size.height * 0.18f),
          radius = this.size.maxDimension * 0.65f,
        )
      }
      .border(0.75.dp, Color.White.copy(alpha = 0.32f), shape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = Color.White,
      modifier = Modifier.size(iconSize),
    )
  }
}

/**
 * 发光跨色相流光进度条：底部自带辉光晕染 + 核心三色流光条 + 末端光珠。
 */
@Composable
fun LuminousProgressBar(
  progress: Float,
  palette: SubjectPalette,
  modifier: Modifier = Modifier,
  height: Dp = 5.dp,
) {
  val clamped = progress.coerceIn(0.04f, 1f)
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(height + 4.dp),
  ) {
    val barH = height.toPx()
    val yTop = (size.height - barH) / 2f
    val fillW = size.width * clamped
    val radius = CornerRadius(barH / 2f, barH / 2f)

    // 轨道底槽
    drawRoundRect(
      color = Color.White.copy(alpha = 0.10f),
      topLeft = Offset(0f, yTop),
      size = Size(size.width, barH),
      cornerRadius = radius,
    )

    // 底层辉光外溢
    drawRoundRect(
      brush = Brush.horizontalGradient(
        colors = listOf(
          palette.startColor.copy(alpha = 0.42f),
          palette.midColor.copy(alpha = 0.38f),
          palette.endColor.copy(alpha = 0.46f),
        ),
        startX = 0f,
        endX = fillW.coerceAtLeast(1f),
      ),
      topLeft = Offset(0f, yTop - 1.8.dp.toPx()),
      size = Size(fillW, barH + 3.6.dp.toPx()),
      cornerRadius = CornerRadius(barH, barH),
    )

    // 核心三色流光进度
    drawRoundRect(
      brush = Brush.horizontalGradient(
        colors = listOf(palette.startColor, palette.midColor, palette.endColor),
        startX = 0f,
        endX = fillW.coerceAtLeast(1f),
      ),
      topLeft = Offset(0f, yTop),
      size = Size(fillW, barH),
      cornerRadius = radius,
    )

    // 末端高亮珍珠光点
    drawCircle(
      color = Color.White.copy(alpha = 0.88f),
      radius = (barH * 0.36f).coerceAtLeast(1.5f),
      center = Offset((fillW - barH * 0.45f).coerceAtLeast(barH * 0.4f), size.height / 2f),
    )
  }
}

@Composable
fun WatchStepperRow(
  title: String,
  valueText: String,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  subtitle: String? = null,
  accentPalette: SubjectPalette = SubjectPalettes.brandDefault,
) {
  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 12.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
        Text(
          text = title,
          color = WatchColors.TextPrimary,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            color = WatchColors.TextSecondary,
            fontSize = 8.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        StepperButton(text = "−", onClick = onDecrement)
        Text(
          text = valueText,
          color = accentPalette.softTextColor,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        StepperButton(text = "+", onClick = onIncrement, accentPalette = accentPalette)
      }
    }
  }
}

@Composable
fun StepperButton(
  text: String,
  onClick: () -> Unit,
  accentPalette: SubjectPalette? = null,
) {
  val shape = RoundedCornerShape(8.dp)
  val bg = accentPalette?.diagonalBrush(0.90f) ?: WatchColors.PillBgBrush
  Box(
    modifier = Modifier
      .size(width = 24.dp, height = 22.dp)
      .clip(shape)
      .background(bg)
      .border(
        0.75.dp,
        if (accentPalette != null) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
        shape,
      )
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = Color.White,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
fun WatchTogglePill(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  palette: SubjectPalette = SubjectPalettes.of("jade"),
) {
  val trackShape = CircleShape
  val trackBrush = if (checked) palette.horizontalBrush(0.95f) else Brush.horizontalGradient(
    listOf(Color(0xFF2D2A33), Color(0xFF211E26)),
  )
  Box(
    modifier = Modifier
      .size(width = 36.dp, height = 20.dp)
      .clip(trackShape)
      .background(trackBrush)
      .border(0.75.dp, Color.White.copy(alpha = if (checked) 0.34f else 0.14f), trackShape)
      .clickable { onCheckedChange(!checked) }
      .padding(2.dp),
  ) {
    Box(
      modifier = Modifier
        .size(16.dp)
        .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
        .clip(CircleShape)
        .background(Color(0xFFFFFBF7)),
    )
  }
}

@Composable
fun WatchSlimScrollbar(
  scrollState: ScrollState,
  modifier: Modifier = Modifier,
) {
  if (scrollState.maxValue <= 0) return
  Canvas(
    modifier = modifier
      .width(3.dp)
      .fillMaxHeight()
      .padding(vertical = 4.dp),
  ) {
    val total = size.height
    val maxVal = scrollState.maxValue.toFloat()
    val viewportFraction = (total / (total + maxVal)).coerceIn(0.18f, 0.75f)
    val thumbHeight = total * viewportFraction
    val progress = (scrollState.value.toFloat() / maxVal).coerceIn(0f, 1f)
    val thumbTop = (total - thumbHeight) * progress
    drawRoundRect(
      color = Color.White.copy(alpha = 0.07f),
      topLeft = Offset.Zero,
      size = Size(size.width, total),
      cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
      color = Color(0xFFE5CEC0).copy(alpha = 0.52f),
      topLeft = Offset(0f, thumbTop),
      size = Size(size.width, thumbHeight),
      cornerRadius = CornerRadius(4f, 4f),
    )
  }
}

@Composable
fun WatchSlimLazyScrollbar(
  listState: LazyListState,
  modifier: Modifier = Modifier,
) {
  val layoutInfo = listState.layoutInfo
  val totalItems = layoutInfo.totalItemsCount
  val visibleItems = layoutInfo.visibleItemsInfo.size
  if (totalItems <= 0 || visibleItems >= totalItems) return
  Canvas(
    modifier = modifier
      .width(3.dp)
      .fillMaxHeight()
      .padding(vertical = 4.dp),
  ) {
    val total = size.height
    val thumbHeight = (total * (visibleItems.toFloat() / totalItems.toFloat())).coerceAtLeast(18f)
    val maxFirst = (totalItems - visibleItems).coerceAtLeast(1)
    val progress = (listState.firstVisibleItemIndex.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
    val thumbTop = (total - thumbHeight) * progress
    drawRoundRect(
      color = Color.White.copy(alpha = 0.07f),
      topLeft = Offset.Zero,
      size = Size(size.width, total),
      cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
      color = Color(0xFFE5CEC0).copy(alpha = 0.52f),
      topLeft = Offset(0f, thumbTop),
      size = Size(size.width, thumbHeight),
      cornerRadius = CornerRadius(4f, 4f),
    )
  }
}
