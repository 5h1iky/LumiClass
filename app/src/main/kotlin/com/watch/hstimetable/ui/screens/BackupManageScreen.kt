package com.watch.hstimetable.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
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
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current
  val scrollState = rememberScrollState()
  val jsonBoxScrollState = rememberScrollState()
  val theme = LocalWatchTheme.current
  val slate = theme.paletteFor("slate")
  val primary = theme.brandPaletteSpec
  val gold = theme.paletteFor("gold")
  val jade = theme.paletteFor("jade")
  val amber = theme.paletteFor("amber")
  val iris = theme.paletteFor("iris")

  var jsonInput by remember { mutableStateOf("") }
  var confirmRestoreDemo by remember { mutableStateOf(false) }
  var confirmClear by remember { mutableStateOf(false) }

  val exportFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    runCatching {
      context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(onExportJson().toByteArray(Charsets.UTF_8))
      } ?: error("无法打开输出流")
    }.onSuccess {
      onShowToast("已导出 .json 备份文件")
    }.onFailure {
      onShowToast("文件导出失败，请改用剪贴板复制")
    }
  }

  val importFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    runCatching {
      context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        ?: error("无法读取文件")
    }.onSuccess { content ->
      onImportJson(content)
    }.onFailure {
      onShowToast("读取文件失败")
    }
  }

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
                text = "复制到剪贴板",
                palette = primary,
                modifier = Modifier.weight(1f),
                onClick = {
                  val data = onExportJson()
                  clipboard.setText(AnnotatedString(data))
                  onShowToast("已复制完整课表 JSON")
                },
              )
              ActionBtn(
                text = "从剪贴板导入",
                palette = slate,
                modifier = Modifier.weight(1f),
                onClick = {
                  val clip = clipboard.getText()?.text.orEmpty()
                  if (clip.isBlank()) {
                    onShowToast("剪贴板为空")
                  } else {
                    onImportJson(clip)
                  }
                },
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              ActionBtn(
                text = "系统分享课表",
                palette = iris,
                modifier = Modifier.weight(1f),
                onClick = {
                  val data = onExportJson()
                  runCatching {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_SUBJECT, "拾光课表 JSON 备份")
                      putExtra(Intent.EXTRA_TEXT, data)
                    }
                    val chooser = Intent.createChooser(shareIntent, "分享课表 JSON").apply {
                      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                  }.onFailure {
                    clipboard.setText(AnnotatedString(data))
                    onShowToast("本机不支持分享菜单，已改为复制剪贴板")
                  }
                },
              )
              ActionBtn(
                text = "导出 .json 文件",
                palette = jade,
                modifier = Modifier.weight(1f),
                onClick = {
                  runCatching {
                    exportFileLauncher.launch("lumiclass-timetable.json")
                  }.onFailure {
                    onShowToast("本机无文件选择器，请使用剪贴板")
                  }
                },
              )
            }
            ActionBtn(
              text = "从本地 .json 文件导入",
              palette = slate,
              modifier = Modifier.fillMaxWidth(),
              onClick = {
                runCatching {
                  importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }.onFailure {
                  onShowToast("本机无文件选择器，请使用剪贴板导入")
                }
              },
            )
          }
        }

        // 手动粘贴导入框（内置独立纵向滚动，避免大文本撑爆页面）
        TexturedGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "JSON 文本手动导入框",
              color = WatchColors.TextSecondary,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp, max = 78.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(WatchColors.InputBg)
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                .verticalScroll(jsonBoxScrollState)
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
                  if (onImportJson(jsonInput)) {
                    jsonInput = ""
                  }
                } else {
                  onShowToast("请先粘贴 JSON 内容")
                }
              },
            )
          }
        }

        ActionBtn(
          text = if (confirmRestoreDemo) "再次点击确认覆盖为演示课表" else "恢复内置高中演示课表",
          palette = amber,
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            if (!confirmRestoreDemo) {
              confirmRestoreDemo = true
              confirmClear = false
            } else {
              confirmRestoreDemo = false
              onRestoreDemo()
              onBack()
            }
          },
        )

        ActionBtn(
          text = if (confirmClear) "再次点击确认清空全部课程" else "清空全部排课（保留作息）",
          palette = gold,
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            if (!confirmClear) {
              confirmClear = true
              confirmRestoreDemo = false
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
