package com.example.roundmaze

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordsTest {
    @Test
    fun finishingALevelUnlocksTheNextAndKeepsTheTime() {
        val records = Records().completed(level = 1, seconds = 12f)
        assertEquals(2, records.unlocked)
        assertEquals(12f, records.best[1])
    }

    @Test
    fun countsFinishedLevelsIncludingTheLast() {
        assertEquals(3, Records(unlocked = 4).finished)
        assertEquals(TOTAL_LEVELS, Records(unlocked = TOTAL_LEVELS).completed(TOTAL_LEVELS, 9f).finished)
    }

    @Test
    fun jumpingAheadDoesNotMarkSkippedLevelsAsFinished() {
        val records = Records(unlocked = 4).completed(25, 30f)
        assertEquals(4, records.unlocked)
        assertEquals(4, records.finished)
        assertEquals(false, records.isFinished(10))
    }

    @Test
    fun onlyAFasterTimeReplacesTheBest() {
        val records = Records().completed(1, 12f).completed(1, 20f)
        assertEquals(12f, records.best[1])
        assertEquals(9f, records.completed(1, 9f).best[1])
    }

    @Test
    fun replayingAnEarlyLevelNeverLocksLaterOnes() {
        assertEquals(10, Records(unlocked = 10).completed(1, 5f).unlocked)
    }

    @Test
    fun finishingTheLastLevelDoesNotUnlockBeyondIt() {
        assertEquals(TOTAL_LEVELS, Records(unlocked = TOTAL_LEVELS).completed(TOTAL_LEVELS, 30f).unlocked)
    }
}
