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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.watch.hstimetable.domain.LiveDashboardSnapshot
import com.watch.hstimetable.domain.TimetableStatusEngine
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.LayoutMode
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.components.AnnounceDialogOverlay
import com.watch.hstimetable.ui.components.WatchViewportContainer
import com.watch.hstimetable.ui.pages.DailyTimelinePage
import com.watch.hstimetable.ui.pages.NowDashboardPage
import com.watch.hstimetable.ui.pages.SettingsHubPage
import com.watch.hstimetable.ui.pages.WeeklyGridPage
import com.watch.hstimetable.ui.phone.PhoneMainShell
import com.watch.hstimetable.ui.screens.AboutAuthorScreen
import com.watch.hstimetable.ui.screens.BackupManageScreen
import com.watch.hstimetable.ui.screens.CourseEditorScreen
import com.watch.hstimetable.ui.screens.ExamCountdownScreen
import com.watch.hstimetable.ui.screens.OnboardingScreen
import com.watch.hstimetable.ui.screens.PeriodScheduleScreen
import com.watch.hstimetable.ui.screens.ScaleSettingsScreen
import com.watch.hstimetable.ui.screens.SemesterSettingsScreen
import com.watch.hstimetable.ui.screens.TempSwapScreen
import com.watch.hstimetable.ui.screens.ThemeSettingsScreen
import com.watch.hstimetable.ui.screens.UpdateCheckScreen
import com.watch.hstimetable.ui.screens.VibrationReminderScreen
import com.watch.hstimetable.ui.theme.AuroraWatchBackground
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchTimetableTheme
import kotlin.math.min
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MAIN_TAB_TITLES = listOf("此刻", "今日", "全周", "设置")

@Composable
fun MainWatchApp(vm: MainViewModel = viewModel()) {
  val state by vm.state.collectAsStateWithLifecycle()
  val minuteEpoch by vm.minuteEpoch.collectAsStateWithLifecycle()
  val backStack by vm.backStack.collectAsStateWithLifecycle()
  val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
  val pendingAnnouncement by vm.pendingAnnouncement.collectAsStateWithLifecycle()
  val currentAnnouncement by vm.currentAnnouncement.collectAsStateWithLifecycle()
  val updateState by vm.updateState.collectAsStateWithLifecycle()

  // 分钟级状态快照：非倒计时页面无需每秒重算或重组；秒级倒计时仅在活跃主卡内局部刷新
  val minuteStartMillis = minuteEpoch * 60_000L
  val snapshot = remember(state, minuteEpoch) {
    TimetableStatusEngine.computeDashboard(state, minuteStartMillis)
  }

  WatchTimetableTheme(templateId = state.displayConfig.themeTemplateId) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val hostDensity = LocalDensity.current
      val hostWidthPx = with(hostDensity) { maxWidth.toPx() }
      val hostHeightPx = with(hostDensity) { maxHeight.toPx() }
      val hostShortPx = min(hostWidthPx, hostHeightPx)
      val isPhysicalPhone = hostShortPx > 640f

      val usePhoneUi = when (state.displayConfig.layoutMode) {
        LayoutMode.AUTO -> isPhysicalPhone
        LayoutMode.PHONE -> true
        LayoutMode.WATCH -> false
      }

      val phoneDensity = Density(
        density = hostDensity.density * state.displayConfig.uiScale.coerceIn(0.80f, 1.25f),
        fontScale = hostDensity.fontScale * state.displayConfig.fontScale.coerceIn(0.80f, 1.30f),
      )

      if (!state.onboardingCompleted) {
        // 首次安装新手引导界面（自动适配手机大屏 / 手表 372×430，第 1 步缩放实时生效）
        if (usePhoneUi) {
          CompositionLocalProvider(LocalDensity provides phoneDensity) {
            OnboardingScreen(
              initialState = state,
              isPhoneLayout = true,
              onUpdateDisplayConfig = vm::updateDisplayConfig,
              onPreviewTheme = vm::selectThemeTemplate,
              onComplete = vm::completeOnboarding,
              onSkip = vm::skipOnboarding,
            )
          }
        } else {
          WatchViewportContainer(
            config = state.displayConfig,
            onSelectPreset = vm::selectSimulatorPreset,
            onReturnToPhoneUi = if (isPhysicalPhone) {
              { vm.selectLayoutMode(LayoutMode.PHONE) }
            } else null,
          ) {
            OnboardingScreen(
              initialState = state,
              isPhoneLayout = false,
              onUpdateDisplayConfig = vm::updateDisplayConfig,
              onPreviewTheme = vm::selectThemeTemplate,
              onComplete = vm::completeOnboarding,
              onSkip = vm::skipOnboarding,
            )
          }
        }
      } else if (usePhoneUi) {
        // 手机原生大屏 UI（同步响应全局界面缩放与字号偏好）
        Box(modifier = Modifier.fillMaxSize()) {
          CompositionLocalProvider(LocalDensity provides phoneDensity) {
            PhoneMainShell(
              state = state,
              snapshot = snapshot,
              minuteStartMillis = minuteStartMillis,
              nowMillisFlow = vm.nowMillis,
              versionName = vm.currentVersionName,
              hasAnnouncement = currentAnnouncement != null,
              onOpenRoute = vm::openSubScreen,
              onSelectTheme = vm::selectThemeTemplate,
              onSelectLayoutMode = vm::selectLayoutMode,
              onToggleAutoSync = vm::setAutoSyncSubjectMeta,
              onReopenOnboarding = vm::reopenOnboarding,
            )
          }

          // 手机端二级页面（限制平板/折叠屏上限，且常驻 AnimatedContent 保留完整退场动效与点击隔离）
          val baseSubDensity = (hostShortPx / 260f).coerceIn(
            hostDensity.density,
            hostDensity.density * 1.48f,
          )
          val phoneSubDensity = Density(
            density = baseSubDensity * state.displayConfig.uiScale.coerceIn(0.85f, 1.15f),
            fontScale = hostDensity.fontScale * state.displayConfig.fontScale.coerceIn(0.85f, 1.25f),
          )
          val topRoute = backStack.lastOrNull()
          SubScreenOverlayHost(
            topRoute = topRoute,
            state = state,
            snapshot = snapshot,
            currentAnnouncement = currentAnnouncement,
            updateState = updateState,
            vm = vm,
            phoneContainerDensity = phoneSubDensity,
          )

          // 手机端自绘未读公告弹窗（单实例，点击即记已读）
          val activeAnnounce = pendingAnnouncement
          if (activeAnnounce != null && topRoute == null) {
            CompositionLocalProvider(LocalDensity provides phoneDensity) {
              AnnounceDialogOverlay(
                announcement = activeAnnounce,
                isPhone = true,
                onDismiss = vm::dismissPendingAnnouncement,
                onShowToast = vm::showToast,
              )
            }
          }

          ToastOverlayBanner(
            toastMessage = toastMessage,
            isPhone = true,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .navigationBarsPadding()
              .padding(bottom = 84.dp),
          )
        }
      } else {
        // 手表原生界面 / 手机端 372×430 手表仿真预览框
        WatchViewportContainer(
          config = state.displayConfig,
          onSelectPreset = vm::selectSimulatorPreset,
          onReturnToPhoneUi = if (isPhysicalPhone) {
            { vm.selectLayoutMode(LayoutMode.PHONE) }
          } else null,
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
            val scope = rememberCoroutineScope()

            AuroraWatchBackground(accentPaletteKey = snapshot.accentPaletteKey) {
              Column(modifier = Modifier.fillMaxSize()) {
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
                      minuteStartMillis = minuteStartMillis,
                      nowMillisFlow = vm.nowMillis,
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
                      versionName = vm.currentVersionName,
                      hasAnnouncement = currentAnnouncement != null,
                      onToggleAutoSync = vm::setAutoSyncSubjectMeta,
                      onNavigate = vm::openSubScreen,
                      onReopenOnboarding = vm::reopenOnboarding,
                    )
                  }
                }
              }
            }

            SubScreenOverlayHost(
              topRoute = backStack.lastOrNull(),
              state = state,
              snapshot = snapshot,
              currentAnnouncement = currentAnnouncement,
              updateState = updateState,
              vm = vm,
            )

            // 手表端自绘未读公告弹窗（单实例，点击即记已读）
            val activeWatchAnnounce = pendingAnnouncement
            if (activeWatchAnnounce != null && backStack.isEmpty()) {
              AnnounceDialogOverlay(
                announcement = activeWatchAnnounce,
                isPhone = false,
                onDismiss = vm::dismissPendingAnnouncement,
                onShowToast = vm::showToast,
              )
            }

            ToastOverlayBanner(
              toastMessage = toastMessage,
              isPhone = false,
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp, start = 10.dp, end = 10.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SubScreenOverlayHost(
  topRoute: SubScreenRoute?,
  state: TimetableState,
  snapshot: LiveDashboardSnapshot,
  currentAnnouncement: com.watch.hstimetable.net.AnnounceService.Announcement?,
  updateState: UpdateCheckUiState,
  vm: MainViewModel,
  phoneContainerDensity: Density? = null,
) {
  val theme = LocalWatchTheme.current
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
    if (route == null) {
      Unit
    } else {
      val renderContent: @Composable () -> Unit = {
        when (route) {
          is SubScreenRoute.ThemeSettings -> ThemeSettingsScreen(
            config = state.displayConfig,
            onSelectTheme = vm::selectThemeTemplate,
            onSelectLayoutMode = vm::selectLayoutMode,
            onBack = vm::popSubScreen,
          )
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
            onDeleteCustomSubject = vm::deleteCustomSubject,
            onToggleAutoSyncSubjectMeta = vm::setAutoSyncSubjectMeta,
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
            enableOddEvenWeek = state.enableOddEvenWeek,
            snapshot = snapshot,
            onSetWeekNumber = vm::setCurrentWeekNumber,
            onSetWeekDaysCount = vm::setWeekDaysCount,
            onSetEnableOddEven = vm::setEnableOddEvenWeek,
            onApplyGradePreset = vm::applyGradeQuickPreset,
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
          is SubScreenRoute.UpdateCheck -> UpdateCheckScreen(
            currentVersion = vm.currentVersionName,
            announcement = currentAnnouncement,
            updateState = updateState,
            onCheckNow = vm::checkUpdatesAndAnnouncement,
            onShowToast = vm::showToast,
            onBack = vm::popSubScreen,
          )
          is SubScreenRoute.AboutAuthor -> AboutAuthorScreen(
            versionName = vm.currentVersionName,
            onShowToast = vm::showToast,
            onBack = vm::popSubScreen,
          )
        }
      }

      if (phoneContainerDensity != null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(theme.bgTop)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        ) {
          CompositionLocalProvider(LocalDensity provides phoneContainerDensity) {
            renderContent()
          }
        }
      } else {
        renderContent()
      }
    }
  }
}

@Composable
private fun ToastOverlayBanner(
  toastMessage: String?,
  isPhone: Boolean,
  modifier: Modifier = Modifier,
) {
  val theme = LocalWatchTheme.current
  AnimatedVisibility(
    visible = toastMessage != null,
    enter = fadeIn(tween(150)),
    exit = fadeOut(tween(150)),
    modifier = modifier,
  ) {
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(if (isPhone) 16.dp else 12.dp))
        .background(
          Brush.horizontalGradient(listOf(theme.pillTop.copy(alpha = 0.95f), theme.pillBottom.copy(alpha = 0.95f))),
        )
        .border(0.8.dp, theme.cardBorderHigh, RoundedCornerShape(if (isPhone) 16.dp else 12.dp))
        .padding(horizontal = if (isPhone) 16.dp else 10.dp, vertical = if (isPhone) 9.dp else 5.dp),
    ) {
      Text(
        text = toastMessage.orEmpty(),
        color = theme.textPrimary,
        fontSize = if (isPhone) 13.sp else 9.5.sp,
        fontWeight = FontWeight.SemiBold,
      )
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
  val theme = LocalWatchTheme.current
  val accent = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor(accentPaletteKey)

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
    Row(
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .clip(RoundedCornerShape(10.dp))
        .background(theme.navBarBg)
        .border(0.6.dp, theme.cardBorderHigh, RoundedCornerShape(10.dp))
        .padding(2.dp),
    ) {
      MAIN_TAB_TITLES.forEachIndexed { idx, label ->
        val selected = idx == currentPage
        val tabShape = RoundedCornerShape(8.dp)
        Box(
          modifier = Modifier
            .clip(tabShape)
            .background(
              if (selected) accent.horizontalBrush(0.96f) else Brush.horizontalGradient(
                listOf(Color.Transparent, Color.Transparent),
              ),
            )
            .then(
              if (selected) {
                Modifier.border(0.6.dp, Color.White.copy(alpha = 0.42f), tabShape)
              } else Modifier,
            )
            .clickable { onSelectPage(idx) }
            .padding(horizontal = 6.dp, vertical = 2.5.dp),
        ) {
          Text(
            text = label,
            color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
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
