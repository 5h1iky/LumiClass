package com.watch.hstimetable.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.watch.hstimetable.BuildConfig
import com.watch.hstimetable.data.TimetableJsonCodec
import com.watch.hstimetable.data.TimetableRepository
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.domain.PeriodScheduleHelper
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.CourseCell
import com.watch.hstimetable.model.DaySection
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.ExamCountdownConfig
import com.watch.hstimetable.model.LayoutMode
import com.watch.hstimetable.model.PeriodSlot
import com.watch.hstimetable.model.ReminderConfig
import com.watch.hstimetable.model.SimulatorPreset
import com.watch.hstimetable.model.SubjectItem
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.net.AnnounceService
import com.watch.hstimetable.net.AnnounceStore
import com.watch.hstimetable.net.UpdateChecker
import com.watch.hstimetable.reminder.ClassReminderScheduler
import com.watch.hstimetable.reminder.VibrationHelper
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SubScreenRoute {
  data object ThemeSettings : SubScreenRoute
  data object ScaleSettings : SubScreenRoute
  data class CourseEditor(val dayOfWeek: Int, val periodId: Int) : SubScreenRoute
  data object TempSwap : SubScreenRoute
  data object PeriodSchedule : SubScreenRoute
  data object SemesterSettings : SubScreenRoute
  data object ExamCountdown : SubScreenRoute
  data object VibrationReminder : SubScreenRoute
  data object BackupManage : SubScreenRoute
  data object UpdateCheck : SubScreenRoute
  data object AboutAuthor : SubScreenRoute
}

data class UpdateCheckUiState(
  val isChecking: Boolean = false,
  val hasChecked: Boolean = false,
  val latestInfo: UpdateChecker.UpdateInfo? = null,
)

enum class OnboardingScheduleAction {
  KEEP_EXISTING,
  LOAD_DEMO,
  START_EMPTY,
}

data class OnboardingResult(
  val themeTemplateId: String,
  val weekDaysCount: Int,
  val enableOddEvenWeek: Boolean,
  val currentWeekNumber: Int,
  val periods: List<PeriodSlot>,
  val scheduleAction: OnboardingScheduleAction,
  val examEnabled: Boolean,
  val examTitle: String,
  val reminderEnabled: Boolean,
)

private data class PersistRequest(
  val state: TimetableState,
  val syncAlarm: Boolean,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = TimetableRepository(appContext)

  private val _state = MutableStateFlow(repository.load())
  val state: StateFlow<TimetableState> = _state.asStateFlow()

  @Volatile
  private var lastPersistedState: TimetableState = _state.value

  private val persistChannel = Channel<PersistRequest>(Channel.CONFLATED)

  /**
   * 生命周期感知的秒级时钟流：仅当页面处于前台订阅时按整秒对齐跳动，
   * 退入后台 5 秒自动休眠停止唤醒 CPU，大幅降低手表待机功耗。
   */
  val nowMillis: StateFlow<Long> = flow {
    while (true) {
      val now = System.currentTimeMillis()
      emit(now)
      val waitMs = (1_000L - (now % 1_000L)).coerceIn(200L, 1_000L)
      delay(waitMs)
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
    initialValue = System.currentTimeMillis(),
  )

  /**
   * 分钟级时钟流：供顶栏、今日时间流、全周总览与设置页使用，
   * 避免非倒计时页面每秒无意义全树重组。
   */
  val minuteEpoch: StateFlow<Long> = nowMillis
    .map { it / 60_000L }
    .distinctUntilChanged()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
      initialValue = System.currentTimeMillis() / 60_000L,
    )

  private val _backStack = MutableStateFlow<List<SubScreenRoute>>(emptyList())
  val backStack: StateFlow<List<SubScreenRoute>> = _backStack.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private var toastJob: Job? = null
  private var lastUpdateCheckElapsedMs: Long = 0L
  private val customSubjectSeq = AtomicLong(0L)

  val currentVersionName: String = BuildConfig.VERSION_NAME

  private val _currentAnnouncement = MutableStateFlow<AnnounceService.Announcement?>(
    AnnounceStore.current(appContext),
  )
  val currentAnnouncement: StateFlow<AnnounceService.Announcement?> = _currentAnnouncement.asStateFlow()

  private val _pendingAnnouncement = MutableStateFlow<AnnounceService.Announcement?>(
    if (_state.value.onboardingCompleted) AnnounceStore.pending(appContext) else null,
  )
  val pendingAnnouncement: StateFlow<AnnounceService.Announcement?> = _pendingAnnouncement.asStateFlow()

  private val _updateState = MutableStateFlow(UpdateCheckUiState())
  val updateState: StateFlow<UpdateCheckUiState> = _updateState.asStateFlow()

  init {
    // 后台串行落盘与闹钟同步，彻底消除主线程磁盘 I/O 卡顿并避免并发写竞态
    viewModelScope.launch(Dispatchers.IO) {
      ClassReminderScheduler.sync(appContext, _state.value)
      for (req in persistChannel) {
        repository.save(req.state)
        lastPersistedState = req.state
        if (req.syncAlarm) {
          ClassReminderScheduler.sync(appContext, req.state, System.currentTimeMillis())
        }
      }
    }
    // 启动静默拉取一次公告（离线或失败自动静默）
    refreshAnnouncementOnLaunch()
  }

  override fun onCleared() {
    val latest = _state.value
    if (latest != lastPersistedState) {
      repository.save(latest)
      lastPersistedState = latest
    }
    persistChannel.close()
    super.onCleared()
  }

  private fun refreshAnnouncementOnLaunch() {
    viewModelScope.launch {
      val latest = AnnounceStore.refresh(appContext, force = false)
      _currentAnnouncement.value = latest
      if (_state.value.onboardingCompleted && _pendingAnnouncement.value == null) {
        _pendingAnnouncement.value = AnnounceStore.pending(appContext)
      }
    }
  }

  fun dismissPendingAnnouncement() {
    val cur = _pendingAnnouncement.value
    if (cur != null) {
      AnnounceStore.markRead(appContext, cur.id)
    }
    _pendingAnnouncement.value = null
  }

  fun checkUpdatesAndAnnouncement(force: Boolean = true) {
    if (_updateState.value.isChecking) return
    val nowMs = System.currentTimeMillis()
    if (!force && _updateState.value.hasChecked && (nowMs - lastUpdateCheckElapsedMs) < UPDATE_COOLDOWN_MS) {
      return
    }
    _updateState.update { it.copy(isChecking = true) }
    viewModelScope.launch {
      val announceDeferred = async { AnnounceStore.refresh(appContext, force = force) }
      val releaseDeferred = async { UpdateChecker.fetchLatest() }
      val latestAnnounce = announceDeferred.await()
      val latestRelease = releaseDeferred.await()
      lastUpdateCheckElapsedMs = System.currentTimeMillis()
      _currentAnnouncement.value = latestAnnounce
      _updateState.value = UpdateCheckUiState(
        isChecking = false,
        hasChecked = true,
        latestInfo = latestRelease,
      )
    }
  }

  fun openSubScreen(route: SubScreenRoute) {
    _backStack.update { stack ->
      if (stack.lastOrNull() == route) stack else stack + route
    }
  }

  fun popSubScreen() {
    _backStack.update { if (it.isNotEmpty()) it.dropLast(1) else it }
  }

  fun clearSubScreens() {
    _backStack.value = emptyList()
  }

  fun showToast(message: String) {
    toastJob?.cancel()
    _toastMessage.value = message
    toastJob = viewModelScope.launch {
      delay(2_200L)
      _toastMessage.value = null
    }
  }

  private fun mutateState(
    syncAlarm: Boolean = true,
    transform: (TimetableState) -> TimetableState,
  ) {
    val updated = transform(_state.value)
    _state.value = updated
    persistChannel.trySend(PersistRequest(state = updated, syncAlarm = syncAlarm))
  }

  fun completeOnboarding(result: OnboardingResult) {
    val todayEpoch = WatchTimeUtils.fromEpochMillis(System.currentTimeMillis()).epochDay
    val startEpoch = WatchTimeUtils.semesterStartForCurrentWeek(todayEpoch, result.currentWeekNumber)
    val periods = result.periods.ifEmpty { DefaultHighSchoolPresets.standard12Periods() }
      .sortedBy { it.startMinute }
    val validPeriodIds = periods.map { it.id }.toSet()

    mutateState { st ->
      val nextSchedule = when (result.scheduleAction) {
        OnboardingScheduleAction.KEEP_EXISTING -> st.schedule
        OnboardingScheduleAction.LOAD_DEMO -> DefaultHighSchoolPresets
          .demoSchedule(includeSaturday = result.weekDaysCount >= 6)
          .mapValues { (_, dayMap) -> dayMap.filterKeys { it in validPeriodIds } }
          .filterValues { it.isNotEmpty() }
        OnboardingScheduleAction.START_EMPTY -> emptyMap()
      }
      st.copy(
        onboardingCompleted = true,
        weekDaysCount = result.weekDaysCount.coerceIn(5, 7),
        enableOddEvenWeek = result.enableOddEvenWeek,
        semesterStartEpochDay = startEpoch,
        periods = periods,
        schedule = nextSchedule,
        tempOverrideEpochDay = null,
        tempOverrideTargetDayOfWeek = null,
        displayConfig = st.displayConfig.copy(themeTemplateId = result.themeTemplateId),
        examConfig = st.examConfig.copy(
          enabled = result.examEnabled,
          title = result.examTitle.ifBlank { st.examConfig.title },
        ),
        reminderConfig = st.reminderConfig.copy(enabled = result.reminderEnabled),
      )
    }
    clearSubScreens()
    showToast("初始化完成，欢迎使用")
    if (_pendingAnnouncement.value == null) {
      _pendingAnnouncement.value = AnnounceStore.pending(appContext)
    }
  }

  fun skipOnboarding() {
    mutateState(syncAlarm = false) { st -> st.copy(onboardingCompleted = true) }
    showToast("已载入默认配置")
    if (_pendingAnnouncement.value == null) {
      _pendingAnnouncement.value = AnnounceStore.pending(appContext)
    }
  }

  fun reopenOnboarding() {
    clearSubScreens()
    mutateState(syncAlarm = false) { st -> st.copy(onboardingCompleted = false) }
  }

  fun updateDisplayConfig(transform: (DisplayScaleConfig) -> DisplayScaleConfig) {
    mutateState(syncAlarm = false) { st ->
      val nextCfg = transform(st.displayConfig)
      st.copy(
        displayConfig = nextCfg.copy(
          uiScale = nextCfg.uiScale.coerceIn(0.70f, 1.40f),
          fontScale = nextCfg.fontScale.coerceIn(0.80f, 1.30f),
          safePaddingDp = nextCfg.safePaddingDp.coerceIn(0, 20),
        ),
      )
    }
  }

  fun selectThemeTemplate(templateId: String) {
    updateDisplayConfig { it.copy(themeTemplateId = templateId) }
  }

  fun selectLayoutMode(mode: LayoutMode) {
    updateDisplayConfig { it.copy(layoutMode = mode) }
  }

  fun selectSimulatorPreset(preset: SimulatorPreset) {
    updateDisplayConfig { it.copy(simulatorPreset = preset) }
  }

  fun resetDisplayScaleToDefault() {
    updateDisplayConfig { cur ->
      cur.copy(
        uiScale = 1.0f,
        fontScale = 1.0f,
        safePaddingDp = 6,
        isRoundWatch = false,
      )
    }
    showToast("已恢复 100% 标准缩放")
  }

  fun setAutoSyncSubjectMeta(enabled: Boolean) {
    mutateState(syncAlarm = false) { st ->
      st.copy(autoSyncSubjectMeta = enabled)
    }
    showToast(if (enabled) "已开启同类课自动同步教室与老师" else "已关闭同类课自动同步")
  }

  fun setCourseCell(dayOfWeek: Int, periodId: Int, cell: CourseCell?) {
    val curState = _state.value
    val editResult = curState.applyCourseCellEditDetailed(
      dayOfWeek = dayOfWeek,
      periodId = periodId,
      cell = cell,
      syncSameSubject = curState.autoSyncSubjectMeta,
    )
    mutateState { editResult.state }
    if (editResult.syncedMeta && cell != null) {
      val subjectName = editResult.state.subjectById(cell.primarySubjectId)?.fullName
      if (!subjectName.isNullOrBlank()) {
        val hint = if (editResult.syncedOtherCells > 0) {
          "已同步全周「$subjectName」教室与老师（共 ${editResult.syncedOtherCells + 1} 节）"
        } else {
          "已更新「$subjectName」默认教室与老师"
        }
        showToast(hint)
      }
    }
  }

  fun addCustomSubject(
    shortName: String,
    fullName: String,
    paletteKey: String,
    defaultRoom: String,
    defaultTeacher: String,
  ): SubjectItem? {
    val cleanFull = fullName.trim()
    val cleanShort = shortName.trim().ifBlank { cleanFull.take(1) }
    if (cleanFull.isBlank() || cleanShort.isBlank()) return null
    val seq = customSubjectSeq.incrementAndGet()
    val item = SubjectItem(
      id = "custom_${System.currentTimeMillis()}_$seq",
      shortName = cleanShort.take(2),
      fullName = cleanFull.take(8),
      paletteKey = paletteKey,
      defaultRoom = defaultRoom.trim().ifBlank { "本班" },
      defaultTeacher = defaultTeacher.trim(),
    )
    mutateState(syncAlarm = false) { st ->
      st.copy(subjects = st.subjects + item)
    }
    showToast("已添加科目：${item.fullName}")
    return item
  }

  fun deleteCustomSubject(subjectId: String) {
    if (!subjectId.startsWith("custom_")) return
    val target = _state.value.subjectById(subjectId) ?: return
    if (_state.value.subjects.size <= 1) return
    mutateState { st ->
      val nextSchedule = st.schedule.mapValues { (_, dayMap) ->
        dayMap.filterValues { it.primarySubjectId != subjectId }
          .mapValues { (_, cell) ->
            if (cell.evenWeekSubjectId == subjectId) {
              cell.copy(evenWeekSubjectId = null, splitOddEven = false)
            } else cell
          }
      }.filterValues { it.isNotEmpty() }
      st.copy(
        subjects = st.subjects.filterNot { it.id == subjectId },
        schedule = nextSchedule,
      )
    }
    showToast("已删除自定义科目：${target.fullName}")
  }

  fun setTempSwap(targetDayOfWeek: Int?) {
    val todayEpoch = WatchTimeUtils.fromEpochMillis(System.currentTimeMillis()).epochDay
    mutateState { st ->
      if (targetDayOfWeek == null) {
        st.copy(tempOverrideEpochDay = null, tempOverrideTargetDayOfWeek = null)
      } else {
        st.copy(tempOverrideEpochDay = todayEpoch, tempOverrideTargetDayOfWeek = targetDayOfWeek)
      }
    }
    if (targetDayOfWeek == null) {
      showToast("已恢复正常星期课表")
    } else {
      showToast("今日已切为${WatchTimeUtils.dayOfWeekShort(targetDayOfWeek)}课表")
    }
  }

  fun updatePeriod(
    periodId: Int,
    newStartMinute: Int,
    newEndMinute: Int,
    cascadeFollowing: Boolean,
  ) {
    mutateState { st ->
      st.copy(
        periods = PeriodScheduleHelper.adjustPeriods(
          periods = st.periods,
          periodId = periodId,
          newStartMinute = newStartMinute,
          newEndMinute = newEndMinute,
          cascadeFollowing = cascadeFollowing,
        ),
      )
    }
  }

  fun addPeriod(section: DaySection) {
    mutateState { st ->
      val maxId = (st.periods.maxOfOrNull { it.id } ?: 0) + 1
      val lastInSection = st.periods.filter { it.section == section }.maxByOrNull { it.endMinute }
        ?: st.periods.maxByOrNull { it.endMinute }
      val start = ((lastInSection?.endMinute ?: (8 * 60)) + 10).coerceAtMost(PeriodScheduleHelper.MAX_START_MINUTE)
      val end = (start + 45).coerceAtMost(PeriodScheduleHelper.MAX_END_MINUTE)
      val (label, shortTag) = PeriodScheduleHelper.nextAvailableLabel(st.periods, section)
      val nextSlot = PeriodSlot(
        id = maxId,
        label = label,
        shortTag = shortTag,
        section = section,
        startMinute = start,
        endMinute = end,
      )
      st.copy(periods = (st.periods + nextSlot).sortedBy { it.startMinute })
    }
    showToast("已新增${section.displayName}节次")
  }

  fun removePeriod(periodId: Int) {
    if (_state.value.periods.size <= 1) {
      showToast("至少保留 1 节课")
      return
    }
    mutateState { st ->
      val nextSchedule = st.schedule.mapValues { (_, map) -> map - periodId }
      st.copy(
        periods = st.periods.filterNot { it.id == periodId },
        schedule = nextSchedule,
      )
    }
  }

  fun applyPeriodPreset(periods: List<PeriodSlot>, presetTitle: String) {
    mutateState { st ->
      st.copy(periods = periods)
    }
    showToast("已套用$presetTitle")
  }

  fun setCurrentWeekNumber(weekNumber: Int) {
    val todayEpoch = WatchTimeUtils.fromEpochMillis(System.currentTimeMillis()).epochDay
    val startEpoch = WatchTimeUtils.semesterStartForCurrentWeek(todayEpoch, weekNumber)
    mutateState { st ->
      st.copy(semesterStartEpochDay = startEpoch)
    }
  }

  fun setWeekDaysCount(days: Int) {
    mutateState { st ->
      st.copy(weekDaysCount = days.coerceIn(5, 7))
    }
  }

  fun setEnableOddEvenWeek(enabled: Boolean) {
    mutateState { st ->
      st.copy(enableOddEvenWeek = enabled)
    }
    showToast(if (enabled) "已开启单双周轮换" else "已关闭单双周（双周数据仍保留）")
  }

  fun applyGradeQuickPreset(weekDays: Int, enableOddEven: Boolean, title: String) {
    mutateState { st ->
      st.copy(
        weekDaysCount = weekDays.coerceIn(5, 7),
        enableOddEvenWeek = enableOddEven,
      )
    }
    showToast("已切换为$title")
  }

  fun updateExamConfig(config: ExamCountdownConfig) {
    mutateState(syncAlarm = false) { st -> st.copy(examConfig = config) }
  }

  fun updateReminderConfig(config: ReminderConfig) {
    mutateState(syncAlarm = true) { st -> st.copy(reminderConfig = config) }
  }

  fun testVibration() {
    VibrationHelper.vibrateGentle(appContext, _state.value.reminderConfig.doublePulse)
    showToast("已触发静音轻震")
  }

  fun exportJson(): String = TimetableJsonCodec.encode(_state.value)

  fun importJson(raw: String): Boolean {
    val result = TimetableJsonCodec.decode(raw)
    return result.fold(
      onSuccess = { imported ->
        mutateState { imported.copy(onboardingCompleted = true) }
        showToast("课表导入成功")
        true
      },
      onFailure = {
        showToast("导入失败：JSON 格式无效")
        false
      },
    )
  }

  fun restoreDemoSchedule() {
    val cur = _state.value
    val fresh = DefaultHighSchoolPresets.createDefaultState(
      nowMillis = System.currentTimeMillis(),
      onboardingCompleted = true,
    ).copy(
      weekDaysCount = cur.weekDaysCount,
      enableOddEvenWeek = cur.enableOddEvenWeek,
      autoSyncSubjectMeta = cur.autoSyncSubjectMeta,
      displayConfig = cur.displayConfig,
      examConfig = cur.examConfig,
      reminderConfig = cur.reminderConfig,
      schedule = DefaultHighSchoolPresets.demoSchedule(includeSaturday = cur.weekDaysCount >= 6),
    )
    mutateState { fresh }
    showToast("已恢复高中演示课表")
  }

  fun clearAllSchedule() {
    mutateState { st ->
      st.copy(
        schedule = emptyMap(),
        tempOverrideEpochDay = null,
        tempOverrideTargetDayOfWeek = null,
      )
    }
    showToast("已清空全部排课")
  }

  companion object {
    private const val UPDATE_COOLDOWN_MS = 15_000L
  }
}
