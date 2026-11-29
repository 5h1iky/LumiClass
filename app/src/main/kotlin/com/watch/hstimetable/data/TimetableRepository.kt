package com.watch.hstimetable.data

import android.content.Context
import com.watch.hstimetable.domain.DefaultHighSchoolPresets
import com.watch.hstimetable.domain.WatchTimeUtils
import com.watch.hstimetable.model.TimetableState
import java.io.File
import java.io.FileOutputStream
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
    val cleanSubjects = parsed.subjects
      .filter { it.id.isNotBlank() && it.fullName.isNotBlank() }
      .distinctBy { it.id }
      .map { sub ->
        sub.copy(
          shortName = sub.shortName.ifBlank { sub.fullName.take(1) }.take(2),
          fullName = sub.fullName.trim().take(12),
        )
      }
    require(cleanSubjects.isNotEmpty()) { "科目列表不能为空" }

    val cleanPeriods = parsed.periods
      .distinctBy { it.id }
      .map { slot ->
        val safeStart = slot.startMinute.coerceIn(0, 24 * 60 - 10)
        val safeEnd = slot.endMinute.coerceIn(safeStart + 5, 24 * 60 - 1)
        slot.copy(
          label = slot.label.ifBlank { "第 ${slot.id} 节" },
          shortTag = slot.shortTag.ifBlank { slot.id.toString() },
          startMinute = safeStart,
          endMinute = safeEnd,
        )
      }
      .sortedBy { it.startMinute }
    require(cleanPeriods.isNotEmpty()) { "节次列表不能为空" }

    val safeYear = parsed.examConfig.targetYear.coerceIn(2000, 2100)
    val safeMonth = parsed.examConfig.targetMonth.coerceIn(1, 12)
    val maxDay = WatchTimeUtils.maxDaysInMonth(safeYear, safeMonth)
    val safeDay = parsed.examConfig.targetDay.coerceIn(1, maxDay)

    val cleanSchedule = parsed.schedule
      .filterKeys { it in 1..7 }
      .mapValues { (_, dayMap) ->
        dayMap.filterValues { it.primarySubjectId.isNotBlank() }
      }
      .filterValues { it.isNotEmpty() }

    parsed.copy(
      subjects = cleanSubjects,
      periods = cleanPeriods,
      schedule = cleanSchedule,
      weekDaysCount = parsed.weekDaysCount.coerceIn(5, 7),
      displayConfig = parsed.displayConfig.copy(
        uiScale = parsed.displayConfig.uiScale.coerceIn(0.70f, 1.40f),
        fontScale = parsed.displayConfig.fontScale.coerceIn(0.80f, 1.30f),
        safePaddingDp = parsed.displayConfig.safePaddingDp.coerceIn(0, 20),
        themeTemplateId = parsed.displayConfig.themeTemplateId.ifBlank { "aurora" },
      ),
      examConfig = parsed.examConfig.copy(
        targetYear = safeYear,
        targetMonth = safeMonth,
        targetDay = safeDay,
      ),
      reminderConfig = parsed.reminderConfig.copy(
        leadMinutes = parsed.reminderConfig.leadMinutes.coerceIn(1, 10),
      ),
    )
  }
}

class TimetableRepository(private val baseDir: File) {
  constructor(context: Context) : this(context.filesDir)

  private val ioLock = Any()

  private val stateFile: File
    get() = File(baseDir, FILE_NAME)

  private val tmpFile: File
    get() = File(baseDir, "$FILE_NAME.tmp")

  private val backupFile: File
    get() = File(baseDir, "$FILE_NAME.bak")

  private val corruptedFile: File
    get() = File(baseDir, "$FILE_NAME.corrupted")

  fun load(): TimetableState = synchronized(ioLock) {
    val primary = stateFile
    val backup = backupFile
    if (!primary.exists() && !backup.exists()) {
      // 全新安装直接返回未完成引导的初始状态，弹出新手配置引导
      return DefaultHighSchoolPresets.createFirstLaunchState()
    }

    if (primary.exists()) {
      readAndDecode(primary)?.let { return it }
    }

    // 主文件损坏或丢失时，优先尝试从上一份完整备份 .bak 恢复
    if (backup.exists()) {
      readAndDecode(backup)?.let { recovered ->
        runCatching { writeAtomically(TimetableJsonCodec.encode(recovered), updateBackup = false) }
        return recovered
      }
    }

    // 若主文件存在但与备份均损坏，先另存损坏现场防止下次保存静默覆盖
    if (primary.exists()) {
      runCatching {
        if (corruptedFile.exists()) corruptedFile.delete()
        primary.renameTo(corruptedFile)
      }
    }
    DefaultHighSchoolPresets.createFirstLaunchState()
  }

  fun save(state: TimetableState) = synchronized(ioLock) {
    runCatching {
      writeAtomically(TimetableJsonCodec.encode(state), updateBackup = true)
    }
  }

  private fun readAndDecode(file: File): TimetableState? = runCatching {
    val content = file.readText(Charsets.UTF_8)
    TimetableJsonCodec.decode(content).getOrThrow()
  }.getOrNull()

  private fun writeAtomically(encodedJson: String, updateBackup: Boolean) {
    if (!baseDir.exists()) baseDir.mkdirs()

    val bytes = encodedJson.toByteArray(Charsets.UTF_8)
    val tmp = tmpFile
    FileOutputStream(tmp).use { fos ->
      fos.write(bytes)
      fos.flush()
      runCatching { fos.fd.sync() }
    }

    val target = stateFile
    // 保留上一份有效数据作为 .bak，供异常断电/损坏时自愈恢复
    if (updateBackup && target.exists() && target.length() > 0L) {
      runCatching {
        val bakTmp = File(baseDir, "$FILE_NAME.bak.tmp")
        target.copyTo(bakTmp, overwrite = true)
        if (!bakTmp.renameTo(backupFile)) {
          backupFile.delete()
          if (!bakTmp.renameTo(backupFile)) {
            bakTmp.copyTo(backupFile, overwrite = true)
            bakTmp.delete()
          }
        }
      }
    }

    // POSIX/Android 上 renameTo 直接原子覆盖目标文件，不提前删除 target 避免断电丢文件窗口
    if (!tmp.renameTo(target)) {
      // 兼容非 POSIX 文件系统（如 Windows JVM 单元测试环境）
      if (target.exists()) {
        target.delete()
      }
      if (!tmp.renameTo(target)) {
        FileOutputStream(target).use { fos ->
          fos.write(bytes)
          fos.flush()
          runCatching { fos.fd.sync() }
        }
        tmp.delete()
      }
    }
  }

  companion object {
    const val FILE_NAME = "timetable_state_v1.json"
  }
}
