package com.enwei.ledgerly.notify

import android.content.Context

/** Google Play 版沒有這個功能：只留共用程式需要的空殼，實作在 src/github。 */
@Suppress("UNUSED_PARAMETER")
object TxnNotificationListener {
    fun isEnabled(context: Context): Boolean = false
    fun openSettings(context: Context) = Unit
}
