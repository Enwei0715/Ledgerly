package com.enwei.ledgerly.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 各交易所的當地時間與開盤時段；夏令時間由時區自動處理。 */
object MarketHours {
    private enum class Venue(val zone: ZoneId, val open: Int, val close: Int) {
        TW(ZoneId.of("Asia/Taipei"), 9 * 60, 13 * 60 + 30),
        JP(ZoneId.of("Asia/Tokyo"), 9 * 60, 15 * 60 + 30),
        KR(ZoneId.of("Asia/Seoul"), 9 * 60, 15 * 60 + 30),
        HK(ZoneId.of("Asia/Hong_Kong"), 9 * 60 + 30, 16 * 60),
        US(ZoneId.of("America/New_York"), 9 * 60 + 30, 16 * 60),
    }

    /** 收盤後再多留的時間：背景工作每 15 分鐘一次，留 20 分鐘才一定看得到收盤價 */
    private const val GRACE = 20

    private fun venue(symbol: String): Venue {
        val u = symbol.trim().uppercase()
        return when {
            marketOf(u) == Market.TW -> Venue.TW
            u.endsWith(".T") -> Venue.JP
            u.endsWith(".KS") || u.endsWith(".KQ") -> Venue.KR
            u.endsWith(".HK") -> Venue.HK
            else -> Venue.US
        }
    }

    /** 現在是否該檢查這檔股票（盤中，含剛收盤）。國外的假日不另外列：當天沒有新報價，自然不會有新提醒。 */
    fun isOpen(symbol: String, now: Instant): Boolean {
        val v = venue(symbol)
        val t = now.atZone(v.zone)
        val businessDay = if (v == Venue.TW) TaiwanHolidays.isBusinessDay(t.toLocalDate())
        else t.dayOfWeek != DayOfWeek.SATURDAY && t.dayOfWeek != DayOfWeek.SUNDAY
        return businessDay && t.hour * 60 + t.minute in v.open..v.close + GRACE
    }

    /** 這個報價屬於交易所當地的哪一天；美股一個交易日在台灣會跨過午夜 */
    fun tradingDay(symbol: String, quotedAt: Instant): LocalDate = quotedAt.atZone(venue(symbol).zone).toLocalDate()
}
