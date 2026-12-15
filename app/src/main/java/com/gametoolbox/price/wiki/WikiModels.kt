package com.gametoolbox.price.wiki

/** 只读游戏百科条目（社区整理攻略，在线拉取、内置兜底，不可编辑）。 */
data class WikiEntry(
    val id: String,
    val title: String,
    val titleEn: String?,
    val category: String,
    val summary: String,
    val body: List<String>,
    val tags: List<String>
)

data class WikiDoc(
    val game: String,
    val gameZh: String,
    val version: Int,
    val updated: String,
    val source: String,
    val sourceUrl: String,
    val entries: List<WikiEntry>
)

/** 攻略信息流卡片：聚合外部平台链接，只读，点进内置浏览器打开。 */
data class GuideEntry(
    val id: String,
    val title: String,
    val platform: String,
    val tag: String,
    val summary: String,
    val url: String
)

data class GuideDoc(
    val game: String,
    val gameZh: String,
    val version: Int,
    val updated: String,
    val source: String,
    val sourceUrl: String,
    val guides: List<GuideEntry>
)
