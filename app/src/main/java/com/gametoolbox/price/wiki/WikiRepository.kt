package com.gametoolbox.price.wiki

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 百科来源：
 * 1. 内置 assets，保证无网 / 国内网络受限也能立刻显示；
 * 2. 后台尝试从 CDN 拉取更新版 JSON，失败就静默沿用内置数据。
 *
 * 条目为社区整理的攻略参考，不是官方文档，数值以游戏内当前版本为准。
 */
class WikiRepository(private val context: Context) {

    companion object {
        private const val ASSET_PATH = "catalogs/simcity_buildit_wiki.json"

        // 与仓库 main 分支保持一致；jsDelivr 在国内通常比 raw.githubusercontent 更易访问。
        private const val REMOTE_URL =
            "https://cdn.jsdelivr.net/gh/kmh888-creator/GameTooools-Android@main/catalogs/simcity_buildit_wiki.json"
    }

    suspend fun loadBundled(): WikiDoc? = withContext(Dispatchers.IO) {
        try {
            context.assets.open(ASSET_PATH).use { input ->
                parse(input.readBytes().toString(Charsets.UTF_8))
            }
        } catch (e: Exception) {
            null
        }
    }

    /** 拉取远程更新；超时、网络受限或解析失败都返回 null。 */
    suspend fun loadRemote(): WikiDoc? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(REMOTE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                val text = conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
                parse(text)
            }
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun parse(text: String): WikiDoc {
        val root = JSONObject(text)
        val arr = root.getJSONArray("entries")
        val entries = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val bodyArr = o.optJSONArray("body")
                val body = if (bodyArr != null) {
                    List(bodyArr.length()) { bodyArr.getString(it) }
                } else emptyList()
                val tagsArr = o.optJSONArray("tags")
                val tags = if (tagsArr != null) {
                    List(tagsArr.length()) { tagsArr.getString(it) }
                } else emptyList()
                add(
                    WikiEntry(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        titleEn = if (o.isNull("titleEn")) null else o.optString("titleEn").ifBlank { null },
                        category = o.optString("category", "其他"),
                        summary = o.optString("summary"),
                        body = body,
                        tags = tags
                    )
                )
            }
        }
        return WikiDoc(
            game = root.optString("game", "SimCity BuildIt"),
            gameZh = root.optString("gameZh"),
            version = root.optInt("version", 1),
            updated = root.optString("updated"),
            source = root.optString("source"),
            sourceUrl = root.optString("sourceUrl"),
            entries = entries
        )
    }
}
