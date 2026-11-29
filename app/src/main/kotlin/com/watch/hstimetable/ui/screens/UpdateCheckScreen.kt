package com.watch.hstimetable.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.net.AnnounceService
import com.watch.hstimetable.net.UpdateChecker
import com.watch.hstimetable.ui.UpdateCheckUiState
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.components.openExternalUrlSafe
import com.watch.hstimetable.ui.theme.GradientIconBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar

@Composable
fun UpdateCheckScreen(
  currentVersion: String,
  announcement: AnnounceService.Announcement?,
  updateState: UpdateCheckUiState,
  onCheckNow: (force: Boolean) -> Unit,
  onShowToast: (String) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val scrollState = rememberScrollState()

  // 进入页面自动检查一次（带冷却防校园网频繁消耗 API 配额），手动点刷新则强制检查
  LaunchedEffect(Unit) {
    onCheckNow(false)
  }

  val latest = updateState.latestInfo
  val hasNewer = latest != null && UpdateChecker.isNewer(latest.version, currentVersion)
  val downloadUrl = when {
    hasNewer && latest.apkUrl.isNotBlank() -> latest.apkUrl
    latest != null && latest.htmlUrl.isNotBlank() -> latest.htmlUrl
    else -> UpdateChecker.RELEASES_PAGE
  }

  GestureSubScreenContainer(
    title = "公告与检查更新",
    accentPaletteKey = "brand",
    onBack = onBack,
    rightAction = {
      val shape = RoundedCornerShape(10.dp)
      Row(
        modifier = Modifier
          .clip(shape)
          .background(WatchColors.PillBgBrush)
          .border(0.7.dp, WatchColors.GlassBorderHigh, shape)
          .clickable(enabled = !updateState.isChecking) { onCheckNow(true) }
          .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "重新检查",
          tint = WatchColors.AccentText,
          modifier = Modifier.size(12.dp),
        )
        Text(
          text = if (updateState.isChecking) "检查中" else "刷新",
          color = WatchColors.TextPrimary,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    },
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(start = 5.dp, end = 7.dp, top = 2.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        // 卡片 1：最新公告
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 13.dp,
          accentPalette = if (announcement != null) brand else null,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              GradientIconBadge(
                icon = Icons.Rounded.Campaign,
                contentDescription = "最新公告",
                palette = theme.paletteFor("amber"),
                size = 22.dp,
                iconSize = 13.dp,
                cornerRadius = 7.dp,
              )
              Text(
                text = announcement?.title?.ifBlank { "最新公告" } ?: "最新公告",
                color = WatchColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
              )
            }

            Text(
              text = when {
                announcement != null && announcement.text.isNotBlank() -> announcement.text
                announcement != null -> "（无正文）"
                updateState.isChecking -> "正在拉取最新公告…"
                else -> "当前暂无新公告，一切运行平稳。"
              },
              color = WatchColors.TextSecondary,
              fontSize = 9.sp,
              lineHeight = 13.sp,
            )

            if (announcement != null && announcement.link.isNotBlank()) {
              val linkShape = RoundedCornerShape(9.dp)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(linkShape)
                  .background(WatchColors.PillBgBrush)
                  .border(0.65.dp, WatchColors.GlassBorderHigh, linkShape)
                  .clickable { openExternalUrlSafe(context, announcement.link, onShowToast) }
                  .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "打开公告详情",
                  color = WatchColors.AccentText,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                  contentDescription = null,
                  tint = WatchColors.AccentText,
                  modifier = Modifier.size(12.dp),
                )
              }
            }
          }
        }

        // 卡片 2：版本检查更新
        TexturedGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 13.dp,
          accentPalette = if (hasNewer) theme.paletteFor("jade") else null,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              GradientIconBadge(
                icon = if (hasNewer) Icons.Rounded.NewReleases else Icons.Rounded.SystemUpdate,
                contentDescription = "检查更新",
                palette = if (hasNewer) theme.paletteFor("jade") else theme.paletteFor("mist_blue"),
                size = 22.dp,
                iconSize = 13.dp,
                cornerRadius = 7.dp,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "当前版本 v$currentVersion",
                  color = WatchColors.TextPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.ExtraBold,
                )
                val statusText = when {
                  updateState.isChecking -> "正在检查 GitHub 最新版本…"
                  latest == null && updateState.hasChecked -> "暂时无法连接更新服务，可直接访问 Releases"
                  latest == null -> "等待检查…"
                  hasNewer -> "发现新版本 v${latest.version}！"
                  latest.version == currentVersion -> "当前已是最新版本 v${latest.version}"
                  else -> "当前版本 v$currentVersion 高于线上最新 v${latest.version}"
                }
                Text(
                  text = statusText,
                  color = if (hasNewer) theme.paletteFor("jade").softTextColor else WatchColors.TextSecondary,
                  fontSize = 8.8.sp,
                  fontWeight = if (hasNewer) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }

            if (hasNewer && latest.notes.isNotBlank()) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(9.dp))
                  .background(Color.White.copy(alpha = 0.05f))
                  .padding(horizontal = 7.dp, vertical = 6.dp),
              ) {
                Text(
                  text = latest.notes,
                  color = WatchColors.TextSecondary,
                  fontSize = 8.6.sp,
                  lineHeight = 12.5.sp,
                )
              }
            }

            val btnShape = RoundedCornerShape(10.dp)
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(btnShape)
                .background(
                  if (hasNewer) brand.horizontalBrush(0.96f) else WatchColors.PillBgBrush,
                )
                .border(
                  0.75.dp,
                  if (hasNewer) Color.White.copy(alpha = 0.35f) else WatchColors.GlassBorderHigh,
                  btnShape,
                )
                .clickable { openExternalUrlSafe(context, downloadUrl, onShowToast) }
                .padding(vertical = 7.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = when {
                  hasNewer && latest.apkUrl.isNotBlank() -> "下载最新版 APK"
                  hasNewer -> "前往 Releases 查看新版"
                  else -> "打开 GitHub Releases 页面"
                },
                color = if (hasNewer) theme.onBrandFill else WatchColors.TextPrimary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }

            Text(
              text = downloadUrl.removePrefix("https://"),
              color = WatchColors.TextMuted,
              fontSize = 7.8.sp,
              lineHeight = 11.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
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
