package com.enwei.moneymanager.core

data class MenuItem(val id: String, val label: String, val route: String)
data class MenuSection(val title: String, val items: List<MenuItem>)

/** 「更多」分頁的分組清單（取代可調整大小的工具格）。 */
object MoreMenu {
    fun sections(notif: Boolean, unhideNeeded: Boolean, ai: Boolean, stocks: Boolean): List<MenuSection> {
        fun i(id: String, label: String) = MenuItem(id, label, id)
        return buildList {
            add(MenuSection("記帳", listOf(i("pending", "待確認"), i("recurring", "週期交易"), i("macros", "巨集"), i("budget", "預算"))))
            if (notif) add(MenuSection("自動化", listOfNotNull(i("notif", "通知記帳"), if (unhideNeeded) i("unhide", "解除通知隱藏") else null)))
            // 暫放：等統計、資產分頁改版（第 4、5 階段）後移回各自分頁
            add(MenuSection("分析與帳戶", listOf(i("totalstats", "資產走勢"), i("merchants", "店家位置"), i("spendmap", "支出地圖"), i("debts", "往來"), i("accountsettings", "帳戶設定"))))
            if (stocks) add(MenuSection("投資", listOf(MenuItem("advisor", "股票助理", "assistant"), i("stocksearch", "找股票"), i("stockfees", "手續費與月退"))))
            if (ai) add(MenuSection("問 AI", listOf(i("ai-hub", "問 AI"))))
            add(MenuSection("資料", listOf(i("backup", "備份"), i("fx", "匯率"))))
            add(MenuSection("設定", listOf(i("settings", "設定"))))
        }
    }
}
