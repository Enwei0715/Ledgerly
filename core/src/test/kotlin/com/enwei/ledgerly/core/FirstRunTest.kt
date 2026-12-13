package com.enwei.ledgerly.core

import com.enwei.ledgerly.core.FirstRun.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class FirstRunTest {
    @Test fun chinesePhoneStartsInChinese() { assertEquals(1, FirstRun.languageFor("zh")) }
    @Test fun englishPhoneStartsInEnglish() { assertEquals(2, FirstRun.languageFor("en")) }
    @Test fun otherLanguagesStartInEnglish() { assertEquals(2, FirstRun.languageFor("ja")); assertEquals(2, FirstRun.languageFor("")) }
    @Test fun notifAccessStepOnlyWhenPicked() {
        assertEquals(listOf(Step.USES, Step.NOTIF_ACCESS, Step.HOME), FirstRun.steps(notif = true))
        assertEquals(listOf(Step.USES, Step.HOME), FirstRun.steps(notif = false))
    }
}
