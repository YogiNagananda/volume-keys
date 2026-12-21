package app.volumekeys

import kotlin.math.roundToInt

enum class Channel(val title: String) {
    MEDIA("Media"), RING("Ringtone"), NOTICE("Notifications"), ALARM("Alarm"),
    CALL("In-call"), SYSTEM("System")
}
enum class Link { UNKNOWN, LINKED, SEPARATE }
data class Level(val value: Int, val min: Int, val max: Int, val muted: Boolean = false,
                 val reason: String? = null) {
    val active get() = reason == null && max > min
    fun step(amount: Int) = if (active) (value + amount.coerceIn(-1, 1)).coerceIn(min, max) else value
    fun percent(p: Int) = min + ((max - min) * p.coerceIn(0, 100) / 100f).roundToInt()
}
data class Scene(val name: String, val media: Int, val ring: Int? = null) {
    // One alert write at most, even when the vendor aliases three streams.
    fun targets(levels: Map<Channel, Level>) = buildMap {
        levels[Channel.MEDIA]?.takeIf { it.active }?.let { put(Channel.MEDIA, it.percent(media)) }
        if (ring != null) levels[Channel.RING]?.takeIf { it.active }?.let {
            put(Channel.RING, it.percent(ring).coerceAtLeast(1).coerceAtMost(it.max))
        }
    }
}
fun allowedRingerChange(current: Int, desired: Int, dndOff: Boolean, fixed: Boolean) =
    !fixed && (desired == current || dndOff)
fun edgeY(fraction: Float, available: Int) =
    (fraction.coerceIn(0f, 1f) * available.coerceAtLeast(0)).roundToInt()
fun canShow(granted: Boolean, locked: Boolean, mixerVisible: Boolean) =
    granted && !locked && !mixerVisible
class Hold(private val later: (Long, Runnable) -> Unit, private val remove: (Runnable) -> Unit,
           private val fire: () -> Boolean) {
    private var pending: Runnable? = null
    fun start() {
        stop()
        val event = object : Runnable {
            override fun run() {
                if (pending === this && fire() && pending === this) later(180, this)
            }
        }
        pending = event
        if (fire() && pending === event) later(480, event)
    }
    fun stop() { pending?.let(remove); pending = null }
}
