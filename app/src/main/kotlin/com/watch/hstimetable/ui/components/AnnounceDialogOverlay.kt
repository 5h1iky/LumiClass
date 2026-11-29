package com.watch.hstimetable.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.net.AnnounceService
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors

/**
 * 统一安全打开外部 HTTPS 链接：
 * - 二次校验 https 协议（防注入）
 * - 手表等无浏览器设备自动降级复制到剪贴板并提示，绝不闪退
 */
fun openExternalUrlSafe(
  context: Context,
  url: String,
  onShowToast: (String) -> Unit,
) {
  val trimmed = url.trim()
  if (trimmed.isBlank()) {
    onShowToast("链接不可用")
    return
  }
  val uri = runCatching { trimmed.toUri() }.getOrNull()
  if (uri == null || !uri.scheme.equals("https", ignoreCase = true)) {
    onShowToast("仅支持打开安全的 HTTPS 链接")
    return
  }
  try {
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  } catch (_: Throwable) {
    runCatching {
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      cm?.setPrimaryClip(ClipData.newPlainText("url", trimmed))
    }
    onShowToast("本机无浏览器，已复制链接")
  }
}

/**
 * 自绘公告弹窗（参考「腕上音符」AnnounceDialog）：
 * - 深色玻璃圆角卡片 + 胶囊按钮，与手表/手机界面统一视觉
 * - 单实例展示（由 ViewModel pendingAnnouncement 保证不叠窗、不需点两次）
 * - 点击外部或按钮均立即记已读，同一条公告不再反复打扰
 */
@Composable
fun AnnounceDialogOverlay(
  announcement: AnnounceService.Announcement,
  isPhone: Boolean,
  onDismiss: () -> Unit,
  onShowToast: (String) -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val context = LocalContext.current
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec

  val titleColor = when (announcement.level) {
    AnnounceService.LEVEL_DANGER -> if (theme.isMonochrome) WatchColors.TextPrimary else Color(0xFFFF7A93)
    AnnounceService.LEVEL_WARN -> if (theme.isMonochrome) WatchColors.TextPrimary else Color(0xFFFFC46B)
    else -> WatchColors.TextPrimary
  }
  val accentPalette = when (announcement.level) {
    AnnounceService.LEVEL_DANGER -> theme.paletteFor("coral")
    AnnounceService.LEVEL_WARN -> theme.paletteFor("amber")
    else -> brand
  }

  val hasLink = announcement.link.isNotBlank()
  val outerPad = if (isPhone) 24.dp else 8.dp
  val cardPad = if (isPhone) 18.dp else 10.dp

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.68f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss,
      )
      .padding(outerPad),
    contentAlignment = Alignment.Center,
  ) {
    TexturedGlassCard(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
      cornerRadius = if (isPhone) 20.dp else 14.dp,
      accentPalette = accentPalette,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(cardPad),
        verticalArrangement = Arrangement.spacedBy(if (isPhone) 12.dp else 7.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(if (isPhone) 8.dp else 5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Campaign,
            contentDescription = "公告",
            tint = if (theme.isMonochrome) Color.White else accentPalette.softTextColor,
            modifier = Modifier.size(if (isPhone) 20.dp else 14.dp),
          )
          Text(
            text = announcement.title,
            color = titleColor,
            fontSize = if (isPhone) 16.5.sp else 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
          )
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = if (isPhone) 260.dp else 120.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(if (isPhone) 8.dp else 4.dp),
        ) {
          if (announcement.text.isNotBlank()) {
            Text(
              text = announcement.text,
              color = WatchColors.TextSecondary,
              fontSize = if (isPhone) 13.5.sp else 9.sp,
              lineHeight = if (isPhone) 20.sp else 13.sp,
            )
          }
          if (hasLink) {
            Text(
              text = announcement.link.removePrefix("https://"),
              color = accentPalette.softTextColor,
              fontSize = if (isPhone) 11.5.sp else 8.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(if (isPhone) 10.dp else 6.dp),
        ) {
          if (hasLink) {
            val detailShape = RoundedCornerShape(if (isPhone) 13.dp else 9.dp)
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(detailShape)
                .background(WatchColors.PillBgBrush)
                .border(0.75.dp, WatchColors.GlassBorderHigh, detailShape)
                .clickable {
                  onDismiss()
                  openExternalUrlSafe(context, announcement.link, onShowToast)
                }
                .padding(vertical = if (isPhone) 10.dp else 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "查看详情",
                color = WatchColors.TextPrimary,
                fontSize = if (isPhone) 13.5.sp else 9.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          val okShape = RoundedCornerShape(if (isPhone) 13.dp else 9.dp)
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(okShape)
              .background(brand.horizontalBrush(0.96f))
              .border(0.75.dp, Color.White.copy(alpha = 0.35f), okShape)
              .clickable(onClick = onDismiss)
              .padding(vertical = if (isPhone) 10.dp else 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "知道了",
              color = theme.onBrandFill,
              fontSize = if (isPhone) 13.5.sp else 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      }
    }
  }
}
