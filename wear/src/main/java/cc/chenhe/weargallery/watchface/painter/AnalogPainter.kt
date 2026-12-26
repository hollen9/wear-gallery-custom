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

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.text.TextPaint
import androidx.palette.graphics.Palette
import androidx.preference.PreferenceManager
import cc.chenhe.weargallery.watchface.ElementFont
import cc.chenhe.weargallery.watchface.InteractiveRate
import cc.chenhe.weargallery.watchface.ZoneHand
import cc.chenhe.weargallery.watchface.ZoneHands
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

private const val CENTER_GAP_AND_CIRCLE_RADIUS = 4f

/** Preference keys for analog hand customization. */
object AnalogPrefs {
    const val HOUR_COLOR = "analog_hour_color"
    const val MINUTE_COLOR = "analog_minute_color"
    const val SECOND_COLOR = "analog_second_color"
    const val HOUR_WIDTH = "analog_hour_width"
    const val MINUTE_WIDTH = "analog_minute_width"
    const val SECOND_WIDTH = "analog_second_width"
    const val HAND_CAP = "analog_hand_cap"
    const val SHOW_SECOND = "analog_show_second"
    const val SHOW_TICKS = "analog_show_ticks"
    const val SHOW_DETAIL_TICKS = "analog_show_detail_ticks"
    const val TICK_COLOR = "analog_tick_color"
    const val TICK_STYLE = "analog_tick_style"
    const val TICK_LENGTH = "analog_tick_length"
    const val TICK_WIDTH = "analog_tick_width"
    const val TICK_DOT_SIZE = "analog_tick_dot_size"
    const val TICK_NUMBER_SIZE = "analog_tick_number_size"
    const val TICK_NUMBER_FONT = "analog_tick_number_font"
    const val DETAIL_TICK_STYLE = "analog_detail_tick_style"
    const val DETAIL_TICK_LENGTH = "analog_detail_tick_length"
    const val DETAIL_TICK_WIDTH = "analog_detail_tick_width"
    const val DETAIL_TICK_DOT_SIZE = "analog_detail_tick_dot_size"
    val ALL = setOf(
        ZoneHands.KEY, HOUR_COLOR, MINUTE_COLOR, SECOND_COLOR, HOUR_WIDTH, MINUTE_WIDTH,
        SECOND_WIDTH, HAND_CAP, SHOW_SECOND, SHOW_TICKS, SHOW_DETAIL_TICKS,
        TICK_COLOR, TICK_STYLE, TICK_LENGTH, TICK_WIDTH, TICK_DOT_SIZE,
        TICK_NUMBER_SIZE, TICK_NUMBER_FONT, DETAIL_TICK_STYLE,
        DETAIL_TICK_LENGTH, DETAIL_TICK_WIDTH, DETAIL_TICK_DOT_SIZE
    )
}

/** Resolve a color preference; "auto" keeps the Palette-derived color. */
internal fun resolveHandColor(pref: String, autoColor: Int): Int = when (pref) {
    "white" -> Color.WHITE
    "pink" -> Color.rgb(255, 105, 180)
    "red" -> Color.RED
    "orange" -> Color.rgb(255, 140, 0)
    "yellow" -> Color.YELLOW
    "green" -> Color.rgb(0, 200, 83)
    "cyan" -> Color.CYAN
    "blue" -> Color.rgb(41, 121, 255)
    "purple" -> Color.rgb(170, 0, 255)
    "black" -> Color.BLACK
    else -> autoColor
}

class AnalogPainter(context: Context, capacity: Capacity, observeConfig: Boolean = true) :
    Painter(context, capacity, observeConfig) {

    private lateinit var paint: Paint

    private var handColor = Color.WHITE
    private var handHighlightColor = Color.RED
    private var handShadowColor = Color.GRAY

    private var secondHandLength = 0f
    private var minuteHandLength = 0f
    private var hourHandLength = 0f

    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)

    // Cached customization, reloaded whenever a related preference changes.
    private var zoneHands = emptyList<ZoneHand>()
    private var stepSecond = false
    private var hourColorPref = "auto"
    private var minuteColorPref = "auto"
    private var secondColorPref = "auto"
    private var hourWidth = 5f
    private var minuteWidth = 3f
    private var secondWidth = 2f
    private var handCap = "round"
    private var showSecond = true
    private var showTicks = true
    private var showDetailTicks = false
    private var tickColorPref = "auto"
    private var tickStyle = "line"
    private var tickLength = 10f
    private var tickWidth = 2f
    private var tickDotSize = 4f
    private var tickNumberSize = 28f
    private var tickNumberFont = ElementFont.SANS
    private var detailTickStyle = "line"
    private var detailTickLength = 6f
    private var detailTickWidth = 1f
    private var detailTickDotSize = 2f

    private val tickNumberPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    /** Info elements (date, battery, countdown, ...) drawn above bg, below hands. */
    private val overlay = DigitalPainter(
        context, capacity, observeConfig,
        drawBackgroundEnabled = false, elementsOnly = true
    )

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key in AnalogPrefs.ALL || key == InteractiveRate.KEY) {
                loadPrefs()
                requestRedraw()
            }
        }

    /** Parse a free-form px text preference; invalid or out-of-range falls back. */
    private fun parsePx(key: String, default: Float, min: Float, max: Float): Float =
        preferences.getString(key, null)?.trim()?.toFloatOrNull()
            ?.takeIf { it in min..max } ?: default

    private fun loadPrefs() {
        zoneHands = ZoneHands.read(context).filter { it.enabled }
        stepSecond = preferences.getString(InteractiveRate.KEY, "balanced") == "eco"
        hourColorPref = preferences.getString(AnalogPrefs.HOUR_COLOR, "auto") ?: "auto"
        minuteColorPref = preferences.getString(AnalogPrefs.MINUTE_COLOR, "auto") ?: "auto"
        secondColorPref = preferences.getString(AnalogPrefs.SECOND_COLOR, "auto") ?: "auto"
        hourWidth = parsePx(AnalogPrefs.HOUR_WIDTH, 5f, 0.5f, 40f)
        minuteWidth = parsePx(AnalogPrefs.MINUTE_WIDTH, 3f, 0.5f, 40f)
        secondWidth = parsePx(AnalogPrefs.SECOND_WIDTH, 2f, 0.5f, 40f)
        handCap = preferences.getString(AnalogPrefs.HAND_CAP, "round") ?: "round"
        showSecond = preferences.getBoolean(AnalogPrefs.SHOW_SECOND, true)
        showTicks = preferences.getBoolean(AnalogPrefs.SHOW_TICKS, true)
        showDetailTicks = preferences.getBoolean(AnalogPrefs.SHOW_DETAIL_TICKS, false)
        tickColorPref = preferences.getString(AnalogPrefs.TICK_COLOR, "auto") ?: "auto"
        tickStyle = preferences.getString(AnalogPrefs.TICK_STYLE, "line") ?: "line"
        tickLength = parsePx(AnalogPrefs.TICK_LENGTH, 10f, 1f, 60f)
        tickWidth = parsePx(AnalogPrefs.TICK_WIDTH, 2f, 0.5f, 20f)
        tickDotSize = parsePx(AnalogPrefs.TICK_DOT_SIZE, 4f, 1f, 30f)
        tickNumberSize = parsePx(AnalogPrefs.TICK_NUMBER_SIZE, 28f, 8f, 80f)
        tickNumberFont = ElementFont.values()
            .find { it.name == preferences.getString(AnalogPrefs.TICK_NUMBER_FONT, "SANS") }
            ?: ElementFont.SANS
        detailTickStyle =
            preferences.getString(AnalogPrefs.DETAIL_TICK_STYLE, "line") ?: "line"
        detailTickLength = parsePx(AnalogPrefs.DETAIL_TICK_LENGTH, 6f, 1f, 60f)
        detailTickWidth = parsePx(AnalogPrefs.DETAIL_TICK_WIDTH, 1f, 0.5f, 20f)
        detailTickDotSize = parsePx(AnalogPrefs.DETAIL_TICK_DOT_SIZE, 2f, 1f, 30f)
    }

    /** Tick color; "auto" follows the resolved minute hand color. */
    private val tickColor: Int
        get() = resolveHandColor(tickColorPref, resolveHandColor(minuteColorPref, handColor))

    override fun onCreate() {
        super.onCreate()
        paint = Paint()
        loadPrefs()
        if (observeConfig) {
            preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
        }
        overlay.onCreate()
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        super.onSurfaceChanged(width, height)
        secondHandLength = (centerX * 0.875).toFloat()
        minuteHandLength = (centerX * 0.75).toFloat()
        hourHandLength = (centerX * 0.5).toFloat()
        overlay.onSurfaceChanged(width, height)
    }

    /** Tap target lookup for overlay info elements. */
    fun elementAt(px: Float, py: Float) = overlay.elementAt(px, py)

    override fun onDestroy() {
        preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        overlay.onDestroy()
        super.onDestroy()
    }

    override fun onDraw(canvas: Canvas, bounds: Rect) {
        drawBackground(canvas)

        // Info elements sit above the background but below ticks and hands.
        overlay.onDraw(canvas, bounds)

        drawTicks(canvas)
        drawZoneHands(canvas)

        val seconds: Float = calendar.get(Calendar.SECOND) +
            if (stepSecond) 0f else calendar.get(Calendar.MILLISECOND) / 1000f
        val secondsRotation = seconds * 6f
        val minutesRotation: Float = calendar.get(Calendar.MINUTE) * 6f
        val hourHandOffset: Float = calendar.get(Calendar.MINUTE) / 2f
        val hoursRotation: Float = calendar.get(Calendar.HOUR) * 30 + hourHandOffset

        canvas.save()

        canvas.rotate(hoursRotation, centerX, centerY)
        drawHand(canvas, hourHandLength, hourPaint, hourWidth)

        canvas.rotate(minutesRotation - hoursRotation, centerX, centerY)
        drawHand(canvas, minuteHandLength, minutePaint, minuteWidth)

        if (!isInAmbientMode && showSecond) {
            canvas.rotate(secondsRotation - minutesRotation, centerX, centerY)
            drawHand(canvas, secondHandLength, secondPaint, secondWidth)
        }

        canvas.restore()

        // Center dot last, above every hand.
        canvas.drawCircle(centerX, centerY, CENTER_GAP_AND_CIRCLE_RADIUS, centerPaint)
    }

    private fun drawZoneHands(canvas: Canvas) {
        if (zoneHands.isEmpty()) return
        val instant = calendar.timeInMillis
        // Most zones share the local minute angle. Stagger the tips and paint the
        // longest ones first so each color remains visible even when they align.
        zoneHands.forEachIndexed { index, hand ->
            val extension = 1f - index.toFloat() / zoneHands.size
            val minutes = hand.dialMinutes(instant)
            val color = resolveHandColor(hand.color, handColor)
            canvas.save()
            val hourAngle = minutes * 0.5f
            canvas.rotate(hourAngle, centerX, centerY)
            drawHand(canvas, hourHandLength + centerX * 0.18f * extension, handPaint(color, hourWidth), hourWidth)
            if (hand.showMinute) {
                canvas.rotate(minutes % 60 * 6f - hourAngle, centerX, centerY)
                drawHand(canvas, minuteHandLength + centerX * 0.11f * extension, handPaint(color, minuteWidth), minuteWidth)
            }
            canvas.restore()
        }
    }

    private fun drawTicks(canvas: Canvas) {
        if (showDetailTicks) {
            for (tickIndex in 0..59) {
                if (showTicks && tickIndex % 5 == 0) continue
                drawTick(
                    canvas, tickIndex, 60, detailTickStyle,
                    detailTickLength, detailTickWidth, detailTickDotSize
                )
            }
        }
        if (showTicks) {
            for (tickIndex in 0..11) {
                drawTick(
                    canvas, tickIndex, 12, tickStyle,
                    tickLength, tickWidth, tickDotSize
                )
            }
        }
    }

    private fun drawTick(
        canvas: Canvas, index: Int, divisions: Int, style: String,
        length: Float, width: Float, dotSize: Float
    ) {
        val tickRot = index * Math.PI * 2 / divisions
        val sin = sin(tickRot).toFloat()
        val cos = (-cos(tickRot)).toFloat()
        when (style) {
            "dot" -> {
                val radius = centerX - dotSize - 2f
                canvas.drawCircle(
                    centerX + sin * radius, centerY + cos * radius,
                    dotSize, tickFillPaint
                )
            }
            "number" -> {
                // Only hour ticks offer numbers; index 0 is 12 at the top.
                val radius = centerX - tickNumberSize * 0.7f
                val text = if (index == 0) "12" else index.toString()
                tickNumberPaint.apply {
                    color = tickColor
                    alpha = if (isInAmbientMode) 200 else 255
                    textSize = tickNumberSize
                    typeface = tickNumberFont.typeface
                    setShadowLayer(3f, 0f, 0f, handShadowColor)
                }
                val baseline = centerY + cos * radius -
                    (tickNumberPaint.descent() + tickNumberPaint.ascent()) / 2f
                canvas.drawText(text, centerX + sin * radius, baseline, tickNumberPaint)
            }
            else -> {
                val innerRadius = centerX - length
                canvas.drawLine(
                    centerX + sin * innerRadius, centerY + cos * innerRadius,
                    centerX + sin * centerX, centerY + cos * centerX,
                    tickLinePaint(width)
                )
            }
        }
    }

    /** Draw one hand pointing up; the canvas is already rotated to its angle. */
    private fun drawHand(canvas: Canvas, length: Float, handPaint: Paint, width: Float) {
        if (handCap == "pointed") {
            val halfBase = width * 1.5f
            val path = Path().apply {
                moveTo(centerX, centerY - length)
                lineTo(centerX - halfBase, centerY - CENTER_GAP_AND_CIRCLE_RADIUS)
                lineTo(centerX + halfBase, centerY - CENTER_GAP_AND_CIRCLE_RADIUS)
                close()
            }
            handPaint.style = Paint.Style.FILL
            canvas.drawPath(path, handPaint)
        } else {
            canvas.drawLine(
                centerX, centerY - CENTER_GAP_AND_CIRCLE_RADIUS,
                centerX, centerY - length, handPaint
            )
        }
    }

    override suspend fun onBackgroundImageLoaded() = withContext(Dispatchers.Default) {
        val img = bg ?: return@withContext
        Palette.from(img).generate().let { palette ->
            handColor = palette.getLightVibrantColor(Color.WHITE)
            handHighlightColor = palette.getVibrantColor(Color.RED)
            handShadowColor = palette.getDarkMutedColor(Color.GRAY)
        }
    }

    private fun handPaint(color: Int, width: Float): Paint = paint.apply {
        resetWithAntiAlias()
        this.color = color
        strokeWidth = width
        strokeCap = if (handCap == "square") Paint.Cap.SQUARE else Paint.Cap.ROUND
        style = Paint.Style.STROKE
        setShadowLayer(6f, 0f, 0f, handShadowColor)
    }

    private val hourPaint: Paint
        get() = handPaint(resolveHandColor(hourColorPref, handColor), hourWidth)

    private val minutePaint: Paint
        get() = handPaint(resolveHandColor(minuteColorPref, handColor), minuteWidth)

    private val secondPaint: Paint
        get() = handPaint(resolveHandColor(secondColorPref, handHighlightColor), secondWidth)

    private fun tickLinePaint(width: Float): Paint = paint.apply {
        resetWithAntiAlias()
        color = tickColor
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
        setShadowLayer(3f, 0f, 0f, handShadowColor)
    }

    private val tickFillPaint: Paint
        get() = paint.apply {
            resetWithAntiAlias()
            color = tickColor
            style = Paint.Style.FILL
            setShadowLayer(3f, 0f, 0f, handShadowColor)
        }

    /** Center dot uses the tick color. */
    private val centerPaint: Paint
        get() = paint.apply {
            resetWithAntiAlias()
            color = tickColor
            strokeWidth = 2f
            style = Paint.Style.STROKE
            setShadowLayer(3f, 0f, 0f, handShadowColor)
        }
}
