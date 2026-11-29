package com.watch.hstimetable.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * 可扩展主题模板协议：
 * 后续新增任何风格模板（如浅色纸感、复古点阵、护眼抹茶等），
 * 只需实现一份 WatchThemeSpec 并注册到 ThemeTemplateRegistry.all，
 * 手表版、手机版与新手引导页即自动全面继承，无需修改业务代码。
 */
data class WatchThemeSpec(
  val id: String,
  val name: String,
  val subtitle: String,
  val isMonochrome: Boolean,
  val useAuroraGlow: Boolean,
  val useBadgeGlowHalo: Boolean,
  val bgTop: Color,
  val bgMid: Color,
  val bgBottom: Color,
  val outerBackdrop: Color,
  val cardTop: Color,
  val cardBottom: Color,
  val cardBorderHigh: Color,
  val cardBorderLow: Color,
  val pillTop: Color,
  val pillBottom: Color,
  val inputBg: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val accentText: Color,
  val onBrandFill: Color,
  val onSubjectFill: Color,
  val scrollbarColor: Color,
  val bezelTop: Color,
  val bezelMid: Color,
  val bezelBottom: Color,
  val bezelBorderHigh: Color,
  val bezelBorderLow: Color,
  val navBarBg: Color,
  val paletteResolver: (String?) -> SubjectPalette,
  val brandPaletteSpec: SubjectPalette,
) {
  fun paletteFor(key: String?): SubjectPalette = paletteResolver(key)

  val pillBgBrush: Brush by lazy {
    Brush.linearGradient(listOf(pillTop, pillBottom))
  }

  val glassCardBrush: Brush by lazy {
    Brush.linearGradient(
      colors = listOf(cardTop, cardBottom),
      start = Offset.Zero,
      end = Offset(260f, 260f),
    )
  }

  val glassBorderBrush: Brush by lazy {
    Brush.linearGradient(listOf(cardBorderHigh, cardBorderLow))
  }
}

object ThemeTemplateRegistry {

  private val monoBrand = SubjectPalette(
    key = "brand",
    displayName = "纯白焦点",
    startColor = Color(0xFFFFFFFF),
    midColor = Color(0xFFEAEAEA),
    endColor = Color(0xFFD0D0D0),
    softTextColor = Color(0xFFFFFFFF),
  )

  private val monoCoreHigh = SubjectPalette(
    key = "mono_core",
    displayName = "银白主科",
    startColor = Color(0xFF424242),
    midColor = Color(0xFF303030),
    endColor = Color(0xFF222222),
    softTextColor = Color(0xFFF2F2F2),
  )

  private val monoScienceMid = SubjectPalette(
    key = "mono_sci",
    displayName = "深炭理科",
    startColor = Color(0xFF2D2D2D),
    midColor = Color(0xFF202020),
    endColor = Color(0xFF161616),
    softTextColor = Color(0xFFDCDCDC),
  )

  private val monoHumanity = SubjectPalette(
    key = "mono_hum",
    displayName = "中灰人文",
    startColor = Color(0xFF363636),
    midColor = Color(0xFF262626),
    endColor = Color(0xFF1A1A1A),
    softTextColor = Color(0xFFE4E4E4),
  )

  private val monoExam = SubjectPalette(
    key = "mono_exam",
    displayName = "反白高亮",
    startColor = Color(0xFF5A5A5A),
    midColor = Color(0xFF444444),
    endColor = Color(0xFF2F2F2F),
    softTextColor = Color(0xFFFFFFFF),
  )

  private val monoMuted = SubjectPalette(
    key = "mono_muted",
    displayName = "沉静暗灰",
    startColor = Color(0xFF1B1B1B),
    midColor = Color(0xFF141414),
    endColor = Color(0xFF0E0E0E),
    softTextColor = Color(0xFFA8A8A8),
  )

  val auroraGlow = WatchThemeSpec(
    id = "aurora",
    name = "流光极光",
    subtitle = "暖炭曜石 · 全色轮多色渐变辉光",
    isMonochrome = false,
    useAuroraGlow = true,
    useBadgeGlowHalo = true,
    bgTop = Color(0xFF0B0A0E),
    bgMid = Color(0xFF121016),
    bgBottom = Color(0xFF08070A),
    outerBackdrop = Color(0xFF060608),
    cardTop = Color(0xFF1D1B22),
    cardBottom = Color(0xFF131117),
    cardBorderHigh = Color(0x30FFF6EC),
    cardBorderLow = Color(0x0AFFFFFF),
    pillTop = Color(0xFF26232B),
    pillBottom = Color(0xFF19171E),
    inputBg = Color(0xFF110F15),
    textPrimary = Color(0xFFF6F3EE),
    textSecondary = Color(0xFFA69E99),
    textMuted = Color(0xFF706965),
    accentText = Color(0xFFF6BE88),
    onBrandFill = Color.White,
    onSubjectFill = Color.White,
    scrollbarColor = Color(0xFFE5CEC0).copy(alpha = 0.52f),
    bezelTop = Color(0xFF332E2D),
    bezelMid = Color(0xFF171518),
    bezelBottom = Color(0xFF282325),
    bezelBorderHigh = Color(0x45FFF1E0),
    bezelBorderLow = Color(0x2EF2B888),
    navBarBg = Color(0xFF15131A),
    paletteResolver = { key -> SubjectPalettes.of(key) },
    brandPaletteSpec = SubjectPalettes.brandDefault,
  )

  val minimalMono = WatchThemeSpec(
    id = "mono",
    name = "极简黑白灰",
    subtitle = "纯黑 OLED · 五阶灰度极简",
    isMonochrome = true,
    useAuroraGlow = false,
    useBadgeGlowHalo = false,
    bgTop = Color(0xFF000000),
    bgMid = Color(0xFF050505),
    bgBottom = Color(0xFF000000),
    outerBackdrop = Color(0xFF000000),
    cardTop = Color(0xFF141414),
    cardBottom = Color(0xFF0D0D0D),
    cardBorderHigh = Color(0x38FFFFFF),
    cardBorderLow = Color(0x10FFFFFF),
    pillTop = Color(0xFF1E1E1E),
    pillBottom = Color(0xFF141414),
    inputBg = Color(0xFF0B0B0B),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA3A3A3),
    textMuted = Color(0xFF666666),
    accentText = Color(0xFFEAEAEA),
    onBrandFill = Color(0xFF0A0A0A),
    onSubjectFill = Color(0xFFFFFFFF),
    scrollbarColor = Color(0xFFBDBDBD).copy(alpha = 0.45f),
    bezelTop = Color(0xFF262626),
    bezelMid = Color(0xFF0F0F0F),
    bezelBottom = Color(0xFF1C1C1C),
    bezelBorderHigh = Color(0x42FFFFFF),
    bezelBorderLow = Color(0x18FFFFFF),
    navBarBg = Color(0xFF0D0D0D),
    paletteResolver = { key ->
      when (key) {
        null, "brand" -> monoBrand
        "coral", "mist_blue", "amber" -> monoCoreHigh
        "gold", "terracotta" -> monoExam
        "iris", "jade", "sage", "cyan_indigo" -> monoScienceMid
        "rose", "bronze", "mountain", "lilac" -> monoHumanity
        "slate" -> monoMuted
        else -> monoScienceMid
      }
    },
    brandPaletteSpec = monoBrand,
  )

  /** 模板注册表：未来新增模板直接追加在此列表中即可全端自动可见 */
  val all: List<WatchThemeSpec> = listOf(
    auroraGlow,
    minimalMono,
  )

  val default: WatchThemeSpec = auroraGlow

  fun byId(id: String?): WatchThemeSpec = all.firstOrNull { it.id == id } ?: default
}

val LocalWatchTheme = staticCompositionLocalOf<WatchThemeSpec> { ThemeTemplateRegistry.default }
