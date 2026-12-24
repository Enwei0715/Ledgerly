package com.enwei.ledgerly.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** 讀到付款通知時 App 多半在背景，要「一律允許」才拿得到位置。只有 GitHub 版會用到。 */
object BackgroundLocation {
    fun granted(ctx: Context): Boolean = Build.VERSION.SDK_INT < 29 ||
        ctx.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
}
