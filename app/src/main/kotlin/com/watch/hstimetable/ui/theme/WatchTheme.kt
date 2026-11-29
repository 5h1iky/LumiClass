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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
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

/**
 * 动态代理当前主题的颜色令牌（自动随 LocalWatchTheme 切换「流光极光」或「极简黑白灰」）
 */
object WatchColors {
  val ObsidianTop: Color
    @Composable get() = LocalWatchTheme.current.bgTop
  val ObsidianMid: Color
    @Composable get() = LocalWatchTheme.current.bgMid
  val ObsidianBottom: Color
    @Composable get() = LocalWatchTheme.current.bgBottom

  val GlassTop: Color
    @Composable get() = LocalWatchTheme.current.cardTop
  val GlassBottom: Color
    @Composable get() = LocalWatchTheme.current.cardBottom
  val GlassBorderHigh: Color
    @Composable get() = LocalWatchTheme.current.cardBorderHigh
  val GlassBorderLow: Color
    @Composable get() = LocalWatchTheme.current.cardBorderLow

  val InputBg: Color
    @Composable get() = LocalWatchTheme.current.inputBg
  val AccentText: Color
    @Composable get() = LocalWatchTheme.current.accentText

  val TextPrimary: Color
    @Composable get() = LocalWatchTheme.current.textPrimary
  val TextSecondary: Color
    @Composable get() = LocalWatchTheme.current.textSecondary
  val TextMuted: Color
    @Composable get() = LocalWatchTheme.current.textMuted

  val PillBgBrush: Brush
    @Composable get() = LocalWatchTheme.current.pillBgBrush
  val GlassCardBrush: Brush
    @Composable get() = LocalWatchTheme.current.glassCardBrush
  val GlassBorderBrush: Brush
    @Composable get() = LocalWatchTheme.current.glassBorderBrush
}

@Composable
fun WatchTimetableTheme(
  templateId: String = "aurora",
  content: @Composable () -> Unit,
) {
  val spec = remember(templateId) { ThemeTemplateRegistry.byId(templateId) }
  val colorScheme = remember(spec.id) {
    darkColorScheme(
      primary = spec.brandPaletteSpec.midColor,
      secondary = spec.accentText,
      background = spec.bgTop,
      surface = spec.cardTop,
      onBackground = spec.textPrimary,
      onSurface = spec.textPrimary,
    )
  }

  CompositionLocalProvider(LocalWatchTheme provides spec) {
    MaterialTheme(
      colorScheme = colorScheme,
      content = content,
    )
  }
}

/**
 * 主题自适应背景：
 * - 流光极光模式：在暖炭底上叠加三层跨色相极光柔光云；
 * - 极简黑白灰模式：纯净 OLED 黑底（零杂色光晕，极致省电与克制）。
 */
@Composable
fun AuroraWatchBackground(
  accentPaletteKey: String,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val theme = LocalWatchTheme.current
  val palette = theme.paletteFor(accentPaletteKey)
  val animStart by animateColorAsState(palette.startColor, tween(650), label = "auroraStart")
  val animMid by animateColorAsState(palette.midColor, tween(650), label = "auroraMid")
  val animEnd by animateColorAsState(palette.endColor, tween(650), label = "auroraEnd")

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(theme.bgTop, theme.bgMid, theme.bgBottom),
        ),
      ),
  ) {
    if (theme.useAuroraGlow) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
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
    }
    content()
  }
}

/**
 * 主题自适应玻璃卡片：
 * - 流光极光模式：熏黑玻璃 + 对角双色内辉光 + 三色折射描边；
 * - 极简黑白灰模式：纯炭黑阶梯卡片，强调态呈现冷峻亮白高对比度细边，一眼锁焦。
 */
@Composable
fun TexturedGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 14.dp,
  accentPalette: SubjectPalette? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val theme = LocalWatchTheme.current
  val resolvedAccent = accentPalette?.let {
    if (theme.isMonochrome) theme.paletteFor(it.key) else it
  }
  val shape = RoundedCornerShape(cornerRadius)
  val borderWidth = if (resolvedAccent != null) 1.05.dp else 0.75.dp
  val borderBrush = when {
    resolvedAccent == null -> theme.glassBorderBrush
    theme.isMonochrome -> Brush.linearGradient(
      colors = listOf(Color(0xD9FFFFFF), Color(0x55FFFFFF), Color(0x99FFFFFF)),
    )
    else -> resolvedAccent.subtleBorderBrush(0.75f)
  }
  val clickableMod = if (onClick != null) {
    Modifier.clickable(
      interactionSource = remember { MutableInteractionSource() },
      indication = ripple(color = Color.White.copy(alpha = 0.20f)),
      onClick = onClick,
    )
  } else Modifier

  val fillMod = when {
    resolvedAccent != null && theme.useAuroraGlow -> Modifier.drawBehind {
      val w = size.width
      val h = size.height
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            resolvedAccent.startColor.copy(alpha = 0.30f),
            resolvedAccent.midColor.copy(alpha = 0.10f),
            Color.Transparent,
          ),
          center = Offset(w * 0.08f, h * 0.08f),
          radius = w * 0.85f,
        ),
        center = Offset(w * 0.08f, h * 0.08f),
        radius = w * 0.85f,
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            resolvedAccent.endColor.copy(alpha = 0.26f),
            resolvedAccent.midColor.copy(alpha = 0.08f),
            Color.Transparent,
          ),
          center = Offset(w * 0.94f, h * 0.92f),
          radius = w * 0.80f,
        ),
        center = Offset(w * 0.94f, h * 0.92f),
        radius = w * 0.80f,
      )
    }
    resolvedAccent != null && theme.isMonochrome -> Modifier.background(
      Brush.linearGradient(listOf(Color(0xFF1B1B1B), Color(0xFF0E0E0E))),
    )
    else -> Modifier.background(theme.glassCardBrush)
  }

  Box(
    modifier = modifier
      .clip(shape)
      .background(theme.cardBottom)
      .then(fillMod)
      .border(width = borderWidth, brush = borderBrush, shape = shape)
      .then(clickableMod),
    content = content,
  )
}

@Composable
fun GradientSubjectBadge(
  shortName: String,
  palette: SubjectPalette,
  size: Dp = 24.dp,
  fontSize: TextUnit = 11.sp,
  cornerRadius: Dp = 8.dp,
) {
  val theme = LocalWatchTheme.current
  val effective = if (theme.isMonochrome) theme.paletteFor(palette.key) else palette
  val shape = RoundedCornerShape(cornerRadius)
  val haloMod = if (theme.useBadgeGlowHalo) {
    Modifier.drawBehind {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            effective.startColor.copy(alpha = 0.36f),
            effective.endColor.copy(alpha = 0.14f),
            Color.Transparent,
          ),
          center = center,
          radius = this.size.maxDimension * 0.82f,
        ),
        center = center,
        radius = this.size.maxDimension * 0.82f,
      )
    }
  } else Modifier

  Box(
    modifier = Modifier
      .size(size)
      .then(haloMod)
      .clip(shape)
      .background(effective.diagonalBrush(alpha = 0.96f))
      .then(
        if (!theme.isMonochrome) {
          Modifier.drawBehind {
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
        } else Modifier,
      )
      .border(
        width = 0.75.dp,
        color = Color.White.copy(alpha = if (theme.isMonochrome) 0.42f else 0.32f),
        shape = shape,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = shortName,
      style = TextStyle(
        color = if (effective.key == "brand" && theme.isMonochrome) theme.onBrandFill else theme.onSubjectFill,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        shadow = if (theme.isMonochrome) null else Shadow(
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

@Composable
fun GradientIconBadge(
  icon: ImageVector,
  contentDescription: String?,
  palette: SubjectPalette,
  size: Dp = 25.dp,
  iconSize: Dp = 14.dp,
  cornerRadius: Dp = 8.dp,
) {
  val theme = LocalWatchTheme.current
  val effective = if (theme.isMonochrome) theme.paletteFor(palette.key) else palette
  val isBrandMono = theme.isMonochrome && effective.key == "brand"
  val shape = RoundedCornerShape(cornerRadius)
  val haloMod = if (theme.useBadgeGlowHalo) {
    Modifier.drawBehind {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            effective.startColor.copy(alpha = 0.36f),
            effective.endColor.copy(alpha = 0.14f),
            Color.Transparent,
          ),
          center = center,
          radius = this.size.maxDimension * 0.84f,
        ),
        center = center,
        radius = this.size.maxDimension * 0.84f,
      )
    }
  } else Modifier

  Box(
    modifier = Modifier
      .size(size)
      .then(haloMod)
      .clip(shape)
      .background(effective.diagonalBrush(alpha = 0.96f))
      .then(
        if (!theme.isMonochrome) {
          Modifier.drawBehind {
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
        } else Modifier,
      )
      .border(0.75.dp, Color.White.copy(alpha = if (theme.isMonochrome) 0.42f else 0.32f), shape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (isBrandMono) theme.onBrandFill else Color.White,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
fun LuminousProgressBar(
  progress: Float,
  palette: SubjectPalette,
  modifier: Modifier = Modifier,
  height: Dp = 5.dp,
) {
  val theme = LocalWatchTheme.current
  val effective = if (theme.isMonochrome) theme.brandPaletteSpec else palette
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

    drawRoundRect(
      color = Color.White.copy(alpha = if (theme.isMonochrome) 0.16f else 0.10f),
      topLeft = Offset(0f, yTop),
      size = Size(size.width, barH),
      cornerRadius = radius,
    )

    if (theme.useAuroraGlow) {
      drawRoundRect(
        brush = Brush.horizontalGradient(
          colors = listOf(
            effective.startColor.copy(alpha = 0.42f),
            effective.midColor.copy(alpha = 0.38f),
            effective.endColor.copy(alpha = 0.46f),
          ),
          startX = 0f,
          endX = fillW.coerceAtLeast(1f),
        ),
        topLeft = Offset(0f, yTop - 1.8.dp.toPx()),
        size = Size(fillW, barH + 3.6.dp.toPx()),
        cornerRadius = CornerRadius(barH, barH),
      )
    }

    drawRoundRect(
      brush = Brush.horizontalGradient(
        colors = listOf(effective.startColor, effective.midColor, effective.endColor),
        startX = 0f,
        endX = fillW.coerceAtLeast(1f),
      ),
      topLeft = Offset(0f, yTop),
      size = Size(fillW, barH),
      cornerRadius = radius,
    )

    if (!theme.isMonochrome) {
      drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = (barH * 0.36f).coerceAtLeast(1.5f),
        center = Offset((fillW - barH * 0.45f).coerceAtLeast(barH * 0.4f), size.height / 2f),
      )
    }
  }
}

@Composable
fun WatchStepperRow(
  title: String,
  valueText: String,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  subtitle: String? = null,
  accentPalette: SubjectPalette = LocalWatchTheme.current.brandPaletteSpec,
) {
  val theme = LocalWatchTheme.current
  val effective = if (theme.isMonochrome) theme.brandPaletteSpec else accentPalette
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
          color = effective.softTextColor,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        StepperButton(text = "+", onClick = onIncrement, accentPalette = effective)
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
  val theme = LocalWatchTheme.current
  val effective = accentPalette?.let { if (theme.isMonochrome) theme.brandPaletteSpec else it }
  val shape = RoundedCornerShape(8.dp)
  val bg = effective?.diagonalBrush(0.95f) ?: theme.pillBgBrush
  val textColor = if (effective != null && theme.isMonochrome) theme.onBrandFill else Color.White
  Box(
    modifier = Modifier
      .size(width = 24.dp, height = 22.dp)
      .clip(shape)
      .background(bg)
      .border(
        0.75.dp,
        if (effective != null) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.16f),
        shape,
      )
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = textColor,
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
  large: Boolean = false,
) {
  val theme = LocalWatchTheme.current
  val effective = if (theme.isMonochrome) theme.brandPaletteSpec else palette
  val trackShape = CircleShape
  val trackBrush = if (checked) effective.horizontalBrush(0.96f) else Brush.horizontalGradient(
    listOf(theme.pillTop, theme.pillBottom),
  )
  val thumbColor = if (checked && theme.isMonochrome) Color(0xFF0A0A0A) else Color(0xFFFFFBF7)
  val trackW = if (large) 46.dp else 36.dp
  val trackH = if (large) 26.dp else 20.dp
  val thumbSize = if (large) 20.dp else 16.dp
  val pad = if (large) 3.dp else 2.dp
  Box(
    modifier = Modifier
      .size(width = trackW, height = trackH)
      .clip(trackShape)
      .background(trackBrush)
      .border(0.75.dp, Color.White.copy(alpha = if (checked) 0.40f else 0.16f), trackShape)
      .clickable { onCheckedChange(!checked) }
      .padding(pad),
  ) {
    Box(
      modifier = Modifier
        .size(thumbSize)
        .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
        .clip(CircleShape)
        .background(thumbColor),
    )
  }
}

@Composable
fun WatchSlimScrollbar(
  scrollState: ScrollState,
  modifier: Modifier = Modifier,
) {
  if (scrollState.maxValue <= 0) return
  val thumbColor = LocalWatchTheme.current.scrollbarColor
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
      color = thumbColor,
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
  val canScroll by remember(listState) {
    derivedStateOf {
      val info = listState.layoutInfo
      info.totalItemsCount > 0 && info.visibleItemsInfo.size < info.totalItemsCount
    }
  }
  if (!canScroll) return
  val thumbColor = LocalWatchTheme.current.scrollbarColor
  Canvas(
    modifier = modifier
      .width(3.dp)
      .fillMaxHeight()
      .padding(vertical = 4.dp),
  ) {
    val layoutInfo = listState.layoutInfo
    val totalItems = layoutInfo.totalItemsCount
    val visibleItems = layoutInfo.visibleItemsInfo.size
    if (totalItems <= 0 || visibleItems >= totalItems) return@Canvas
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
      color = thumbColor,
      topLeft = Offset(0f, thumbTop),
      size = Size(size.width, thumbHeight),
      cornerRadius = CornerRadius(4f, 4f),
    )
  }
}
