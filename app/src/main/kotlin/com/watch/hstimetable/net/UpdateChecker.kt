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
 * GitHub Releases 检查更新服务：
 * - 优先拉取 https://api.github.com/repos/5h1iky/LumiClass/releases/latest（支持 ETag 304 零配额复用）
 * - 若校园网 NAT 触发 GitHub API 限流（403）或异常，自动降级至 https://github.com/5h1iky/LumiClass/releases/latest
 *   的 302 Location 重定向头解析最新 tag（不占用 API 配额）
 * - 纯解析与语义化版本比对支持 JVM 单元测试，全部取值严格类型防御
 * - 隐私合规：仅发起公开只读 GET/HEAD，不上传任何身份或设备信息
 */
object UpdateChecker {
  const val REPO_SLUG = "5h1iky/LumiClass"
  const val REPO_URL = "https://github.com/$REPO_SLUG"
  const val RELEASES_PAGE = "$REPO_URL/releases"
  const val RELEASES_LATEST_WEB = "$RELEASES_PAGE/latest"
  const val RELEASES_API = "https://api.github.com/repos/$REPO_SLUG/releases/latest"
  private const val USER_AGENT = "LumiClass"
  private const val MAX_RESPONSE_BYTES = 256 * 1024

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

  @Volatile
  private var lastEtag: String? = null

  @Volatile
  private var lastCachedInfo: UpdateInfo? = null

  /** 解析 GitHub Releases latest JSON；任何类型异常或缺失均安全返回 null */
  fun parseRelease(rawJson: String): UpdateInfo? {
    val trimmed = rawJson.trim()
    if (!trimmed.startsWith("{")) return null
    val obj = runCatching { json.parseToJsonElement(trimmed).jsonObject }.getOrNull() ?: return null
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

  /** 从 releases/latest 的 302 Location 头解析最新 tag（API 限流时的无配额兜底） */
  fun parseTagFromRedirectLocation(location: String?): UpdateInfo? {
    if (location.isNullOrBlank()) return null
    val clean = location.trim().substringBefore('?').substringBefore('#')
    val marker = "/releases/tag/"
    val idx = clean.indexOf(marker)
    if (idx < 0) return null
    val tag = clean.substring(idx + marker.length).trim('/')
    if (tag.isBlank() || tag.contains('/')) return null
    val version = tag.removePrefix("v").removePrefix("V").trim()
    if (version.isBlank() || version.none { it.isDigit() }) return null
    val htmlUrl = AnnounceService.safeLink(clean).ifBlank { "$RELEASES_PAGE/tag/$tag" }
    return UpdateInfo(
      version = version,
      title = "v$version",
      notes = "",
      apkUrl = "",
      htmlUrl = htmlUrl,
    )
  }

  private data class SemVer(
    val core: List<Int>,
    val preRelease: String,
  )

  private fun parseSemVer(raw: String): SemVer {
    val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore('+')
    val dashIdx = cleaned.indexOf('-')
    val coreStr = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
    val preStr = if (dashIdx >= 0) cleaned.substring(dashIdx + 1).trim() else ""
    val coreNums = coreStr.split('.').map { seg ->
      seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    }
    return SemVer(core = coreNums, preRelease = preStr)
  }

  /**
   * 语义化版本比较：true 表示远端版本 > 本机版本。
   * - 支持任意段数主版本（如 1.1.1.1 > 1.1.1）与 v/V 前缀
   * - 正确处理预发布标签（1.2.0 > 1.2.0-beta.1；1.2-rc1 < 1.2.0）
   */
  fun isNewer(remote: String, local: String): Boolean {
    val r = parseSemVer(remote)
    val l = parseSemVer(local)
    val len = maxOf(r.core.size, l.core.size, 3)
    for (i in 0 until len) {
      val rv = r.core.getOrNull(i) ?: 0
      val lv = l.core.getOrNull(i) ?: 0
      if (rv != lv) return rv > lv
    }
    // 主版本号相同时：正式版（无预发布后缀）高于预发布版
    if (r.preRelease.isEmpty() && l.preRelease.isNotEmpty()) return true
    if (r.preRelease.isNotEmpty() && l.preRelease.isEmpty()) return false
    if (r.preRelease == l.preRelease) return false
    return r.preRelease > l.preRelease
  }

  /** 联网拉取最新 Release 信息（优先 API + ETag，限流/失败自动降级 Web 302）；失败返回 null */
  suspend fun fetchLatest(): UpdateInfo? = withContext(Dispatchers.IO) {
    fetchViaApi() ?: fetchViaWebRedirect()
  }

  private fun fetchViaApi(): UpdateInfo? {
    var conn: HttpURLConnection? = null
    return try {
      conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 10_000
        setRequestProperty("User-Agent", USER_AGENT)
        setRequestProperty("Accept", "application/vnd.github+json")
        lastEtag?.let { setRequestProperty("If-None-Match", it) }
      }
      val code = conn.responseCode
      if (code == 304 && lastCachedInfo != null) {
        return lastCachedInfo
      }
      if (code != 200) return null
      val body = AnnounceService.readTextCapped(conn.inputStream, MAX_RESPONSE_BYTES)
      val parsed = parseRelease(body)
      if (parsed != null) {
        lastEtag = conn.getHeaderField("ETag")
        lastCachedInfo = parsed
      }
      parsed
    } catch (_: Throwable) {
      null
    } finally {
      conn?.disconnect()
    }
  }

  private fun fetchViaWebRedirect(): UpdateInfo? {
    var conn: HttpURLConnection? = null
    return try {
      conn = (URL(RELEASES_LATEST_WEB).openConnection() as HttpURLConnection).apply {
        requestMethod = "HEAD"
        instanceFollowRedirects = false
        connectTimeout = 6_000
        readTimeout = 6_000
        setRequestProperty("User-Agent", USER_AGENT)
      }
      val code = conn.responseCode
      if (code in 300..399) {
        val location = conn.getHeaderField("Location")
        parseTagFromRedirectLocation(location)
      } else {
        null
      }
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
