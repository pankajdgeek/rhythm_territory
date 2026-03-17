package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.model.AppState
import com.tarksh.rhythm_territory.model.BeatMap
import com.tarksh.rhythm_territory.model.SessionRecord
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.util.DateUtils
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * DateUtilsTest — covers streak calculation, addDays, and daysBetween.
 *
 * These tests use pure in-memory SessionRecord objects; no platform clock is exercised.
 */
class DateUtilsTest {

    // -------------------------------------------------------------------------
    // Helper: build a minimal SessionRecord for a given date
    // -------------------------------------------------------------------------

    private fun recordForDate(date: String): SessionRecord = SessionRecord(
        date = date,
        beatSeed = "2026-03-18",
        accuracyPct = 0.8f,
        territoryDelta = 1,
        tapHistory = emptyList(),
        completedFullSession = true,
        durationMs = 60_000L,
        satisfactionRating = null,
        dayIndex = null
    )

    // -------------------------------------------------------------------------
    // calculateStreak
    // -------------------------------------------------------------------------

    @Test
    fun streakEmptyHistoryIsZero() {
        assertEquals(0, DateUtils.calculateStreak(emptyList()))
    }

    @Test
    fun streakSingleSessionIsOne() {
        val history = listOf(recordForDate("2026-03-17"))
        assertEquals(1, DateUtils.calculateStreak(history))
    }

    @Test
    fun streakThreeConsecutiveDaysIsThree() {
        val history = listOf(
            recordForDate("2026-03-15"),
            recordForDate("2026-03-16"),
            recordForDate("2026-03-17")
        )
        assertEquals(3, DateUtils.calculateStreak(history))
    }

    @Test
    fun streakTwoSessionsSameDayCountsAsOne() {
        val history = listOf(
            recordForDate("2026-03-17"),
            recordForDate("2026-03-17")
        )
        assertEquals(1, DateUtils.calculateStreak(history))
    }

    @Test
    fun streakGapResetsCount() {
        // Days 15, 16, then a gap, then 18, 19 — streak is 2 (counting from the tail)
        val history = listOf(
            recordForDate("2026-03-15"),
            recordForDate("2026-03-16"),
            recordForDate("2026-03-18"),
            recordForDate("2026-03-19")
        )
        assertEquals(2, DateUtils.calculateStreak(history))
    }

    @Test
    fun streakSingleDayAfterGap() {
        val history = listOf(
            recordForDate("2026-03-10"),
            recordForDate("2026-03-17")
        )
        assertEquals(1, DateUtils.calculateStreak(history))
    }

    // -------------------------------------------------------------------------
    // addDays
    // -------------------------------------------------------------------------

    @Test
    fun addDaysMarchToApril() {
        assertEquals("2026-04-01", DateUtils.addDays("2026-03-31", 1))
    }

    @Test
    fun addDaysZeroDays() {
        assertEquals("2026-03-17", DateUtils.addDays("2026-03-17", 0))
    }

    @Test
    fun addDaysMidMonth() {
        assertEquals("2026-03-20", DateUtils.addDays("2026-03-17", 3))
    }

    @Test
    fun addDaysDecemberToJanuary() {
        assertEquals("2027-01-01", DateUtils.addDays("2026-12-31", 1))
    }

    @Test
    fun addDaysNegative() {
        assertEquals("2026-03-16", DateUtils.addDays("2026-03-17", -1))
    }

    @Test
    fun addDaysFebruaryLeapYear() {
        assertEquals("2028-03-01", DateUtils.addDays("2028-02-29", 1))
    }

    @Test
    fun addDaysFebruaryNonLeapYear() {
        assertEquals("2026-03-01", DateUtils.addDays("2026-02-28", 1))
    }

    // -------------------------------------------------------------------------
    // daysBetween
    // -------------------------------------------------------------------------

    @Test
    fun daysBetweenSameDate() {
        assertEquals(0, DateUtils.daysBetween("2026-03-17", "2026-03-17"))
    }

    @Test
    fun daysBetweenOneDay() {
        assertEquals(1, DateUtils.daysBetween("2026-03-17", "2026-03-18"))
    }

    @Test
    fun daysBetweenNegative() {
        assertEquals(-1, DateUtils.daysBetween("2026-03-18", "2026-03-17"))
    }

    @Test
    fun daysBetweenAcrossMonthBoundary() {
        assertEquals(2, DateUtils.daysBetween("2026-03-31", "2026-04-02"))
    }

    @Test
    fun daysBetweenAcrossYearBoundary() {
        assertEquals(1, DateUtils.daysBetween("2026-12-31", "2027-01-01"))
    }

    // -------------------------------------------------------------------------
    // effectiveTodayString
    // -------------------------------------------------------------------------

    @Test
    fun effectiveTodaySimulatedMode() {
        val state = AppState(
            simulatedDailyStartDate = "2026-03-18",
            simulatedDayOffset = 3
        )
        assertEquals("2026-03-21", DateUtils.effectiveTodayString(state))
    }

    @Test
    fun effectiveTodaySimulatedModeZeroOffset() {
        val state = AppState(
            simulatedDailyStartDate = "2026-03-18",
            simulatedDayOffset = 0
        )
        assertEquals("2026-03-18", DateUtils.effectiveTodayString(state))
    }
}
