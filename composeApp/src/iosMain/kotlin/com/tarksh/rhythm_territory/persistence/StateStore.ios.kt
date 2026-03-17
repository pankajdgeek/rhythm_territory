package com.tarksh.rhythm_territory.persistence

import com.tarksh.rhythm_territory.model.AppState

actual class StateStore actual constructor(context: Any) {
    actual fun save(state: AppState) {
        throw NotImplementedError("iOS not implemented in prototype")
    }

    actual fun load(): AppState? {
        throw NotImplementedError("iOS not implemented in prototype")
    }
}
