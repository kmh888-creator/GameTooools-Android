package com.gametoolbox.price.video

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 实时视频攻略数据源（无服务器、无官方 Key）：
 * - B站：匿名搜索接口，带浏览器 UA / Referer / buvid3；命中风控时抛出 [BiliBlockedException]。
 * - YouTube：通过公共 Invidious 实例的只读搜索 API 聚合，多实例故障转移；
 *   该通道在境外网络下才可能可达，全部失败时抛出 [YouTubeUnreachableException]。
 *
 * 仅读取公开搜索结果的标题 / 封面 / UP / 时长与跳转链接，不托管视频正文。
 */
class VideoRepository {

    companion object {
        private const val UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        // 公共 Invidious 只读实例，按顺序故障转移；实例可用性会随时间变化。
        private val INVIDIOUS_HOSTS = listOf(
            "https://yewtu.be",
            "https://invidious.nerdvpn.de",
            "https://inv.nadeko.net",
            "https://invidious.privacyredirect.com",
            "https://iv.ggtyler.dev"
        )
    }

    suspend fun search(platform: VideoPlatform, keyword: String): List<VideoItem> =
        when (platform) {
            VideoPlatform.BILIBILI -> searchBilibili(keyword)
            VideoPlatform.YOUTUBE -> searchYouTube(keyword)
        }

    // ---------------- Bilibili ----------------

    private fun searchBilibili(keyword: String): List<VideoItem> {
        val encoded = URLEncoder.encode(keyword, "UTF-8")
        val url = "https://api.bilibili.com/x/web-interface/search/type" +
            "?search_type=video&page=1&keyword=$encoded"

        val cookie = runCatching { fetchBuvid3() }.getOrNull()
        val text = httpGet(
            url,
            referer = "https://search.bilibili.com/",
            cookie = cookie?.let { "buvid3=$it" }
        ) ?: throw BiliBlockedException("无法连接 B站，可能是网络或风控限制")

        val trimmed = text.trimStart()
        if (trimmed.startsWith("<") || trimmed.isEmpty()) {
            throw BiliBlockedException("B站触发了安全验证，请稍后重试，或改用内置浏览器打开")
        }

        val root = runCatching { JSONObject(text) }.getOrElse {
            throw BiliBlockedException("B站返回数据无法解析，可能触发了风控")
        }
        val code = root.optInt("code", -1)
        if (code != 0) {
            throw BiliBlockedException(
                root.optString("message").ifBlank { "B站搜索失败（code=$code），请稍后重试" }
            )
        }

        val result: JSONArray? = root.optJSONObject("data")?.optJSONArray("result")
        if (result == null) return emptyList()

        val items = ArrayList<VideoItem>(result.length())
        for (i in 0 until result.length()) {
            val o = result.optJSONObject(i) ?: continue
            val bvid = o.optString("bvid")
            if (bvid.isBlank()) continue
            val cover = normalizeCover(o.optString("pic"))
            items += VideoItem(
                id = bvid,
                title = stripHtml(o.optString("title")),
                author = o.optString("author").ifBlank { "未知 UP" },
                cover = cover,
                duration = o.optString("duration"),
                views = formatCount(o.opt("play")),
                published = "",
                url = "https://www.bilibili.com/video/$bvid",
                platform = VideoPlatform.BILIBILI
            )
        }
        return items
    }

    private fun fetchBuvid3(): String? {
        val text = httpGet(
            "https://api.bilibili.com/x/frontend/finger/spi",
            referer = "https://www.bilibili.com/"
        ) ?: return null
        return runCatching {
            JSONObject(text).optJSONObject("data")?.optString("b_3")
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    // ---------------- YouTube via Invidious ----------------

    private fun searchYouTube(keyword: String): List<VideoItem> {
        val encoded = URLEncoder.encode(keyword, "UTF-8")
        var lastError: Exception? = null

        for (host in INVIDIOUS_HOSTS) {
            try {
                val text = httpGet(
                    "$host/api/v1/search?q=$encoded&type=video&page=1",
                    referer = "$host/"
                ) ?: continue
                val trimmed = text.trimStart()
                if (!trimmed.startsWith("[")) continue

                val arr = JSONArray(trimmed)
                val items = ArrayList<VideoItem>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val videoId = o.optString("videoId")
                    if (videoId.isBlank()) continue
                    val cover = pickYouTubeThumb(host, o.optJSONArray("videoThumbnails"))
                    items += VideoItem(
                        id = videoId,
                        title = o.optString("title").ifBlank { "未命名视频" },
                        author = o.optString("author").ifBlank { "未知频道" },
                        cover = cover,
                        duration = formatSeconds(o.optLong("lengthSeconds", 0L)),
                        views = formatCount(o.optLong("viewCount", 0L)),
                        published = o.optString("publishedText"),
                        url = "https://www.youtube.com/watch?v=$videoId",
                        platform = VideoPlatform.YOUTUBE
                    )
                }
                if (items.isNotEmpty()) return items
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw YouTubeUnreachableException(
            "无法连接 YouTube 数据源。该平台通常需要境外网络，请确认网络后重试，" +
                "或用内置浏览器直接打开 YouTube 搜索。"
        ).also { it.initCause(lastError) }
    }

    private fun pickYouTubeThumb(host: String, thumbs: JSONArray?): String {
        if (thumbs == null || thumbs.length() == 0) return ""
        // 优先取靠后的较高清缩略图，否则取第一项。
        val candidates = buildList {
            for (i in 0 until thumbs.length()) {
                val u = thumbs.optJSONObject(i)?.optString("url").orEmpty()
                if (u.isNotBlank()) add(u)
            }
        }
        val raw = candidates.lastOrNull() ?: return ""
        return when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http") -> raw
            raw.startsWith("/") -> host + raw
            else -> "$host/$raw"
        }
    }

    // ---------------- helpers ----------------

    private fun httpGet(
        urlStr: String,
        referer: String? = null,
        cookie: String? = null,
        timeoutMs: Int = 7000
    ): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "application/json, text/plain, */*")
                setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                if (referer != null) setRequestProperty("Referer", referer)
                if (cookie != null) setRequestProperty("Cookie", cookie)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bytes = stream?.use { it.readBytes() } ?: return null
            if (code !in 200..299) null else bytes.toString(Charsets.UTF_8)
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun normalizeCover(pic: String): String = when {
        pic.startsWith("//") -> "https:$pic"
        pic.startsWith("http://") -> "https://" + pic.removePrefix("http://")
        else -> pic
    }

    private fun stripHtml(s: String): String =
        s.replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()

    private fun formatCount(value: Any?): String {
        val n = when (value) {
            is Number -> value.toLong()
            is String -> value.toLongOrNull() ?: return value
            else -> return ""
        }
        return when {
            n >= 100_000_000 -> String.format("%.1f亿", n / 100_000_000.0)
            n >= 10_000 -> String.format("%.1f万", n / 10_000.0)
            else -> n.toString()
        }
    }

    private fun formatSeconds(sec: Long): String {
        if (sec <= 0) return ""
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
        else String.format("%d:%02d", m, s)
    }
}

class BiliBlockedException(message: String) : Exception(message)
class YouTubeUnreachableException(message: String) : Exception(message)
