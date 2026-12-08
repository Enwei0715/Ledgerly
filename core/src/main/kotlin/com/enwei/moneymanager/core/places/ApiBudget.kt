package com.enwei.moneymanager.core.places

/**
 * 會計費的地圖服務與每支手機的用量上限（遠低於各服務每月免費額度，測試時不會被收費）。
 */
enum class PaidApi(val daily: Int, val monthly: Int, val label: String) {
    GOOGLE_TEXT(60, 1_000, "Google 名稱搜尋"),
    GOOGLE_NEARBY(60, 1_000, "Google 附近搜尋"),
    MAPBOX_SEARCH(20, 200, "Mapbox 搜尋"),
    MAPBOX_TILES(1_500, 20_000, "Mapbox 底圖"),
}

object ApiBudget {
    /** 今天與本月已用的次數都還沒到上限才可再送出一次 */
    fun allow(api: PaidApi, usedToday: Int, usedThisMonth: Int): Boolean =
        usedToday < api.daily && usedThisMonth < api.monthly
}
