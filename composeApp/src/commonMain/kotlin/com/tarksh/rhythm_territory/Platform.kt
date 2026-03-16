package com.tarksh.rhythm_territory

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform