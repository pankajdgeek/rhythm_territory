package com.tarksh.rhythm_territory.util

import com.tarksh.rhythm_territory.currentDateString
import com.tarksh.rhythm_territory.model.AppState
import com.tarksh.rhythm_territory.model.SessionRecord

/**
 * DateUtils — date arithmetic helpers for daily-gate and streak logic.
 *
 * All dates are ISO-8601 strings ("YYYY-MM-DD") in UTC.
 * No platform APIs used here — arithmetic only, so this runs identically on all targets.
 */
object DateUtils {

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /** Returns today's date as "YYYY-MM-DD" using the platform clock. */
    fun todayString(): String = currentDateString()

    /**
     * Returns the effective "today" for daily-gate logic.
     *
     * - Real mode (simulatedDailyStartDate == null): returns the system date.
     * - Simulated mode: advances from simulatedDailyStartDate by simulatedDayOffset days.
     */
    fun effectiveTodayString(appState: AppState): String {
        val startDate = appState.simulatedDailyStartDate ?: return todayString()
        return addDays(startDate, appState.simulatedDayOffset)
    }

    /**
     * Adds [days] calendar days to [dateStr] ("YYYY-MM-DD"), handling month/year roll-over.
     * Supports negative [days] for subtraction.
     */
    fun addDays(dateStr: String, days: Int): String {
        if (days == 0) return dateStr
        val (y, m, d) = parseDateStr(dateStr)
        return fromJulian(toJulian(y, m, d) + days)
    }

    /**
     * Returns the number of calendar days between two ISO date strings.
     * Result is positive when [dateStr2] is after [dateStr1], negative when before.
     */
    fun daysBetween(dateStr1: String, dateStr2: String): Int {
        val (y1, m1, d1) = parseDateStr(dateStr1)
        val (y2, m2, d2) = parseDateStr(dateStr2)
        return toJulian(y2, m2, d2) - toJulian(y1, m1, d1)
    }

    /**
     * Calculates the current consecutive-day streak from [playHistory].
     *
     * Rules:
     * - History is de-duplicated per calendar day (multiple sessions same day count as one).
     * - Counting backward from the most recent play date, each prior day must be exactly
     *   one calendar day earlier to extend the streak.
     * - Empty history → 0.
     */
    fun calculateStreak(playHistory: List<SessionRecord>): Int {
        if (playHistory.isEmpty()) return 0

        // Collect distinct play dates, sort ascending
        val distinctDates = playHistory.map { it.date }.toSortedSet().toList()
        if (distinctDates.isEmpty()) return 0

        // Walk backward from the most recent date
        var streak = 1
        for (i in distinctDates.lastIndex downTo 1) {
            val gap = daysBetween(distinctDates[i - 1], distinctDates[i])
            if (gap == 1) {
                streak++
            } else {
                // Gap breaks the streak; only count from the continuous tail
                break
            }
        }
        return streak
    }

    // -------------------------------------------------------------------------
    // Internal helpers — Julian Day Number arithmetic
    // -------------------------------------------------------------------------

    /** Converts (year, month, day) to a Julian Day Number for arithmetic. */
    private fun toJulian(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    /** Converts a Julian Day Number back to (year, month, day). */
    private fun fromJulianTriple(julian: Int): Triple<Int, Int, Int> {
        val a = julian + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (146097 * b) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + m / 10
        return Triple(year, month, day)
    }

    /** Converts a Julian Day Number to an ISO-8601 string "YYYY-MM-DD". */
    private fun fromJulian(julian: Int): String {
        val (year, month, day) = fromJulianTriple(julian)
        return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
    }

    /** Parses "YYYY-MM-DD" into a (year, month, day) Triple. */
    private fun parseDateStr(dateStr: String): Triple<Int, Int, Int> {
        val parts = dateStr.split("-")
        require(parts.size == 3) { "Invalid date string: $dateStr" }
        return Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
    }
}
