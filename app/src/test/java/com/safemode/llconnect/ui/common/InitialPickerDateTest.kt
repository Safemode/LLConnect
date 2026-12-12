package com.safemode.llconnect.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class InitialPickerDateTest {

    private val today = LocalDate.of(2026, 12, 11)

    @Test fun opensOnTheFieldsOwnDate() {
        assertEquals(LocalDate.of(2026, 10, 2), initialPickerDate("2026-10-02", today))
        // A server that isn't culture-invariant sends its own layout.
        assertEquals(LocalDate.of(2026, 10, 2), initialPickerDate("10/2/2026 12:00:00 AM", today))
    }

    @Test fun opensOnTodayWithoutADate() {
        assertEquals(today, initialPickerDate("", today))
        assertEquals(today, initialPickerDate("not a date", today))
    }

    @Test fun treatsTheServersEmptyDateAsNoDate() {
        assertEquals(today, initialPickerDate("0001-01-01", today))
    }
}
