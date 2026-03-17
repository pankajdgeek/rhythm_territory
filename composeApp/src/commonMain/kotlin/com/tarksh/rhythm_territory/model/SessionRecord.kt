package com.tarksh.rhythm_territory.model

import kotlinx.serialization.Serializable

@Serializable
data class SessionRecord(
    val date: String,
    val beatSeed: String,
    val accuracyPct: Float,
    val territoryDelta: Int,
    val tapHistory: List<TapResult>,
    val completedFullSession: Boolean,
    val durationMs: Long,
    val satisfactionRating: Int? = null,
    val dayIndex: Int? = null
)

@Serializable
data class TapResult(
    val timeMs: Long,
    val tier: TapTier,
    val offsetMs: Long
)
