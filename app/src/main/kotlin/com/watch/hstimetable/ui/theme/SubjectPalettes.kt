package com.watch.hstimetable.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class SubjectPalette(
  val key: String,
  val displayName: String,
  val startColor: Color,
  val midColor: Color,
  val endColor: Color,
  val softTextColor: Color,
) {
  private val diagonalFull: Brush by lazy {
    Brush.linearGradient(
      colors = listOf(startColor, midColor, endColor),
      start = Offset(0f, 0f),
      end = Offset(150f, 150f),
    )
  }

  private val horizontalFull: Brush by lazy {
    Brush.horizontalGradient(colors = listOf(startColor, midColor, endColor))
  }

  private val cachedSubtleCardFill: Brush by lazy {
    Brush.linearGradient(
      colors = listOf(
        startColor.copy(alpha = 0.24f),
        midColor.copy(alpha = 0.10f),
        endColor.copy(alpha = 0.20f),
      ),
      start = Offset(0f, 0f),
      end = Offset(260f, 220f),
    )
  }

  private val cachedSubtleBorder: Brush by lazy {
    Brush.linearGradient(
      colors = listOf(
        startColor.copy(alpha = 0.72f),
        midColor.copy(alpha = 0.72f * 0.52f),
        endColor.copy(alpha = 0.72f * 0.90f),
      ),
      start = Offset(0f, 0f),
      end = Offset(240f, 200f),
    )
  }

  /** 跨色相三段斜向流光渐变（非单一明暗变化） */
  fun diagonalBrush(alpha: Float = 1f): Brush = if (alpha >= 0.99f) {
    diagonalFull
  } else {
    Brush.linearGradient(
      colors = listOf(
        startColor.copy(alpha = alpha),
        midColor.copy(alpha = alpha),
        endColor.copy(alpha = alpha),
      ),
      start = Offset(0f, 0f),
      end = Offset(150f, 150f),
    )
  }

  /** 跨色相三段横向流光渐变 */
  fun horizontalBrush(alpha: Float = 1f): Brush = if (alpha >= 0.99f) {
    horizontalFull
  } else {
    Brush.horizontalGradient(
      colors = listOf(
        startColor.copy(alpha = alpha),
        midColor.copy(alpha = alpha),
        endColor.copy(alpha = alpha),
      ),
    )
  }

  /** 熏黑玻璃底上的柔和双色内晕 */
  fun subtleCardFill(): Brush = cachedSubtleCardFill

  /** 边缘彩色折射辉光描边 */
  fun subtleBorderBrush(highAlpha: Float = 0.72f): Brush = if (highAlpha == 0.72f) {
    cachedSubtleBorder
  } else {
    Brush.linearGradient(
      colors = listOf(
        startColor.copy(alpha = highAlpha),
        midColor.copy(alpha = highAlpha * 0.52f),
        endColor.copy(alpha = highAlpha * 0.90f),
      ),
      start = Offset(0f, 0f),
      end = Offset(240f, 200f),
    )
  }
}

object SubjectPalettes {
  /** 应用默认品牌主辉光（落霞绯红→珊瑚橙→暖杏金），独立于各学科色板 */
  val brandDefault: SubjectPalette = SubjectPalette(
    key = "brand",
    displayName = "落霞流光",
    startColor = Color(0xFFE04570),
    midColor = Color(0xFFEC764E),
    endColor = Color(0xFFF2B252),
    softTextColor = Color(0xFFFFD6BA),
  )

  /**
   * 全色轮高辨识度 14 组跨色相流光色板：
   * 语文(绯玫粉紫) / 英语(琉璃金柠) / 体育(炽橙砖红) / 周测(曜石紫金) 彼此色相完全错开，绝不撞色。
   */
  val all: List<SubjectPalette> = listOf(
    // 语文：鲜明玫瑰绯红 → 玫粉 → 暮紫（偏冷艳玫瑰红，不偏橙黄）
    SubjectPalette("coral", "绯玫流霞", Color(0xFFE12D58), Color(0xFFD4358A), Color(0xFF943FD4), Color(0xFFFFBBD6)),
    // 数学：海青 → 极光松石 → 薄荷青（通透湖青，非冷闷 AI 蓝）
    SubjectPalette("mist_blue", "极光湖青", Color(0xFF2874B8), Color(0xFF1A9EB8), Color(0xFF22C4A5), Color(0xFFB4F4E8)),
    // 英语：琉璃亮金 → 琥珀柠黄 → 青柠微光（纯粹金黄系，与红/橙一眼区分）
    SubjectPalette("amber", "琉璃柠金", Color(0xFFD9A116), Color(0xFFC4B622), Color(0xFF6FB536), Color(0xFFFFF0A8)),
    // 物理：电光星云紫 → 紫罗兰 → 冰川靛青
    SubjectPalette("iris", "星云电紫", Color(0xFF8338EC), Color(0xFF614CE8), Color(0xFF3585D4), Color(0xFFD8C6FF)),
    // 化学：深孔雀绿 → 蓝绿松石 → 晴空冰青
    SubjectPalette("jade", "孔雀碧青", Color(0xFF0B8A6E), Color(0xFF15A69E), Color(0xFF2BC2D9), Color(0xFFB3F7EA)),
    // 生物：青柠嫩叶 → 森系翠绿 → 浅潭碧绿
    SubjectPalette("sage", "森系青翠", Color(0xFF6BBF30), Color(0xFF24A65B), Color(0xFF168E75), Color(0xFFC9F7B5)),
    // 政治：勃艮第酒红 → 梅子紫红 → 暗玫瑰
    SubjectPalette("rose", "勃艮梅红", Color(0xFF9E1F47), Color(0xFFB52B75), Color(0xFFD94898), Color(0xFFFFBDD9)),
    // 历史：古木深棕 → 赤陶褐 → 暖沙古金
    SubjectPalette("bronze", "古木赤陶", Color(0xFF7D482E), Color(0xFFA8693E), Color(0xFFCFA166), Color(0xFFF2D6AE)),
    // 地理：苍山松青 → 碧海绿 → 原野橄榄
    SubjectPalette("mountain", "苍山松岚", Color(0xFF1C6B78), Color(0xFF2C9478), Color(0xFF7FAA42), Color(0xFFC2F0C8)),
    // 技术：霓虹冰青 → 轻紫罗兰 → 樱桃粉
    SubjectPalette("cyan_indigo", "霓虹冰桃", Color(0xFF0CAEB8), Color(0xFF567CE6), Color(0xFFC955A6), Color(0xFFD2DAFF)),
    // 体育：炽热橘橙 → 烈焰赤橙 → 砖红（活力纯正橙系）
    SubjectPalette("terracotta", "烈阳炽橙", Color(0xFFF26419), Color(0xFFDE4B1E), Color(0xFFB82E26), Color(0xFFFFC9A3)),
    // 艺体/心理：樱桃粉 → 丁香紫 → 柔雾蓝紫
    SubjectPalette("lilac", "樱雪丁香", Color(0xFFE3629B), Color(0xFFB364DF), Color(0xFF817DF2), Color(0xFFFCD0EB)),
    // 自习：中性石墨银灰 → 暖灰 → 珍珠香槟
    SubjectPalette("slate", "珍珠石墨", Color(0xFF5A5663), Color(0xFF7E7884), Color(0xFFA69C98), Color(0xFFE6DFDA)),
    // 周测/考试：暮紫曜石 → 暗古铜 → 高光鎏金（暗紫黑金，考试一眼辨识）
    SubjectPalette("gold", "曜石紫金", Color(0xFF543C78), Color(0xFF9C5E3E), Color(0xFFE8B443), Color(0xFFFFE2A8)),
  )

  private val byKey: Map<String, SubjectPalette> = all.associateBy { it.key }

  fun of(key: String?): SubjectPalette = byKey[key] ?: brandDefault
}
