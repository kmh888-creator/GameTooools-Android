package com.gametoolbox.price.catalog

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 物价目录来源：
 * 1. 内置 assets，保证无网 / 国内网络受限也能立刻显示；
 * 2. 后台尝试从 CDN 拉取更新版 JSON，失败就静默沿用内置数据。
 *
 * SimCity BuildIt 没有公开实时交易行 API，这里是社区整理的
 * 默认价 / 最高限价静态配置，并非 GTHQ 实时挂单。
 */
class CatalogRepository(private val context: Context) {

    companion object {
        private const val ASSET_PATH = "catalogs/simcity_buildit.json"

        // 与仓库 main 分支保持一致；jsDelivr 在国内通常比 raw.githubusercontent 更易访问。
        private const val REMOTE_URL =
            "https://cdn.jsdelivr.net/gh/kmh888-creator/GameTooools-Android@main/catalogs/simcity_buildit.json"
    }

    suspend fun loadBundled(): Catalog? = withContext(Dispatchers.IO) {
        try {
            context.assets.open(ASSET_PATH).use { input ->
                parse(input.readBytes().toString(Charsets.UTF_8))
            }
        } catch (e: Exception) {
            null
        }
    }

    /** 拉取远程更新；超时、网络受限或解析失败都返回 null。 */
    suspend fun loadRemote(): Catalog? = withContext(Dispatchers.IO) {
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

    private fun parse(text: String): Catalog {
        val root = JSONObject(text)
        val arr = root.getJSONArray("items")
        val items = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    CatalogItem(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        nameZh = o.optString("nameZh"),
                        category = o.optString("category", "其他"),
                        minutes = if (o.isNull("minutes")) null else o.optInt("minutes"),
                        defaultPrice = if (o.isNull("default")) null else o.optInt("default"),
                        maxPrice = if (o.isNull("max")) null else o.optInt("max"),
                        materials = o.optString("materials")
                    )
                )
            }
        }
        return Catalog(
            game = root.optString("game", "SimCity BuildIt"),
            gameZh = root.optString("gameZh"),
            version = root.optInt("version", 1),
            updated = root.optString("updated"),
            source = root.optString("source"),
            sourceUrl = root.optString("sourceUrl"),
            items = items
        )
    }
}
