package com.safemode.llconnect.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordAreaTest {

    @Test fun singularNamesReadCorrectly() {
        // The plurals that dropping a trailing "s" gets wrong ("taxe", "supplie").
        assertEquals("Tax", RecordArea.TAX.singular)
        assertEquals("Supply", RecordArea.SUPPLY.singular)
        assertEquals("Repair", RecordArea.REPAIR.singular)
        assertEquals("Note", RecordArea.NOTE.singular)
    }
}
