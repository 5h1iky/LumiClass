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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.CourseCell
import com.watch.hstimetable.model.SubjectItem
import com.watch.hstimetable.model.TimetableState
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.SubjectPalettes
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar
import com.watch.hstimetable.ui.theme.WatchTogglePill

@Composable
fun CourseEditorScreen(
  state: TimetableState,
  dayOfWeek: Int,
  periodId: Int,
  onSaveCell: (CourseCell?) -> Unit,
  onAddSubject: (shortName: String, fullName: String, paletteKey: String, room: String, teacher: String) -> SubjectItem?,
  onDeleteCustomSubject: (String) -> Unit,
  onToggleAutoSyncSubjectMeta: (Boolean) -> Unit,
  onBack: () -> Unit,
) {
  val period = state.periods.firstOrNull { it.id == periodId }
  val existing = state.schedule[dayOfWeek]?.get(periodId)

  var primarySubId by remember(dayOfWeek, periodId) {
    mutableStateOf(existing?.primarySubjectId ?: state.subjects.firstOrNull()?.id.orEmpty())
  }
  val initialSubject = state.subjectById(primarySubId)
  var splitOddEven by remember(dayOfWeek, periodId) {
    mutableStateOf(existing?.splitOddEven ?: false)
  }
  var evenSubId by remember(dayOfWeek, periodId) {
    mutableStateOf(existing?.evenWeekSubjectId ?: primarySubId)
  }
  var pickingForEven by remember { mutableStateOf(false) }

  var room by remember(dayOfWeek, periodId) {
    mutableStateOf(existing?.room?.ifBlank { initialSubject?.defaultRoom.orEmpty() } ?: initialSubject?.defaultRoom.orEmpty())
  }
  var teacher by remember(dayOfWeek, periodId) {
    mutableStateOf(existing?.teacher?.ifBlank { initialSubject?.defaultTeacher.orEmpty() } ?: initialSubject?.defaultTeacher.orEmpty())
  }
  var noteTag by remember(dayOfWeek, periodId) { mutableStateOf(existing?.noteTag.orEmpty()) }

  var showAddSubjectPanel by remember { mutableStateOf(false) }
  var newSubFull by remember { mutableStateOf("") }
  var newSubShort by remember { mutableStateOf("") }
  var newSubPalette by remember { mutableStateOf("cyan_indigo") }

  val theme = LocalWatchTheme.current
  val primarySubject = state.subjectById(primarySubId)
  val evenSubject = state.subjectById(evenSubId)
  val activePaletteKey = primarySubject?.paletteKey ?: "brand"
  val activePalette = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor(activePaletteKey)
  val scrollState = rememberScrollState()

  val title = "${WatchTimeUtils.dayOfWeekShort(dayOfWeek)} · ${period?.label ?: "课程编辑"}"

  GestureSubScreenContainer(
    title = title,
    accentPaletteKey = activePaletteKey,
    onBack = onBack,
    rightAction = {
      val saveShape = RoundedCornerShape(11.dp)
      Box(
        modifier = Modifier
          .clip(saveShape)
          .background(activePalette.horizontalBrush(0.95f))
          .border(0.7.dp, Color.White.copy(alpha = 0.32f), saveShape)
          .clickable {
            if (primarySubId.isBlank()) {
              onSaveCell(null)
            } else {
              onSaveCell(
                CourseCell(
                  primarySubjectId = primarySubId,
                  evenWeekSubjectId = if (state.enableOddEvenWeek && splitOddEven) evenSubId else existing?.evenWeekSubjectId,
                  splitOddEven = if (state.enableOddEvenWeek) splitOddEven else (existing?.splitOddEven ?: false),
                  room = room.trim(),
                  teacher = teacher.trim(),
                  noteTag = noteTag.trim(),
                ),
              )
            }
            onBack()
          }
          .padding(horizontal = 9.dp, vertical = 5.dp),
      ) {
        Text(
          text = "保存",
          color = theme.onBrandFill,
          fontSize = 10.sp,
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
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        // 仅当全局开启单双周功能时才显示单双周分设开关
        if (state.enableOddEvenWeek) {
          TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "区分单周 / 双周不同课",
                  color = WatchColors.TextPrimary,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.SemiBold,
                )
                WatchTogglePill(
                  checked = splitOddEven,
                  onCheckedChange = {
                    splitOddEven = it
                    if (!it) pickingForEven = false
                  },
                  palette = activePalette,
                )
              }
              if (splitOddEven) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  WeekSlotTab(
                    label = "单周：${primarySubject?.fullName ?: "未选"}",
                    selected = !pickingForEven,
                    paletteKey = primarySubject?.paletteKey ?: "coral",
                    modifier = Modifier.weight(1f),
                    onClick = { pickingForEven = false },
                  )
                  WeekSlotTab(
                    label = "双周：${evenSubject?.fullName ?: "未选"}",
                    selected = pickingForEven,
                    paletteKey = evenSubject?.paletteKey ?: "jade",
                    modifier = Modifier.weight(1f),
                    onClick = { pickingForEven = true },
                  )
                }
              }
            }
          }
        }

        // 零打字渐变色块选科宫格
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (splitOddEven && pickingForEven) "点选【双周】科目" else "点选科目（免打字）",
                color = WatchColors.TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (showAddSubjectPanel) "收起" else "+ 自定义科目",
                color = WatchColors.AccentText,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { showAddSubjectPanel = !showAddSubjectPanel },
              )
            }

            if (showAddSubjectPanel) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(9.dp))
                  .background(Color.White.copy(alpha = 0.05f))
                  .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  WatchMiniInput(
                    value = newSubFull,
                    onValueChange = { newSubFull = it },
                    placeholder = "科目全称(如竞赛)",
                    modifier = Modifier.weight(1.4f),
                  )
                  WatchMiniInput(
                    value = newSubShort,
                    onValueChange = { newSubShort = it },
                    placeholder = "简称",
                    modifier = Modifier.weight(0.7f),
                  )
                }
                SubjectPalettes.all.chunked(7).forEach { paletteRow ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    paletteRow.forEach { p ->
                      val sel = newSubPalette == p.key
                      Box(
                        modifier = Modifier
                          .size(16.dp)
                          .clip(CircleShape)
                          .background(p.diagonalBrush())
                          .border(if (sel) 1.5.dp else 0.dp, Color.White, CircleShape)
                          .clickable { newSubPalette = p.key },
                      )
                    }
                  }
                }
                val confirmPalette = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor(newSubPalette)
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(confirmPalette.horizontalBrush(0.95f))
                    .clickable {
                      val added = onAddSubject(newSubShort, newSubFull, newSubPalette, "本班", "")
                      if (added != null) {
                        if (splitOddEven && pickingForEven) {
                          evenSubId = added.id
                        } else {
                          primarySubId = added.id
                        }
                        newSubFull = ""
                        newSubShort = ""
                        showAddSubjectPanel = false
                      }
                    }
                    .padding(vertical = 4.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "添加自定义科目",
                    color = if (theme.isMonochrome) theme.onBrandFill else Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            val currentPickedId = if (state.enableOddEvenWeek && splitOddEven && pickingForEven) evenSubId else primarySubId
            state.subjects.chunked(4).forEach { rowSubjects ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                rowSubjects.forEach { sub ->
                  val palette = theme.paletteFor(sub.paletteKey)
                  val selected = currentPickedId == sub.id
                  val shape = RoundedCornerShape(8.dp)
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(shape)
                      .background(
                        when {
                          selected && theme.isMonochrome -> theme.brandPaletteSpec.horizontalBrush(0.98f)
                          selected -> palette.diagonalBrush(0.95f)
                          theme.isMonochrome -> theme.pillBgBrush
                          else -> palette.subtleCardFill()
                        },
                      )
                      .border(
                        width = if (selected) 1.2.dp else 0.5.dp,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                        shape = shape,
                      )
                      .clickable {
                        if (state.enableOddEvenWeek && splitOddEven && pickingForEven) {
                          evenSubId = sub.id
                        } else {
                          val changed = primarySubId != sub.id
                          primarySubId = sub.id
                          if (changed && state.autoSyncSubjectMeta) {
                            room = sub.defaultRoom
                            teacher = sub.defaultTeacher
                          } else {
                            if (room.isBlank()) room = sub.defaultRoom
                            if (teacher.isBlank()) teacher = sub.defaultTeacher
                          }
                        }
                      }
                      .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = sub.fullName.take(3),
                      color = when {
                        selected && theme.isMonochrome -> theme.onBrandFill
                        selected -> Color.White
                        else -> palette.softTextColor
                      },
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Clip,
                    )
                  }
                }
                repeat(4 - rowSubjects.size) {
                  Box(modifier = Modifier.weight(1f))
                }
              }
            }
            val pickedSubject = state.subjectById(currentPickedId)
            if (pickedSubject != null && pickedSubject.id.startsWith("custom_") && state.subjects.size > 1) {
              val delPalette = theme.paletteFor("coral")
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (theme.isMonochrome) theme.pillBgBrush else delPalette.subtleCardFill())
                  .border(
                    0.6.dp,
                    if (theme.isMonochrome) theme.glassBorderBrush else delPalette.subtleBorderBrush(),
                    RoundedCornerShape(8.dp),
                  )
                  .clickable {
                    val fallbackId = state.subjects.firstOrNull { it.id != pickedSubject.id }?.id.orEmpty()
                    onDeleteCustomSubject(pickedSubject.id)
                    if (primarySubId == pickedSubject.id) primarySubId = fallbackId
                    if (evenSubId == pickedSubject.id) evenSubId = fallbackId
                  }
                  .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "删除自定义科目「${pickedSubject.fullName}」",
                  color = delPalette.softTextColor,
                  fontSize = 8.5.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        // 走班教室快选 + 手动输入
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "教室 / 走班地点",
              color = WatchColors.TextSecondary,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
            )
            WatchMiniInput(
              value = room,
              onValueChange = { room = it },
              placeholder = "留空则用学科默认教室",
            )
            val quickRooms = listOf("本班", "302走班", "205走班", "物理实验室", "化学实验室", "操场", "机房")
            quickRooms.chunked(4).forEach { rRow ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                rRow.forEach { tag ->
                  QuickTagChip(
                    text = tag,
                    selected = room == tag,
                    modifier = Modifier.weight(1f),
                    onClick = { room = tag },
                  )
                }
                repeat(4 - rRow.size) { Box(modifier = Modifier.weight(1f)) }
              }
            }
          }
        }

        // 课堂备忘快选 + 教师
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "课堂备忘标签",
              color = WatchColors.TextSecondary,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
            )
            val quickNotes = listOf("无", "带卷子", "背诵", "交作业", "实验", "周测", "听力")
            quickNotes.chunked(4).forEach { nRow ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                nRow.forEach { tag ->
                  val actual = if (tag == "无") "" else tag
                  QuickTagChip(
                    text = tag,
                    selected = noteTag == actual,
                    modifier = Modifier.weight(1f),
                    onClick = { noteTag = actual },
                  )
                }
                repeat(4 - nRow.size) { Box(modifier = Modifier.weight(1f)) }
              }
            }
            WatchMiniInput(
              value = noteTag,
              onValueChange = { noteTag = it },
              placeholder = "自定义备忘（如：带错题本）",
            )
            WatchMiniInput(
              value = teacher,
              onValueChange = { teacher = it },
              placeholder = "任课老师（选填）",
            )
          }
        }

        // 同类课程自动同步开关（同时可在设置中统一开关）
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 11.dp) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
              Text(
                text = "同类课自动同步教室与老师",
                color = WatchColors.TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (state.autoSyncSubjectMeta) {
                  "保存时自动更新全周「${primarySubject?.fullName ?: "该科目"}」（不改备忘）"
                } else {
                  "已关闭 · 仅修改当前这一节课"
                },
                color = WatchColors.TextSecondary,
                fontSize = 8.sp,
              )
            }
            WatchTogglePill(
              checked = state.autoSyncSubjectMeta,
              onCheckedChange = onToggleAutoSyncSubjectMeta,
              palette = activePalette,
            )
          }
        }

        // 清空本节按钮
        val clearPalette = theme.paletteFor("coral")
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (theme.isMonochrome) theme.pillBgBrush else clearPalette.subtleCardFill())
            .border(
              0.7.dp,
              if (theme.isMonochrome) theme.glassBorderBrush else clearPalette.subtleBorderBrush(),
              RoundedCornerShape(11.dp),
            )
            .clickable {
              onSaveCell(null)
              onBack()
            }
            .padding(vertical = 7.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "设为无课 / 清空本节",
            color = clearPalette.softTextColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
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
private fun WeekSlotTab(
  label: String,
  selected: Boolean,
  paletteKey: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val palette = if (theme.isMonochrome) theme.brandPaletteSpec else theme.paletteFor(paletteKey)
  val shape = RoundedCornerShape(8.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(if (selected) palette.horizontalBrush(0.92f) else WatchColors.PillBgBrush)
      .border(0.6.dp, Color.White.copy(alpha = if (selected) 0.35f else 0.1f), shape)
      .clickable(onClick = onClick)
      .padding(horizontal = 6.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun QuickTagChip(
  text: String,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val shape = RoundedCornerShape(7.dp)
  val p = theme.brandPaletteSpec
  Box(
    modifier = modifier
      .clip(shape)
      .background(if (selected) p.horizontalBrush(0.95f) else WatchColors.PillBgBrush)
      .border(0.5.dp, Color.White.copy(alpha = if (selected) 0.35f else 0.12f), shape)
      .clickable(onClick = onClick)
      .padding(vertical = 3.5.dp, horizontal = 2.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = if (selected) theme.onBrandFill else WatchColors.TextSecondary,
      fontSize = 8.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Clip,
    )
  }
}

@Composable
fun WatchMiniInput(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(8.dp)
  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .background(WatchColors.InputBg)
      .border(0.6.dp, Color.White.copy(alpha = 0.15f), shape)
      .padding(horizontal = 7.dp, vertical = 5.dp),
  ) {
    if (value.isEmpty()) {
      Text(
        text = placeholder,
        color = WatchColors.TextMuted,
        fontSize = 9.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      cursorBrush = SolidColor(WatchColors.AccentText),
      textStyle = TextStyle(
        color = WatchColors.TextPrimary,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Medium,
      ),
      modifier = Modifier.fillMaxWidth(),
    )
  }
}
