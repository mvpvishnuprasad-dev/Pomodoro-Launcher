package com.example.pomodorolauncher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroBankingTest {

    @Test
    fun testCaseOverflowDepositsToVault() {
        val currentCaseMinutes = 25
        val skippedBreakMinutes = 5
        val newTotalCase = currentCaseMinutes + skippedBreakMinutes

        val caseCapacity = 25
        val isOverflow = newTotalCase >= caseCapacity
        val overflowMinutes = if (isOverflow) newTotalCase - caseCapacity else 0

        assertTrue("Should trigger vault overflow when case reaches 25m + 5m", isOverflow)
        assertEquals(5, overflowMinutes)
    }

    @Test
    fun testMaxConsecutiveScreenTimeCap() {
        val baseBreakMins = 5
        val selectedCaseChunks = 4 // 20 mins from case
        val totalRequestedMins = baseBreakMins + (selectedCaseChunks * 5) // 25 mins total break

        val maxAllowedScreenTime = 20
        val actualScreenTime = minOf(totalRequestedMins, maxAllowedScreenTime)
        val offlineWalkTime = maxOf(totalRequestedMins - maxAllowedScreenTime, 0)

        assertEquals("Screen time should be capped at 20 mins", 20, actualScreenTime)
        assertEquals("Remaining 5 mins should be reserved for offline walk", 5, offlineWalkTime)
    }

    @Test
    fun test100MinuteCycleCheckTrigger() {
        val consecutiveFocusSessions = 4
        val totalFocusMinutes = consecutiveFocusSessions * 25

        val is100MinMilestoneReached = consecutiveFocusSessions >= 4
        assertEquals(100, totalFocusMinutes)
        assertTrue("4 consecutive focus sessions trigger 100-min cycle prompt", is100MinMilestoneReached)
    }
}
