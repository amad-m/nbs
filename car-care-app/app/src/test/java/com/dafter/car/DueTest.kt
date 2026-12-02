package com.dafter.car

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DueTest {
    private fun item(km: Int, mo: Int, lastKm: Int, lastDate: String) =
        MntItem("x", "t", km, mo, lastKm, lastDate)

    private val today = LocalDate.parse("2026-12-02")

    @Test fun overdueByKm() {
        val d = dueInfo(item(5000, 0, 10000, "2026-01-01"), 15000, today)
        assertEquals(DueState.OVERDUE, d.state)
        assertEquals(0, d.remKm)
    }

    @Test fun soonByKm() {
        assertEquals(DueState.SOON, dueInfo(item(5000, 0, 10000, "2026-01-01"), 14600, today).state)
    }

    @Test fun okByBoth() {
        val d = dueInfo(item(5000, 6, 10000, "2026-11-01"), 11000, today)
        assertEquals(DueState.OK, d.state)
        assertEquals(4000, d.remKm)
    }

    @Test fun overdueByMonthsOnly() {
        assertEquals(DueState.OVERDUE, dueInfo(item(0, 6, 0, "2026-01-01"), 0, today).state)
    }

    @Test fun endOfMonthRollover() {
        assertEquals("2026-02-28", dueInfo(item(0, 1, 0, "2026-01-31"), 0, today).nextDate)
    }
}
