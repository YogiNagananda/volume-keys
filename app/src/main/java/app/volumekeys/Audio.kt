package app.volumekeys

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioManager.*
import android.os.Build
import app.volumekeys.Channel.*

private val Channel.id: Int get() = when (this) {
    MEDIA -> STREAM_MUSIC
    RING -> STREAM_RING
    NOTICE -> STREAM_NOTIFICATION
    ALARM -> STREAM_ALARM
    CALL -> STREAM_VOICE_CALL
    SYSTEM -> STREAM_SYSTEM
}
data class Snapshot(val levels: Map<Channel, Level>, val mode: Int, val link: Link, val fixed: Boolean)

class Audio(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private var observed = Link.UNKNOWN
    private val fixed get() = runCatching { audio.isVolumeFixed }.getOrDefault(true)
    private val dndOff get() = runCatching {
        notifications.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
    }.getOrDefault(false)
    private fun linkage(): Link {
        if (observed != Link.UNKNOWN) return observed
        if (Build.VERSION.SDK_INT >= 34) runCatching {
            fun group(usage: Int) = audio.getVolumeGroupIdForAttributes(
                AudioAttributes.Builder().setUsage(usage).build())
            val a = group(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            val b = group(AudioAttributes.USAGE_NOTIFICATION)
            if (a >= 0 && b >= 0) return if (a == b) Link.LINKED else Link.SEPARATE
        }
        return Link.UNKNOWN
    }
    fun level(c: Channel): Level = try {
        val low = audio.getStreamMinVolume(c.id)
        val high = audio.getStreamMaxVolume(c.id)
        val value = audio.getStreamVolume(c.id)
        val reason = when {
            fixed || low >= high -> "Fixed volume"
            c == CALL && audio.mode !in listOf(MODE_IN_CALL, MODE_IN_COMMUNICATION) -> "Only during a call"
            else -> null
        }
        Level(value, low, high, audio.isStreamMute(c.id), reason)
    } catch (_: RuntimeException) { Level(0, 0, 0, reason = "Unavailable") }
    fun read() = Snapshot(Channel.entries.associateWith(::level),
        runCatching { audio.ringerMode }.getOrDefault(-1), linkage(), fixed)
    private inline fun guarded(action: () -> String?): String? = try { action() }
        catch (_: SecurityException) { "Android blocked the change. Check Do Not Disturb or Sound settings." }
        catch (_: RuntimeException) { "This control is unavailable on the current output." }

    // A relative key event preserves Android's own step size on each route.
    // Never issue a second adjustment on a stale readback.
    fun step(c: Channel, direction: Int, overlay: Boolean = false, old: Level = level(c)): String? = guarded {
        if (!old.active) return@guarded old.reason ?: "Volume unavailable"
        if (old.step(direction) == old.value)
            return@guarded if (direction > 0) "Maximum volume" else "Minimum volume"
        // Keep precise mixer edits on the same path as the slider.
        if (!overlay) return@guarded change(c, old.step(direction))
        if (c in listOf(RING, NOTICE, SYSTEM) && (!dndOff || audio.ringerMode != RINGER_MODE_NORMAL))
            return@guarded "Check Do Not Disturb and switch to Normal before changing alerts."
        audio.adjustStreamVolume(c.id, if (direction > 0) ADJUST_RAISE else ADJUST_LOWER,
            FLAG_SHOW_UI)
        // The service performs a delayed read after the system has processed the event.
        null
    }

    fun verifyStep(c: Channel, old: Level): String? {
        val actual = level(c)
        if (!actual.active) return actual.reason ?: "Unavailable"
        return if (actual.value == old.value && actual.muted == old.muted)
            "${c.title} unchanged at ${actual.value}. Try the Android volume slider." else null
    }

    fun change(c: Channel, target: Int): String? = guarded {
        val old = level(c)
        if (!old.active) return@guarded old.reason
        val next = target.coerceIn(old.min, old.max)
        if (next == old.value) return@guarded null
        val alert = c in listOf(RING, NOTICE, SYSTEM)
        if (alert && (!dndOff || audio.ringerMode != RINGER_MODE_NORMAL))
            return@guarded "Check Do Not Disturb and switch to Normal before changing alerts."
        val peer = when (c) { RING -> NOTICE; NOTICE -> RING; else -> null }
        val before = peer?.let(::level)
        audio.setStreamVolume(c.id, next, 0)
        val actual = level(c)
        if (peer != null && before != null && actual.value != old.value && audio.ringerMode == RINGER_MODE_NORMAL) {
            val after = level(peer)
            if (after.value != before.value) observed = Link.LINKED
            else if (actual.value != after.value) observed = Link.SEPARATE
        }
        when {
            !actual.active -> actual.reason
            actual.value != next -> "Android kept ${c.title} at ${actual.value}. Check Sound settings."
            else -> null
        }
    }
    fun toggleMedia(): String? = guarded {
        val old = level(MEDIA)
        if (!old.active) return@guarded old.reason
        audio.adjustStreamVolume(STREAM_MUSIC, if (old.muted) ADJUST_UNMUTE else ADJUST_MUTE, 0)
        val now = level(MEDIA)
        if (now.muted == old.muted || (old.muted && now.value == 0))
            "Android could not restore or mute media. Adjust its slider or check Sound settings." else null
    }
    fun mode(wanted: Int): String? = guarded {
        if (audio.ringerMode == wanted) return@guarded null
        if (!allowedRingerChange(audio.ringerMode, wanted, dndOff, fixed))
            return@guarded "Ringer changes are restricted. Check Do Not Disturb or Sound settings."
        audio.ringerMode = wanted
        if (audio.ringerMode != wanted) "That ringer mode is unavailable. Check Sound settings." else null
    }
    fun apply(scene: Scene): String? {
        val levels = read().levels
        val changes = scene.targets(levels)
        val errors = changes.mapNotNull { (c, v) -> change(c, v) }.toMutableList()
        if (changes.size < (if (scene.ring == null) 1 else 2)) errors += "Some controls are fixed or unavailable."
        return errors.firstOrNull()
    }
}
