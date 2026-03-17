package com.tarksh.rhythm_territory.model

import kotlinx.serialization.Serializable

@Serializable
data class HexCell(
    var owner: String? = null,
    var defense: Float = 0f,
    var contested: Boolean = false
)

typealias HexGrid = Array<Array<HexCell>>

@Serializable
data class TerritoryDelta(
    val delta: Int,
    val gainedPositions: List<Pair<Int, Int>>,
    val lostPositions: List<Pair<Int, Int>>
)

@Serializable
data class HexPos(val row: Int, val col: Int)
