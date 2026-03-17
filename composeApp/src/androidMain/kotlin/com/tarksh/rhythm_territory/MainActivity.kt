package com.tarksh.rhythm_territory

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import com.tarksh.rhythm_territory.audio.RhythmAudioEngine
import com.tarksh.rhythm_territory.persistence.StateStore

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appContext = applicationContext

        // Observe ON_STOP to persist state when the app backgrounds
        lifecycle.addObserver(object : LifecycleEventObserver {
            override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                if (event == Lifecycle.Event.ON_STOP) {
                    // Retrieve the already-created ViewModel and save state
                    val store = ViewModelProvider(this@MainActivity)
                    val existing = try {
                        store[GameViewModel::class.java]
                    } catch (_: Exception) {
                        null
                    }
                    existing?.saveState()
                }
            }
        })

        setContent {
            App(
                stateStoreFactory = { appContext },
                audioEngineFactory = { appContext }
            )
        }
    }
}
