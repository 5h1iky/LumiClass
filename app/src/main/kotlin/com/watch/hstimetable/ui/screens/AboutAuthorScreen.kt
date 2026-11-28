package com.watch.hstimetable.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.components.openExternalUrlSafe
import com.watch.hstimetable.ui.theme.GradientIconBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar

object AuthorLinks {
  const val GITHUB_HANDLE = "@5h1iky"
  const val REPO_URL = "https://github.com/5h1iky/wanshang-gaokebiao"
  const val GITHUB_PROFILE_URL = "https://github.com/5h1iky"
  const val PORTFOLIO_URL = "https://5h1iky.github.io/portfolio/"
  const val BILIBILI_URL = "https://space.bilibili.com/432122433"
  const val LICENSE_URL = "https://github.com/5h1iky/wanshang-gaokebiao/blob/main/LICENSE"
}

@Composable
fun AboutAuthorScreen(
  versionName: String,
  onShowToast: (String) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val scrollState = rememberScrollState()

  GestureSubScreenContainer(
    title = "关于作者",
    accentPaletteKey = "brand",
    onBack = onBack,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(start = 5.dp, end = 7.dp, top = 2.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.5.dp),
      ) {
        // 应用身份头卡
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 13.dp,
          accentPalette = brand,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
          ) {
            GradientIconBadge(
              icon = Icons.Rounded.Schedule,
              contentDescription = "腕上课表",
              palette = brand,
              size = 34.dp,
              iconSize = 20.dp,
              cornerRadius = 11.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(
                  text = "腕上课表",
                  color = WatchColors.TextPrimary,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.ExtraBold,
                )
                Text(
                  text = "v$versionName",
                  color = brand.softTextColor,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text = "手表 × 手机双端高中课程表 · 开源无广告",
                color = WatchColors.TextSecondary,
                fontSize = 8.5.sp,
              )
              Text(
                text = "作者：${AuthorLinks.GITHUB_HANDLE}",
                color = WatchColors.TextMuted,
                fontSize = 8.2.sp,
              )
            }
          }
        }

        AboutLinkCard(
          icon = Icons.Rounded.Code,
          title = "GitHub 开源仓库",
          subtitle = "github.com/5h1iky/wanshang-gaokebiao",
          paletteKey = "iris",
          onClick = { openExternalUrlSafe(context, AuthorLinks.REPO_URL, onShowToast) },
        )

        AboutLinkCard(
          icon = Icons.Rounded.Language,
          title = "作者个人主页",
          subtitle = "5h1iky.github.io/portfolio/",
          paletteKey = "jade",
          onClick = { openExternalUrlSafe(context, AuthorLinks.PORTFOLIO_URL, onShowToast) },
        )

        AboutLinkCard(
          icon = Icons.Rounded.PlayCircle,
          title = "作者 B 站主页",
          subtitle = "space.bilibili.com/432122433",
          paletteKey = "coral",
          onClick = { openExternalUrlSafe(context, AuthorLinks.BILIBILI_URL, onShowToast) },
        )

        AboutLinkCard(
          icon = Icons.Rounded.Person,
          title = "GitHub 作者主页",
          subtitle = "github.com/5h1iky",
          paletteKey = "mist_blue",
          onClick = { openExternalUrlSafe(context, AuthorLinks.GITHUB_PROFILE_URL, onShowToast) },
        )

        AboutLinkCard(
          icon = Icons.Rounded.Description,
          title = "开源协议 · MIT License",
          subtitle = "源代码公开，欢迎 Star 与反馈建议",
          paletteKey = "gold",
          onClick = { openExternalUrlSafe(context, AuthorLinks.LICENSE_URL, onShowToast) },
        )

        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
          Text(
            text = "隐私说明：课表与设置数据 100% 存储于本机；仅公告与检查更新功能会读取公开的 GitHub 仓库与 Releases 接口，不上传任何个人或设备信息。手表无浏览器时点击链接会自动复制。",
            color = WatchColors.TextMuted,
            fontSize = 8.2.sp,
            lineHeight = 12.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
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

@Composable
private fun AboutLinkCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  paletteKey: String,
  onClick: () -> Unit,
) {
  val palette = LocalWatchTheme.current.paletteFor(paletteKey)
  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 12.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      GradientIconBadge(
        icon = icon,
        contentDescription = title,
        palette = palette,
        size = 24.dp,
        iconSize = 14.dp,
        cornerRadius = 8.dp,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = WatchColors.TextPrimary,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          color = WatchColors.TextSecondary,
          fontSize = 8.2.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = "打开链接",
        tint = WatchColors.TextMuted,
        modifier = Modifier.size(13.dp),
      )
    }
  }
}
