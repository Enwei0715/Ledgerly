package com.enwei.ledgerly.net

import android.content.Context
import com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision

/** Google Play 版沒有這個功能：只留共用程式需要的空殼，實作在 src/github。 */
@Suppress("UNUSED_PARAMETER")
object EdgeNotifClient {
    fun init(ctx: Context) = Unit
    fun downloaded(ctx: Context): Boolean = false
    suspend fun sync(ctx: Context, allowMetered: Boolean = false): String? = null
    fun classify(pkg: String, title: String?, text: String?, defaultCurrency: String = "TWD"): EdgeDecision? = null
}
