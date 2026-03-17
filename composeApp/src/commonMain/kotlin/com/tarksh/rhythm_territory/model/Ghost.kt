package com.tarksh.rhythm_territory.model

import kotlinx.serialization.Serializable

@Serializable
data class Ghost(
    val id: String,
    val hue: Int,
    val accuracy: Float,
    val tapOffsets: List<Float>,
    val hexIndices: List<HexPos>
)

enum class GhostTier(
    val id: String,
    val hue: Int,
    val minAcc: Float,
    val maxAcc: Float
) {
    EASY("ghost_easy", 150, 0.55f, 0.65f),
    MEDIUM("ghost_med", 30, 0.75f, 0.85f),
    HARD("ghost_hard", 200, 0.88f, 0.95f)
}
