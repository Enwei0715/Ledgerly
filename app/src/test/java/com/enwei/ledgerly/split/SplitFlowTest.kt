package com.enwei.ledgerly.split

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.net.Cloud
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 兩支手機（小安、小碧）互為好友，實際走記帳、編輯、還款、刪除、復原與同步 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class SplitFlowTest {
    private val cloud = FakeFirestore()
    private lateinit var a: Phone
    private lateinit var b: Phone

    @Before fun setUp() {
        // 測試不連網：行情、新聞等請求立刻失敗
        java.net.ProxySelector.setDefault(object : java.net.ProxySelector() {
            override fun select(uri: java.net.URI?) = listOf(java.net.Proxy(java.net.Proxy.Type.HTTP, java.net.InetSocketAddress("127.0.0.1", 9)))
            override fun connectFailed(uri: java.net.URI?, sa: java.net.SocketAddress?, e: java.io.IOException?) = Unit
        })
        Dispatchers.setMain(Dispatchers.Unconfined)
        Cloud.testClient = OkHttpClient.Builder().addInterceptor(cloud).build()
        val base = ApplicationProvider.getApplicationContext<Application>()
        a = Phone(base, "uidA", "小安"); b = Phone(base, "uidB", "小碧")
        a.use(); a.sync(); b.use(); b.sync()
        val code = Friends.code.value!!
        a.use(); runBlocking { Friends.addByCode(code) }
        b.use(); b.sync(); runBlocking { Friends.accept(Friends.friends.value.single()) }; b.sync()
        a.use(); a.sync()
    }

    @After fun tearDown() { Cloud.testClient = null; Dispatchers.resetMain() }

    private fun pay(vararg p: Pair<String, Int>) = p.joinToString("\u001F") { it.first + "\u001E" + it.second * 100 }
    private fun friendPays(payer: String, mine: Int, vararg p: Pair<String, Int>) = "\u001DPAYER:" + payer + "\u001E" + mine * 100 + "\u001F" + pay(*p)

    private fun Phone.add(kind: String, amt: Int, contact: String = "", lent: Boolean = true, title: String = "晚餐", note: String = "") = act {
        saveQuickTransaction(kind, amt.toDouble(), title, "餐飲", "餐飲", "測試現金", "測試銀行", lent, contact, "2026-12-01", "18:30", note)
    }
    private fun Phone.editSplit(id: Long, amt: Int, contact: String, kind: String = "SPLIT", title: String = "晚餐") = act {
        updateTransactionAsSplit(id, kind, amt.toDouble(), title, "餐飲", "餐飲", "測試現金", contact, "2026-12-01", "18:30", "")
    }
    private fun Phone.edit(id: Long, kind: String, amt: Int, contact: String = "", lent: Boolean = true, title: String = "晚餐", note: String = "") = act {
        updateTransactionFull(id, kind, amt.toDouble(), title, "餐飲", "餐飲", "測試現金", "測試銀行", lent, contact, "2026-12-02", "09:15", note)
    }
    private fun main(p: Phone) = p.txns().first { it.type == TxnType.EXPENSE }
    /** A 送出、B 收到並全部加入 */
    private fun deliver() {
        a.use(); a.sync(); b.use(); b.sync()
        Friends.inbox.value.forEach { s -> b.act { applyFriendShare(s, b.cash, null) } }
        b.sync()
    }
    private fun inboxOfB(): List<Friends.Share> { a.use(); a.sync(); b.use(); b.sync(); return Friends.inbox.value }

    @Test fun iPay_newSplit_reachesFriend() {
        a.add("SPLIT", 300, pay("小碧" to 100)); assertEquals(100, a.owes("小碧")); assertEquals(-30000, a.balance(a.cash))
        deliver()
        assertEquals(-100, b.owes("小安")); assertEquals(0, b.balance(b.cash)); assertEquals("晚餐", main(b).merchant)
    }

    @Test fun friendPays_newSplit_reachesFriend() {
        a.add("SPLIT", 300, friendPays("小碧", 100, "小碧" to 200)); assertEquals(-100, a.owes("小碧"))
        val s = inboxOfB().single()
        assertEquals("uidB", s.payer); assertEquals(30000, s.total); assertEquals(20000L, s.parts["uidB"])
        b.act { applyFriendShare(s, b.cash, null) }
        assertEquals(100, b.owes("小安")); assertEquals(-30000, b.balance(b.cash))
    }

    @Test fun friendPays_fromSplitScreen_reachesFriend() {
        a.act { addSplit("電影", 60000, listOf("小碧" to 30000L), "小碧", 30000, "") }
        assertEquals(60000, inboxOfB().single().total)
    }

    @Test fun friendPays_editKeepsTotalAndOthers() {
        a.add("SPLIT", 600, friendPays("小碧", 100, "小碧" to 300, "阿丙" to 200))
        val seed = runBlocking { a.vm.loadTxnForQuickAdd(main(a).id)!! }
        assertEquals("600", seed.amount); assertEquals(listOf("小碧", "阿丙"), seed.splitFriends)
        assertEquals("300", seed.splitCustom["小碧"]); assertEquals("200", seed.splitCustom["阿丙"]); assertEquals("小碧", seed.splitPayer)
    }

    @Test fun friendPays_withNothingForMe_savesNothing() {
        val before = a.txns().size
        a.add("SPLIT", 300, friendPays("小碧", 0, "小碧" to 300))
        assertEquals(before, a.txns().size)
        assertTrue(runBlocking { a.db.accounts().all().none { it.name.contains("PAYER") } })
    }

    @Test fun editAmount_updatesFriendInPlace() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); a.editSplit(main(a).id, 500, pay("小碧" to 250), title = "火鍋"); deliver()
        assertEquals(-250, b.owes("小安")); assertEquals(1, b.txns().size); assertEquals("火鍋", main(b).merchant)
        assertEquals(1, cloud.docs.keys.count { it.startsWith("shares/") })
    }

    @Test fun editNothingRelevant_doesNotNotifyFriend() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); a.act { setAccountFor(listOf(main(a).id), a.card) }
        assertTrue(inboxOfB().isEmpty())
        assertEquals(-30000, a.balance(a.card)); assertEquals(0, a.balance(a.cash)); assertEquals(100, a.owes("小碧"))
    }

    @Test fun splitToPlainExpense_withdrawsFromFriend() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); a.edit(main(a).id, "EXPENSE", 300)
        assertEquals(0, a.owes("小碧")); assertEquals(-30000, a.balance(a.cash)); assertEquals(1, a.txns().size)
        deliver(); assertTrue(b.txns().isEmpty()); assertEquals(0, b.owes("小安"))
    }

    @Test fun iPayToFriendPays_leavesNoOldAdvance() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); a.editSplit(main(a).id, 300, friendPays("小碧", 100, "小碧" to 200))
        assertEquals(-100, a.owes("小碧")); assertEquals(0, a.balance(a.cash)); assertEquals(1, a.txns().size)
        deliver(); assertEquals(100, b.owes("小安"))
    }

    @Test fun friendPaysToPlain_leavesFriendAccount() {
        a.add("SPLIT", 300, friendPays("小碧", 100, "小碧" to 200))
        a.edit(main(a).id, "EXPENSE", 300)
        assertEquals(0, a.owes("小碧")); assertEquals(-30000, a.balance(a.cash))
    }

    @Test fun fullAdvance_backToSplit_balancesStayRight() {
        a.add("SPLIT", 200, pay("小碧" to 200)); assertEquals(200, a.owes("小碧")); deliver(); assertEquals(-200, b.owes("小安"))
        a.use(); a.editSplit(a.txns().single().id, 200, pay("小碧" to 50))
        assertNull(main(a).toAccountId); assertEquals(50, a.owes("小碧")); assertEquals(-20000, a.balance(a.cash))
        deliver(); assertEquals(-50, b.owes("小安"))
    }

    @Test fun expenseSplit_toIncomeSplit_flipsDirection() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); a.editSplit(main(a).id, 300, pay("小碧" to 100), kind = "SPLIT_IN")
        assertEquals(-100, a.owes("小碧")); assertEquals(30000, a.balance(a.cash))
        deliver(); assertTrue(b.txns().isEmpty())
    }

    @Test fun fullAdvanceForTwo_toPlain_removesBoth() {
        a.add("SPLIT", 400, pay("小碧" to 200, "阿丙" to 200)); assertEquals(2, a.txns().size)
        a.edit(a.txns().minOf { it.id }, "EXPENSE", 400)
        assertEquals(1, a.txns().size); assertEquals(0, a.owes("小碧")); assertEquals(0, a.owes("阿丙"))
    }

    @Test fun deleteOneAdvance_ofFullAdvanceForTwo_keepsOtherSynced() {
        a.add("SPLIT", 400, pay("阿丙" to 200, "小碧" to 200)); deliver(); assertEquals(-200, b.owes("小安"))
        a.use(); val c = a.person("阿丙"); a.act { deleteTransaction(a.txns().first { it.toAccountId == c }.id) }
        deliver(); assertEquals(-200, b.owes("小安"))
        a.use(); a.act { deleteTransaction(a.txns().single().id) }
        deliver(); assertEquals(0, b.owes("小安"))
    }

    @Test fun repay_keepsNoteAndTime_andReachesFriend() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        b.use(); b.add("IOU", 60, "小安", lent = true, note = "轉帳還你")
        val t = b.txns().first { it.type == TxnType.TRANSFER }
        assertEquals("轉帳還你", t.note); assertEquals("18:30", java.time.Instant.ofEpochMilli(t.date).atZone(java.time.ZoneId.systemDefault()).toLocalTime().toString())
        assertEquals(-40, b.owes("小安"))
        b.sync(); a.use(); a.sync(); val s = Friends.inbox.value.single(); assertEquals("SETTLE", s.kind)
        a.act { applyFriendShare(s, a.card, null) }
        assertEquals(40, a.owes("小碧")); assertEquals(6000, a.balance(a.card))
    }

    @Test fun editRepay_keepsSameEntry_andFriendsAccountChoice() {
        a.add("IOU", 100, "小碧", lent = true, note = "原本")
        val s = inboxOfB().single(); b.act { applyFriendShare(s, b.card, null) }; b.sync()
        a.use(); val id = a.txns().single().id
        a.edit(id, "IOU", 80, "小碧", lent = true, note = "改過")
        assertEquals(id, a.txns().single().id); assertEquals("改過", a.txns().single().note); assertEquals(80, a.owes("小碧"))
        deliver()
        assertEquals(1, b.txns().size); assertEquals(8000, b.balance(b.card)); assertEquals(0, b.balance(b.cash)); assertEquals(-80, b.owes("小安"))
    }

    @Test fun repay_changedToAnotherFriend_isWithdrawn() {
        a.add("IOU", 100, "小碧"); deliver(); assertEquals(1, b.txns().size)
        a.use(); a.edit(a.txns().single().id, "IOU", 100, "阿丙"); deliver()
        // 阿丙沒有連結好友：小碧那邊的要收回
        assertTrue(b.txns().isEmpty())
    }

    @Test fun deleteAndUndo_reachFriend() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); var gone = emptyList<com.enwei.ledgerly.data.TxnEntity>()
        a.act { deleteSplitGroup(main(a).id) { gone = it } }
        assertTrue(a.txns().isEmpty()); deliver(); assertTrue(b.txns().isEmpty())
        a.use(); a.act { restoreTransactionGroup(gone) }; deliver()
        assertEquals(100, a.owes("小碧")); assertEquals(-100, b.owes("小安")); assertEquals(1, b.txns().size)
    }

    @Test fun deleteOnlyFriendsPart_updatesFriend_andUndo() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); var gone: com.enwei.ledgerly.data.TxnEntity? = null
        a.act { deleteTransaction(a.txns().first { it.type == TxnType.TRANSFER }.id) { gone = it } }
        assertEquals(30000, main(a).amount); assertEquals(0, a.owes("小碧")); deliver(); assertTrue(b.txns().isEmpty())
        a.use(); a.act { restoreTransaction(gone!!) }; assertEquals(20000, main(a).amount); assertEquals(100, a.owes("小碧"))
        deliver(); assertEquals(-100, b.owes("小安"))
    }

    @Test fun removeOneOfTwoFriends_tellsThem() {
        a.add("SPLIT", 300, pay("小碧" to 100, "阿丙" to 100)); deliver(); assertEquals(-100, b.owes("小安"))
        a.use(); a.editSplit(main(a).id, 300, pay("阿丙" to 100)); assertEquals(0, a.owes("小碧"))
        deliver(); assertEquals(0, b.owes("小安")); assertTrue(b.txns().isEmpty())
    }

    @Test fun offline_isSentLater() {
        cloud.offline = true
        a.add("SPLIT", 300, pay("小碧" to 100)); a.sync()
        cloud.offline = false
        resetRetry()
        assertEquals(1, inboxOfB().size)
    }

    @Test fun offlineDelete_isSentLater() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); cloud.offline = true; a.act { deleteSplitGroup(main(a).id) }; a.sync(); cloud.offline = false; resetRetry()
        deliver(); assertTrue(b.txns().isEmpty())
    }

    /** 失敗後會等一分鐘再試；測試直接當作時間到了 */
    private fun resetRetry() {
        (Friends.javaClass.getDeclaredField("retryAt").apply { isAccessible = true }.get(Friends) as MutableMap<*, *>).clear()
    }

    @Test fun friendsShare_deletedLocally_undoDoesNotDuplicate() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        val shares = { cloud.docs.keys.count { it.startsWith("shares/") } }
        var gone: com.enwei.ledgerly.data.TxnEntity? = null
        b.act { deleteTransaction(main(b).id) { gone = it } }; b.sync()
        b.act { restoreTransaction(gone!!) }; b.sync(); assertEquals(1, shares())
        a.use(); a.editSplit(main(a).id, 300, pay("小碧" to 150)); deliver()
        assertEquals(1, b.txns().size); assertEquals(-150, b.owes("小安"))
    }

    @Test fun existingEntry_isOnlyMergedWhenChosen() {
        b.use(); b.add("EXPENSE", 100, title = "加油")
        a.use(); a.add("SPLIT", 300, pay("小碧" to 100))
        val s = inboxOfB().single(); val c = runBlocking { Friends.candidates(s) }.single()
        assertTrue(!Friends.looksSame(s, c))
        b.act { applyFriendShare(s, b.cash, null) }
        assertEquals(2, b.txns().size); assertEquals(-10000, b.balance(b.cash)); assertEquals(-100, b.owes("小安"))
    }

    @Test fun existingEntry_merge() {
        b.use(); b.add("EXPENSE", 100, title = "公館晚餐")
        a.use(); a.add("SPLIT", 300, pay("小碧" to 100))
        val s = inboxOfB().single(); val c = runBlocking { Friends.candidates(s) }.single(); assertTrue(Friends.looksSame(s, c))
        b.act { applyFriendShare(s, b.cash, c.id) }
        assertEquals("公館晚餐", b.txns().single().merchant); assertEquals(0, b.balance(b.cash)); assertEquals(-100, b.owes("小安"))
    }

    @Test fun skip_staysSkipped_untilChanged() {
        a.add("SPLIT", 300, pay("小碧" to 100)); val s = inboxOfB().single()
        b.act { skipFriendShare(s) }; b.sync(); assertTrue(Friends.inbox.value.isEmpty())
        a.use(); a.editSplit(main(a).id, 300, pay("小碧" to 120)); assertEquals(1, inboxOfB().size)
    }

    @Test fun unfriend_doesNotDeletePastShares() {
        a.add("SPLIT", 300, pay("小碧" to 100)); deliver()
        a.use(); a.sync(); val f = Friends.friends.value.single(); a.act { removeFriendRequest(f) }
        a.editSplit(main(a).id, 300, pay("小碧" to 150)); deliver()
        assertEquals(-100, b.owes("小安"))
    }

    @Test fun transferEdit_seedKeepsDestination() {
        a.add("TRANSFER", 50, title = "")
        val seed = runBlocking { a.vm.loadTxnForQuickAdd(a.txns().single().id)!! }
        assertEquals("測試銀行", seed.toAccountName); assertEquals("測試現金", seed.accountName)
    }

    @Test fun syncingTwiceAtOnce_createsOnePersonPerFriend() {
        a.use()
        repeat(5) { i ->
            runBlocking(Dispatchers.Default) { repeat(8) { launch { Friends.personFor("new$i", "同名$i") } } }
            assertEquals(1, runBlocking { a.db.accounts().all().count { it.name.startsWith("同名$i") } })
        }
    }

    @Test fun twoFriendsWithSameName_stayTwoPeople() = runBlocking {
        val x = Friends.personFor("u1", "阿明"); val y = Friends.personFor("u2", "阿明")
        assertTrue(x != y); assertEquals(x, Friends.personFor("u1", "阿明"))
    }
}
