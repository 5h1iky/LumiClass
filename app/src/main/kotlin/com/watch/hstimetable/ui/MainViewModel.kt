package com.watch.hstimetable.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.watch.hstimetable.BuildConfig
import com.watch.hstimetable.data.TimetableJsonCodec
import com.watch.hstimetable.data.TimetableRepository
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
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
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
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

data class OnboardingResult(
  val themeTemplateId: String,
  val weekDaysCount: Int,
  val enableOddEvenWeek: Boolean,
  val currentWeekNumber: Int,
  val periods: List<PeriodSlot>,
  val loadDemoCourses: Boolean,
  val examEnabled: Boolean,
  val examTitle: String,
  val reminderEnabled: Boolean,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = TimetableRepository(appContext)

  private val _state = MutableStateFlow(repository.load())
  val state: StateFlow<TimetableState> = _state.asStateFlow()

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
  val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

  private val _backStack = MutableStateFlow<List<SubScreenRoute>>(emptyList())
  val backStack: StateFlow<List<SubScreenRoute>> = _backStack.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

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
    ClassReminderScheduler.sync(appContext, _state.value)
    viewModelScope.launch {
      while (isActive) {
        delay(1_000L)
        _nowMillis.value = System.currentTimeMillis()
      }
    }
    // 启动静默拉取一次公告（离线或失败自动静默）
    refreshAnnouncementOnLaunch()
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

  fun checkUpdatesAndAnnouncement() {
    if (_updateState.value.isChecking) return
    _updateState.update { it.copy(isChecking = true) }
    viewModelScope.launch {
      val announceDeferred = async { AnnounceStore.refresh(appContext, force = true) }
      val releaseDeferred = async { UpdateChecker.fetchLatest() }
      val latestAnnounce = announceDeferred.await()
      val latestRelease = releaseDeferred.await()
      _currentAnnouncement.value = latestAnnounce
      _updateState.value = UpdateCheckUiState(
        isChecking = false,
        hasChecked = true,
        latestInfo = latestRelease,
      )
    }
  }

  fun openSubScreen(route: SubScreenRoute) {
    _backStack.update { it + route }
  }

  fun popSubScreen() {
    _backStack.update { if (it.isNotEmpty()) it.dropLast(1) else it }
  }

  fun clearSubScreens() {
    _backStack.value = emptyList()
  }

  fun showToast(message: String) {
    _toastMessage.value = message
    viewModelScope.launch {
      delay(2_200L)
      if (_toastMessage.value == message) {
        _toastMessage.value = null
      }
    }
  }

  private fun mutateState(
    syncAlarm: Boolean = true,
    transform: (TimetableState) -> TimetableState,
  ) {
    val updated = transform(_state.value)
    _state.value = updated
    repository.save(updated)
    if (syncAlarm) {
      ClassReminderScheduler.sync(appContext, updated, _nowMillis.value)
    }
  }

  fun completeOnboarding(result: OnboardingResult) {
    val todayEpoch = WatchTimeUtils.fromEpochMillis(_nowMillis.value).epochDay
    val startEpoch = WatchTimeUtils.semesterStartForCurrentWeek(todayEpoch, result.currentWeekNumber)
    val periods = result.periods.ifEmpty { DefaultHighSchoolPresets.standard12Periods() }
      .sortedBy { it.startMinute }
    val validPeriodIds = periods.map { it.id }.toSet()
    val schedule = if (result.loadDemoCourses) {
      DefaultHighSchoolPresets.demoSchedule(includeSaturday = result.weekDaysCount >= 6)
        .mapValues { (_, dayMap) -> dayMap.filterKeys { it in validPeriodIds } }
        .filterValues { it.isNotEmpty() }
    } else {
      emptyMap()
    }

    mutateState { st ->
      st.copy(
        onboardingCompleted = true,
        weekDaysCount = result.weekDaysCount.coerceIn(5, 7),
        enableOddEvenWeek = result.enableOddEvenWeek,
        semesterStartEpochDay = startEpoch,
        periods = periods,
        schedule = schedule,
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
    val prevCell = curState.schedule[dayOfWeek]?.get(periodId)
    val shouldHintSync = cell != null && curState.autoSyncSubjectMeta && (
      cell.room.isNotBlank() ||
        cell.teacher.isNotBlank() ||
        (prevCell != null && prevCell.primarySubjectId == cell.primarySubjectId && (prevCell.room.isNotBlank() || prevCell.teacher.isNotBlank()))
      )
    val subjectName = cell?.let { curState.subjectById(it.primarySubjectId)?.fullName }
    mutateState { st ->
      st.applyCourseCellEdit(
        dayOfWeek = dayOfWeek,
        periodId = periodId,
        cell = cell,
        syncSameSubject = st.autoSyncSubjectMeta,
      )
    }
    if (shouldHintSync && !subjectName.isNullOrBlank()) {
      showToast("已同步全周「$subjectName」教室与老师")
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
    val item = SubjectItem(
      id = "custom_${System.currentTimeMillis()}",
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

  fun setTempSwap(targetDayOfWeek: Int?) {
    val todayEpoch = WatchTimeUtils.fromEpochMillis(_nowMillis.value).epochDay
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
      val sorted = st.periods.sortedBy { it.startMinute }
      val idx = sorted.indexOfFirst { it.id == periodId }
      if (idx == -1) return@mutateState st
      val old = sorted[idx]
      val clampedStart = newStartMinute.coerceIn(5 * 60, 23 * 60)
      val clampedEnd = newEndMinute.coerceIn(clampedStart + 10, 23 * 60 + 50)
      val deltaEnd = clampedEnd - old.endMinute
      val updated = sorted.mapIndexed { i, slot ->
        when {
          i == idx -> slot.copy(startMinute = clampedStart, endMinute = clampedEnd)
          cascadeFollowing && i > idx -> {
            val s = (slot.startMinute + deltaEnd).coerceIn(5 * 60, 23 * 60 + 40)
            val e = (slot.endMinute + deltaEnd).coerceIn(s + 10, 23 * 60 + 55)
            slot.copy(startMinute = s, endMinute = e)
          }
          else -> slot
        }
      }
      st.copy(periods = updated)
    }
  }

  fun addPeriod(section: DaySection) {
    mutateState { st ->
      val maxId = (st.periods.maxOfOrNull { it.id } ?: 0) + 1
      val lastInSection = st.periods.filter { it.section == section }.maxByOrNull { it.endMinute }
        ?: st.periods.maxByOrNull { it.endMinute }
      val start = ((lastInSection?.endMinute ?: (8 * 60)) + 10).coerceAtMost(23 * 60)
      val end = (start + 45).coerceAtMost(23 * 60 + 50)
      val countInSection = st.periods.count { it.section == section } + 1
      val (label, shortTag) = when (section) {
        DaySection.MORNING_READ -> "早读$countInSection" to "早$countInSection"
        DaySection.MORNING -> "上午$countInSection" to "上$countInSection"
        DaySection.AFTERNOON -> "下午$countInSection" to "下$countInSection"
        DaySection.EVENING -> "晚$countInSection" to "晚$countInSection"
      }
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
    val todayEpoch = WatchTimeUtils.fromEpochMillis(_nowMillis.value).epochDay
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
    val fresh = DefaultHighSchoolPresets.createDefaultState(_nowMillis.value, onboardingCompleted = true).copy(
      weekDaysCount = cur.weekDaysCount,
      enableOddEvenWeek = cur.enableOddEvenWeek,
      displayConfig = cur.displayConfig,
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
}
