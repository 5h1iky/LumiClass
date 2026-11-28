package com.watch.hstimetable.net

import android.content.Context
import android.content.SharedPreferences
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * 公告系统（参考「腕上音符」AnnounceApi + AnnounceStore 实战方案）：
 *
 * 通道策略（新鲜度 + 连通性优先）：
 * 1. GitHub Contents API —— 实时读仓库 main 分支 announce.json（零 CDN 缓存，改公告立刻生效）
 * 2. cdn.jsdelivr.net —— 国内高可用 CDN 兜底
 * 3. fastly.jsdelivr.net —— 备用节点兜底
 *
 * 离线或全部失败时静默返回 null，不影响课表核心离线体验；
 * 仅 GET 公开只读接口，不发送任何用户隐私或设备标识。
 */
object AnnounceService {
  const val LEVEL_INFO = "info"
  const val LEVEL_WARN = "warn"
  const val LEVEL_DANGER = "danger"

  private const val REPO_SLUG = "5h1iky/wanshang-gaokebiao"
  private const val USER_AGENT = "wanshang-gaokebiao"

  enum class EndpointKind { PLAIN, GH_CONTENTS }

  data class Endpoint(
    val name: String,
    val url: String,
    val kind: EndpointKind,
    val accept: String = "application/json",
  )

  val ENDPOINTS: List<Endpoint> = listOf(
    Endpoint(
      name = "gh-api",
      url = "https://api.github.com/repos/$REPO_SLUG/contents/announce.json",
      kind = EndpointKind.GH_CONTENTS,
      accept = "application/json",
    ),
    Endpoint(
      name = "jsdelivr",
      url = "https://cdn.jsdelivr.net/gh/$REPO_SLUG@main/announce.json",
      kind = EndpointKind.PLAIN,
      accept = "application/json",
    ),
    Endpoint(
      name = "jsdelivr-fastly",
      url = "https://fastly.jsdelivr.net/gh/$REPO_SLUG@main/announce.json",
      kind = EndpointKind.PLAIN,
      accept = "application/json",
    ),
  )

  @Serializable
  data class Announcement(
    val id: String,
    val level: String = LEVEL_INFO,
    val title: String,
    val text: String = "",
    val link: String = "",
    val showUntil: Long = 0L,
    val enabled: Boolean = true,
  )

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
  }

  /** 解析纯公告 JSON；非法/禁用/缺字段/已过期统一返回 null（纯函数，可 JVM 单测） */
  fun parse(rawJson: String, nowMillis: Long = System.currentTimeMillis()): Announcement? {
    val obj = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
    return parseObject(obj, nowMillis)
  }

  /** 解析 GitHub Contents API 响应：{"content":"<base64>","encoding":"base64"} */
  fun parseGithubContents(rawJson: String, nowMillis: Long = System.currentTimeMillis()): Announcement? {
    val obj = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
    val b64 = optString(obj, "content")
    if (b64.isBlank()) {
      return parseObject(obj, nowMillis)
    }
    val decoded = runCatching { String(decodeBase64(b64), Charsets.UTF_8) }.getOrNull() ?: return null
    return parse(decoded, nowMillis)
  }

  private fun parseObject(obj: JsonObject, nowMillis: Long): Announcement? {
    val enabledEl = obj["enabled"] as? JsonPrimitive
    if (enabledEl?.booleanOrNull == false) return null

    val id = optString(obj, "id")
    val title = optString(obj, "title")
    if (id.isBlank() || title.isBlank()) return null

    val showUntil = (obj["showUntil"] as? JsonPrimitive)?.longOrNull ?: 0L
    if (showUntil > 0L && nowMillis > showUntil) return null

    val rawLevel = optString(obj, "level")
    val level = when (rawLevel) {
      LEVEL_WARN, LEVEL_DANGER -> rawLevel
      else -> LEVEL_INFO
    }

    val rawText = optString(obj, "text")
    val text = if (rawText.length > 360) rawText.take(360) + "…" else rawText

    return Announcement(
      id = id,
      level = level,
      title = title,
      text = text,
      link = safeLink(optString(obj, "link")),
      showUntil = showUntil,
      enabled = true,
    )
  }

  /**
   * 公告外链白名单（仅允许 https 且限定作者可控域：github.com / *.github.com / 5h1iky.github.io / space.bilibili.com），
   * 防止远端 JSON 注入任意非安全跳转协议或未知外部域。
   */
  fun safeLink(link: String?): String {
    if (link.isNullOrBlank()) return ""
    return runCatching {
      val trimmed = link.trim()
      val uri = URI(trimmed)
      val scheme = uri.scheme?.lowercase(Locale.US) ?: return ""
      val host = uri.host?.lowercase(Locale.US) ?: return ""
      if (scheme != "https") return ""
      val allowed = host == "github.com" ||
        host.endsWith(".github.com") ||
        host == "5h1iky.github.io" ||
        host == "space.bilibili.com"
      if (allowed) trimmed else ""
    }.getOrDefault("")
  }

  /** 是否应当弹出向用户展示：有效 且 未读 且 未过期 */
  fun shouldShow(announcement: Announcement?, lastReadId: String, nowMillis: Long): Boolean {
    if (announcement == null) return false
    if (announcement.id == lastReadId) return false
    if (announcement.showUntil > 0L && nowMillis > announcement.showUntil) return false
    return true
  }

  /** 纯 Kotlin 标准 Base64 解码（兼容 JVM 单测与 API 24，忽略换行与空白） */
  internal fun decodeBase64(input: String): ByteArray {
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    val table = IntArray(128) { -1 }
    for (i in alphabet.indices) table[alphabet[i].code] = i
    val out = ByteArrayOutputStream()
    var buffer = 0
    var bits = 0
    for (ch in input) {
      if (ch == '=') break
      val code = ch.code
      if (code >= 128) continue
      val value = table[code]
      if (value < 0) continue
      buffer = (buffer shl 6) or value
      bits += 6
      if (bits >= 8) {
        bits -= 8
        out.write((buffer shr bits) and 0xFF)
      }
    }
    return out.toByteArray()
  }

  private fun optString(obj: JsonObject, key: String): String {
    val prim = obj[key] as? JsonPrimitive ?: return ""
    return if (prim.isString) prim.content.trim() else ""
  }

  /** 联网顺序探测候选端点；返回 Pair(公告, 是否成功连上端点) */
  suspend fun fetchOnline(): Pair<Announcement?, Boolean> = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    for (ep in ENDPOINTS) {
      var conn: HttpURLConnection? = null
      try {
        conn = (URL(ep.url).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 5_000
          readTimeout = 7_000
          setRequestProperty("User-Agent", USER_AGENT)
          setRequestProperty("Accept", ep.accept)
        }
        val code = conn.responseCode
        if (code == 204) {
          return@withContext null to true
        }
        if (code == 404 && ep.kind == EndpointKind.GH_CONTENTS) {
          return@withContext null to true
        }
        if (code != 200) continue
        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = when (ep.kind) {
          EndpointKind.GH_CONTENTS -> parseGithubContents(body, now)
          EndpointKind.PLAIN -> parse(body, now)
        }
        return@withContext parsed to true
      } catch (_: Throwable) {
        // 静默尝试下一个候选端点
      } finally {
        conn?.disconnect()
      }
    }
    null to false
  }

  fun encodeForCache(a: Announcement): String = json.encodeToString(a)
}

/**
 * 公告本地缓存与已读状态存储：
 * - last_read_id：关闭公告即记录，防止同一条反复弹窗打扰
 * - cached_json：最近一次成功拉取的公告正文（检查更新页与离线启动共用）
 */
object AnnounceStore {
  private const val PREF_NAME = "watch_timetable_announce"
  private const val KEY_LAST_READ = "last_read_id"
  private const val KEY_CACHED = "cached_json"
  private const val KEY_CACHED_AT = "cached_at"

  @Volatile
  private var fetchedThisProcess = false

  private fun prefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

  fun lastReadId(context: Context): String =
    prefs(context).getString(KEY_LAST_READ, "").orEmpty()

  fun markRead(context: Context, id: String) {
    if (id.isBlank()) return
    prefs(context).edit().putString(KEY_LAST_READ, id).apply()
  }

  /** 检查更新页展示的当前有效公告（忽略已读，仅过滤过期/禁用） */
  fun current(context: Context): AnnounceService.Announcement? {
    val cached = prefs(context).getString(KEY_CACHED, "").orEmpty()
    if (cached.isBlank()) return null
    val now = System.currentTimeMillis()
    val parsed = AnnounceService.parse(cached, now) ?: return null
    if (parsed.showUntil > 0L && now > parsed.showUntil) return null
    return parsed
  }

  /** 主屏待弹窗公告（必须未读且未过期） */
  fun pending(context: Context): AnnounceService.Announcement? {
    val cached = prefs(context).getString(KEY_CACHED, "").orEmpty()
    if (cached.isBlank()) return null
    val now = System.currentTimeMillis()
    val parsed = AnnounceService.parse(cached, now)
    return if (AnnounceService.shouldShow(parsed, lastReadId(context), now)) parsed else null
  }

  private fun save(context: Context, announcement: AnnounceService.Announcement?) {
    val editor = prefs(context).edit().putLong(KEY_CACHED_AT, System.currentTimeMillis())
    if (announcement == null) {
      editor.remove(KEY_CACHED)
    } else {
      editor.putString(KEY_CACHED, AnnounceService.encodeForCache(announcement))
    }
    editor.apply()
  }

  /**
   * 后台拉取公告并刷新缓存：
   * @param force false=进程内仅自动拉一次（启动用）；true=强制重新拉取（设置/检查更新页用）
   * @return 最新有效公告（若拉取失败则保留原缓存并返回当前缓存）
   */
  suspend fun refresh(context: Context, force: Boolean): AnnounceService.Announcement? {
    if (!force && fetchedThisProcess) {
      return current(context)
    }
    fetchedThisProcess = true
    val (fetched, reachedServer) = AnnounceService.fetchOnline()
    if (reachedServer) {
      save(context, fetched)
      return fetched
    }
    return current(context)
  }
}
