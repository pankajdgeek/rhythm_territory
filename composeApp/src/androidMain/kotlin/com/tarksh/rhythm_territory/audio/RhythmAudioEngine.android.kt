package com.tarksh.rhythm_territory.audio

import com.tarksh.rhythm_territory.model.AudioEvent

actual class RhythmAudioEngine actual constructor(context: Any) {
    actual fun initialize() {
        // TODO Phase 1: Oboe JNI implementation
    }

    actual fun playSound(instrument: String) {
        // TODO Phase 1: Oboe JNI implementation
    }

    actual fun scheduleBeats(events: List<AudioEvent>, bpm: Int) {
        // TODO Phase 1: Oboe JNI implementation
    }

    actual fun stop() {
        // TODO Phase 1: Oboe JNI implementation
    }

    actual fun getPlaybackPositionMs(): Long {
        return 0L
    }

    actual fun startCalibration(onBeat: (Int) -> Unit) {
        // TODO Phase 1: Oboe JNI implementation
    }

    actual fun stopCalibration() {
        // TODO Phase 1: Oboe JNI implementation
    }
}
