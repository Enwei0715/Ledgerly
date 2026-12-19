package com.enwei.ledgerly.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.net.EdgeNotifClient
import com.enwei.ledgerly.net.StoreMapClient
import java.util.concurrent.TimeUnit

/** 每週在 Wi-Fi 下檢查商店地圖（公開資料，不上傳任何資料）。失敗時沿用舊地圖，下個週期再試。 */
class PlacesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // 本地 Edge AI 通知辨識模型（Wi-Fi 按需下載）
        if (inputData.getBoolean("edge_model", false)) {
            val e = EdgeNotifClient.sync(applicationContext)
            return if (e != null && !EdgeNotifClient.downloaded(applicationContext) && runAttemptCount < 5) Result.retry() else Result.success()
        }
        // 使用者選「連上 Wi-Fi 再下載」的國外地圖
        inputData.getString("cc")?.let { cc ->
            val e = StoreMapClient.downloadCountry(applicationContext, cc, allowMetered = false)
            return if (e != null && runAttemptCount < 5) Result.retry() else Result.success()
        }
        val err = StoreMapClient.sync(applicationContext)
        if (runCatching { LedgerlyApp.instance.repo.settings.value.featureNotif }.getOrDefault(false)) {
            runCatching { EdgeNotifClient.sync(applicationContext) }
        }
        // 還沒有地圖時下載失敗（地圖尚未發布、連線中斷）：稍後重試，不要等到下週
        return if (err != null && !StoreMapClient.downloaded(applicationContext) && runAttemptCount < 5) Result.retry() else Result.success()
    }

    companion object {
        /** 在 Wi-Fi 下按需下載本地 Edge AI 通知辨識模型。 */
        fun scheduleEdgeModel(context: Context) {
            val req = OneTimeWorkRequestBuilder<PlacesWorker>()
                .setInputData(androidx.work.workDataOf("edge_model" to true))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("edge-notif-now", ExistingWorkPolicy.KEEP, req)
        }

        /** 等到 Wi-Fi 再下載某國地圖（使用者已同意）。 */
        fun queueCountry(context: Context, cc: String) {
            val req = OneTimeWorkRequestBuilder<PlacesWorker>()
                .setInputData(androidx.work.workDataOf("cc" to cc))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("places-$cc", ExistingWorkPolicy.REPLACE, req)
        }

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<PlacesWorker>(7, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("places", ExistingPeriodicWorkPolicy.KEEP, req)
            // 手機上還沒有地圖（新安裝，或之前下載失敗而要等一週）：在 Wi-Fi 下馬上下載一次
            if (!StoreMapClient.downloaded(context)) {
                val now = OneTimeWorkRequestBuilder<PlacesWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork("places-now", ExistingWorkPolicy.KEEP, now)
            }
        }
    }
}
