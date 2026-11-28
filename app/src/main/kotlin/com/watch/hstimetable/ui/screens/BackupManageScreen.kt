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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watch.hstimetable.ui.components.GestureSubScreenContainer
import com.watch.hstimetable.ui.theme.LocalWatchTheme
import com.watch.hstimetable.ui.theme.SubjectPalette
import com.watch.hstimetable.ui.theme.TexturedGlassCard
import com.watch.hstimetable.ui.theme.WatchColors
import com.watch.hstimetable.ui.theme.WatchSlimScrollbar

@Composable
fun BackupManageScreen(
  onExportJson: () -> String,
  onImportJson: (String) -> Boolean,
  onRestoreDemo: () -> Unit,
  onClearAll: () -> Unit,
  onShowToast: (String) -> Unit,
  onBack: () -> Unit,
) {
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current
  val scrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val slate = theme.paletteFor("slate")
  val primary = theme.brandPaletteSpec
  val gold = theme.paletteFor("gold")
  val jade = theme.paletteFor("jade")
  val amber = theme.paletteFor("amber")

  var jsonInput by remember { mutableStateOf("") }
  var confirmClear by remember { mutableStateOf(false) }

  GestureSubScreenContainer(
    title = "导入导出与重置",
    accentPaletteKey = "slate",
    onBack = onBack,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(start = 5.dp, end = 7.dp, top = 2.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = "JSON 备份与分享（含作息/课表/配置）",
              color = WatchColors.TextPrimary,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              ActionBtn(
                text = "导出到剪贴板",
                palette = primary,
                modifier = Modifier.weight(1f),
                onClick = {
                  val data = onExportJson()
                  clipboard.setText(AnnotatedString(data))
                  jsonInput = data
                  onShowToast("已复制完整课表 JSON")
                },
              )
              ActionBtn(
                text = "读取剪贴板",
                palette = slate,
                modifier = Modifier.weight(1f),
                onClick = {
                  val clip = clipboard.getText()?.text.orEmpty()
                  if (clip.isBlank()) {
                    onShowToast("剪贴板为空")
                  } else {
                    jsonInput = clip
                    onImportJson(clip)
                  }
                },
              )
            }
          }
        }

        // 手动粘贴导入框
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "JSON 文本导入框",
              color = WatchColors.TextSecondary,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp, max = 72.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(WatchColors.InputBg)
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                .padding(6.dp),
            ) {
              if (jsonInput.isEmpty()) {
                Text(
                  text = "在此粘贴他人分享的 JSON 课表…",
                  color = WatchColors.TextMuted,
                  fontSize = 8.5.sp,
                )
              }
              BasicTextField(
                value = jsonInput,
                onValueChange = { jsonInput = it },
                cursorBrush = SolidColor(WatchColors.AccentText),
                textStyle = TextStyle(color = WatchColors.TextPrimary, fontSize = 8.5.sp),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            ActionBtn(
              text = "从上方文本框导入",
              palette = jade,
              modifier = Modifier.fillMaxWidth(),
              onClick = {
                if (jsonInput.isNotBlank()) {
                  onImportJson(jsonInput)
                } else {
                  onShowToast("请先粘贴 JSON 内容")
                }
              },
            )
          }
        }

        ActionBtn(
          text = "恢复内置高中演示课表",
          palette = amber,
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            onRestoreDemo()
            onBack()
          },
        )

        ActionBtn(
          text = if (confirmClear) "再次点击确认清空全部课程" else "清空全部排课（保留作息）",
          palette = gold,
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            if (!confirmClear) {
              confirmClear = true
            } else {
              confirmClear = false
              onClearAll()
              onBack()
            }
          },
        )
      }

      WatchSlimScrollbar(
        scrollState = scrollState,
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}

@Composable
private fun ActionBtn(
  text: String,
  palette: SubjectPalette,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val theme = LocalWatchTheme.current
  val shape = RoundedCornerShape(10.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(if (theme.isMonochrome) theme.pillBgBrush else palette.subtleCardFill())
      .border(
        0.7.dp,
        if (theme.isMonochrome) theme.glassBorderBrush else palette.subtleBorderBrush(),
        shape,
      )
      .clickable(onClick = onClick)
      .padding(vertical = 7.dp, horizontal = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = palette.softTextColor,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}
