package jp.hisanet.astargazer

import jp.hisanet.astargazer.util.DeviceOrientationMonitor
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceOrientationMonitorTest {

    @Test
    fun testComputeJpegOrientationSensor90() {
        val sensor = 90
        assertEquals(90, DeviceOrientationMonitor.computeJpegOrientation(sensor, 0))
        assertEquals(0, DeviceOrientationMonitor.computeJpegOrientation(sensor, 90))
        assertEquals(270, DeviceOrientationMonitor.computeJpegOrientation(sensor, 180))
        assertEquals(180, DeviceOrientationMonitor.computeJpegOrientation(sensor, 270))
        // Unknown/unaligned orientation fallback
        assertEquals(90, DeviceOrientationMonitor.computeJpegOrientation(sensor, -1))
    }

    @Test
    fun testComputeJpegOrientationSensor270() {
        val sensor = 270
        assertEquals(270, DeviceOrientationMonitor.computeJpegOrientation(sensor, 0))
        assertEquals(180, DeviceOrientationMonitor.computeJpegOrientation(sensor, 90))
        assertEquals(90, DeviceOrientationMonitor.computeJpegOrientation(sensor, 180))
        assertEquals(0, DeviceOrientationMonitor.computeJpegOrientation(sensor, 270))
        // Unknown/unaligned orientation fallback
        assertEquals(270, DeviceOrientationMonitor.computeJpegOrientation(sensor, -1))
    }

    @Test
    fun testComputeJpegOrientationSensor0And180() {
        assertEquals(0, DeviceOrientationMonitor.computeJpegOrientation(0, 0))
        assertEquals(270, DeviceOrientationMonitor.computeJpegOrientation(0, 90))
        assertEquals(180, DeviceOrientationMonitor.computeJpegOrientation(0, 180))
        assertEquals(90, DeviceOrientationMonitor.computeJpegOrientation(0, 270))

        assertEquals(180, DeviceOrientationMonitor.computeJpegOrientation(180, 0))
        assertEquals(90, DeviceOrientationMonitor.computeJpegOrientation(180, 90))
        assertEquals(0, DeviceOrientationMonitor.computeJpegOrientation(180, 180))
        assertEquals(270, DeviceOrientationMonitor.computeJpegOrientation(180, 270))
    }
}
