package app.volumekeys

import android.content.Context
import androidx.core.content.edit
import android.content.SharedPreferences

class Prefs(context: Context) {
    val raw: SharedPreferences = context.getSharedPreferences("controls", Context.MODE_PRIVATE)
    private fun put(key: String, value: Int) = raw.edit { putInt(key, value) }
    var channel: Channel
        get() = Channel.entries.getOrElse(raw.getInt("channel", 0)) { Channel.MEDIA }
        set(v) = put("channel", v.ordinal)
    var mode: Int
        get() = raw.getInt("theme", 0)
        set(v) = put("theme", v)
    var shapeIndex: Int
        get() = raw.getInt("shape", 0).coerceIn(0, 3)
        set(v) = put("shape", v)
    var style: Int
        get() = raw.getInt("style", 0).coerceIn(0, 3)
        set(v) = put("style", v)
    var size: Int
        get() = raw.getInt("size", 52).coerceIn(10, 72)
        set(v) = put("size", v.coerceIn(10, 72))
    var opacity: Int
        get() = raw.getInt("opacity", 96)
        set(v) = put("opacity", v)
    var right: Boolean
        get() = raw.getBoolean("right", true)
        set(v) = raw.edit { putBoolean("right", v) }
    var collapsed: Boolean
        get() = raw.getBoolean("compact", false)
        set(v) = raw.edit { putBoolean("compact", v) }
    var height: Float
        get() = raw.getFloat("height", .42f)
        set(v) = raw.edit { putFloat("height", v) }
    fun scene(index: Int) = Scene(
        raw.getString("name$index", listOf("Quiet", "Everyday", "Louder")[index]).orEmpty(),
        raw.getInt("media$index", listOf(15, 45, 65)[index]),
        raw.getInt("ring$index", -1).takeIf { it >= 0 }
    )
    fun save(index: Int, scene: Scene) {
        raw.edit {
            putString("name$index", scene.name)
            putInt("media$index", scene.media)
            putInt("ring$index", scene.ring ?: -1)
        }
    }
}
