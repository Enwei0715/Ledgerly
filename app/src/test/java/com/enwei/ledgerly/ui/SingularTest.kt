package com.enwei.ledgerly.ui

import com.enwei.ledgerly.ui.theme.singular
import org.junit.Assert.assertEquals
import org.junit.Test

class SingularTest {
    @Test fun onlyExactlyOneIsSingular() {
        assertEquals("1 visit", singular("1 visits"))
        assertEquals("Footprints  1 spot", singular("Footprints  1 spots"))
        assertEquals("1 category", singular("1 categories"))
        assertEquals("21 visits", singular("21 visits"))
        assertEquals("1,301 items", singular("1,301 items"))
    }
}
