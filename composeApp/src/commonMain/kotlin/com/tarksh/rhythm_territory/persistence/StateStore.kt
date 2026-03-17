package com.tarksh.rhythm_territory.persistence

import com.tarksh.rhythm_territory.model.AppState

/**
 * Platform-specific persistence layer for AppState.
 *
 * Android: SharedPreferences / DataStore
 * iOS: NSUserDefaults
 *
 * Serialization is handled by the caller (kotlinx.serialization).
 */
expect class StateStore(context: Any) {
    fun save(state: AppState)
    fun load(): AppState?
}
