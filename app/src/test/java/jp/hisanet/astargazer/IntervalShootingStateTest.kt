package jp.hisanet.astargazer

import jp.hisanet.astargazer.model.IntervalShootingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class IntervalShootingStateTest {

    @Test
    fun testIntervalShootingStateBranches() {
        val idle = IntervalShootingState.Idle
        assertNotNull(idle)

        val preparing = IntervalShootingState.Preparing
        assertNotNull(preparing)

        val shooting = IntervalShootingState.Shooting(
            shotCount = 10,
            remainingShots = 50,
            elapsedSeconds = 120,
            latestImagePath = "/path/to/img.jpg",
            exposureSeconds = 4.0,
            iso = 1600
        )
        assertEquals(10, shooting.shotCount)
        assertEquals(50, shooting.remainingShots)
        assertEquals(120, shooting.elapsedSeconds)
        assertEquals("/path/to/img.jpg", shooting.latestImagePath)
        assertEquals(4.0, shooting.exposureSeconds, 0.001)
        assertEquals(1600, shooting.iso)

        val stopping = IntervalShootingState.Stopping
        assertNotNull(stopping)

        val error = IntervalShootingState.Error("Storage full")
        assertEquals("Storage full", error.message)
    }
}
