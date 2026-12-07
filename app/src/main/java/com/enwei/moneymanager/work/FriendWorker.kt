package com.enwei.moneymanager.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.enwei.moneymanager.data.Friends
import com.enwei.moneymanager.net.Cloud
import com.enwei.moneymanager.notify.AppNotices
import com.enwei.moneymanager.notify.NoticeKind
import java.util.concurrent.TimeUnit

/**
 * 好友傳來的共用帳、好友邀請：免費方案沒有伺服器推播，改成背景每 15 分鐘檢查一次，有新的就發通知。
 */
class FriendWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (Cloud.user.value == null || !Cloud.configured) return Result.success()
        if (!Friends.sync()) return Result.success()
        val fresh = Friends.unseen()
        if (fresh.isNotEmpty()) {
            val n = Friends.inbox.value.size
            val req = Friends.friends.value.count { !it.accepted && it.incoming }
            val lines = Friends.inbox.value.take(5).map { "${it.title}：${Friends.describe(it)}" } +
                Friends.friends.value.filter { !it.accepted && it.incoming }.map { "${it.name} 想加你為好友" }
            AppNotices.post(applicationContext, NoticeKind.SHARED, 7301,
                if (n > 0) "$n 筆共用帳待確認" else "$req 個好友邀請", lines.firstOrNull().orEmpty(), "friends", lines)
            Friends.markSeen()
        }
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
