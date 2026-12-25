package com.enwei.ledgerly

import com.enwei.ledgerly.ui.screens.AverageDays
import com.enwei.ledgerly.ui.screens.averageDays
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AverageDaysTest {
    private val first = LocalDate.of(2026, 12, 1)
    private val last = LocalDate.of(2026, 12, 31)

    @Test fun `本月只算到今天`() =
        assertEquals(AverageDays(19, 7), averageDays(first, last, LocalDate.of(2026, 12, 26)))

    @Test fun `過去的月份算整個月`() =
        assertEquals(31, averageDays(first, last, LocalDate.of(2027, 2, 1)).total)

    @Test fun `未來的月份算整個月`() =
        assertEquals(31, averageDays(first, last, LocalDate.of(2026, 11, 1)).total)

    @Test fun `只有一天`() = assertEquals(1, averageDays(first, first, first).total)
}
