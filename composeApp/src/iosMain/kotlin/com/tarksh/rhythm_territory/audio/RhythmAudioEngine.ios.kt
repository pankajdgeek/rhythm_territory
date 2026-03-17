package com.tarksh.rhythm_territory.audio

import com.tarksh.rhythm_territory.model.AudioEvent

actual class RhythmAudioEngine actual constructor(context: Any) {
    actual fun initialize() {
        throw NotImplementedError("iOS not implemented in prototype")
    }

    actual fun playSound(instrument: String) {
        throw NotImplementedError("iOS not implemented in prototype")
    }

    actual fun scheduleBeats(events: List<AudioEvent>, bpm: Int) {
        throw NotImplementedError("iOS not implemented in prototype")
    }

    actual fun stop() {
        throw NotImplementedError("iOS not implemented in prototype")
    }

    actual fun getPlaybackPositionMs(): Long {
        throw NotImplementedError("iOS not implemented in prototype")
    }

    actual fun startCalibration(onBeat: (Int) -> Unit) {
        throw NotImplementedError("iOS not implemented in prototype")
    }

    actual fun stopCalibration() {
        throw NotImplementedError("iOS not implemented in prototype")
    }
}
