package com.enwei.moneymanager.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSortTest {
    @Test fun aiUsersKeepAiSorting() {
        assertTrue(LocalSort.useAi(aiEnabled = true, hasKey = true))
        assertFalse(LocalSort.useAi(aiEnabled = true, hasKey = false))
        assertFalse(LocalSort.useAi(aiEnabled = false, hasKey = true))
        assertFalse(LocalSort.useAi(aiEnabled = false, hasKey = false))
    }
}
