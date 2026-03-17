package com.tarksh.rhythm_territory.model

enum class TapTier(val windowMs: Long) {
    PERFECT(20),
    GREAT(50),
    GOOD(100),
    OK(150),
    MISS(Long.MAX_VALUE)
}
