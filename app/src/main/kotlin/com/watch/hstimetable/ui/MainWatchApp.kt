package com.watch.hstimetable.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.ui.components.WatchViewportContainer
import com.watch.hstimetable.ui.pages.DailyTimelinePage
import com.watch.hstimetable.ui.pages.NowDashboardPage
import com.watch.hstimetable.ui.pages.SettingsHubPage
import com.watch.hstimetable.ui.pages.WeeklyGridPage
import com.watch.hstimetable.ui.screens.BackupManageScreen
import com.watch.hstimetable.ui.screens.CourseEditorScreen
import com.watch.hstimetable.ui.screens.ExamCountdownScreen
import com.watch.hstimetable.ui.screens.PeriodScheduleScreen
import com.watch.hstimetable.ui.screens.ScaleSettingsScreen
import com.watch.hstimetable.ui.screens.SemesterSettingsScreen
import com.watch.hstimetable.ui.screens.TempSwapScreen
import com.watch.hstimetable.ui.screens.VibrationReminderScreen
import com.watch.hstimetable.ui.theme.AuroraWatchBackground
import com.watch.hstimetable.ui.theme.SubjectPalettes
import com.watch.hstimetable.ui.theme.WatchColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MAIN_TAB_TITLES = listOf("此刻", "今日", "全周", "设置")

@Composable
fun MainWatchApp(vm: MainViewModel = viewModel()) {
  val state by vm.state.collectAsStateWithLifecycle()
  val nowMillis by vm.nowMillis.collectAsStateWithLifecycle()
  val backStack by vm.backStack.collectAsStateWithLifecycle()
  val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

  val snapshot = remember(state, nowMillis) {
    TimetableStatusEngine.computeDashboard(state, nowMillis)
  }

  WatchViewportContainer(
    config = state.displayConfig,
    onSelectPreset = vm::selectSimulatorPreset,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      // 主界面四页横滑容器
      val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
      val scope = rememberCoroutineScope()

      AuroraWatchBackground(accentPaletteKey = snapshot.accentPaletteKey) {
        Column(modifier = Modifier.fillMaxSize()) {
          // 顶部导航胶囊 + 时间（长按 2.5 秒可防误触恢复 100% 缩放）
          WatchTopHeaderBar(
            currentPage = pagerState.currentPage,
            clockTime = WatchTimeUtils.formatClockTime(snapshot.clock.hour, snapshot.clock.minute),
            dayShort = WatchTimeUtils.dayOfWeekSingleChar(snapshot.clock.dayOfWeek),
            accentPaletteKey = snapshot.accentPaletteKey,
            onSelectPage = { page ->
              scope.launch { pagerState.animateScrollToPage(page) }
            },
            onLongHoldResetScale = vm::resetDisplayScaleToDefault,
          )

          HorizontalPager(
            state = pagerState,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) { page ->
            when (page) {
              0 -> NowDashboardPage(
                snapshot = snapshot,
                onOpenEditor = { dow, pid -> vm.openSubScreen(SubScreenRoute.CourseEditor(dow, pid)) },
                onJumpToDaily = { scope.launch { pagerState.animateScrollToPage(1) } },
                onOpenExamSettings = { vm.openSubScreen(SubScreenRoute.ExamCountdown) },
                onOpenTempSwap = { vm.openSubScreen(SubScreenRoute.TempSwap) },
              )
              1 -> DailyTimelinePage(
                state = state,
                snapshot = snapshot,
                onEditCell = { dow, pid -> vm.openSubScreen(SubScreenRoute.CourseEditor(dow, pid)) },
              )
              2 -> WeeklyGridPage(
                state = state,
                snapshot = snapshot,
                onEditCell = { dow, pid -> vm.openSubScreen(SubScreenRoute.CourseEditor(dow, pid)) },
              )
              else -> SettingsHubPage(
                state = state,
                snapshot = snapshot,
                onNavigate = vm::openSubScreen,
              )
            }
          }
        }
      }

      // 二级子页面栈（支持 ‹ 返回 按钮与右滑手势退出）
      val topRoute = backStack.lastOrNull()
      AnimatedContent(
        targetState = topRoute,
        transitionSpec = {
          if (targetState != null) {
            (slideInHorizontally(tween(180)) { it / 2 } + fadeIn(tween(160))) togetherWith
              fadeOut(tween(120))
          } else {
            fadeIn(tween(140)) togetherWith
              (slideOutHorizontally(tween(160)) { it / 2 } + fadeOut(tween(140)))
          }
        },
        label = "subScreenStack",
      ) { route ->
        when (route) {
          null -> Unit
          is SubScreenRoute.ScaleSettings -> ScaleSettingsScreen(
            config = state.displayConfig,
            onUpdateConfig = vm::updateDisplayConfig,
            onResetDefault = vm::resetDisplayScaleToDefault,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.CourseEditor -> CourseEditorScreen(
            state = state,
            dayOfWeek = route.dayOfWeek,
            periodId = route.periodId,
            onSaveCell = { cell -> vm.setCourseCell(route.dayOfWeek, route.periodId, cell) },
            onAddSubject = vm::addCustomSubject,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.TempSwap -> TempSwapScreen(
            snapshot = snapshot,
            onSelectDay = vm::setTempSwap,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.PeriodSchedule -> PeriodScheduleScreen(
            state = state,
            onUpdatePeriod = vm::updatePeriod,
            onAddPeriod = vm::addPeriod,
            onRemovePeriod = vm::removePeriod,
            onApplyPreset = vm::applyPeriodPreset,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.SemesterSettings -> SemesterSettingsScreen(
            weekDaysCount = state.weekDaysCount,
            snapshot = snapshot,
            onSetWeekNumber = vm::setCurrentWeekNumber,
            onSetWeekDaysCount = vm::setWeekDaysCount,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.ExamCountdown -> ExamCountdownScreen(
            config = state.examConfig,
            todayEpochDay = snapshot.clock.epochDay,
            onUpdate = vm::updateExamConfig,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.VibrationReminder -> VibrationReminderScreen(
            config = state.reminderConfig,
            onUpdate = vm::updateReminderConfig,
            onTestVibration = vm::testVibration,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.BackupManage -> BackupManageScreen(
            onExportJson = vm::exportJson,
            onImportJson = vm::importJson,
            onRestoreDemo = vm::restoreDemoSchedule,
            onClearAll = vm::clearAllSchedule,
            onShowToast = vm::showToast,
            onBack = vm::popSubScreen,
          )
        }
      }

      // 悬浮玻璃提示条
      AnimatedVisibility(
        visible = toastMessage != null,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(150)),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 8.dp, start = 10.dp, end = 10.dp),
      ) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
              Brush.horizontalGradient(listOf(Color(0xEE262029), Color(0xEE19151D))),
            )
            .border(0.8.dp, Color(0x45FFF0E0), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
          Text(
            text = toastMessage.orEmpty(),
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun WatchTopHeaderBar(
  currentPage: Int,
  clockTime: String,
  dayShort: String,
  accentPaletteKey: String,
  onSelectPage: (Int) -> Unit,
  onLongHoldResetScale: () -> Unit,
) {
  val accent = SubjectPalettes.of(accentPaletteKey)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .pointerInput(onLongHoldResetScale) {
        coroutineScope {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var triggered = false
            val timerJob = launch {
              delay(2_500L)
              triggered = true
              onLongHoldResetScale()
            }
            waitForUpOrCancellation()
            if (!triggered) {
              timerJob.cancel()
            }
          }
        }
      }
      .padding(horizontal = 4.dp, vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    // 四页紧凑可点击胶囊条
    Row(
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .clip(RoundedCornerShape(10.dp))
        .background(Color(0xFF17151C))
        .border(0.6.dp, Color(0x22FFF6EC), RoundedCornerShape(10.dp))
        .padding(2.dp),
    ) {
      MAIN_TAB_TITLES.forEachIndexed { idx, label ->
        val selected = idx == currentPage
        val tabShape = RoundedCornerShape(8.dp)
        Box(
          modifier = Modifier
            .clip(tabShape)
            .background(
              if (selected) accent.horizontalBrush(0.95f) else Brush.horizontalGradient(
                listOf(Color.Transparent, Color.Transparent),
              ),
            )
            .then(
              if (selected) {
                Modifier.border(0.6.dp, Color(0x48FFF4E6), tabShape)
              } else Modifier,
            )
            .clickable { onSelectPage(idx) }
            .padding(horizontal = 6.dp, vertical = 2.5.dp),
        ) {
          Text(
            text = label,
            color = if (selected) Color.White else WatchColors.TextSecondary,
            fontSize = 8.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
          )
        }
      }
    }

    Text(
      text = "$dayShort $clockTime",
      color = WatchColors.TextPrimary,
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}
