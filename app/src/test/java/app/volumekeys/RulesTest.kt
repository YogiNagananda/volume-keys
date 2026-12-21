package app.volumekeys

import org.junit.Assert.*
import org.junit.Test
import app.volumekeys.Channel.*

class RulesTest {
    private val media = Level(4, 0, 15)
    private val ring = Level(1, 0, 7)
    private val levels = mapOf(MEDIA to media, RING to ring, NOTICE to ring,
        ALARM to ring, CALL to Level(3, 1, 5), SYSTEM to ring)

    @Test fun oneStepEvenForLargeInput() {
        assertEquals(5, media.step(77))
        assertEquals(3, media.step(-77))
    }
    @Test fun clampsBothBoundsIncludingCallMinimum() {
        assertEquals(1, Level(1, 1, 5).step(-1))
        assertEquals(15, media.copy(value = 15).step(1))
        assertEquals(0, media.copy(value = 0).step(-1))
    }
    @Test fun fixedAndUnavailableNeverMove() {
        assertEquals(4, media.copy(reason = "Fixed volume").step(1))
        assertFalse(Level(0, 0, 0).active)
        assertTrue(Scene("test", 50).targets(mapOf(MEDIA to media.copy(reason = "Unavailable"))).isEmpty())
    }
    @Test fun newReadAfterExternalChangeDrivesNextStep() {
        val after = media.copy(value = 11)
        assertEquals(5, media.step(1))
        assertEquals(12, after.step(1))
    }
    @Test fun presetsOnlyTouchRequestedChannels() {
        assertEquals(mapOf(MEDIA to 0), Scene("quiet", 0).targets(levels))
        assertEquals(mapOf(MEDIA to 15), Scene("max", 120).targets(levels))
    }
    @Test fun linkedAlertsGetOnlyOneWrite() {
        val targets = Scene("both", 50, 50).targets(levels)
        assertEquals(mapOf(MEDIA to 8, RING to 4), targets)
        assertFalse(targets.containsKey(NOTICE))
    }
    @Test fun ringtonePresetNeverSilencesRinger() {
        assertEquals(1, Scene("soft", 10, 1).targets(levels)[RING])
    }
    @Test fun blocksDndAndFixedRingerTransitions() {
        assertFalse(allowedRingerChange(2, 0, false, false))
        assertFalse(allowedRingerChange(0, 2, false, false))
        assertFalse(allowedRingerChange(2, 1, true, true))
        assertTrue(allowedRingerChange(2, 1, true, false))
    }
    @Test fun visibilityRequiresPermissionAndUnlockedScreen() {
        assertTrue(canShow(true, false, false))
        assertFalse(canShow(false, false, false))
        assertFalse(canShow(true, true, false))
        assertFalse(canShow(true, false, true))
    }
    @Test fun rotationAndTinyBoundsKeepPositionSafe() {
        assertEquals(420, edgeY(.42f, 1000))
        assertEquals(84, edgeY(.42f, 200))
        assertEquals(0, edgeY(.9f, -8))
        assertEquals(10, edgeY(2f, 10))
        assertEquals(0, edgeY(-1f, 10))
    }
    private var calls = 0
    private val queue = mutableListOf<Pair<Long, Runnable>>()
    private fun hold(limit: Int = 10) = Hold({ d, r -> queue.add(d to r) },
        { r -> queue.removeAll { it.second === r } }) { ++calls < limit }
    @Test fun tapFiresImmediatelyAndReleaseCancels() {
        val h = hold()
        h.start()
        assertEquals(1, calls)
        assertEquals(480L, queue.single().first)
        val stale = queue.single().second
        h.stop()
        stale.run()
        assertTrue(queue.isEmpty())
        assertEquals(1, calls)
    }
    @Test fun repeatedPressStopsAtBoundary() {
        val h = hold(3)
        h.start()
        queue.removeAt(0).second.run()
        assertEquals(180L, queue.single().first)
        queue.removeAt(0).second.run()
        assertEquals(3, calls)
        assertTrue(queue.isEmpty())
    }
    @Test fun oldCallbackCannotResumeAfterReopen() {
        val h = hold()
        h.start()
        val old = queue.single().second
        h.stop()
        h.start()
        old.run()
        assertEquals(2, calls)
        assertEquals(1, queue.size)
        h.stop()
        assertTrue(queue.isEmpty())
    }
}
