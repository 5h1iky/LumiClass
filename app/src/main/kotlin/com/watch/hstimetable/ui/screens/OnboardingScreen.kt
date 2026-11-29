package com.watch.hstimetable.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.domain.PeriodScheduleHelper
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.DisplayScaleConfig
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.OnboardingResult
import com.watch.hstimetable.ui.OnboardingScheduleAction
import com.watch.hstimetable.ui.theme.AuroraWatchBackground
import com.watch.hstimetable.ui.theme.GradientSubjectBadge
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.LuminousProgressBar
import com.watch.hstimetable.ui.theme.SubjectPalette
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.ThemeTemplateRegistry
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchTogglePill
import kotlin.math.roundToInt

/**
 * 5 步初始化引导向导（同时适配手表 372×430 与手机大屏）：
 * 第 1 步：界面缩放、字号与安全边距校准（先调舒适再看后续界面）
 * 第 2 步：视觉主题模板（正方圆角宝石块实时换肤预览）
 * 第 3 步：年级周休（5/6/7天）与单双周独立开关（选中外框仅绑天数，不因关闭单双周消失）
 * 第 4 步：作息模板选择 & 每节课默认时间确认与当场微调
 * 第 5 步：初始排课、考试倒计时与课堂静音偏好
 */
@Composable
fun OnboardingScreen(
  initialState: TimetableState,
  isPhoneLayout: Boolean,
  onUpdateDisplayConfig: ((DisplayScaleConfig) -> DisplayScaleConfig) -> Unit,
  onPreviewTheme: (String) -> Unit,
  onComplete: (OnboardingResult) -> Unit,
  onSkip: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val displayCfg = initialState.displayConfig
  val hasExistingSchedule = remember { initialState.schedule.isNotEmpty() }
  val initialWeekNum = remember {
    val todayEpoch = WatchTimeUtils.fromEpochMillis(System.currentTimeMillis()).epochDay
    WatchTimeUtils.computeWeekNumber(todayEpoch, initialState.semesterStartEpochDay).coerceIn(1, 30)
  }

  var step by remember { mutableIntStateOf(0) }
  var selectedThemeId by remember { mutableStateOf(displayCfg.themeTemplateId) }
  var weekDays by remember { mutableIntStateOf(initialState.weekDaysCount.coerceIn(5, 7)) }
  var enableOddEven by remember { mutableStateOf(initialState.enableOddEvenWeek) }
  var currentWeek by remember { mutableIntStateOf(initialWeekNum) }

  var useBoarding12 by remember { mutableStateOf(initialState.periods.size >= 10) }
  var draftPeriods by remember {
    mutableStateOf(
      if (initialState.periods.isNotEmpty()) initialState.periods.sortedBy { it.startMinute }
      else DefaultHighSchoolPresets.standard12Periods(),
    )
  }
  var expandedPeriodId by remember { mutableIntStateOf(-1) }
  var cascadeShift by remember { mutableStateOf(true) }

  var scheduleAction by remember {
    mutableStateOf(
      if (hasExistingSchedule) OnboardingScheduleAction.KEEP_EXISTING else OnboardingScheduleAction.LOAD_DEMO,
    )
  }
  var examEnabled by remember { mutableStateOf(initialState.examConfig.enabled) }
  var examTitle by remember { mutableStateOf(initialState.examConfig.title.ifBlank { "期末考" }) }
  var reminderEnabled by remember { mutableStateOf(initialState.reminderConfig.enabled) }

  BackHandler(enabled = step > 0) {
    step -= 1
  }

  val totalSteps = 5
  val scrollState = rememberScrollState()

  LaunchedEffect(step) {
    scrollState.scrollTo(0)
  }

  val titleSize = if (isPhoneLayout) 20.sp else 12.sp
  val bodySize = if (isPhoneLayout) 13.sp else 8.8.sp
  val cardTitleSize = if (isPhoneLayout) 14.5.sp else 10.5.sp
  val cardSubSize = if (isPhoneLayout) 11.5.sp else 8.2.sp
  val hPad = if (isPhoneLayout) 16.dp else 5.dp
  val vGap = if (isPhoneLayout) 9.dp else 5.dp

  fun adjustDraftPeriod(periodId: Int, newStart: Int, newEnd: Int) {
    draftPeriods = PeriodScheduleHelper.adjustPeriods(
      periods = draftPeriods,
      periodId = periodId,
      newStartMinute = newStart,
      newEndMinute = newEnd,
      cascadeFollowing = cascadeShift,
    )
  }

  AuroraWatchBackground(accentPaletteKey = "brand") {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .then(if (isPhoneLayout) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
        .padding(horizontal = hPad, vertical = if (isPhoneLayout) 12.dp else 4.dp),
      verticalArrangement = Arrangement.spacedBy(vGap),
    ) {
      // 顶部步骤进度指示条 + 跳过
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(totalSteps) { idx ->
            val active = idx <= step
            Box(
              modifier = Modifier
                .height(if (isPhoneLayout) 6.dp else 4.dp)
                .clip(CircleShape)
                .background(if (active) brand.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
                .padding(horizontal = if (idx == step) (if (isPhoneLayout) 13.dp else 7.dp) else (if (isPhoneLayout) 5.dp else 3.5.dp)),
            )
          }
          Text(
            text = "${step + 1}/$totalSteps",
            color = WatchColors.TextSecondary,
            fontSize = if (isPhoneLayout) 12.sp else 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp),
          )
        }

        Text(
          text = "跳过",
          color = WatchColors.TextSecondary,
          fontSize = if (isPhoneLayout) 13.sp else 9.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onSkip)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        )
      }

      // 主内容滚动区
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(end = if (isPhoneLayout) 4.dp else 5.dp),
          verticalArrangement = Arrangement.spacedBy(vGap),
        ) {
          when (step) {
            // 第 1 步：先调整界面缩放与字号，确保看清后续界面
            0 -> {
              val uiPct = (displayCfg.uiScale * 100).roundToInt()
              val fontPct = (displayCfg.fontScale * 100).roundToInt()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "先调整舒服的显示比例",
                  color = WatchColors.TextPrimary,
                  fontSize = titleSize,
                  fontWeight = FontWeight.ExtraBold,
                )
                if (uiPct != 100 || fontPct != 100 || displayCfg.safePaddingDp != 6) {
                  Text(
                    text = "恢复 100%",
                    color = brand.softTextColor,
                    fontSize = if (isPhoneLayout) 12.5.sp else 8.8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable {
                        onUpdateDisplayConfig { it.copy(uiScale = 1.0f, fontScale = 1.0f, safePaddingDp = 6) }
                      }
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = if (isPhoneLayout) {
                  "调节全局界面缩放与字号大小，本页实时生效（以后也可在设置中随时调整）"
                } else {
                  "先调好手表缩放与字号，让卡片与文字清晰不裁切，再继续设置主题"
                },
                color = WatchColors.TextSecondary,
                fontSize = bodySize,
              )

              // 实时缩放预览卡片（随 LocalDensity 同步实时缩放）
              TexturedGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                accentPalette = brand,
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isPhoneLayout) 14.dp else 9.dp, vertical = if (isPhoneLayout) 12.dp else 7.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      modifier = Modifier.weight(1f),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      GradientSubjectBadge(
                        shortName = "数",
                        palette = theme.paletteFor("mist_blue"),
                        size = if (isPhoneLayout) 36.dp else 22.dp,
                        fontSize = if (isPhoneLayout) 15.sp else 10.sp,
                      )
                      Column {
                        Text(
                          text = "数学 · 实时缩放预览",
                          color = WatchColors.TextPrimary,
                          fontSize = if (isPhoneLayout) 15.sp else 11.5.sp,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                        )
                        Text(
                          text = "本班 · 剩余 14:32 · 字号 $fontPct%",
                          color = brand.softTextColor,
                          fontSize = if (isPhoneLayout) 12.sp else 8.5.sp,
                          maxLines = 1,
                        )
                      }
                    }
                    Text(
                      text = "$uiPct%",
                      color = WatchColors.TextPrimary,
                      fontSize = if (isPhoneLayout) 16.sp else 12.sp,
                      fontWeight = FontWeight.ExtraBold,
                    )
                  }
                  LuminousProgressBar(progress = 0.68f, palette = brand, height = if (isPhoneLayout) 6.dp else 4.5.dp)
                }
              }

              // 快捷缩放档位
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf("紧凑 85%" to 0.85f, "标准 100%" to 1.00f, "舒适 115%" to 1.15f).forEach { (label, v) ->
                  val sel = kotlin.math.abs(displayCfg.uiScale - v) < 0.02f
                  WizardChip(
                    label = label,
                    selected = sel,
                    isPhone = isPhoneLayout,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpdateDisplayConfig { it.copy(uiScale = v) } },
                  )
                }
              }

              WizardStepperCard(
                title = "全局界面缩放",
                subtitle = "卡片、按钮与图标同步等比缩放",
                valueText = "$uiPct%",
                accentPalette = brand,
                isPhone = isPhoneLayout,
                onDecrement = {
                  onUpdateDisplayConfig { it.copy(uiScale = ((it.uiScale * 100).roundToInt() - 5) / 100f) }
                },
                onIncrement = {
                  onUpdateDisplayConfig { it.copy(uiScale = ((it.uiScale * 100).roundToInt() + 5) / 100f) }
                },
              )

              WizardStepperCard(
                title = "文字字号微调",
                subtitle = "独立微调课程文字大小",
                valueText = "$fontPct%",
                accentPalette = theme.paletteFor("iris"),
                isPhone = isPhoneLayout,
                onDecrement = {
                  onUpdateDisplayConfig { it.copy(fontScale = ((it.fontScale * 100).roundToInt() - 5) / 100f) }
                },
                onIncrement = {
                  onUpdateDisplayConfig { it.copy(fontScale = ((it.fontScale * 100).roundToInt() + 5) / 100f) }
                },
              )

              if (!isPhoneLayout) {
                WizardStepperCard(
                  title = "四角安全边距",
                  subtitle = "防止大圆角手表裁切角落文字",
                  valueText = "${displayCfg.safePaddingDp}dp",
                  accentPalette = theme.paletteFor("jade"),
                  isPhone = false,
                  onDecrement = {
                    onUpdateDisplayConfig { it.copy(safePaddingDp = (it.safePaddingDp - 2).coerceAtLeast(0)) }
                  },
                  onIncrement = {
                    onUpdateDisplayConfig { it.copy(safePaddingDp = (it.safePaddingDp + 2).coerceAtMost(20)) }
                  },
                )
              }
            }

            // 第 2 步：选择界面主题模板（正方圆角宝石块实时预览）
            1 -> {
              Text(
                text = "选择界面视觉模板",
                color = WatchColors.TextPrimary,
                fontSize = titleSize,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "点击即可实时换肤预览，以后随时可在设置中切换或扩展",
                color = WatchColors.TextSecondary,
                fontSize = bodySize,
              )
              ThemeTemplateRegistry.all.forEach { spec ->
                ThemePreviewCard(
                  spec = spec,
                  selected = selectedThemeId == spec.id,
                  isLargeCard = isPhoneLayout,
                  onClick = {
                    selectedThemeId = spec.id
                    onPreviewTheme(spec.id)
                  },
                )
              }
            }

            // 第 3 步：年级周休制度 + 单双周独立开关（选中外框只绑定 weekDays！）
            2 -> {
              Text(
                text = "你的周休与单双周设置",
                color = WatchColors.TextPrimary,
                fontSize = titleSize,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "先选每周上课天数，下方的单双周开关可随时独立调整",
                color = WatchColors.TextSecondary,
                fontSize = bodySize,
              )

              WizardOptionCard(
                title = "5 天双休模式（高一 / 高二常见）",
                subtitle = "周一至周五上课 · 推荐关闭单双周",
                selected = weekDays == 5,
                titleSize = cardTitleSize,
                subSize = cardSubSize,
                onClick = {
                  weekDays = 5
                  enableOddEven = false
                },
              )
              WizardOptionCard(
                title = "6 天单休模式（含周六，高三常见）",
                subtitle = "周一至周六上课 · 可按需开/关单双周",
                selected = weekDays == 6,
                titleSize = cardTitleSize,
                subSize = cardSubSize,
                onClick = {
                  weekDays = 6
                  enableOddEven = true
                },
              )
              WizardOptionCard(
                title = "7 天住校模式（含周日返校）",
                subtitle = "周一至周日排课 · 适合周日晚自习/周测",
                selected = weekDays == 7,
                titleSize = cardTitleSize,
                subSize = cardSubSize,
                onClick = {
                  weekDays = 7
                  enableOddEven = true
                },
              )

              // 独立单双周开关（关闭它绝不会让上面的 5/6/7 天选框消失！）
              TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isPhoneLayout) 14.dp else 9.dp, vertical = if (isPhoneLayout) 12.dp else 7.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                      text = "单双周轮换功能（独立开关）",
                      color = WatchColors.TextPrimary,
                      fontSize = cardTitleSize,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = if (enableOddEven) {
                        "已开启 · 当前第${currentWeek}周（${if (currentWeek % 2 == 0) "双周" else "单周"}）"
                      } else {
                        "已关闭 · 仅使用每周固定课表，仍保持 ${weekDays} 天制"
                      },
                      color = WatchColors.TextSecondary,
                      fontSize = cardSubSize,
                    )
                  }
                  WatchTogglePill(
                    checked = enableOddEven,
                    onCheckedChange = { enableOddEven = it },
                    palette = brand,
                    large = isPhoneLayout,
                  )
                }
              }

              if (enableOddEven) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  WizardChip(
                    label = "本周是单周",
                    selected = currentWeek % 2 == 1,
                    isPhone = isPhoneLayout,
                    modifier = Modifier.weight(1f),
                    onClick = { currentWeek = 1 },
                  )
                  WizardChip(
                    label = "本周是双周",
                    selected = currentWeek % 2 == 0,
                    isPhone = isPhoneLayout,
                    modifier = Modifier.weight(1f),
                    onClick = { currentWeek = 2 },
                  )
                }
              }
            }

            // 第 4 步：作息模板选择 + 当场确认/微调每节课起止时间
            3 -> {
              Text(
                text = "核对每节课作息时间",
                color = WatchColors.TextPrimary,
                fontSize = titleSize,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "各地学校作息略有差异，点任意一节可当场微调；默认无误直接下一步",
                color = WatchColors.TextSecondary,
                fontSize = bodySize,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                WizardChip(
                  label = "住校 12 节(含晚自习)",
                  selected = useBoarding12,
                  isPhone = isPhoneLayout,
                  modifier = Modifier.weight(1f),
                  onClick = {
                    useBoarding12 = true
                    draftPeriods = DefaultHighSchoolPresets.standard12Periods()
                    expandedPeriodId = -1
                  },
                )
                WizardChip(
                  label = "走读 9 节(无晚自习)",
                  selected = !useBoarding12,
                  isPhone = isPhoneLayout,
                  modifier = Modifier.weight(1f),
                  onClick = {
                    useBoarding12 = false
                    draftPeriods = DefaultHighSchoolPresets.daySchool9Periods()
                    expandedPeriodId = -1
                  },
                )
              }

              // 顺延开关
              TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isPhoneLayout) 12.dp else 8.dp, vertical = if (isPhoneLayout) 8.dp else 5.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "改时间时自动顺延后续节次",
                    color = WatchColors.TextPrimary,
                    fontSize = if (isPhoneLayout) 13.sp else 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                  WatchTogglePill(
                    checked = cascadeShift,
                    onCheckedChange = { cascadeShift = it },
                    palette = brand,
                    large = isPhoneLayout,
                  )
                }
              }

              // 每节课默认时间核对与展开微调列表
              draftPeriods.forEach { slot ->
                val expanded = expandedPeriodId == slot.id
                TexturedGlassCard(
                  modifier = Modifier.fillMaxWidth(),
                  cornerRadius = 11.dp,
                  accentPalette = if (expanded) brand else null,
                  onClick = { expandedPeriodId = if (expanded) -1 else slot.id },
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = if (isPhoneLayout) 12.dp else 8.dp, vertical = if (isPhoneLayout) 9.dp else 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = PeriodScheduleHelper.formatSlotTitle(slot),
                        color = WatchColors.TextPrimary,
                        fontSize = if (isPhoneLayout) 13.5.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = "${WatchTimeUtils.formatMinuteOfDay(slot.startMinute)} - ${WatchTimeUtils.formatMinuteOfDay(slot.endMinute)}${if (expanded) " · 收起" else " · 调整"}",
                        color = if (expanded) brand.softTextColor else WatchColors.TextSecondary,
                        fontSize = if (isPhoneLayout) 12.5.sp else 9.2.sp,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    if (expanded) {
                      WizardTimeStepRow(
                        label = "开始",
                        value = WatchTimeUtils.formatMinuteOfDay(slot.startMinute),
                        isPhone = isPhoneLayout,
                        onDelta = { d -> adjustDraftPeriod(slot.id, slot.startMinute + d, slot.endMinute + d) },
                      )
                      WizardTimeStepRow(
                        label = "结束",
                        value = WatchTimeUtils.formatMinuteOfDay(slot.endMinute),
                        isPhone = isPhoneLayout,
                        onDelta = { d -> adjustDraftPeriod(slot.id, slot.startMinute, slot.endMinute + d) },
                      )
                    }
                  }
                }
              }
            }

            // 第 5 步：初始排课、考试倒计时与课堂静音
            else -> {
              Text(
                text = "最后一步：初始课表与提醒",
                color = WatchColors.TextPrimary,
                fontSize = titleSize,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "选好即可进入主界面，所有配置之后均可随时调整",
                color = WatchColors.TextSecondary,
                fontSize = bodySize,
              )

              Text(
                text = "初始排课内容",
                color = WatchColors.TextSecondary,
                fontSize = bodySize,
                fontWeight = FontWeight.SemiBold,
              )
              if (hasExistingSchedule) {
                WizardChip(
                  label = "保留我现有的排课（推荐）",
                  selected = scheduleAction == OnboardingScheduleAction.KEEP_EXISTING,
                  isPhone = isPhoneLayout,
                  modifier = Modifier.fillMaxWidth(),
                  onClick = { scheduleAction = OnboardingScheduleAction.KEEP_EXISTING },
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                WizardChip(
                  label = "载入高中演示课表",
                  selected = scheduleAction == OnboardingScheduleAction.LOAD_DEMO,
                  isPhone = isPhoneLayout,
                  modifier = Modifier.weight(1f),
                  onClick = { scheduleAction = OnboardingScheduleAction.LOAD_DEMO },
                )
                WizardChip(
                  label = "从空白课表开始",
                  selected = scheduleAction == OnboardingScheduleAction.START_EMPTY,
                  isPhone = isPhoneLayout,
                  modifier = Modifier.weight(1f),
                  onClick = { scheduleAction = OnboardingScheduleAction.START_EMPTY },
                )
              }

              TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isPhoneLayout) 14.dp else 9.dp, vertical = if (isPhoneLayout) 12.dp else 7.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "首页目标考试倒计时",
                    color = WatchColors.TextPrimary,
                    fontSize = cardTitleSize,
                    fontWeight = FontWeight.Bold,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    listOf("高考", "期末考", "月考", "关闭").forEach { item ->
                      val sel = if (item == "关闭") !examEnabled else (examEnabled && examTitle == item)
                      WizardChip(
                        label = item,
                        selected = sel,
                        isPhone = isPhoneLayout,
                        modifier = Modifier.weight(1f),
                        onClick = {
                          if (item == "关闭") {
                            examEnabled = false
                          } else {
                            examEnabled = true
                            examTitle = item
                          }
                        },
                      )
                    }
                  }
                }
              }

              TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isPhoneLayout) 14.dp else 9.dp, vertical = if (isPhoneLayout) 12.dp else 7.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                      text = "课前 2 分钟静音轻震",
                      color = WatchColors.TextPrimary,
                      fontSize = cardTitleSize,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "绝不发声响铃，仅手腕轻震提醒换教室",
                      color = WatchColors.TextSecondary,
                      fontSize = cardSubSize,
                    )
                  }
                  WatchTogglePill(
                    checked = reminderEnabled,
                    onCheckedChange = { reminderEnabled = it },
                    palette = brand,
                    large = isPhoneLayout,
                  )
                }
              }

              Spacer(modifier = Modifier.height(2.dp))
            }
          }
        }

        WatchSlimScrollbar(
          scrollState = scrollState,
          modifier = Modifier.align(Alignment.CenterEnd),
        )
      }

      // 底部导航按钮行
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isPhoneLayout) 10.dp else 6.dp),
      ) {
        if (step > 0) {
          val backShape = RoundedCornerShape(if (isPhoneLayout) 14.dp else 11.dp)
          Box(
            modifier = Modifier
              .weight(0.75f)
              .clip(backShape)
              .background(WatchColors.PillBgBrush)
              .border(0.75.dp, WatchColors.GlassBorderHigh, backShape)
              .clickable { step -= 1 }
              .padding(vertical = if (isPhoneLayout) 13.dp else 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "上一步",
              color = WatchColors.TextPrimary,
              fontSize = if (isPhoneLayout) 14.sp else 10.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        val nextShape = RoundedCornerShape(if (isPhoneLayout) 14.dp else 11.dp)
        Box(
          modifier = Modifier
            .weight(1.35f)
            .clip(nextShape)
            .background(brand.horizontalBrush(0.96f))
            .border(0.8.dp, Color.White.copy(alpha = 0.35f), nextShape)
            .clickable {
              if (step < totalSteps - 1) {
                step += 1
              } else {
                onComplete(
                  OnboardingResult(
                    themeTemplateId = selectedThemeId,
                    weekDaysCount = weekDays,
                    enableOddEvenWeek = enableOddEven,
                    currentWeekNumber = currentWeek,
                    periods = draftPeriods,
                    scheduleAction = scheduleAction,
                    examEnabled = examEnabled,
                    examTitle = examTitle,
                    reminderEnabled = reminderEnabled,
                  ),
                )
              }
            }
            .padding(vertical = if (isPhoneLayout) 13.dp else 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = when (step) {
              3 -> "作息无误，下一步"
              totalSteps - 1 -> "完成设置，开始使用"
              else -> "下一步"
            },
            color = theme.onBrandFill,
            fontSize = if (isPhoneLayout) 14.5.sp else 10.sp,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }
  }
}

@Composable
private fun WizardStepperCard(
  title: String,
  subtitle: String,
  valueText: String,
  accentPalette: SubjectPalette,
  isPhone: Boolean,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val effective = if (theme.isMonochrome) theme.brandPaletteSpec else accentPalette
  val btnW = if (isPhone) 34.dp else 24.dp
  val btnH = if (isPhone) 30.dp else 22.dp
  val btnShape = RoundedCornerShape(if (isPhone) 10.dp else 8.dp)

  TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (isPhone) 14.dp else 8.dp,
          vertical = if (isPhone) 11.dp else 6.dp,
        ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = title,
          color = WatchColors.TextPrimary,
          fontSize = if (isPhone) 14.5.sp else 10.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          color = WatchColors.TextSecondary,
          fontSize = if (isPhone) 11.5.sp else 8.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isPhone) 8.dp else 4.dp),
      ) {
        Box(
          modifier = Modifier
            .size(width = btnW, height = btnH)
            .clip(btnShape)
            .background(theme.pillBgBrush)
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), btnShape)
            .clickable(onClick = onDecrement),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "−",
            color = Color.White,
            fontSize = if (isPhone) 16.sp else 13.sp,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text = valueText,
          color = effective.softTextColor,
          fontSize = if (isPhone) 14.sp else 10.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        Box(
          modifier = Modifier
            .size(width = btnW, height = btnH)
            .clip(btnShape)
            .background(effective.diagonalBrush(0.95f))
            .border(0.75.dp, Color.White.copy(alpha = 0.30f), btnShape)
            .clickable(onClick = onIncrement),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "+",
            color = if (theme.isMonochrome) theme.onBrandFill else Color.White,
            fontSize = if (isPhone) 16.sp else 13.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun WizardTimeStepRow(
  label: String,
  value: String,
  isPhone: Boolean,
  onDelta: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = "$label $value",
      color = WatchColors.TextSecondary,
      fontSize = if (isPhone) 12.5.sp else 9.sp,
      fontWeight = FontWeight.Medium,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(if (isPhone) 6.dp else 3.dp)) {
      listOf("-5" to -5, "-1" to -1, "+1" to 1, "+5" to 5).forEach { (text, delta) ->
        val shape = RoundedCornerShape(8.dp)
        Box(
          modifier = Modifier
            .clip(shape)
            .background(WatchColors.PillBgBrush)
            .border(0.6.dp, Color.White.copy(alpha = 0.16f), shape)
            .clickable { onDelta(delta) }
            .padding(horizontal = if (isPhone) 10.dp else 6.dp, vertical = if (isPhone) 5.dp else 3.5.dp),
        ) {
          Text(
            text = text,
            color = WatchColors.TextPrimary,
            fontSize = if (isPhone) 12.sp else 8.8.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun WizardOptionCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  titleSize: TextUnit,
  subSize: TextUnit,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  TexturedGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 12.dp,
    accentPalette = if (selected) brand else null,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 11.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        color = if (selected && !theme.isMonochrome) brand.softTextColor else WatchColors.TextPrimary,
        fontSize = titleSize,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = subtitle,
        color = WatchColors.TextSecondary,
        fontSize = subSize,
      )
    }
  }
}

@Composable
private fun WizardChip(
  label: String,
  selected: Boolean,
  isPhone: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val brand = theme.brandPaletteSpec
  val shape = RoundedCornerShape(if (isPhone) 11.dp else 9.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(if (selected) brand.horizontalBrush(0.96f) else WatchColors.PillBgBrush)
      .border(0.7.dp, Color.White.copy(alpha = if (selected) 0.42f else 0.14f), shape)
      .clickable(onClick = onClick)
      .padding(vertical = if (isPhone) 10.dp else 6.dp, horizontal = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
      fontSize = if (isPhone) 12.sp else 8.8.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}
