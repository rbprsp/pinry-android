package dev.relony.pinry.ui.pin

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomGesturesTest {
    private fun onScreen(point: Offset, scale: Float, offset: Offset) = point * scale + offset

    private fun assertClose(expected: Offset, actual: Offset) {
        assertEquals(expected.x, actual.x, 0.001f)
        assertEquals(expected.y, actual.y, 0.001f)
    }

    @Test
    fun `the point under the fingers stays under them`() {
        val centroid = Offset(300f, 500f)
        val offset = zoomAround(Offset.Zero, centroid, oldScale = 1f, newScale = 2f, pan = Offset.Zero)

        assertClose(centroid, onScreen(centroid, 2f, offset))
    }

    @Test
    fun `the point follows the fingers when they move`() {
        val before = Offset(-120f, -80f)
        val centroid = Offset(300f, 500f)
        val pan = Offset(40f, -25f)
        val grabbed = (centroid - before) / 2f

        val after = zoomAround(before, centroid, oldScale = 2f, newScale = 3f, pan = pan)

        assertClose(centroid + pan, onScreen(grabbed, 3f, after))
    }

    @Test
    fun `pan alone moves the picture`() {
        val after = zoomAround(Offset(10f, 10f), Offset(300f, 500f), oldScale = 2f, newScale = 2f, pan = Offset(5f, -3f))

        assertClose(Offset(15f, 7f), after)
    }
}
