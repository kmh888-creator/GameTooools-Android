package com.gametoolbox.price.wiki

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 攻略信息流来源：
 * 1. 内置 assets，保证无网也能看到卡片；
 * 2. 后台尝试从 CDN 拉取更新版 JSON，失败沿用内置数据。
 *
 * 条目只是聚合的平台链接，正文不在 App 内托管；打开时走内置浏览器并拦截外部深链。
 */
class GuideRepository(private val context: Context) {

    companion object {
        private const val ASSET_PATH = "catalogs/simcity_buildit_guides.json"
        private const val REMOTE_URL =
            "https://cdn.jsdelivr.net/gh/kmh888-creator/GameTooools-Android@main/catalogs/simcity_buildit_guides.json"
    }

    suspend fun loadBundled(): GuideDoc? = withContext(Dispatchers.IO) {
        try {
            context.assets.open(ASSET_PATH).use { input ->
                parse(input.readBytes().toString(Charsets.UTF_8))
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun loadRemote(): GuideDoc? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(REMOTE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) null
            else {
                val text = conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
                parse(text)
            }
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun parse(text: String): GuideDoc {
        val root = JSONObject(text)
        val arr = root.getJSONArray("guides")
        val guides = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    GuideEntry(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        platform = o.optString("platform", "其他"),
                        tag = o.optString("tag"),
                        summary = o.optString("summary"),
                        url = o.getString("url")
                    )
                )
            }
        }
        return GuideDoc(
            game = root.optString("game", "SimCity BuildIt"),
            gameZh = root.optString("gameZh"),
            version = root.optInt("version", 1),
            updated = root.optString("updated"),
            source = root.optString("source"),
            sourceUrl = root.optString("sourceUrl"),
            guides = guides
        )
    }
}
