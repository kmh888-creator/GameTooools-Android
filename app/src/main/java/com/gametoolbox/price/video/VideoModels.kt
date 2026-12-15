package com.gametoolbox.price.video

/** 视频来源平台。 */
enum class VideoPlatform(val key: String, val label: String) {
    BILIBILI("bilibili", "B站"),
    YOUTUBE("youtube", "YouTube")
}

/** 统一的视频卡片模型（只保留公开搜索结果字段，点击跳转原平台页）。 */
data class VideoItem(
    val id: String,
    val title: String,
    val author: String,
    val cover: String,
    val duration: String,
    val views: String,
    val published: String,
    val url: String,
    val platform: VideoPlatform
)

/** 攻略分类关键词；每个分类按平台给出更合适的查询词。 */
data class VideoCategory(
    val id: String,
    val label: String,
    private val queryZh: String,
    private val queryEn: String
) {
    fun query(platform: VideoPlatform): String =
        if (platform == VideoPlatform.YOUTUBE) queryEn else queryZh

    companion object {
        val ALL = VideoCategory(
            "all", "综合",
            "SimCity BuildIt",
            "SimCity BuildIt"
        )
        val BEGINNER = VideoCategory(
            "beginner", "新手",
            "SimCity BuildIt 新手攻略",
            "SimCity BuildIt beginner guide"
        )
        val LAYOUT = VideoCategory(
            "layout", "布局",
            "SimCity BuildIt 布局 攻略",
            "SimCity BuildIt best layout design"
        )
        val PRODUCTION = VideoCategory(
            "production", "生产配方",
            "SimCity BuildIt 生产 配方",
            "SimCity BuildIt production items guide"
        )
        val MONEY = VideoCategory(
            "money", "赚钱绿钞",
            "SimCity BuildIt 赚钱 绿钞",
            "SimCity BuildIt earn simoleons neosimcash"
        )

        val entries = listOf(ALL, BEGINNER, LAYOUT, PRODUCTION, MONEY)
    }
}
