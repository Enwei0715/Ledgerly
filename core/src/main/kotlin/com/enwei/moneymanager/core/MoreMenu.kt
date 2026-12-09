package com.enwei.moneymanager.core

data class MenuItem(val id: String, val label: String, val route: String)
data class MenuSection(val title: String, val items: List<MenuItem>)

/** 「更多」分頁的分組清單（取代可調整大小的工具格）。 */
object MoreMenu {
    fun sections(notif: Boolean, unhideNeeded: Boolean, ai: Boolean, stocks: Boolean): List<MenuSection> {
        fun i(id: String, label: String) = MenuItem(id, label, id)
        return buildList {
            // 設定放最上面：一般使用者一眼就找得到
            add(MenuSection("設定", listOf(i("settings", "設定"))))
            add(MenuSection("記帳", listOf(i("pending", "待確認"), i("recurring", "週期交易"), i("macros", "巨集"), i("budget", "預算"))))
            if (notif) add(MenuSection("自動化", listOfNotNull(i("notif", "通知記帳"), if (unhideNeeded) i("unhide", "解除通知隱藏") else null)))
            // 資產走勢、往來、帳戶管理在「資產」；店家位置、支出地圖在「統計 › 地點」；股票工具在「資產 › 股票」
            if (ai) add(MenuSection("問 AI", listOf(i("ai-hub", "問 AI"))))
            add(MenuSection("資料", listOf(i("backup", "備份"), i("fx", "匯率"))))
        }
    }
}
