package com.tarksh.rhythm_territory.platform

actual class Haptics actual constructor(context: Any) {
    actual fun trigger(type: HapticType) {
        throw NotImplementedError("iOS not implemented in prototype")
    }
}
