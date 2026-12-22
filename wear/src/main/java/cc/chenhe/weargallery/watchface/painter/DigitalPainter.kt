/**
 * Copyright (C) 2020 Chenhe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package cc.chenhe.weargallery.watchface.painter

import android.app.AlarmManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import cc.chenhe.weargallery.uilts.*
import cc.chenhe.weargallery.watchface.ITimeHolder
import cc.chenhe.weargallery.watchface.FaceData
import cc.chenhe.weargallery.watchface.FaceElement
import cc.chenhe.weargallery.watchface.FaceElements
import cc.chenhe.weargallery.watchface.ElementKind
import java.text.SimpleDateFormat
import java.util.*

class DigitalPainter(
    context: Context,
    capacity: Capacity,
    observeConfig: Boolean = true,
    /** False when used as an overlay on another painter that draws the background. */
    private val drawBackgroundEnabled: Boolean = true,
    /** True for overlays: never fall back to the legacy time text when no elements exist. */
    private val elementsOnly: Boolean = false
) : Painter(context, capacity, observeConfig), ITimeHolder {

    /** Overlay instances never load (or animate) a second background copy. */
    override val drawsBackground: Boolean get() = drawBackgroundEnabled

    private val tagParser = TagParser(this)

    private val paint = TextPaint().apply {
        resetWithAntiAlias()
        textAlign = Paint.Align.CENTER
        textSize = 0f
    }

    private lateinit var timeXLiveData: LiveData<Float>
    private val timeXObserver = object : Observer<Float> {
        override fun onChanged(value: Float) {
            if (!observeConfig) {
                timeXLiveData.removeObserver(this)
            }
            x = if (value == -1f) {
                if (centerX != 0f) centerX else -1f
            } else {
                value
            }
        }
    }

    private lateinit var timeYLiveData: LiveData<Float>
    private val timeYObserver = object : Observer<Float> {
        override fun onChanged(value: Float) {
            if (!observeConfig) {
                timeYLiveData.removeObserver(this)
            }
            y = if (value == -1f) {
                if (centerY != 0f) centerY else -1f
            } else {
                value
            }
        }
    }

    private lateinit var timeTextSize: LiveData<Float>
    private val timeTextSizeObserver = object : Observer<Float> {
        override fun onChanged(value: Float) {
            if (!observeConfig) {
                timeTextSize.removeObserver(this)
            }
            paint.textSize = value
        }
    }

    private lateinit var timeTextColor: LiveData<Int>
    private val timeTextColorObserver = object : Observer<Int> {
        override fun onChanged(value: Int) {
            if (!observeConfig) {
                timeTextColor.removeObserver(this)
            }
            paint.color = value
            requestRedraw()
        }
    }

    private lateinit var timeFormat: LiveData<String?>
    private val timeFormatObserver = object : Observer<String?> {
        override fun onChanged(value: String?) {
            if (!observeConfig) {
                timeFormat.removeObserver(this)
            }
        }
    }

    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)
    var elements: List<FaceElement>? = null
    /** Editor preview: draw AOD-hidden elements as ghosts so they stay selectable. */
    var previewAmbientGhosts: Boolean = false
    val elementBounds = mutableMapOf<String, RectF>()
    private val elementPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == FaceElements.KEY) {
            elements = FaceElements.read(context)
            requestRedraw()
        }
    }

    var x = 0f
    var y = 0f
    var textSize
        get() = paint.textSize
        set(value) {
            paint.textSize = value
        }

    override fun is24HourFormat(): Boolean = this.is24Hour

    override fun calendar(): Calendar = calendar

    override fun onCreate() {
        super.onCreate()
        elements = FaceElements.read(context)
        if (observeConfig) {
            preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
        }
        // We only read preferences if the attribute is not set or observeConfig is enabled.
        if (x == 0f || observeConfig) {
            // Do NOT use `apply` here because observer uses live data variable internally.
            timeXLiveData = fetchWatchFaceTimeX(context, true)
            timeXLiveData.observeForever(timeXObserver)
        }
        if (y == 0f || observeConfig) {
            timeYLiveData = fetchWatchFaceTimeY(context, true)
            timeYLiveData.observeForever(timeYObserver)
        }
        if (paint.textSize == 0f || observeConfig) {
            timeTextSize = fetchWatchFaceTimeTextSize(context, true)
            timeTextSize.observeForever(timeTextSizeObserver)
        }
        timeTextColor = fetchWatchFaceTimeTextColor(context, true)
        timeTextColor.observeForever(timeTextColorObserver)

        timeFormat = fetchWatchFaceTimeFormat(context, true)
        timeFormat.observeForever(timeFormatObserver)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        super.onSurfaceChanged(width, height)
        if (x == -1f) {
            x = centerX
        }
        if (y == -1f) {
            y = centerY
        }
    }

    override fun onDraw(canvas: Canvas, bounds: Rect) {
        if (width <= 0 || height <= 0) return
        if (drawBackgroundEnabled) drawBackground(canvas)
        tagParser.onFrameStart()
        elementBounds.clear()
        val layout = elements
        if (layout == null) {
            if (!elementsOnly) {
                tagParser.parseString(timeFormat.value)?.let { text -> drawMessage(canvas, text, x, y) }
            }
        } else {
            layout.forEach { element ->
                if (!isInAmbientMode || element.showInAmbient) drawElement(canvas, element, ghost = false)
                else if (previewAmbientGhosts) drawElement(canvas, element, ghost = true)
            }
        }
    }

    fun elementAt(px: Float, py: Float): FaceElement? =
        elements?.lastOrNull { elementBounds[it.id]?.contains(px, py) == true }

    private fun drawElement(canvas: Canvas, element: FaceElement, ghost: Boolean) {
        val text = when (element.kind) {
            ElementKind.TIME -> tagParser.parseString("{h}{colon}{m}").orEmpty()
            ElementKind.TIME_SECONDS -> if (isInAmbientMode) {
                // Seconds would freeze in ambient (minute updates): show HH:mm only.
                tagParser.parseString("{h}{colon}{m}").orEmpty()
            } else {
                String.format(
                    Locale.US, "%02d:%02d:%02d",
                    calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE),
                    calendar.get(Calendar.SECOND)
                )
            }
            ElementKind.HOUR -> tagParser.parseString(TIME_TAG_HOUR).orEmpty()
            ElementKind.MINUTE -> tagParser.parseString(TIME_TAG_MIN).orEmpty()
            ElementKind.AM_PM -> SimpleDateFormat("a", Locale.getDefault()).format(calendar.time)
            ElementKind.DAY -> tagParser.parseString(TIME_TAG_DAY).orEmpty()
            ElementKind.MONTH -> tagParser.parseString(TIME_TAG_MONTH).orEmpty()
            ElementKind.YEAR -> tagParser.parseString(TIME_TAG_YEAR).orEmpty()
            ElementKind.DATE -> java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(calendar.time)
            ElementKind.WEEKDAY -> SimpleDateFormat("EEEE", Locale.getDefault()).format(calendar.time)
            ElementKind.MONTH_DAY -> String.format(
                Locale.getDefault(), "%d/%d",
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH)
            )
            ElementKind.COUNTDOWN -> countdownText(element.text)
            ElementKind.ALARM -> nextAlarmText()
            ElementKind.TEXT -> tagParser.parseString(element.text).orEmpty()
            else -> FaceData.text(context, element, calendar)
        }
        elementPaint.color = element.color
        // Burn-in care: cap ambient text alpha (hue is preserved) and shift a few
        // pixels each minute so fixed text does not sit on the same OLED pixels.
        elementPaint.alpha = when {
            ghost -> 90
            isInAmbientMode -> minOf(Color.alpha(element.color), 200)
            else -> Color.alpha(element.color)
        }
        elementPaint.typeface = element.font.typeface
        elementPaint.textSize = element.size * minOf(width, height)
        val textWidth = text.split('\n').maxOfOrNull { elementPaint.measureText(it) } ?: 0f
        val layoutWidth = kotlin.math.ceil(textWidth.toDouble()).toInt().coerceIn(1, width.coerceAtLeast(1))
        @Suppress("DEPRECATION")
        val layout = StaticLayout(text, elementPaint, layoutWidth, Layout.Alignment.ALIGN_CENTER, 1f, 0f, true)
        val shift = if (isInAmbientMode && !ghost) {
            val minute = calendar.get(Calendar.MINUTE)
            ((minute % 5) - 2) * (width / 192f)
        } else 0f
        val left = element.x * width - layout.width / 2f + shift
        val top = element.y * height - layout.height / 2f + shift
        elementBounds[element.id] = RectF(left, top, left + layout.width, top + layout.height)
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }

    /** Remaining time until today's HH:mm target; "+" prefix once it has passed. */
    private fun countdownText(target: String): String {
        val match = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire(target.trim())
        val hour = match?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 0..23 } ?: 18
        val minute = match?.groupValues?.get(2)?.toIntOrNull()?.takeIf { it in 0..59 } ?: 0
        val goal = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffSeconds = (goal.timeInMillis - calendar.timeInMillis) / 1000
        val abs = kotlin.math.abs(diffSeconds)
        // Ambient updates once a minute: drop seconds so they do not look frozen.
        val body = if (isInAmbientMode) {
            String.format(Locale.US, "%d:%02d", abs / 3600, (abs % 3600) / 60)
        } else {
            String.format(Locale.US, "%d:%02d:%02d", abs / 3600, (abs % 3600) / 60, abs % 60)
        }
        return if (diffSeconds < 0) "+$body" else body
    }

    private fun nextAlarmText(): String {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val trigger = manager?.nextAlarmClock?.triggerTime ?: return "--:--"
        val alarm = Calendar.getInstance().apply { timeInMillis = trigger }
        return String.format(
            Locale.US, "%02d:%02d",
            alarm.get(Calendar.HOUR_OF_DAY), alarm.get(Calendar.MINUTE)
        )
    }

    private fun drawMessage(canvas: Canvas, msg: String, x: Float, y: Float) {
        @Suppress("DEPRECATION")
        val staticLayout =
            StaticLayout(msg, paint, width, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, true)
        canvas.save()
        canvas.translate(x, y - staticLayout.height / 2f)
        staticLayout.draw(canvas)
        canvas.restore()
    }

    override fun onDestroy() {
        super.onDestroy()
        preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        if (::timeXLiveData.isInitialized) timeXLiveData.removeObserver(timeXObserver)
        if (::timeYLiveData.isInitialized) timeYLiveData.removeObserver(timeYObserver)
        if (::timeTextSize.isInitialized) timeTextSize.removeObserver(timeTextSizeObserver)
        timeTextColor.removeObserver(timeTextColorObserver)
        timeFormat.removeObserver(timeFormatObserver)
    }
}