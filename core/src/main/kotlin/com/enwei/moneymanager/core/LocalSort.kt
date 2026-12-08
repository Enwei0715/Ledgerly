package com.enwei.moneymanager.core

/** 整理「不明」花費：有開 AI 且有金鑰時交給 AI，否則在手機上用商家字典與過去紀錄推測。 */
object LocalSort {
    fun useAi(aiEnabled: Boolean, hasKey: Boolean): Boolean = aiEnabled && hasKey
}
