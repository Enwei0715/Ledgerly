package com.enwei.ledgerly.core.places

/**
 * 會計費的地圖服務與每支手機的用量上限（遠低於各服務每月免費額度，測試時不會被收費）。
 */
enum class PaidApi(val daily: Int, val monthly: Int, val label: String) {
    GOOGLE_TEXT(60, 1_000, "Google 名稱搜尋"),
    GOOGLE_NEARBY(60, 1_000, "Google 附近搜尋"),
    MAPBOX_SEARCH(20, 200, "Mapbox 搜尋"),
    MAPBOX_TILES(1_500, 20_000, "Mapbox 底圖"),
    /** 帳理內建的 Google 金鑰（另外計算，同時也計入該次的名稱／附近搜尋） */
    GOOGLE_BUILTIN(20, 300, "Google 內建查詢"),
    /** 登入 Google 後經 Cloudflare Worker 代查（嚴格每日每帳號與全站月限額內使用） */
    GOOGLE_SERVER_PROXY(5, 80, "Google 雲端地點查詢"),
}

object ApiBudget {
    /** 今天與本月已用的次數都還沒到上限才可再送出一次 */
    fun allow(api: PaidApi, usedToday: Int, usedThisMonth: Int): Boolean =
        usedToday < api.daily && usedThisMonth < api.monthly

    /** 收到 403／429 後暫停到 [blockedUntilMs]（當地午夜） */
    fun blocked(blockedUntilMs: Long, nowMs: Long): Boolean = nowMs < blockedUntilMs
}
