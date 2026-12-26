package cc.chenhe.weargallery.watchface

import android.content.Context
import androidx.preference.PreferenceManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.TimeZone

internal data class ZoneHand(
    val zoneId: String,
    val color: String,
    val showMinute: Boolean = false,
    val enabled: Boolean = true
) {
    val zone: TimeZone = TimeZone.getTimeZone(zoneId)

    /** Minutes on a 12-hour dial. Resolve DST and fractional-hour offsets at the frame instant. */
    fun dialMinutes(instant: Long): Int {
        val minutes = (instant + zone.getOffset(instant)) / 60_000L
        return ((minutes % 720 + 720) % 720).toInt()
    }
}

internal object ZoneHands {
    const val KEY = "analog_zone_hands"
    val available by lazy { TimeZone.getAvailableIDs().toSet() }

    fun read(context: Context): List<ZoneHand> {
        val json = PreferenceManager.getDefaultSharedPreferences(context).getString(KEY, null)
            ?: return emptyList()
        val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val zoneId = item.optString("zone")
            if (zoneId !in available) return@mapNotNull null
            ZoneHand(zoneId, item.optString("color", "cyan"),
                item.optBoolean("minute", false), item.optBoolean("enabled", true))
        }.distinctBy { it.zoneId }
    }

    fun write(context: Context, hands: List<ZoneHand>) {
        val array = JSONArray()
        hands.forEach { hand ->
            array.put(JSONObject().apply {
                put("zone", hand.zoneId)
                put("color", hand.color)
                put("minute", hand.showMinute)
                put("enabled", hand.enabled)
            })
        }
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString(KEY, array.toString()).apply()
    }
}
