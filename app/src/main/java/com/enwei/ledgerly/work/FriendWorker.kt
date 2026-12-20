package com.enwei.ledgerly.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.net.Cloud
import com.enwei.ledgerly.notify.AppNotices
import com.enwei.ledgerly.notify.NoticeKind
import java.util.concurrent.TimeUnit

/**
 * 好友傳來的共用帳、好友邀請：免費方案沒有伺服器推播，改成背景每 15 分鐘檢查一次，有新的就發通知。
 */
class FriendWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (Cloud.user.value == null || !Cloud.configured) return Result.success()
        Friends.sync() // sync() automatically invokes notifyUnseen()
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<FriendWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("friends", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
