package com.watch.hstimetable.ui.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.LayoutMode
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.SubScreenRoute
import com.watch.hstimetable.ui.theme.AuroraWatchBackground
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.WatchColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private data class PhoneNavItem(val label: String, val icon: ImageVector)

private val PHONE_NAV_ITEMS = listOf(
  PhoneNavItem("此刻", Icons.Rounded.Schedule),
  PhoneNavItem("今日", Icons.Rounded.ViewDay),
  PhoneNavItem("全周", Icons.Rounded.GridView),
  PhoneNavItem("设置", Icons.Rounded.Tune),
)

@Composable
fun PhoneMainShell(
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  minuteStartMillis: Long,
  nowMillisFlow: StateFlow<Long>,
  versionName: String,
  hasAnnouncement: Boolean,
  onOpenRoute: (SubScreenRoute) -> Unit,
  onSelectTheme: (String) -> Unit,
  onSelectLayoutMode: (LayoutMode) -> Unit,
  onToggleAutoSync: (Boolean) -> Unit,
  onReopenOnboarding: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
  val scope = rememberCoroutineScope()

  AuroraWatchBackground(accentPaletteKey = snapshot.accentPaletteKey) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // 手机版原生顶栏（简洁清爽，无冗余手表预览按钮；需切形态可进「设置」）
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "拾光课表",
            color = WatchColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          val sub = buildString {
            append(WatchTimeUtils.dayOfWeekShort(snapshot.clock.dayOfWeek))
            append(" · 第${snapshot.weekNumber}周")
            if (snapshot.enableOddEvenWeek) {
              append(if (snapshot.isEvenWeek) " (双)" else " (单)")
            }
            append(" · ${state.weekDaysCount}天制")
          }
          Text(
            text = sub,
            color = WatchColors.TextSecondary,
            fontSize = 12.sp,
          )
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = WatchTimeUtils.formatClockTime(snapshot.clock.hour, snapshot.clock.minute),
            color = WatchColors.TextPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = theme.name,
            color = WatchColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
          )
        }
      }

      // 主内容区（支持左右滑屏 + 底栏点选）
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) { page ->
        when (page) {
          0 -> PhoneNowPage(
            state = state,
            snapshot = snapshot,
            minuteStartMillis = minuteStartMillis,
            nowMillisFlow = nowMillisFlow,
            onOpenEditor = { dow, pid -> onOpenRoute(SubScreenRoute.CourseEditor(dow, pid)) },
            onJumpToDaily = { scope.launch { pagerState.animateScrollToPage(1) } },
            onOpenRoute = onOpenRoute,
          )
          1 -> PhoneDailyPage(
            state = state,
            snapshot = snapshot,
            onEditCell = { dow, pid -> onOpenRoute(SubScreenRoute.CourseEditor(dow, pid)) },
          )
          2 -> PhoneWeeklyPage(
            state = state,
            snapshot = snapshot,
            onEditCell = { dow, pid -> onOpenRoute(SubScreenRoute.CourseEditor(dow, pid)) },
          )
          else -> PhoneSettingsPage(
            state = state,
            snapshot = snapshot,
            versionName = versionName,
            hasAnnouncement = hasAnnouncement,
            onSelectTheme = onSelectTheme,
            onSelectLayoutMode = onSelectLayoutMode,
            onToggleAutoSync = onToggleAutoSync,
            onNavigate = onOpenRoute,
            onReopenOnboarding = onReopenOnboarding,
          )
        }
      }

      // 手机版底部悬浮胶囊导航栏
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        val barShape = RoundedCornerShape(22.dp)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(barShape)
            .background(theme.navBarBg.copy(alpha = 0.96f))
            .border(0.85.dp, theme.cardBorderHigh, barShape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          PHONE_NAV_ITEMS.forEachIndexed { idx, item ->
            val selected = pagerState.currentPage == idx
            val itemShape = RoundedCornerShape(16.dp)
            Row(
              modifier = Modifier
                .weight(1f)
                .clip(itemShape)
                .background(if (selected) brand.horizontalBrush(0.96f) else androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                .padding(vertical = 9.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = item.label,
                color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }
      }
    }
  }
}
