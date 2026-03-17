package com.tarksh.rhythm_territory.model

import kotlinx.serialization.Serializable

@Serializable
data class AppState(
    val version: Int = 1,
    val hexGrid: List<List<HexCell>> = emptyList(),
    val playHistory: MutableList<SessionRecord> = mutableListOf(),
    val streakCount: Int = 0,
    val lastPlayedDate: String? = null,
    val calibrationOffsetMs: Long = 0,
    val simulatedDailyStartDate: String? = null,
    val simulatedDayOffset: Int = 0,
    val playerHue: Int = 280
)
