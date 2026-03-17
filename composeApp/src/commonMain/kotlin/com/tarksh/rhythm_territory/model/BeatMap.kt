package com.tarksh.rhythm_territory.model

import kotlinx.serialization.Serializable

@Serializable
data class BeatMap(
    val seed: String,
    val bpm: Int,
    val phases: List<Phase>,
    val tapTargets: List<TapTarget>,
    val audioEvents: List<AudioEvent>
)

@Serializable
data class Phase(
    val name: String,
    val startMs: Long,
    val endMs: Long,
    val density: Float
)

@Serializable
data class TapTarget(
    val timeMs: Long,
    val instrument: String
)

@Serializable
data class AudioEvent(
    val timeMs: Long,
    val type: String,
    val params: Map<String, Float> = emptyMap()
)
