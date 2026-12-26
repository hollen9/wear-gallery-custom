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

package cc.chenhe.weargallery.watchface

import android.content.Context
import android.content.SharedPreferences
import android.support.wearable.complications.ComplicationData
import android.support.wearable.complications.SystemProviders
import androidx.preference.PreferenceManager
import android.graphics.Canvas
import android.graphics.Rect
import android.view.SurfaceHolder
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.map
import cc.chenhe.lib.watchfacehelper.BaseWatchFaceService
import cc.chenhe.weargallery.R
import cc.chenhe.weargallery.common.util.xlogAppenderFlushSafely
import cc.chenhe.weargallery.uilts.fetchWatchFaceDimImage
import cc.chenhe.weargallery.uilts.fetchWatchFaceStyle
import cc.chenhe.weargallery.watchface.painter.AnalogPainter
import cc.chenhe.weargallery.watchface.painter.DigitalPainter
import cc.chenhe.weargallery.watchface.painter.Painter
import timber.log.Timber
import java.util.*

private const val TAG = "WatchFaceSer"

class WatchFaceService : BaseWatchFaceService() {

    private val context: Context = this
    private lateinit var analogStyle: String
    private lateinit var digitalStyle: String
    private lateinit var type: LiveData<StyleMode>
    private lateinit var showImageInDim: LiveData<Boolean>

    override fun onCreate() {
        super.onCreate()
        analogStyle = getString(R.string.wf_preference_type_entry_value_analog)
        digitalStyle = getString(R.string.wf_preference_type_entry_value_digital)
        type = fetchWatchFaceStyle(context, true).map { original ->
            when (original) {
                analogStyle -> StyleMode.Analog
                digitalStyle -> StyleMode.Digital
                else -> {
                    Timber.tag(TAG).w("Unknown watch face style type <$original>, use analog mode.")
                    StyleMode.Analog
                }
            }
        }
        showImageInDim = fetchWatchFaceDimImage(context, true)
    }

    override fun onCreateEngine(): Engine {
        return MyEngine()
    }

    private inner class MyEngine : BaseWatchFaceService.BaseEngine() {

        private val showImageInDimObserver = Observer<Boolean> {
            if (isInAmbientMode)
                invalidate()
        }
        private val styleObserver = StyleObserver()
        private val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == FaceElements.KEY) updateComplications()
            if (key == "analog_show_second" && painter is AnalogPainter) {
                updateInteractiveRate(analog = true)
                invalidate()
            }
            if (key == FaceElements.KEY && painter != null) {
                updateInteractiveRate(analog = painter is AnalogPainter)
            }
            if (key == InteractiveRate.KEY && painter != null) {
                updateInteractiveRate(analog = painter is AnalogPainter)
                invalidate()
            }
            if (key == FaceElements.KEY || key == "watchface_aod_brightness") invalidate()
        }

        private var activeSlots: Set<Int> = emptySet()

        private fun updateComplications() {
            // Info elements render in both digital and analog modes.
            val ids = FaceElements.read(context).orEmpty().mapNotNull { it.slotId }.toSet()
            if (ids != activeSlots) {
                activeSlots = ids
                setActiveComplications(*ids.toIntArray())
            }
        }

        override fun onTapCommand(tapType: Int, x: Int, y: Int, eventTime: Long) {
            super.onTapCommand(tapType, x, y, eventTime)
            if (tapType != TAP_TYPE_TAP) return
            val element = (painter as? DigitalPainter)?.elementAt(x.toFloat(), y.toFloat())
                ?: (painter as? AnalogPainter)?.elementAt(x.toFloat(), y.toFloat()) ?: return
            runCatching { FaceData.tapAction(element.slotId)?.send() }
        }

        override fun onComplicationDataUpdate(watchFaceComplicationId: Int, data: ComplicationData) {
            super.onComplicationDataUpdate(watchFaceComplicationId, data)
            FaceData.update(watchFaceComplicationId, data)
            invalidate()
        }
        private var painter: Painter? = null

        private var holder: SurfaceHolder? = null
        private var width = 0
        private var height = 0

        private fun updateInteractiveRate(analog: Boolean) {
            // Keep smooth seconds when enabled. Countdown and provider data
            // retain one-second polling. The remaining element kinds and
            // legacy time tags change at minute boundaries or less often.
            // Animated backgrounds independently request redraws.
            val smoothSeconds = analog && preferences.getBoolean("analog_show_second", true)
            val kinds = FaceElements.read(context).orEmpty().map { it.kind }
            val mode = preferences.getString(InteractiveRate.KEY, "balanced") ?: "balanced"
            setInteractiveUpdateRateMS(InteractiveRate.interval(smoothSeconds, kinds, mode))
        }

        private val cap = object : Painter.Capacity {
            override fun isInAmbientMode(): Boolean = isInAmbientMode

            override fun getCalendar(): Calendar = calendar

            override fun is24Hour(): Boolean = !is12h

            override fun displayImageInDim(): Boolean = showImageInDim.value ?: true

            override fun invalidate() = this@MyEngine.invalidate()
        }

        private inner class StyleObserver : Observer<StyleMode> {
            override fun onChanged(style: StyleMode) {
                when (style) {
                    StyleMode.Analog -> {
                        if (painter != null && painter is AnalogPainter) {
                            return
                        }
                        painter?.onDestroy()
                        painter = createPainter { AnalogPainter(this@WatchFaceService, cap) }
                        updateInteractiveRate(analog = true)
                    }
                    StyleMode.Digital -> {
                        if (painter != null && painter is DigitalPainter) {
                            return
                        }
                        painter?.onDestroy()
                        painter = createPainter { DigitalPainter(this@WatchFaceService, cap) }
                        updateInteractiveRate(analog = false)
                    }
                }
                updateComplications()
                invalidate()
            }
        }

        /**
         * Create a painter and invoke all necessary lifecycle method.
         *
         * @param creator Function to create a painter.
         */
        private inline fun createPainter(creator: (() -> Painter)): Painter? {
            return holder?.let {
                creator().also {
                    it.onCreate()
                    dispatchOnSurfaceChanged(it)
                }
            }
        }

        override fun onCreate(holder: SurfaceHolder) {
            super.onCreate(holder)
            setInteractiveUpdateRateMS(50)
            this.holder = holder
            preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
            setDefaultSystemComplicationProvider(102, SystemProviders.STEP_COUNT, ComplicationData.TYPE_SHORT_TEXT)
            showImageInDim.observeForever(showImageInDimObserver)
            type.observeForever(styleObserver)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            updateDeviceAttr(holder, width, height)
            if (painter == null) type.value?.let { styleObserver.onChanged(it) }
            invalidate()
        }

        /**
         * Update device attribute fields and notify the current painter if necessary.
         */
        private fun updateDeviceAttr(holder: SurfaceHolder, width: Int, height: Int) {
            if (holder != this.holder || width != this.width || height != this.height) {
                this.holder = holder
                this.width = width
                this.height = height
                dispatchOnSurfaceChanged(painter)
            }
        }

        /**
         * Notify the painter of OnSurfaceChanged event if the current surface is valid.
         */
        private fun dispatchOnSurfaceChanged(painter: Painter?) {
            holder?.let {
                if (this.width != 0 && this.height != 0) {
                    painter?.onSurfaceChanged(width, height)
                }
            }
        }

        override fun onAmbientModeChanged(inAmbientMode: Boolean) {
            super.onAmbientModeChanged(inAmbientMode)
            painter?.onAmbientModeChanged(inAmbientMode)
            invalidate()
        }

        override fun onDraw(canvas: Canvas, bounds: Rect) {
            super.onDraw(canvas, bounds)
            painter?.onDraw(canvas, bounds)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            this.holder = null
            this.width = 0
            this.height = 0
        }

        override fun onDestroy() {
            preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
            if (::type.isInitialized) {
                type.removeObserver(styleObserver)
            }
            if (::showImageInDim.isInitialized) {
                showImageInDim.removeObserver(showImageInDimObserver)
            }
            super.onDestroy()
            painter?.onDestroy()
        }
    }

    private enum class StyleMode {
        Analog, Digital
    }

    override fun onDestroy() {
        super.onDestroy()
        xlogAppenderFlushSafely()
    }
}
