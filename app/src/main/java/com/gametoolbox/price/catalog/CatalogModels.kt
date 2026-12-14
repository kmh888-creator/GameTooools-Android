package com.gametoolbox.price.catalog

/** 只读游戏物价目录（来自社区静态定价数据，不是实时交易行行情）。 */
data class CatalogItem(
    val id: String,
    val name: String,
    val nameZh: String,
    val category: String,
    /** 参考生产/合成总耗时（分钟），未知为 null。 */
    val minutes: Int?,
    val defaultPrice: Int?,
    val maxPrice: Int?,
    val materials: String
)

data class Catalog(
    val game: String,
    val gameZh: String,
    val version: Int,
    val updated: String,
    val source: String,
    val sourceUrl: String,
    val items: List<CatalogItem>
)
