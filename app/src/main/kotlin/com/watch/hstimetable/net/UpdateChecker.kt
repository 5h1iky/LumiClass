package com.watch.hstimetable.net

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * GitHub Releases 检查更新服务（参考「腕上音符」UpdateChecker）：
 * - 拉取 https://api.github.com/repos/5h1iky/wanshang-gaokebiao/releases/latest
 * - 纯解析与语义化版本比对支持 JVM 单元测试，全部取值严格类型防御（绝不因限流/畸形 JSON 闪退）
 * - 隐私合规：仅发起公开只读 GET，不上传任何身份或设备信息
 */
object UpdateChecker {
  const val REPO_SLUG = "5h1iky/wanshang-gaokebiao"
  const val REPO_URL = "https://github.com/$REPO_SLUG"
  const val RELEASES_PAGE = "$REPO_URL/releases"
  const val RELEASES_API = "https://api.github.com/repos/$REPO_SLUG/releases/latest"
  private const val USER_AGENT = "wanshang-gaokebiao"

  data class UpdateInfo(
    val version: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val htmlUrl: String,
  )

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  /** 解析 GitHub Releases latest JSON；任何类型异常或缺失均安全返回 null */
  fun parseRelease(rawJson: String): UpdateInfo? {
    val obj = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
    val tag = optString(obj, "tag_name")
    if (tag.isBlank()) return null
    val version = tag.removePrefix("v").removePrefix("V").trim()
    if (version.isBlank()) return null

    val title = optString(obj, "name").ifBlank { "v$version" }
    val rawNotes = optString(obj, "body")
    val notes = if (rawNotes.length > 360) rawNotes.take(360) + "…" else rawNotes

    var apkUrl = ""
    val assetsEl = obj["assets"]
    if (assetsEl is JsonArray) {
      for (item in assetsEl) {
        val assetObj = item as? JsonObject ?: continue
        val name = optString(assetObj, "name")
        if (!name.endsWith(".apk", ignoreCase = true)) continue
        val dl = optString(assetObj, "browser_download_url")
        if (dl.isNotBlank()) {
          apkUrl = AnnounceService.safeLink(dl)
          break
        }
      }
    }

    val htmlUrl = AnnounceService.safeLink(optString(obj, "html_url")).ifBlank { RELEASES_PAGE }
    return UpdateInfo(
      version = version,
      title = title,
      notes = notes,
      apkUrl = apkUrl,
      htmlUrl = htmlUrl,
    )
  }

  /** 语义化版本比较：true 表示远端版本 > 本机版本（支持 x.y.z 与 v 前缀） */
  fun isNewer(remote: String, local: String): Boolean {
    val rParts = remote.removePrefix("v").removePrefix("V").split('.', '-')
    val lParts = local.removePrefix("v").removePrefix("V").split('.', '-')
    for (i in 0 until 3) {
      val rv = rParts.getOrNull(i)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
      val lv = lParts.getOrNull(i)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
      if (rv != lv) return rv > lv
    }
    return false
  }

  /** 联网拉取最新 Release 信息；失败返回 null */
  suspend fun fetchLatest(): UpdateInfo? = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    try {
      conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 10_000
        setRequestProperty("User-Agent", USER_AGENT)
        setRequestProperty("Accept", "application/vnd.github+json")
      }
      if (conn.responseCode != 200) return@withContext null
      val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      parseRelease(body)
    } catch (_: Throwable) {
      null
    } finally {
      conn?.disconnect()
    }
  }

  private fun optString(obj: JsonObject, key: String): String {
    val prim = obj[key] as? JsonPrimitive ?: return ""
    return if (prim.isString) prim.content.trim() else ""
  }
}
