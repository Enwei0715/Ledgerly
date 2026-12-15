package com.enwei.ledgerly.data

import java.util.Locale

/**
 * 第一次安裝時建立的基礎分類：主分類 → 子分類。
 * 以國際常見的記帳分類為準（不限台灣），刻意精簡：主分類本身就能當「一般／其他」用，所以子分類不再放「其他」。
 * 依手機語言建立中文、日文或英文名稱；之後使用者可以自由改名、刪除、排序。
 */
object DefaultCategories {
    data class Main(val name: String, val subs: List<String>)

    fun expense(locale: Locale = Locale.getDefault()): List<Main> = when (lang(locale)) {
        "zh" -> listOf(
            Main("餐飲", listOf("早餐", "午餐", "晚餐", "宵夜", "咖啡飲料", "點心零食", "外送", "聚餐")),
            Main("日用品", listOf("超市採買", "生活用品", "清潔用品")),
            Main("交通", listOf("大眾運輸", "計程車", "加油充電", "停車", "過路費", "保養維修", "長途交通")),
            Main("居家", listOf("房租房貸", "水電瓦斯", "電信網路", "管理費", "家具家電", "修繕")),
            Main("購物", listOf("服飾鞋包", "3C 電子", "美妝保養", "美容美髮", "書籍文具")),
            Main("娛樂", listOf("訂閱服務", "電影展演", "遊戲", "運動健身", "嗜好")),
            Main("醫療", listOf("門診", "藥品", "牙科", "健康檢查")),
            Main("保險", listOf("壽險", "醫療險", "產險車險")),
            Main("教育", listOf("學費", "課程", "考試證照")),
            Main("人情", listOf("禮物", "紅白包", "請客", "捐款")),
            Main("旅遊", listOf("住宿", "機票車票", "門票活動", "旅遊雜支")),
            Main("寵物", listOf("飼料", "寵物醫療", "寵物用品")),
            Main("稅費", listOf("所得稅", "房屋稅", "汽機車稅", "手續費", "罰單規費")),
            Main("其他", emptyList()),
        )
        "ja" -> listOf(
            Main("食費", listOf("朝食", "昼食", "夕食", "夜食", "カフェ・飲料", "おやつ", "デリバリー", "外食・会食")),
            Main("日用品", listOf("スーパー", "生活用品", "洗剤・掃除用品")),
            Main("交通", listOf("公共交通", "タクシー", "ガソリン・充電", "駐車場", "高速料金", "整備・修理", "長距離移動")),
            Main("住まい", listOf("家賃・ローン", "水道光熱費", "通信費", "管理費", "家具・家電", "修繕")),
            Main("買い物", listOf("衣服・バッグ", "家電・ガジェット", "化粧品", "美容院", "本・文具")),
            Main("娯楽", listOf("サブスク", "映画・ライブ", "ゲーム", "スポーツ・ジム", "趣味")),
            Main("医療", listOf("診察", "薬", "歯科", "健康診断")),
            Main("保険", listOf("生命保険", "医療保険", "損害・自動車保険")),
            Main("教育", listOf("学費", "講座", "試験・資格")),
            Main("交際費", listOf("プレゼント", "ご祝儀・香典", "おごり", "寄付")),
            Main("旅行", listOf("宿泊", "航空券・乗車券", "観光・チケット", "旅行雑費")),
            Main("ペット", listOf("フード", "動物病院", "ペット用品")),
            Main("税金・手数料", listOf("所得税", "固定資産税", "自動車税", "手数料", "罰金・行政手数料")),
            Main("その他", emptyList()),
        )
        else -> listOf(
            Main("Food & Dining", listOf("Breakfast", "Lunch", "Dinner", "Late Night", "Coffee & Drinks", "Snacks", "Delivery", "Eating Out")),
            Main("Household", listOf("Groceries", "Essentials", "Cleaning")),
            Main("Transport", listOf("Public Transit", "Taxi & Rides", "Fuel & Charging", "Parking", "Tolls", "Maintenance", "Long-distance")),
            Main("Housing", listOf("Rent & Mortgage", "Utilities", "Phone & Internet", "HOA Fees", "Furniture & Appliances", "Repairs")),
            Main("Shopping", listOf("Clothing", "Electronics", "Beauty", "Hair & Salon", "Books & Stationery")),
            Main("Entertainment", listOf("Subscriptions", "Movies & Shows", "Games", "Fitness", "Hobbies")),
            Main("Health", listOf("Doctor", "Medicine", "Dental", "Checkups")),
            Main("Insurance", listOf("Life", "Health", "Home & Auto")),
            Main("Education", listOf("Tuition", "Courses", "Exams & Certificates")),
            Main("Gifts & Giving", listOf("Gifts", "Celebrations", "Treats", "Donations")),
            Main("Travel", listOf("Lodging", "Flights & Tickets", "Activities", "Travel Misc")),
            Main("Pets", listOf("Pet Food", "Vet", "Pet Supplies")),
            Main("Taxes & Fees", listOf("Income Tax", "Property Tax", "Vehicle Tax", "Bank Fees", "Fines")),
            Main("Other", emptyList()),
        )
    }

    fun income(locale: Locale = Locale.getDefault()): List<Main> = when (lang(locale)) {
        "zh" -> listOf(
            Main("薪資", listOf("本薪", "加班費")),
            Main("獎金", listOf("年終", "績效獎金")),
            Main("副業", listOf("接案", "兼職")),
            Main("投資收益", listOf("股利", "利息", "資本利得")),
            Main("其他收入", listOf("退款", "紅包禮金", "中獎")),
        )
        "ja" -> listOf(
            Main("給与", listOf("基本給", "残業代")),
            Main("賞与", listOf("ボーナス", "業績賞与")),
            Main("副業", listOf("業務委託", "アルバイト")),
            Main("投資収益", listOf("配当", "利息", "売却益")),
            Main("その他収入", listOf("返金", "お祝い・お年玉", "当選金")),
        )
        else -> listOf(
            Main("Salary", listOf("Base Pay", "Overtime")),
            Main("Bonus", listOf("Annual Bonus", "Performance Bonus")),
            Main("Side Income", listOf("Freelance", "Part-time")),
            Main("Investments", listOf("Dividends", "Interest", "Capital Gains")),
            Main("Other Income", listOf("Refunds", "Gifts Received", "Winnings")),
        )
    }

    private fun lang(locale: Locale): String = when (locale.language) {
        "zh" -> "zh"
        "ja" -> "ja"
        else -> "en"
    }
}
