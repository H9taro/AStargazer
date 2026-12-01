package jp.hisanet.astargazer

import jp.hisanet.astargazer.model.FocusCandidate
import jp.hisanet.astargazer.model.FocusSweepState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class FocusConfigTest {

    @Test
    fun testFocusCandidate() {
        val candidate = FocusCandidate(0.019f, 6.7)
        assertEquals(0.019f, candidate.distance, 0.0001f)
        assertEquals(6.7, candidate.score, 0.001)
    }

    @Test
    fun testFocusSweepStateBranches() {
        val idle = FocusSweepState.Idle
        assertNotNull(idle)

        val searchingCoarse = FocusSweepState.SearchingCoarse(1, 8, 0.0125f, 11.4)
        assertEquals(1, searchingCoarse.currentStep)
        assertEquals(8, searchingCoarse.totalSteps)
        assertEquals(0.0125f, searchingCoarse.distance, 0.0001f)
        assertEquals(11.4, searchingCoarse.score, 0.001)

        val searchingFine = FocusSweepState.SearchingFine(3, 7, 0.01875f, 6.9)
        assertEquals(3, searchingFine.currentStep)
        assertEquals(7, searchingFine.totalSteps)

        val completed = FocusSweepState.Completed(0.019f, 6.7)
        assertEquals(0.019f, completed.bestDistance, 0.0001f)
        assertEquals(6.7, completed.bestScore, 0.001)

        val error = FocusSweepState.Error("Camera unavailable")
        assertEquals("Camera unavailable", error.message)
    }
}
