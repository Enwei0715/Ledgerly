package com.enwei.ledgerly.net

import android.content.Context

/** Google Play 版沒有這個功能：只留共用程式需要的空殼，實作在 src/github。 */
object AdbUnlock {
    fun granted(@Suppress("UNUSED_PARAMETER") ctx: Context): Boolean = true
}
