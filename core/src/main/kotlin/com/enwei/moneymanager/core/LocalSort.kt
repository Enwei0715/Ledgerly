package com.enwei.moneymanager.core

/** 整理「不明」花費：有開 AI 且有金鑰時交給 AI，否則在手機上用商家字典與過去紀錄推測。 */
object LocalSort {
    fun useAi(aiEnabled: Boolean, hasKey: Boolean): Boolean = aiEnabled && hasKey

    /** Reason stored when the phone could not place a transaction. */
    const val SKIP = "無法判斷"

    /** Whether a stored suggestion means "already looked at": a local skip is offered to AI once AI is on. */
    fun countsAsAsked(reason: String, aiOn: Boolean): Boolean = !(aiOn && reason == SKIP)
}
