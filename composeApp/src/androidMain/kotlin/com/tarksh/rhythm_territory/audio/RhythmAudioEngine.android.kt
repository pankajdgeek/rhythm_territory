package com.tarksh.rhythm_territory.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import com.tarksh.rhythm_territory.model.AudioEvent
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

private const val SAMPLE_RATE = 44100
private const val LOOKAHEAD_MS = 20L
private const val CALIBRATION_BPM = 100
private const val CALIBRATION_BEATS = 8

actual class RhythmAudioEngine actual constructor(context: Any) {

    private val ctx = context as Context
    private var soundPool: SoundPool? = null

    // soundId -> SoundPool loaded ID
    private val soundIds = mutableMapOf<String, Int>()

    // Scheduling
    private var schedulerThread: HandlerThread? = null
    private var schedulerHandler: Handler? = null

    // Session timing
    @Volatile private var sessionStartMs: Long = 0L
    @Volatile private var sessionActive = false

    // Calibration
    @Volatile private var calibrationActive = false
    private var calibrationBeatCount = 0
    private var calibrationCallback: ((Int) -> Unit)? = null

    // Pending scheduled events (timeMs in session-relative ms)
    private val pendingEvents = mutableListOf<AudioEvent>()
    private val pendingLock = Any()

    // --- PCM generation helpers ---

    private fun shortToBytes(sample: Short): Pair<Byte, Byte> {
        val s = sample.toInt()
        return Pair((s and 0xFF).toByte(), ((s shr 8) and 0xFF).toByte())
    }

    private fun buildPcm(numSamples: Int, generator: (Int) -> Float): ByteArray {
        val buf = ByteBuffer.allocate(numSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until numSamples) {
            val f = generator(i).coerceIn(-1f, 1f)
            buf.putShort((f * Short.MAX_VALUE).toInt().toShort())
        }
        return buf.array()
    }

    /** kick: 150ms, 60 Hz sine with exponential decay */
    private fun generateKick(): ByteArray {
        val numSamples = (SAMPLE_RATE * 0.150).toInt()
        return buildPcm(numSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val envelope = exp(-t * 30.0)
            (sin(2.0 * PI * 60.0 * t) * envelope).toFloat()
        }
    }

    /** hihat-closed: 50ms white noise with sharp decay */
    private fun generateHihatClosed(): ByteArray {
        val numSamples = (SAMPLE_RATE * 0.050).toInt()
        val rng = java.util.Random(12345L)
        return buildPcm(numSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val envelope = exp(-t * 120.0)
            (rng.nextFloat() * 2f - 1f) * envelope.toFloat()
        }
    }

    /** hihat-open: 120ms noise with gentle decay */
    private fun generateHihatOpen(): ByteArray {
        val numSamples = (SAMPLE_RATE * 0.120).toInt()
        val rng = java.util.Random(67890L)
        return buildPcm(numSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val envelope = exp(-t * 20.0)
            (rng.nextFloat() * 2f - 1f) * envelope.toFloat()
        }
    }

    /** snare: 80ms, 200 Hz sine + noise mix */
    private fun generateSnare(): ByteArray {
        val numSamples = (SAMPLE_RATE * 0.080).toInt()
        val rng = java.util.Random(11111L)
        return buildPcm(numSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val envelope = exp(-t * 50.0)
            val sinePart = sin(2.0 * PI * 200.0 * t) * 0.5
            val noisePart = (rng.nextDouble() * 2.0 - 1.0) * 0.5
            ((sinePart + noisePart) * envelope).toFloat()
        }
    }

    /** bass: 200ms sine at bassNote Hz with decay. Uses params["note"] if present, else 55 Hz */
    private fun generateBass(noteHz: Double = 55.0): ByteArray {
        val numSamples = (SAMPLE_RATE * 0.200).toInt()
        return buildPcm(numSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val envelope = exp(-t * 15.0)
            (sin(2.0 * PI * noteHz * t) * envelope).toFloat()
        }
    }

    /** synth: 300ms sine with 30ms attack and decay */
    private fun generateSynth(freqHz: Double = 440.0): ByteArray {
        val numSamples = (SAMPLE_RATE * 0.300).toInt()
        val attackSamples = (SAMPLE_RATE * 0.030).toInt()
        return buildPcm(numSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attackEnv = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val decayEnv = exp(-t * 8.0)
            val envelope = (attackEnv * decayEnv).toFloat()
            (sin(2.0 * PI * freqHz * t) * envelope).toFloat()
        }
    }

    // --- SoundPool loading ---

    private fun loadPcmIntoSoundPool(name: String, pcm: ByteArray) {
        val sp = soundPool ?: return
        // Write PCM to a temp AudioTrack then load via SoundPool's load(FileDescriptor)
        // Since SoundPool.load() requires a file or asset, we use AudioTrack in STATIC mode
        // as a workaround: play the sample via a dedicated pool AudioTrack keyed by name.
        // SoundPool cannot accept raw PCM directly, so we store PCM and play via AudioTrack pool.
        pcmBuffers[name] = pcm
    }

    // Store raw PCM for direct AudioTrack playback (SoundPool needs a file source)
    private val pcmBuffers = mutableMapOf<String, ByteArray>()

    // Pool of AudioTrack instances for polyphonic playback
    private val audioTrackPool = mutableListOf<Pair<String, AudioTrack>>()
    private val poolLock = Any()
    private val MAX_STREAMS = 8

    private fun createAudioTrack(pcm: ByteArray): AudioTrack? {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufSize = maxOf(pcm.size, if (minBuf > 0) minBuf else pcm.size)
        return try {
            val attr = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attr)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track
        } catch (e: Exception) {
            null
        }
    }

    private fun playSoundInternal(instrument: String) {
        val pcm = pcmBuffers[instrument] ?: return
        // Try to find a stopped track for this instrument
        synchronized(poolLock) {
            val existing = audioTrackPool.firstOrNull { it.first == instrument && it.second.playState != AudioTrack.PLAYSTATE_PLAYING }
            if (existing != null) {
                existing.second.stop()
                existing.second.reloadStaticData()
                existing.second.play()
                return
            }
            // If pool not at max, create new
            if (audioTrackPool.size < MAX_STREAMS) {
                val track = createAudioTrack(pcm) ?: return
                audioTrackPool.add(Pair(instrument, track))
                track.play()
                return
            }
            // Steal oldest non-playing or playing (last resort)
            val victim = audioTrackPool.firstOrNull { it.second.playState != AudioTrack.PLAYSTATE_PLAYING }
                ?: audioTrackPool.firstOrNull()
            if (victim != null) {
                val (_, vTrack) = victim
                vTrack.stop()
                vTrack.release()
                val idx = audioTrackPool.indexOf(victim)
                val newTrack = createAudioTrack(pcm) ?: run {
                    audioTrackPool.removeAt(idx)
                    return
                }
                audioTrackPool[idx] = Pair(instrument, newTrack)
                newTrack.play()
            }
        }
    }

    // --- Public API ---

    actual fun initialize() {
        val attr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(attr)
            .build()

        // Generate PCM buffers in background
        val thread = Thread {
            loadPcmIntoSoundPool("kick", generateKick())
            loadPcmIntoSoundPool("hihat-closed", generateHihatClosed())
            loadPcmIntoSoundPool("hihat-open", generateHihatOpen())
            loadPcmIntoSoundPool("snare", generateSnare())
            loadPcmIntoSoundPool("bass", generateBass())
            loadPcmIntoSoundPool("synth", generateSynth())
        }
        thread.name = "RhythmPcmGen"
        thread.isDaemon = true
        thread.start()

        // Start scheduler thread
        schedulerThread = HandlerThread("RhythmScheduler").also {
            it.start()
            schedulerHandler = Handler(it.looper)
        }
    }

    actual fun playSound(instrument: String) {
        playSoundInternal(instrument)
    }

    actual fun scheduleBeats(events: List<AudioEvent>, bpm: Int) {
        synchronized(pendingLock) {
            pendingEvents.clear()
            pendingEvents.addAll(events)
        }
        sessionStartMs = SystemClock.elapsedRealtime()
        sessionActive = true
        scheduleNextBatch()
    }

    private fun scheduleNextBatch() {
        val handler = schedulerHandler ?: return
        val start = sessionStartMs
        val now = SystemClock.elapsedRealtime()
        val elapsed = now - start

        synchronized(pendingLock) {
            val toFire = pendingEvents.filter { it.timeMs <= elapsed + LOOKAHEAD_MS + 50 }
            toFire.forEach { event ->
                val fireAt = start + event.timeMs - LOOKAHEAD_MS
                val delay = fireAt - now
                val safeDelay = if (delay < 0) 0L else delay
                handler.postDelayed({
                    if (sessionActive) {
                        playSoundInternal(mapEventTypeToInstrument(event.type))
                    }
                }, safeDelay)
            }
            pendingEvents.removeAll(toFire.toSet())

            if (pendingEvents.isNotEmpty()) {
                // Schedule next poll in 50ms
                handler.postDelayed({ scheduleNextBatch() }, 50)
            }
        }
    }

    private fun mapEventTypeToInstrument(type: String): String = when (type) {
        "kick" -> "kick"
        "hihat_closed", "hihat-closed" -> "hihat-closed"
        "hihat_open", "hihat-open" -> "hihat-open"
        "snare" -> "snare"
        "bass" -> "bass"
        "synth" -> "synth"
        else -> "kick"
    }

    actual fun stop() {
        sessionActive = false
        calibrationActive = false
        synchronized(pendingLock) {
            pendingEvents.clear()
        }
        schedulerHandler?.removeCallbacksAndMessages(null)
        synchronized(poolLock) {
            audioTrackPool.forEach { (_, track) ->
                runCatching { track.stop() }
                runCatching { track.release() }
            }
            audioTrackPool.clear()
        }
    }

    actual fun getPlaybackPositionMs(): Long {
        if (!sessionActive) return 0L
        return SystemClock.elapsedRealtime() - sessionStartMs
    }

    actual fun startCalibration(onBeat: (Int) -> Unit) {
        calibrationCallback = onBeat
        calibrationBeatCount = 0
        calibrationActive = true
        sessionStartMs = SystemClock.elapsedRealtime()
        sessionActive = true

        val intervalMs = (60_000.0 / CALIBRATION_BPM).toLong() // 600ms at 100 BPM
        val handler = schedulerHandler ?: return

        fun scheduleCalibrationBeat(beatIndex: Int) {
            if (beatIndex >= CALIBRATION_BEATS || !calibrationActive) return
            val delayMs = beatIndex * intervalMs
            handler.postDelayed({
                if (calibrationActive) {
                    playSoundInternal("kick")
                    calibrationCallback?.invoke(beatIndex)
                    scheduleCalibrationBeat(beatIndex + 1)
                }
            }, delayMs)
        }

        scheduleCalibrationBeat(0)
    }

    actual fun stopCalibration() {
        calibrationActive = false
        calibrationCallback = null
        schedulerHandler?.removeCallbacksAndMessages(null)
    }
}
