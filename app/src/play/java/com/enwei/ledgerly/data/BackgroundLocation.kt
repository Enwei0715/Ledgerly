package com.enwei.ledgerly.data

import android.content.Context

/** Google Play 版只在使用中定位，不要求背景位置。 */
object BackgroundLocation {
    fun granted(@Suppress("UNUSED_PARAMETER") ctx: Context): Boolean = false
}
