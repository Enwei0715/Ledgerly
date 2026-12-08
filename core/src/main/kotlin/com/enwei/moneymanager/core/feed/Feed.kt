package com.enwei.moneymanager.core.feed

import com.enwei.moneymanager.core.MerchantEntry
import com.enwei.moneymanager.core.NotifyRule
import kotlinx.serialization.Serializable

/**
 * 帳理共用伺服器（https://data.enwei.org/）發布的公開檔案格式。
 * 欄位都有預設值：伺服器之後新增或缺少欄位時仍可讀取。
 */
@Serializable
data class FeedManifest(val schema: Int = 0, val updatedAt: String = "", val files: List<FeedFile> = emptyList())

@Serializable
data class FeedFile(val path: String, val updatedAt: String = "", val sha256: String = "")

/** news/latest.json：最近 48 小時的新聞與標註。 */
@Serializable
data class FeedNews(val schema: Int = 0, val updatedAt: String = "", val items: List<FeedItem> = emptyList())

@Serializable
data class FeedItem(
    val id: String,
    val title: String = "",
    val content: String = "",
    val contentLevel: String = "title",
    val source: String = "",
    val domain: String = "",
    val url: String = "",
    val lang: String = "zh",
    /** 1＝官方公告，2＝通訊社與財經媒體 */
    val tier: Int = 2,
    val epochSec: Long = 0,
    val duplicateCount: Int = 1,
    val tagged: Boolean = false,
    /** 伺服器以關鍵字標註（AI 尚未標註） */
    val local: Boolean = false,
    val symbols: List<String> = emptyList(),
    val theme: String = "",
    /** 八大面向 */
    val dims: List<String> = emptyList(),
    val sentiment: Int = 0,
    val importance: Int = 1,
    val note: String = "",
    /** 有對應的官方重大訊息 */
    val official: Boolean = false,
    /** 只有一個媒體報導 */
    val singleSource: Boolean = false,
)

/** news/digest/<日期>.json：當天各題材的重點。 */
@Serializable
data class FeedDigestFile(val schema: Int = 0, val updatedAt: String = "", val day: String = "", val digests: List<FeedDigest> = emptyList())

@Serializable
data class FeedDigest(
    val key: String,
    val day: String = "",
    val theme: String = "",
    val points: List<FeedPoint> = emptyList(),
    val count: Int = 0,
    val contentHash: String = "",
    val updatedAt: Long = 0,
)

@Serializable
data class FeedPoint(
    val text: String,
    val symbols: List<String> = emptyList(),
    val sentiment: Int = 0,
    val count: Int = 1,
    val sourceIds: List<String> = emptyList(),
)

/** news/report/<日期>.json：公共市場報告（不含個人持股與推薦）。 */
@Serializable
data class FeedReportFile(val schema: Int = 0, val updatedAt: String = "", val report: FeedReport)

@Serializable
data class FeedReport(
    val day: String = "",
    val summary: String = "",
    val outlook: String = "",
    val themes: List<String> = emptyList(),
    val keyNews: List<FeedKeyNews> = emptyList(),
    val overview: List<String> = emptyList(),
    val createdAt: Long = 0,
)

@Serializable
data class FeedKeyNews(val id: String, val why: String = "")

/** rules/notify.json：通知樣板規則。 */
@Serializable
data class FeedNotifyFile(val schema: Int = 0, val updatedAt: String = "", val rules: List<NotifyRule> = emptyList())

/** dict/merchants.json：商家字典。 */
@Serializable
data class FeedMerchantsFile(val schema: Int = 0, val updatedAt: String = "", val merchants: List<MerchantEntry> = emptyList())
