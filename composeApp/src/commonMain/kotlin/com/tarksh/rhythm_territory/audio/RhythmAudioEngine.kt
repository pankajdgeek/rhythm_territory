package com.tarksh.rhythm_territory.audio

import com.tarksh.rhythm_territory.model.AudioEvent

/**
 * Platform-specific audio engine for rhythm playback.
 *
 * Android: Oboe JNI
 * iOS: AVAudioEngine Kotlin/Native
 *
 * All implementations must be non-blocking after initialize().
 */
expect class RhythmAudioEngine(context: Any) {
    fun initialize()
    fun playSound(instrument: String)
    fun scheduleBeats(events: List<AudioEvent>, bpm: Int)
    fun stop()
    fun getPlaybackPositionMs(): Long
    fun startCalibration(onBeat: (Int) -> Unit)
    fun stopCalibration()
}
