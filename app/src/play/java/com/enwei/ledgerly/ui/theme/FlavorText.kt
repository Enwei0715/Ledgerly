package com.enwei.ledgerly.ui.theme

import java.util.Locale

/** Google Play 版沒有通知自動記帳：把提到它的說明換成這一版真的有的功能。 */
object FlavorText {
    val translations: Map<String, Array<String>> = emptyMap()

    @Suppress("UNUSED_PARAMETER")
    fun unhideTitle(s: LedgerlyStrings): String = ""

    @Suppress("UNUSED_PARAMETER")
    fun unhideSubtitle(s: LedgerlyStrings, done: Boolean): String = ""

    fun adapt(s: LedgerlyStrings, language: Int): LedgerlyStrings {
        val code = if (language in 1..10) language else if (Locale.getDefault().language == "en") 2 else 1
        return when (code) {
            1 -> s.copy(
                emptyHomeShimmer = "點擊 ＋ 記下第一筆…",
                emptyStocksDesc = "新增買進紀錄後，就能在這裡追蹤損益。",
                emptyReviewTitle = "目前沒有待確認的項目",
                emptyReviewDesc = "好友傳來的分帳會先放在這裡，等您確認。",
                emptyReviewShimmer = "有新的分帳時會出現在這裡…",
            )
            4 -> s.copy(
                emptyHomeShimmer = "点击 ＋ 记下第一笔…",
                emptyStocksDesc = "添加买入记录后，就能在这里追踪盈亏。",
                emptyReviewTitle = "目前没有待确认的项目",
                emptyReviewDesc = "好友传来的分账会先放在这里，等您确认。",
                emptyReviewShimmer = "有新的分账时会出现在这里…",
            )
            3 -> s.copy(
                emptyHomeShimmer = "＋をタップして最初の記録を追加…",
                emptyStocksDesc = "買付記録を追加すると、ここで損益を確認できます。",
                emptyReviewDesc = "友達からの割り勘は、確認するまでここに表示されます。",
                emptyReviewShimmer = "新しい割り勘はここに表示されます…",
            )
            5 -> s.copy(
                emptyHomeShimmer = "+ 버튼으로 첫 기록을 추가하세요…",
                emptyReviewDesc = "친구가 보낸 정산은 확인할 때까지 여기에 표시됩니다.",
                emptyReviewShimmer = "새 정산이 여기에 표시됩니다…",
            )
            else -> s.copy(
                emptyHomeShimmer = if ("auto-log" in s.emptyHomeShimmer) "Tap + to log your first transaction…" else s.emptyHomeShimmer,
                emptyStocksDesc = "Add a buy trade to track your gains and losses here.",
                emptyReviewDesc = "Splits from friends wait here until you confirm them.",
                emptyReviewShimmer = "New splits will appear here…",
            )
        }
    }
}
