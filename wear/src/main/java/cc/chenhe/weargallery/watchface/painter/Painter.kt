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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.*
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.annotation.CallSuper
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.preference.PreferenceManager
import cc.chenhe.weargallery.R
import cc.chenhe.weargallery.common.util.ControlledRunner
import cc.chenhe.weargallery.uilts.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.max
import java.util.*

private const val TAG = "Painter"

/**
 * Abstract class to draw watch face.
 *
 * This class maintains a [Bitmap] internally indicates the background with [bg] variable. It will update automatically
 * if necessary.
 *
 * @param observeConfig Whether to subscribe to configuration changes and update the watch face. Only read the
 * configuration once for initialization if `false`.
 */
abstract class Painter(
    protected val context: Context,
    private val capacity: Capacity,
    protected val observeConfig: Boolean
) {

    interface Capacity {
        fun isInAmbientMode(): Boolean

        fun getCalendar(): Calendar

        fun is24Hour(): Boolean

        fun displayImageInDim(): Boolean

        fun invalidate() {}
    }

    protected var width: Int = 0
        private set
    protected var height: Int = 0
        private set
    protected var centerX: Float = 0f
        private set
    protected var centerY: Float = 0f
        private set

    protected val isInAmbientMode get() = capacity.isInAmbientMode()
    protected val calendar: Calendar get() = capacity.getCalendar()
    protected val is24Hour: Boolean get() = capacity.is24Hour()
    protected val displayImageInDim: Boolean get() = capacity.displayImageInDim()

    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)
    private val backgroundPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    protected var bg: Bitmap? = null
        private set

    /**
     * False for overlay painters that never draw the background (AnalogPainter's
     * element overlay): they must not load a second copy of the background,
     * animated or otherwise.
     */
    protected open val drawsBackground: Boolean get() = true

    /** Animated background (GIF/APNG/animated WebP), API 28+ only; null for static images. */
    private var animatedBg: AnimatedImageDrawable? = null
    private var loadedWidth = 0
    private var loadedHeight = 0
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * AnimatedImageDrawable drives its frames through the drawable callback:
     * invalidate requests a redraw, schedule posts the next frame runnable.
     */
    private val animatedCallback = object : Drawable.Callback {
        override fun invalidateDrawable(who: Drawable) = capacity.invalidate()

        override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {
            mainHandler.postAtTime(what, who, `when`)
        }

        override fun unscheduleDrawable(who: Drawable, what: Runnable) {
            mainHandler.removeCallbacks(what, who)
        }
    }

    private val controller = ControlledRunner<Unit>()
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_WATCH_FACE_BACKGROUND_CHANGED -> {
                    Timber.tag(TAG).d("Background picture changed, reload.")
                    ProcessLifecycleOwner.get().lifecycleScope.launch {
                        controller.cancelPreviousThenRun { loadBackgroundImage(width, height) }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------
    // Lifecycle functions
    // ------------------------------------------------------------------------------------

    @CallSuper
    open fun onCreate() {
        val filter = IntentFilter().apply {
            addAction(ACTION_WATCH_FACE_BACKGROUND_CHANGED)
        }
        if (observeConfig) {
            LocalBroadcastManager.getInstance(context).registerReceiver(receiver, filter)
        }
    }

    @CallSuper
    open fun onDestroy() {
        stopAnimatedBackground()
        LocalBroadcastManager.getInstance(context).unregisterReceiver(receiver)
    }

    @CallSuper
    open fun onSurfaceChanged(width: Int, height: Int) {
        this.width = width
        this.height = height
        centerX = width / 2f
        centerY = height / 2f
        if (drawsBackground &&
            ((bg == null && animatedBg == null) || loadedWidth != width || loadedHeight != height)
        ) {
            ProcessLifecycleOwner.get().lifecycleScope.launch {
                controller.cancelPreviousThenRun { loadBackgroundImage(width, height) }
            }
        }
    }

    /**
     * Ambient updates once a minute, so freeze the animation on the current
     * frame instead of letting it run (and burn power) unseen; resume in
     * interactive mode. Subclasses overriding this must call super.
     */
    @CallSuper
    open fun onAmbientModeChanged(inAmbientMode: Boolean) {
        val drawable = animatedBg ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val freezeInAmbient = preferences.getBoolean("watchface_animated_aod_freeze", true)
        if (inAmbientMode && freezeInAmbient) drawable.stop() else drawable.start()
    }

    /** Stop and detach the animated background, if any. Main thread only. */
    private fun stopAnimatedBackground() {
        val drawable = animatedBg ?: return
        animatedBg = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) drawable.stop()
        drawable.callback = null
        mainHandler.removeCallbacksAndMessages(drawable)
    }

    abstract fun onDraw(canvas: Canvas, bounds: Rect)

    // ------------------------------------------------------------------------------------
    // Functions
    // ------------------------------------------------------------------------------------

    /**
     * Called at the end of [loadBackgroundImage] function, no matter what the result is.
     */
    open suspend fun onBackgroundImageLoaded() {}

    /**
     * Load background picture to [bg] variable. `null` if encounters any error.
     */
    protected suspend fun loadBackgroundImage(width: Int, height: Int) =
        withContext(Dispatchers.Default) {
            if (width <= 0 || height <= 0 || !drawsBackground) return@withContext
            Timber.tag(TAG).d("Loading background picture.")
            val file = File(getWatchFaceResFolder(context), WATCH_FACE_BACKGROUND)
            if (!file.isFile) {
                Timber.tag(TAG).w("Background picture file not exist, use default picture.")
                val img = (ContextCompat.getDrawable(
                    context,
                    R.drawable.preview
                ) as BitmapDrawable).bitmap
                bg = Bitmap.createScaledBitmap(img, width, height, true)
                loadedWidth = width
                loadedHeight = height
                onBackgroundImageLoaded()
                withContext(Dispatchers.Main) {
                    stopAnimatedBackground()
                    capacity.invalidate()
                }
                return@withContext
            }
            // Animated background (GIF/APNG/animated WebP) via ImageDecoder.
            // Static images, pre-API-28 devices and decode failures fall
            // through to the original BitmapFactory path below unchanged.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isAnimatedImage(file)) {
                val drawable = try {
                    decodeAnimatedBackground(file, width, height)
                } catch (e: Exception) {
                    Timber.tag(TAG).w(e, "Animated background decode failed, use static frame")
                    null
                }
                if (drawable != null) {
                    bg = null
                    loadedWidth = width
                    loadedHeight = height
                    Timber.tag(TAG).d("Loaded animated background ${drawable.intrinsicWidth}x${drawable.intrinsicHeight}")
                    onBackgroundImageLoaded()
                    withContext(Dispatchers.Main) {
                        stopAnimatedBackground()
                        animatedBg = drawable
                        drawable.callback = animatedCallback
                        drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                        if (!isInAmbientMode ||
                            !preferences.getBoolean("watchface_animated_aod_freeze", true)
                        ) drawable.start()
                        capacity.invalidate()
                    }
                    return@withContext
                }
            }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            options.apply {
                inJustDecodeBounds = false
                inSampleSize = calculateInSample(options, width, height)
            }
            if (options.outMimeType == "image/gif" &&
                Build.VERSION.SDK_INT < Build.VERSION_CODES.P
            ) {
                // Pre-API-28 has no ImageDecoder: only the first frame shows.
                Timber.tag(TAG).w("Gif on pre-API-28 device, first frame only")
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, R.string.wf_not_support_gif, Toast.LENGTH_SHORT).show()
                }
            }

            var img = BitmapFactory.decodeFile(file.absolutePath, options) ?: return@withContext
            val rotate = getExifRotateAngle(file.absolutePath)
            if (rotate != 0) {
                // Let's rotate it first to avoid affect the width and height judgment.
                val matrix =
                    Matrix().apply { setRotate(rotate.toFloat(), img.width / 2f, img.height / 2f) }
                img = Bitmap.createBitmap(img, 0, 0, img.width, img.height, matrix, false)
            }
            Timber.tag(TAG).d("Loaded image ${img.width}x${img.height}; exifRotation=$rotate")

            // crop & rotate
            if (img.width != width || img.height != height) {
                val deviceRatio = width / height.toFloat()
                val imgRatio = img.width / img.height.toFloat()

                val scale: Float
                val regionWidth: Int
                val regionHeight: Int
                if (imgRatio >= deviceRatio) {
                    scale = height / img.height.toFloat()
                    regionWidth = (img.height * deviceRatio).toInt()
                    regionHeight = img.height
                } else {
                    scale = width / img.width.toFloat()
                    regionWidth = img.width
                    regionHeight = (img.width / deviceRatio).toInt()
                }
                Timber.tag(TAG).d("scale=$scale; subregion=${regionWidth}x${regionHeight}")

                val matrix = Matrix().apply { postScale(scale, scale) }
                img = Bitmap.createBitmap(
                    img,
                    ((img.width - regionWidth) / 2f).toInt(),
                    ((img.height - regionHeight) / 2f).toInt(),
                    regionWidth,
                    regionHeight,
                    matrix,
                    true
                )
            }
            bg = img
            loadedWidth = width
            loadedHeight = height
            Timber.tag(TAG).d("Load background picture finish. ${img.width}x${img.height}")
            onBackgroundImageLoaded()
            withContext(Dispatchers.Main) {
                stopAnimatedBackground()
                capacity.invalidate()
            }
        }

    protected fun drawBackground(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        if (isInAmbientMode && !displayImageInDim) return
        val brightness = if (isInAmbientMode) {
            preferences.getString("watchface_aod_brightness", "30")?.toIntOrNull() ?: 30
        } else 100
        val alpha = brightness.coerceIn(10, 100) * 255 / 100
        val drawable = animatedBg
        if (drawable != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            drawable.alpha = alpha
            // Center-crop: scale to cover the surface, overflow is clipped.
            val iw = drawable.intrinsicWidth.coerceAtLeast(1)
            val ih = drawable.intrinsicHeight.coerceAtLeast(1)
            val scale = max(width / iw.toFloat(), height / ih.toFloat())
            val dw = ceil(iw * scale).toInt()
            val dh = ceil(ih * scale).toInt()
            val left = (width - dw) / 2
            val top = (height - dh) / 2
            drawable.setBounds(left, top, left + dw, top + dh)
            drawable.draw(canvas)
            return
        }
        val image = bg ?: return
        backgroundPaint.alpha = alpha
        // Draw the cached image into the current surface, including after an ambient resize.
        canvas.drawBitmap(image, null, Rect(0, 0, width, height), backgroundPaint)
    }

    /**
     * Decode an animated image scaled to cover [width]x[height].
     * Returns null when the platform decoder yields a static drawable
     * (e.g. APNG on older Android versions), so the caller falls back
     * to the static BitmapFactory path.
     */
    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeAnimatedBackground(
        file: File,
        width: Int,
        height: Int
    ): AnimatedImageDrawable? {
        val source = ImageDecoder.createSource(file)
        val drawable = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
            // Animated frames must stay in software memory to be drawable.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = max(
                width / info.size.width.toFloat(),
                height / info.size.height.toFloat()
            )
            if (scale < 1f) {
                decoder.setTargetSize(
                    ceil(info.size.width * scale).toInt().coerceAtLeast(1),
                    ceil(info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }
        return drawable as? AnimatedImageDrawable
    }

    /**
     * Sniff the file header (the background file has no extension):
     * GIF87a/GIF89a, PNG with an acTL chunk before IDAT (APNG),
     * RIFF/WEBP with an ANIM chunk (animated WebP).
     */
    private fun isAnimatedImage(file: File): Boolean {
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(12)
                val read = readFully(input, header)
                if (read < 6) return false
                when {
                    header.startsWithAscii("GIF87a") || header.startsWithAscii("GIF89a") -> true
                    read >= 8 && header.isPngSignature() -> pngHasAcTl(input)
                    read >= 12 && header.startsWithAscii("RIFF") &&
                        header.copyOfRange(8, 12).startsWithAscii("WEBP") ->
                        webpHasAnim(input)
                    else -> false
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "Animated background sniff failed")
            false
        }
    }

    /** After the 8-byte PNG signature (4 more bytes already consumed), walk chunks. */
    private fun pngHasAcTl(input: FileInputStream): Boolean {
        // Header read consumed signature + first chunk length; rewind by
        // restarting chunk walk from a known offset is not possible on a
        // stream, so this is only called with the stream positioned after
        // byte 12: chunk type of the first chunk (IHDR) follows.
        var first = true
        while (true) {
            val type = ByteArray(4)
            if (readFully(input, type) < 4) return false
            if (type.startsWithAscii("acTL")) return true
            if (type.startsWithAscii("IDAT") || type.startsWithAscii("IEND")) return false
            // Skip chunk data + CRC. Length precedes type; for the first
            // chunk it was part of the 12-byte header, for later chunks it
            // is read at the end of the previous iteration below.
            val length = if (first) 13L else pendingChunkLength
            first = false
            if (!skipFully(input, length + 4)) return false
            val lengthBytes = ByteArray(4)
            if (readFully(input, lengthBytes) < 4) return false
            pendingChunkLength = lengthBytes.toLongBE()
        }
    }

    private var pendingChunkLength: Long = 0

    /** After RIFF+size+WEBP (12 bytes consumed), walk WebP chunks. */
    private fun webpHasAnim(input: FileInputStream): Boolean {
        while (true) {
            val type = ByteArray(4)
            if (readFully(input, type) < 4) return false
            if (type.startsWithAscii("ANIM")) return true
            val lengthBytes = ByteArray(4)
            if (readFully(input, lengthBytes) < 4) return false
            var length = lengthBytes.toLongLE()
            if (length % 2L == 1L) length++ // chunks are even-aligned
            if (!skipFully(input, length)) return false
        }
    }

    private fun readFully(input: FileInputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val n = input.read(buffer, offset, buffer.size - offset)
            if (n < 0) break
            offset += n
        }
        return offset
    }

    private fun skipFully(input: FileInputStream, bytes: Long): Boolean {
        var remaining = bytes
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped <= 0) {
                if (input.read() < 0) return false
                remaining--
            } else {
                remaining -= skipped
            }
        }
        return true
    }

    private fun ByteArray.startsWithAscii(text: String): Boolean {
        if (size < text.length) return false
        for (i in text.indices) if (this[i] != text[i].code.toByte()) return false
        return true
    }

    private fun ByteArray.isPngSignature(): Boolean {
        val signature = byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10)
        return copyOfRange(0, 8).contentEquals(signature)
    }

    private fun ByteArray.toLongBE(): Long =
        ((this[0].toLong() and 0xFF) shl 24) or ((this[1].toLong() and 0xFF) shl 16) or
            ((this[2].toLong() and 0xFF) shl 8) or (this[3].toLong() and 0xFF)

    private fun ByteArray.toLongLE(): Long =
        (this[0].toLong() and 0xFF) or ((this[1].toLong() and 0xFF) shl 8) or
            ((this[2].toLong() and 0xFF) shl 16) or ((this[3].toLong() and 0xFF) shl 24)

    protected fun requestRedraw() = capacity.invalidate()

    private fun calculateInSample(
        options: BitmapFactory.Options,
        targetWidth: Int,
        targetHeight: Int
    ): Int {
        val rawWidth = options.outWidth
        val rawHeight = options.outHeight
        var inSample = 1
        if (rawWidth > targetWidth || rawHeight > targetHeight) {
            val halfWidth = rawWidth / 2
            val halfHeight = rawHeight / 2
            while (halfWidth / inSample >= targetWidth && halfHeight / inSample >= targetHeight) {
                inSample *= 2
            }
        }
        Timber.tag(TAG)
            .d("raw=${rawWidth}x${rawHeight}; target=${targetWidth}x${targetHeight}; inSample=$inSample")
        return inSample
    }

    private fun getExifRotateAngle(fileName: String): Int {
        var angle = 0
        try {
            val exif = ExifInterface(fileName)
            when (exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> angle = 90
                ExifInterface.ORIENTATION_ROTATE_180 -> angle = 180
                ExifInterface.ORIENTATION_ROTATE_270 -> angle = 270
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return angle
    }

    protected fun Paint.resetWithAntiAlias() {
        reset()
        isAntiAlias = true
    }
}