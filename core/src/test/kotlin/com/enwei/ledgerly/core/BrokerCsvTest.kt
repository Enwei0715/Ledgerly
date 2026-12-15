package com.enwei.ledgerly.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BrokerCsvTest {
    @Test fun twBrokerWithPreambleAndRocDate() {
        val csv = """
            帳號：9A81-XXXX,期間：113/01/01~113/06/30
            成交日期,股票代號,股票名稱,買賣別,成交股數,成交價,手續費,交易稅
            113/05/02,2330,台積電,現買,"1,000",780.5,1112,0
            113/05/20,0056,元大高股息,現賣,500,38.2,27,57
            小計,,,,,,,
        """.trimIndent()
        val r = BrokerCsv.parse(csv)
        assertEquals(2, r.rows.size)
        assertEquals(1, r.skipped)
        assertEquals(LocalDate.of(2024, 5, 2), r.rows[0].date)
        assertEquals(1000.0, r.rows[0].shares, 0.0)
        assertEquals(StockSide.SELL, r.rows[1].side)
        assertEquals(57.0, r.rows[1].tax, 0.0)
        assertEquals(Market.TW, r.rows[1].market)
    }

    @Test fun usBrokerEnglish() {
        val csv = "Trade Date,Action,Symbol,Quantity,Price,Commission\n03/15/2024,Buy,AAPL,10,172.3,0\n"
        val r = BrokerCsv.parse(csv)
        assertEquals(1, r.rows.size)
        assertEquals(Market.US, r.rows[0].market)
        assertEquals(LocalDate.of(2024, 3, 15), r.rows[0].date)
    }

    @Test fun reportsMissingColumns() {
        val r = BrokerCsv.parse("日期,代號,名稱\n2024/1/2,2330,台積電")
        assertEquals(listOf("買賣", "股數", "價格"), r.missing)
    }
}
