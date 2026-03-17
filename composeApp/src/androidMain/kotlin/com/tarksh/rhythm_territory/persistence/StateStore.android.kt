package com.tarksh.rhythm_territory.persistence

import com.tarksh.rhythm_territory.model.AppState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

actual class StateStore actual constructor(context: Any) {

    private val prefs = (context as android.content.Context)
        .getSharedPreferences("rhythm_territory_state", android.content.Context.MODE_PRIVATE)

    actual fun save(state: AppState) {
        val json = Json.encodeToString(state)
        prefs.edit().putString("app_state", json).apply()
    }

    actual fun load(): AppState? {
        val json = prefs.getString("app_state", null) ?: return null
        return try {
            Json.decodeFromString<AppState>(json)
        } catch (e: Exception) {
            null
        }
    }
}
