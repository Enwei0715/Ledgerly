package com.enwei.ledgerly.split

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.StockSide
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.data.FxRateEntity
import com.enwei.ledgerly.data.StockTradeEntity
import com.enwei.ledgerly.data.TxnEntity
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.displayFx
import com.enwei.ledgerly.ui.nativePriceText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 不同幣別的帳戶、交易、股票：畫面上的總額都要先換算成基準幣別 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class CurrencyTest {
    private lateinit var p: Phone
    private var usd = 0L

    @Before fun setUp() {
        java.net.ProxySelector.setDefault(object : java.net.ProxySelector() {
            override fun select(uri: java.net.URI?) = listOf(java.net.Proxy(java.net.Proxy.Type.HTTP, java.net.InetSocketAddress("127.0.0.1", 9)))
            override fun connectFailed(uri: java.net.URI?, sa: java.net.SocketAddress?, e: java.io.IOException?) = Unit
        })
        Dispatchers.setMain(Dispatchers.Unconfined)
        p = Phone(ApplicationProvider.getApplicationContext(), "uidC", "小君")
        runBlocking {
            // 1 台幣 = 0.03125 美元（1 美元 = 32 台幣）、5 日圓
            p.repo.saveFx(listOf(FxRateEntity("TWD", 1.0, 0), FxRateEntity("USD", 0.03125, 0), FxRateEntity("JPY", 5.0, 0)))
            usd = p.repo.saveAccount(AccountEntity(name = "美元", type = AccountType.BANK, currency = "USD", initialBalance = 1000_00))
        }
    }

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(ok: (LedgerlyUiState) -> Boolean) = runBlocking { withTimeout(20_000) { p.vm.uiState.first { it.isLoaded && ok(it) } } }
    private fun spend(amount: Long, cur: String, acc: Long) = runBlocking {
        p.repo.saveTxn(TxnEntity(type = TxnType.EXPENSE, amount = amount, currency = cur, accountId = acc, date = System.currentTimeMillis()))
    }

    @Test fun foreignAccount_countsAtItsRate() {
        val s = state { it.accounts.any { a -> a.id == usd } }
        assertEquals(32_000.0, s.netWorth, 0.01)
        val a = s.accounts.first { it.id == usd }
        assertEquals(1000.0, a.nativeBalance, 0.01); assertTrue(a.isForeign)
    }

    @Test fun foreignSpending_addsUpInBase() {
        spend(10_00, "USD", usd); spend(500_00, "JPY", p.card); spend(80_00, "TWD", p.cash)
        val s = state { it.transactions.size == 3 }
        assertEquals(320.0 + 100.0 + 80.0, s.monthlyExpense, 0.01)
        assertEquals(990 * 32.0 - 100 - 80, s.netWorth, 0.01)
    }

    @Test fun foreignStocks_useTheirMarketCurrency() {
        // 舊版把日股也存成美元
        runBlocking {
            p.repo.saveTrade(StockTradeEntity(market = Market.US, symbol = "AAPL", name = null, side = StockSide.BUY, shares = 2.0, price = 100.0, currency = "USD", date = 20_000))
            p.repo.saveTrade(StockTradeEntity(market = Market.US, symbol = "7203.T", name = null, side = StockSide.BUY, shares = 10.0, price = 3000.0, currency = "USD", date = 20_000))
        }
        val s = state { it.holdings.size == 2 }
        assertEquals(200 * 32.0 + 30_000 / 5.0, s.portfolioMarketValue, 0.5)
    }

    @Test fun friendsDebt_isPartOfNetWorth() {
        val before = state { true }.netWorth
        p.act { saveQuickTransaction("IOU", 500.0, "", "", "", "測試現金", "", true, "小明", "2026-12-01", "10:00", "") }
        val s = state { it.friends.isNotEmpty() && it.friendsNet != 0.0 && it.totalCashAssets < 32_000.0 }
        assertEquals(500.0, s.friendsNet, 0.01); assertEquals(before, s.netWorth, 0.01)
    }

    @Test fun changingBaseCurrency_convertsBudgetAndTotals() {
        p.repo.settings.update { it.copy(budgets = mapOf(0L to 32_000_00L)) }
        state { it.fxRates.isNotEmpty() && it.accounts.any { a -> a.id == usd } }
        p.vm.updateSettings { it.copy(baseCurrency = "USD") }
        assertEquals(1000_00L, p.repo.settings.value.budgets[0L])
        val s = state { it.settings.baseCurrency == "USD" }
        assertEquals(1000.0, s.netWorth, 0.01)
        p.repo.settings.update { it.copy(baseCurrency = "TWD") }
    }

    @Test fun adjustBalance_usesAccountCurrency() {
        state { it.accounts.any { a -> a.id == usd } }
        p.act { adjustBalance(usd, 1200.0) }
        assertEquals(1200_00L, runBlocking { p.db.accounts().all().first { it.id == usd }.initialBalance })
    }

    @Test fun missingRates_fallBackToApproximate() {
        val v = displayFx("TWD", emptyMap()).convert(100_00L, "USD") / 100.0
        assertTrue("$v", v in 2500.0..4000.0)
    }

    @Test fun priceText_isNative() {
        assertEquals("NT$ 2,120", nativePriceText(Market.TW, "2330", 2120.0))
        assertEquals("NT$ 98.1", nativePriceText(Market.TW, "2344", 98.10))
        assertEquals("US$ 185.50", nativePriceText(Market.US, "AAPL", 185.5))
        assertEquals("¥ 2,800", nativePriceText(Market.US, "7203.T", 2800.0))
    }
}
