package cc.chenhe.weargallery.watchface

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import androidx.preference.PreferenceManager
import cc.chenhe.weargallery.R
import cc.chenhe.weargallery.uilts.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Coordinates and text size are fractions of the face, independent of screen resolution. */
enum class ElementKind(val label: Int, val complicationId: Int? = null) {
    TIME(R.string.wf_element_time), TIME_SECONDS(R.string.wf_element_time_seconds),
    HOUR(R.string.wf_element_hour),
    MINUTE(R.string.wf_element_minute), AM_PM(R.string.wf_element_am_pm),
    DATE(R.string.wf_element_date), DAY(R.string.wf_element_day),
    MONTH(R.string.wf_element_month), YEAR(R.string.wf_element_year),
    WEEKDAY(R.string.wf_element_weekday), MONTH_DAY(R.string.wf_element_month_day),
    COUNTDOWN(R.string.wf_element_countdown), ALARM(R.string.wf_element_alarm),
    BATTERY(R.string.wf_element_battery),
    WEATHER(R.string.wf_element_weather, 100), HEART_RATE(R.string.wf_element_heart, 101),
    STEPS(R.string.wf_element_steps, 102), COMPLICATION(R.string.wf_element_complication, 103),
    TEXT(R.string.wf_element_text);
}

enum class ElementFont(val label: Int, private val family: String, private val style: Int = Typeface.NORMAL) {
    SANS(R.string.wf_font_sans, "sans-serif"),
    LIGHT(R.string.wf_font_light, "sans-serif-light"),
    MEDIUM(R.string.wf_font_medium, "sans-serif-medium"),
    BOLD(R.string.wf_font_bold, "sans-serif", Typeface.BOLD),
    CONDENSED(R.string.wf_font_condensed, "sans-serif-condensed"),
    SERIF(R.string.wf_font_serif, "serif"),
    ITALIC(R.string.wf_font_italic, "serif", Typeface.ITALIC),
    MONO(R.string.wf_font_mono, "monospace");

    val typeface: Typeface by lazy { Typeface.create(family, style) }
}

data class FaceElement(
    val id: String = UUID.randomUUID().toString(),
    val kind: ElementKind,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val size: Float = 0.085f,
    val color: Int = Color.WHITE,
    val font: ElementFont = ElementFont.SANS,
    val text: String = "",
    val showInAmbient: Boolean = true,
    /** Complication slot for this instance; each element can pick its own source. */
    val slotId: Int? = kind.complicationId,
    /** The end time stays in text to preserve existing layouts. */
    val dailyReset: Boolean = false,
    val dailyStart: Int = 0
) {
    internal val countdown = if (kind == ElementKind.COUNTDOWN) {
        Countdown(dailyStart.takeIf { dailyReset }, Countdown.parseTime(text) ?: 18 * 60)
    } else null
}

object FaceElements {
    const val KEY = "watchface_elements_v1"

    fun read(context: Context): List<FaceElement>? {
        val serialized = PreferenceManager.getDefaultSharedPreferences(context).getString(KEY, null)
            ?: return null
        return decode(serialized)
    }

    fun write(context: Context, elements: List<FaceElement>?) {
        val editor = PreferenceManager.getDefaultSharedPreferences(context).edit()
        // An empty custom layout is intentional. Only "Use original layout" restores legacy time.
        if (elements == null) editor.remove(KEY) else editor.putString(KEY, encode(elements))
        editor.apply()
    }

    fun fromLegacy(context: Context): List<FaceElement> {
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
        val x = fetchWatchFaceTimeX(context, true).value ?: -1f
        val y = fetchWatchFaceTimeY(context, true).value ?: -1f
        val size = fetchWatchFaceTimeTextSize(context, true).value ?: width * 0.12f
        val format = fetchWatchFaceTimeFormat(context, true).value.orEmpty()
        return listOf(FaceElement(
            kind = if (format == "{h}{colon}{m}") ElementKind.TIME else ElementKind.TEXT,
            x = if (x < 0) 0.5f else (x / width).coerceIn(0f, 1f),
            y = if (y < 0) 0.5f else (y / height).coerceIn(0f, 1f),
            size = (size / minOf(width, height)).coerceIn(0.02f, 0.5f),
            // Unset legacy color defaulted to black and relied on ambient forcing white;
            // migrate that case to white so AOD stays readable.
            color = if (hasWatchFaceTimeTextColor(context)) getWatchFaceTimeTextColor(context) else Color.WHITE,
            text = format
        ))
    }

    internal fun encode(elements: List<FaceElement>): String = JSONArray().apply {
        elements.forEach { element ->
            put(JSONObject().apply {
                put("id", element.id); put("kind", element.kind.name)
                put("x", element.x.toDouble()); put("y", element.y.toDouble())
                put("size", element.size.toDouble()); put("color", element.color)
                put("font", element.font.name); put("text", element.text)
                put("ambient", element.showInAmbient)
                element.slotId?.let { put("slot", it) }
                if (element.kind == ElementKind.COUNTDOWN) {
                    put("dailyReset", element.dailyReset)
                    put("dailyStart", element.dailyStart)
                }
            })
        }
    }.toString()

    internal fun decode(value: String): List<FaceElement>? = runCatching {
        val array = JSONArray(value)
        (0 until array.length()).mapNotNull { index ->
            runCatching {
                val entry = array.getJSONObject(index)
                FaceElement(
                    id = entry.getString("id"), kind = ElementKind.valueOf(entry.getString("kind")),
                    x = entry.getDouble("x").toFloat().coerceIn(0f, 1f),
                    y = entry.getDouble("y").toFloat().coerceIn(0f, 1f),
                    size = entry.getDouble("size").toFloat().coerceIn(0.02f, 0.5f),
                    color = entry.getInt("color"),
                    font = ElementFont.values().find { it.name == entry.optString("font") } ?: ElementFont.SANS,
                    text = entry.optString("text").take(200),
                    showInAmbient = entry.optBoolean("ambient", true),
                    dailyReset = entry.optBoolean("dailyReset", false),
                    dailyStart = entry.optInt("dailyStart", 0).takeIf { it in 0..1439 } ?: 0,
                    slotId = if (entry.has("slot")) entry.optInt("slot") else ElementKind.valueOf(entry.getString("kind")).complicationId
                )
            }.getOrNull()
        }
    }.getOrNull()
}
