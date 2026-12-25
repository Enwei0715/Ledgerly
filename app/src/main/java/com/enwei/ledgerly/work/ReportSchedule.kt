package com.enwei.ledgerly.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.data.AppSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * 每日報告與推薦檢討的時間表（使用者在投資頁的資料集設定選擇）：
 * - 報告（選股與持股動作）在指定時間產生，預設週一到週五 8:30；前 30 分鐘先把新聞整理好，時間到就能很快產生。
 * - 其他時間只蒐集與整理新聞（NewsWorker），不產生報告。
 * - 每天收盤後（預設 14:30）自動檢討推薦的股票，規則套用到下一次報告。
 * 背景排程可能被系統延後：新聞更新或開啟 App 時會檢查有沒有錯過的報告，錯過就補產生。
 */
object ReportSchedule {
    private const val PREP_MIN = 30

    fun isDay(s: AppSettings, d: LocalDate): Boolean {
        if (s.reportDays and (1 shl (d.dayOfWeek.value - 1)) == 0) return false
        // 休市日：週末以外的國定假日、颱風假（補行上班的週六台股也不開盤，週六本來就要使用者勾選才會產生）
        return !(s.reportSkipHolidays && d.dayOfWeek.value <= 5 && !com.enwei.ledgerly.core.TaiwanHolidays.isBusinessDay(d))
    }

    private fun at(d: LocalDate, min: Int) = d.atTime(LocalTime.of(min / 60, min % 60))
    private fun millis(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** 下一次（[from] 之後）符合星期與休市設定的 [min] 時刻；兩週內都沒有（例如沒勾任何一天）回傳 null */
    fun next(s: AppSettings, min: Int, from: LocalDateTime = LocalDateTime.now()): LocalDateTime? =
        (0L..14L).map { from.toLocalDate().plusDays(it) }.filter { isDay(s, it) }.map { at(it, min) }.firstOrNull { it.isAfter(from) }

    /** 今天該產生報告、時間已到，但還沒有這個時間之後的報告：補產生 */
    fun overdue(s: AppSettings, lastReportAt: Long, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val d = now.toLocalDate()
        if (!s.advisorDaily || !isDay(s, d)) return false
        val slot = at(d, s.reportTimeMin)
        return !now.isBefore(slot) && lastReportAt < millis(slot)
    }

    /** 依目前設定排定下一次的整理、報告與檢討（設定改變、開 App、每次執行完都呼叫） */
    fun schedule(context: Context) {
        val s = LedgerlyApp.repo.settings.value
        val wm = WorkManager.getInstance(context)
        val now = LocalDateTime.now()
        val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        fun enqueue(name: String, at: LocalDateTime?, kind: String) {
            if (at == null) { wm.cancelUniqueWork(name); return }
            val delay = (millis(at) - System.currentTimeMillis()).coerceAtLeast(0)
            wm.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<ScheduleWorker>().setInputData(androidx.work.workDataOf("kind" to kind))
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS).setConstraints(net).build())
        }
        val on = s.featureStocks && s.advisorDaily
        val report = if (on) next(s, s.reportTimeMin, now) else null
        enqueue("report-daily", report, "report")
        // 報告前 30 分鐘先整理新聞（若那個時間已過，就不排）
        enqueue("report-prep", report?.minusMinutes(PREP_MIN.toLong())?.takeIf { it.isAfter(now) }, "prep")
        enqueue("pick-review", if (on && s.pickAutoReview && s.aiEnabled) next(s, s.pickReviewTimeMin, now) else null, "review")
    }

    /** 給畫面顯示：例如「週一至週五 08:30」 */
    fun describe(s: AppSettings): String {
        val names = if (com.enwei.ledgerly.ui.I18n.isEnglishNow) listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") else listOf("一", "二", "三", "四", "五", "六", "日")
        val days = (0..6).filter { s.reportDays and (1 shl it) != 0 }
        val d = when {
            days.size == 7 -> com.enwei.ledgerly.ui.bi("每天", "Every day")
            days == (0..4).toList() -> com.enwei.ledgerly.ui.bi("週一至週五", "Mon–Fri")
            days.isEmpty() -> com.enwei.ledgerly.ui.bi("未選擇", "No days chosen")
            else -> com.enwei.ledgerly.ui.bi("週" + days.joinToString("、") { names[it] }, days.joinToString(", ") { names[it] })
        }
        return "$d %02d:%02d".format(s.reportTimeMin / 60, s.reportTimeMin % 60)
    }
}

/** 依時間表執行：prep 只整理新聞、report 產生報告、review 檢討推薦；做完排下一次。 */
class ScheduleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val kind = inputData.getString("kind").orEmpty()
        val s = LedgerlyApp.repo.settings.value
        try {
            if (!s.featureStocks || !s.advisorDaily) return Result.success()
            when (kind) {
                "prep" -> ReportJob.start(applicationContext, refreshOnly = true, userInitiated = false)
                "report" -> if (ReportSchedule.isDay(s, LocalDate.now())) ReportJob.start(applicationContext, refreshOnly = false, userInitiated = false)
                "review" -> if (s.pickAutoReview && com.enwei.ledgerly.net.GroqAi.enabled) {
                    // 失敗（沒有推薦紀錄、AI 額度用完）不重試：明天收盤後再檢討，報告沿用上一次的規則
                    com.enwei.ledgerly.data.PickReview.run().onFailure { android.util.Log.w("PickReview", it.message.orEmpty()) }
                }
            }
        } finally {
            ReportSchedule.schedule(applicationContext)
        }
        return Result.success()
    }
}
