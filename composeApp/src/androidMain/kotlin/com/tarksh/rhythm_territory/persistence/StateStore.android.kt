package com.tarksh.rhythm_territory.persistence

import android.content.Context
import com.tarksh.rhythm_territory.model.AppState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val json = Json {
    prettyPrint = false
    ignoreUnknownKeys = true
}

actual class StateStore actual constructor(context: Any) {

    private val stateFile: File = File((context as Context).filesDir, "rt_state.json")

    actual fun save(state: AppState) {
        try {
            val encoded = json.encodeToString(state)
            stateFile.writeText(encoded, Charsets.UTF_8)
        } catch (_: Exception) {
            // Never propagate — persistence failures are non-fatal
        }
    }

    actual fun load(): AppState? {
        return try {
            if (!stateFile.exists()) return null
            val text = stateFile.readText(Charsets.UTF_8)
            json.decodeFromString<AppState>(text)
        } catch (_: Exception) {
            // Corrupt or unreadable file — treat as missing
            null
        }
    }
}
