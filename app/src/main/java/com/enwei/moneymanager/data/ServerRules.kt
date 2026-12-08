package com.enwei.moneymanager.data

import android.content.Context
import android.util.Log
import com.enwei.moneymanager.core.MerchantEntry
import com.enwei.moneymanager.core.NotifyRule
import com.enwei.moneymanager.core.feed.FeedMerchantsFile
import com.enwei.moneymanager.core.feed.FeedNotifyFile
import com.enwei.moneymanager.core.feed.FeedSync
import com.enwei.moneymanager.net.FeedClient

/** 從共用伺服器下載並快取的通知格式庫與商家字典；沒有快取或讀不了時為空，記帳照常運作。 */
object ServerRules {
    @Volatile var rules: List<NotifyRule> = emptyList()
        private set
    @Volatile var merchants: List<MerchantEntry> = emptyList()
        private set

    /** 讀快取；不丟例外。檔案不存在、無法解析或格式版本不認得時該清單為空。 */
    fun load(ctx: Context) {
        rules = read(ctx, FeedSync.NOTIFY_PATH) {
            FeedSync.json.decodeFromString(FeedNotifyFile.serializer(), it).takeIf { f -> FeedSync.accepts(f.schema) }?.rules
        }
        merchants = read(ctx, FeedSync.MERCHANTS_PATH) {
            FeedSync.json.decodeFromString(FeedMerchantsFile.serializer(), it).takeIf { f -> FeedSync.accepts(f.schema) }?.merchants
        }
    }

    private fun <T> read(ctx: Context, path: String, parse: (String) -> List<T>?): List<T> = try {
        val f = FeedClient.cacheFile(ctx, path)
        if (f.exists()) parse(f.readText()).orEmpty() else emptyList()
    } catch (e: Exception) {
        Log.w("ServerRules", "Cannot read $path (${e.javaClass.simpleName})")
        emptyList()
    }
}
