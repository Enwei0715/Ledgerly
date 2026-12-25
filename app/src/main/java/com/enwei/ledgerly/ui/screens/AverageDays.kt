package com.enwei.ledgerly.ui.screens

import java.time.LocalDate

/** 日均的分母：區間內已經過的天數（含沒花錢的日子）。首頁與統計都用這個，數字才會一致。 */
internal data class AverageDays(val weekdays: Int, val weekends: Int) {
    val total: Int get() = weekdays + weekends
}

/** 還沒到的日子不算；整段都在未來時就照整段計算。 */
internal fun averageDays(start: LocalDate, end: LocalDate, today: LocalDate): AverageDays {
    val last = if (today in start..end) today else end
    var weekdays = 0
    var weekends = 0
    var d = start
    while (!d.isAfter(last)) {
        if (d.dayOfWeek.value >= 6) weekends++ else weekdays++
        d = d.plusDays(1)
    }
    return AverageDays(weekdays, weekends)
}
