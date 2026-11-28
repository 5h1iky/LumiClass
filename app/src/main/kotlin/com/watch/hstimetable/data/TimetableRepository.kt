package com.watch.hstimetable.data

import android.content.Context
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.model.TimetableState
import java.io.File
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object TimetableJsonCodec {
  val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  fun encode(state: TimetableState): String = json.encodeToString(state)

  fun decode(raw: String): Result<TimetableState> = runCatching {
    val parsed = json.decodeFromString<TimetableState>(raw.trim())
    require(parsed.subjects.isNotEmpty()) { "科目列表不能为空" }
    require(parsed.periods.isNotEmpty()) { "节次列表不能为空" }
    parsed.copy(
      weekDaysCount = parsed.weekDaysCount.coerceIn(5, 7),
      displayConfig = parsed.displayConfig.copy(
        uiScale = parsed.displayConfig.uiScale.coerceIn(0.70f, 1.40f),
        fontScale = parsed.displayConfig.fontScale.coerceIn(0.80f, 1.30f),
        safePaddingDp = parsed.displayConfig.safePaddingDp.coerceIn(0, 20),
        themeTemplateId = parsed.displayConfig.themeTemplateId.ifBlank { "aurora" },
      ),
      reminderConfig = parsed.reminderConfig.copy(
        leadMinutes = parsed.reminderConfig.leadMinutes.coerceIn(1, 10),
      ),
    )
  }
}

class TimetableRepository(private val context: Context) {
  private val stateFile: File
    get() = File(context.filesDir, "timetable_state_v1.json")

  fun load(): TimetableState {
    val file = stateFile
    if (!file.exists()) {
      // 全新安装直接返回未完成引导的初始状态，弹出新手配置引导
      return DefaultHighSchoolPresets.createFirstLaunchState()
    }
    return runCatching {
      val content = file.readText(Charsets.UTF_8)
      TimetableJsonCodec.decode(content).getOrThrow()
    }.getOrElse {
      DefaultHighSchoolPresets.createFirstLaunchState()
    }
  }

  fun save(state: TimetableState) {
    runCatching {
      val parent = stateFile.parentFile
      if (parent != null && !parent.exists()) parent.mkdirs()
      val tmp = File(stateFile.parentFile, "timetable_state_v1.json.tmp")
      tmp.writeText(TimetableJsonCodec.encode(state), Charsets.UTF_8)
      if (stateFile.exists()) {
        stateFile.delete()
      }
      if (!tmp.renameTo(stateFile)) {
        stateFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
        tmp.delete()
      }
    }
  }
}
