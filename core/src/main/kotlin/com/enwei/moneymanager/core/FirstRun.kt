package com.enwei.moneymanager.core

/** 新安裝第一次開啟：起始語言與新手設定的步驟。 */
object FirstRun {
    enum class Step { USES, NOTIF_ACCESS, HOME }

    /** 手機語言是中文 → 1（繁體中文）；其他語言一律 → 2（English）。 */
    fun languageFor(localeLanguage: String): Int = if (localeLanguage.lowercase().startsWith("zh")) 1 else 2

    /** 勾了通知自動記帳才需要「開啟通知存取」這一步。 */
    fun steps(notif: Boolean): List<Step> = if (notif) listOf(Step.USES, Step.NOTIF_ACCESS, Step.HOME) else listOf(Step.USES, Step.HOME)
}
