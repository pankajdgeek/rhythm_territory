package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.engine.GameSession
import com.tarksh.rhythm_territory.model.BeatMap
import com.tarksh.rhythm_territory.model.Phase
import com.tarksh.rhythm_territory.model.SessionRecord
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.model.TapTarget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GameSessionTest {

    /** Build a minimal BeatMap with a set of tap targets at known times. */
    private fun makeBeatMap(targetTimesMs: List<Long>): BeatMap {
        val targets = targetTimesMs.map { TapTarget(timeMs = it, instrument = "kick") }
        return BeatMap(
            seed = "test-seed",
            bpm = 120,
            phases = listOf(Phase("test", 0L, 60_000L, 1.0f)),
            tapTargets = targets,
            audioEvents = emptyList()
        )
    }

    // ===== Construction / startup =====

    @Test
    fun sessionStartsInNonRunningState() = runTest {
        val beatMap = makeBeatMap(listOf(1000L, 2000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        assertFalse(session.isRunning())
        assertEquals(0, session.getCombo())
        assertTrue(session.getTapResults().isEmpty())
    }

    @Test
    fun sessionBecomesRunningAfterStart() = runTest {
        val beatMap = makeBeatMap(listOf(5000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        assertTrue(session.isRunning())
    }

    // ===== onTap — hit detection =====

    @Test
    fun tapExactlyOnTargetScoresPerfect() = runTest {
        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        session.onTap(1000L)

        val results = session.getTapResults()
        assertEquals(1, results.size)
        assertEquals(TapTier.PERFECT, results[0].tier)
    }

    @Test
    fun tap19msEarlyScoresPerfect() = runTest {
        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        session.onTap(981L) // 19ms early

        assertEquals(TapTier.PERFECT, session.getTapResults()[0].tier)
    }

    @Test
    fun tap30msLateScoresGreat() = runTest {
        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        session.onTap(1030L)

        assertEquals(TapTier.GREAT, session.getTapResults()[0].tier)
    }

    @Test
    fun tap75msLateScoresGood() = runTest {
        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        session.onTap(1075L)

        assertEquals(TapTier.GOOD, session.getTapResults()[0].tier)
    }

    @Test
    fun tap120msLateScoresOk() = runTest {
        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        session.onTap(1120L)

        assertEquals(TapTier.OK, session.getTapResults()[0].tier)
    }

    @Test
    fun tapOutside200msWindowIsDiscarded() = runTest {
        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        session.onTap(1300L) // 300ms late — outside TAP_WINDOW_MS

        assertEquals(0, session.getTapResults().size, "Out-of-window tap should be discarded")
    }

    @Test
    fun nearestTargetWinsWhenTwoAreInWindow() = runTest {
        // Targets at 950ms and 1050ms; tap at 1000ms — 50ms from each → GREAT
        val beatMap = makeBeatMap(listOf(950L, 1050L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)
        session.onTap(1000L)

        val results = session.getTapResults()
        assertEquals(1, results.size)
        assertEquals(TapTier.GREAT, results[0].tier)
    }

    // ===== Combo logic =====

    @Test
    fun comboIncrementsOnNonMissHits() = runTest {
        val beatMap = makeBeatMap(listOf(500L, 1000L, 1500L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)

        session.onTap(500L)
        assertEquals(1, session.getCombo())

        session.onTap(1000L)
        assertEquals(2, session.getCombo())

        session.onTap(1500L)
        assertEquals(3, session.getCombo())
    }

    @Test
    fun comboResetsToZeroOnExpiredMiss() = runTest {
        val beatMap = makeBeatMap(listOf(500L, 5000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )
        session.start()
        advanceTimeBy(1L)

        session.onTap(500L)   // Hit first target — combo = 1
        assertEquals(1, session.getCombo())

        // Advance past second target's window (5000 + 200 = 5200ms expiry)
        advanceTimeBy(5300L)  // virtual time: ~5301ms; target expired at 5200ms

        assertEquals(0, session.getCombo(), "Combo should reset after MISS expiry")
    }

    // ===== Session completion =====

    @Test
    fun onCompleteFiresWithSessionRecordAfter60Seconds() = runTest {
        var completedRecord: SessionRecord? = null

        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime },
            onComplete = { record -> completedRecord = record }
        )

        session.start()
        advanceTimeBy(1L)
        session.onTap(1000L)

        advanceTimeBy(60_001L)

        assertNotNull(completedRecord, "onComplete should have fired")
        assertTrue(completedRecord!!.completedFullSession)
        assertEquals("test-seed", completedRecord!!.beatSeed)
    }

    @Test
    fun untappedTargetsAutoScoredAsMissAtSessionEnd() = runTest {
        var completedRecord: SessionRecord? = null

        val beatMap = makeBeatMap(listOf(1000L, 2000L, 3000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime },
            onComplete = { record -> completedRecord = record }
        )

        session.start()
        advanceTimeBy(1L)
        session.onTap(1000L) // Only tap first target

        advanceTimeBy(60_001L)

        val record = completedRecord!!
        assertEquals(3, record.tapHistory.size)
        assertEquals(TapTier.PERFECT, record.tapHistory[0].tier)
        assertEquals(TapTier.MISS, record.tapHistory[1].tier)
        assertEquals(TapTier.MISS, record.tapHistory[2].tier)
    }

    @Test
    fun accuracyIs1WhenAllTapsArePerfect() = runTest {
        var completedRecord: SessionRecord? = null

        val beatMap = makeBeatMap(listOf(1000L, 2000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime },
            onComplete = { record -> completedRecord = record }
        )

        session.start()
        advanceTimeBy(1L)
        session.onTap(1000L)
        session.onTap(2000L)

        advanceTimeBy(60_001L)

        assertEquals(1.0f, completedRecord!!.accuracyPct, 0.001f)
    }

    @Test
    fun accuracyIs0WhenAllTargetsAreMissed() = runTest {
        var completedRecord: SessionRecord? = null

        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime },
            onComplete = { record -> completedRecord = record }
        )

        session.start()
        advanceTimeBy(1L)
        // Don't tap anything
        advanceTimeBy(60_001L)

        assertEquals(0.0f, completedRecord!!.accuracyPct, 0.001f)
    }

    // ===== Checkpoint =====

    @Test
    fun checkpointFiresEvery10Seconds() = runTest {
        var checkpointCount = 0

        val beatMap = makeBeatMap(emptyList())
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime },
            onCheckpoint = { checkpointCount++ }
        )

        session.start()
        advanceTimeBy(1L)

        // Advance 35 seconds — checkpoints at 10s, 20s, 30s = 3 checkpoints
        advanceTimeBy(35_000L)

        assertTrue(checkpointCount >= 3, "Expected >=3 checkpoints, got $checkpointCount")
    }

    // ===== Calibration offset =====

    @Test
    fun calibrationOffsetAdjustsTapTiming() = runTest {
        // Target at 1000ms; device latency = 30ms. User taps at 1030ms → adjusted = 1000ms → PERFECT.
        val beatMap = makeBeatMap(listOf(1000L))
        val session = GameSession(
            beatMap = beatMap,
            calibrationOffsetMs = 30L,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime }
        )

        session.start()
        advanceTimeBy(1L)
        session.onTap(1030L)

        assertEquals(TapTier.PERFECT, session.getTapResults()[0].tier)
    }

    // ===== Empty beat map =====

    @Test
    fun sessionWithNoTargetsCompletesWithEmptyHistory() = runTest {
        var completedRecord: SessionRecord? = null

        val beatMap = makeBeatMap(emptyList())
        val session = GameSession(
            beatMap = beatMap,
            scope = backgroundScope,
            clockMs = { testScheduler.currentTime },
            onComplete = { record -> completedRecord = record }
        )

        session.start()
        advanceTimeBy(1L)
        advanceTimeBy(60_001L)

        assertNotNull(completedRecord)
        assertTrue(completedRecord!!.tapHistory.isEmpty())
        assertEquals(0.0f, completedRecord!!.accuracyPct)
    }
}
