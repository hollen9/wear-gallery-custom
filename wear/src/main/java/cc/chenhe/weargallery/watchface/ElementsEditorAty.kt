package cc.chenhe.weargallery.watchface

import android.content.ComponentName
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.support.wearable.complications.ComplicationData
import android.support.wearable.complications.ComplicationHelperActivity
import android.text.InputType
import android.text.format.DateFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceManager
import cc.chenhe.weargallery.R
import cc.chenhe.weargallery.watchface.painter.DigitalPainter
import cc.chenhe.weargallery.watchface.painter.Painter
import me.chenhe.wearvision.dialog.AlertDialog as WearDialog
import java.util.Calendar
import kotlin.math.roundToInt

class ElementsEditorAty : AppCompatActivity() {
    private var elements = listOf<FaceElement>()
    private var selectedId: String? = null
    private val selected get() = elements.firstOrNull { it.id == selectedId }
    private lateinit var preview: Preview
    private lateinit var selection: Button
    private lateinit var controls: LinearLayout
    private lateinit var showSeconds: CheckBox
    private lateinit var countdownControls: LinearLayout
    private lateinit var dailySwitch: CheckBox
    private lateinit var startButton: Button
    private lateinit var endButton: Button
    private lateinit var countdownHelp: TextView
    private lateinit var sourceButton: Button
    private lateinit var textButton: Button
    private lateinit var ambientButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Preview the legacy layout in memory; only persist once the user changes something.
        elements = FaceElements.read(this) ?: FaceElements.fromLegacy(this)
        selectedId = savedInstanceState?.getString("selected") ?: elements.firstOrNull()?.id
        val content = column().apply { setPadding(dp(24), dp(28), dp(24), dp(32)) }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        setContentView(scroll)
        content.addView(TextView(this).apply {
            setText(R.string.wf_elements_editor)
            textSize = 16f
            gravity = Gravity.CENTER
        })
        val size = minOf(resources.displayMetrics.widthPixels - dp(48), dp(168)).coerceAtLeast(dp(80))
        preview = Preview(this).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply { gravity = Gravity.CENTER }
        }
        content.addView(preview)
        content.addView(TextView(this).apply {
            setText(R.string.wf_elements_drag_hint)
            textSize = 11f
            gravity = Gravity.CENTER
        })
        content.addView(CheckBox(this).apply {
            setText(R.string.wf_preview_aod)
            setOnCheckedChangeListener { _, checked -> preview.ambient = checked; preview.invalidate() }
        })
        content.addView(button(R.string.wf_element_add) { addElement() })
        selection = button(R.string.wf_element_select) { chooseElement() }.also(content::addView)
        controls = column().also(content::addView)
        controls.addView(button(R.string.wf_element_position) { editPosition() })
        controls.addView(button(R.string.wf_element_delete) { confirmDelete() })
        showSeconds = CheckBox(this).apply {
            setText(R.string.wf_clock_seconds)
            setOnClickListener {
                changeSelected { it.copy(kind = if (isChecked) ElementKind.TIME_SECONDS else ElementKind.TIME) }
            }
        }.also(controls::addView)
        controls.addView(button(R.string.wf_element_size) { editSize() })
        controls.addView(button(R.string.wf_element_color) { editColor() })
        controls.addView(button(R.string.wf_element_font) { editFont() })
        textButton = button(R.string.wf_element_edit_text) { editText() }.also(controls::addView)
        countdownControls = column().also(controls::addView)
        dailySwitch = CheckBox(this).apply {
            setText(R.string.wf_daily)
            setOnClickListener {
                changeSelected { it.copy(dailyReset = isChecked) }
            }
        }.also(countdownControls::addView)
        startButton = button(R.string.wf_start_time) { pickTime(true) }.also(countdownControls::addView)
        endButton = button(R.string.wf_end_time) { pickTime(false) }.also(countdownControls::addView)
        countdownHelp = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 12f
        }.also(countdownControls::addView)
        sourceButton = button(R.string.wf_element_source) { chooseSource() }.also(controls::addView)
        ambientButton = button(R.string.wf_element_hide_aod) {
            changeSelected { it.copy(showInAmbient = !it.showInAmbient) }
        }.also(controls::addView)
        content.addView(button(R.string.wf_elements_legacy) {
            AlertDialog.Builder(this).setMessage(R.string.wf_elements_legacy_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok) { _, _ -> FaceElements.write(this, null); finish() }.show()
        })
        content.addView(button(R.string.wf_elements_done) { finish() })
        updateControls()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("selected", selectedId)
        super.onSaveInstanceState(outState)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun button(label: Int, action: () -> Unit) = Button(this).apply {
        setText(label); isAllCaps = false; setOnClickListener { action() }
    }

    private fun save() {
        FaceElements.write(this, elements)
        updateControls()
        preview.invalidate()
    }

    private fun changeSelected(persist: Boolean = true, change: (FaceElement) -> FaceElement) {
        elements = elements.map { if (it.id == selectedId) change(it) else it }
        if (persist) save() else preview.invalidate()
    }

    private fun select(id: String?) {
        selectedId = id
        updateControls()
        preview.invalidate()
    }

    private fun updateControls() {
        val element = selected
        selection.isEnabled = elements.isNotEmpty()
        selection.text = element?.let { getString(R.string.wf_element_selected, getString(it.kind.label)) }
            ?: getString(R.string.wf_element_select)
        controls.visibility = if (element == null) View.GONE else View.VISIBLE
        showSeconds.visibility = if (element?.kind == ElementKind.TIME ||
            element?.kind == ElementKind.TIME_SECONDS) View.VISIBLE else View.GONE
        showSeconds.isChecked = element?.kind == ElementKind.TIME_SECONDS
        textButton.visibility = if (element?.kind == ElementKind.TEXT) View.VISIBLE else View.GONE
        countdownControls.visibility = if (element?.kind == ElementKind.COUNTDOWN) View.VISIBLE else View.GONE
        if (element?.kind == ElementKind.COUNTDOWN) {
            dailySwitch.isChecked = element.dailyReset
            startButton.visibility = if (element.dailyReset) View.VISIBLE else View.GONE
            startButton.text = getString(R.string.wf_start_time, Countdown.clockText(element.dailyStart))
            val end = Countdown.parseTime(element.text) ?: 18 * 60
            endButton.text = getString(R.string.wf_end_time, Countdown.clockText(end))
            countdownHelp.setText(if (element.dailyReset) R.string.wf_daily_help else R.string.wf_target_help)
        }
        sourceButton.visibility = if (element?.slotId != null) View.VISIBLE else View.GONE
        ambientButton.setText(if (element?.showInAmbient == true) R.string.wf_element_hide_aod else R.string.wf_element_show_aod)
    }

    private fun addElement() {
        if (elements.size >= 12) {
            Toast.makeText(this, R.string.wf_element_limit, Toast.LENGTH_SHORT).show()
            return
        }
        val kinds = ElementKind.values()
        choiceDialog(R.string.wf_element_add, kinds.map { getString(it.label) }.toTypedArray(), -1) { index ->
                val kind = kinds[index]
                val element = FaceElement(kind = kind, y = (0.35f + elements.size * 0.09f).coerceAtMost(0.8f),
                    size = when (kind) {
                        ElementKind.TIME -> 0.16f
                        ElementKind.TIME_SECONDS -> 0.12f
                        else -> 0.08f
                    },
                    text = when (kind) {
                        ElementKind.TEXT -> getString(R.string.wf_element_text)
                        ElementKind.COUNTDOWN -> "00:00"
                        else -> ""
                    },
                    dailyReset = kind == ElementKind.COUNTDOWN,
                    slotId = kind.complicationId?.let {
                        (elements.mapNotNull { e -> e.slotId }.maxOrNull() ?: 103) + 1
                    })
                elements = elements + element
                selectedId = element.id
                save()
                if (element.slotId != null) chooseSource()
        }
    }

    private fun chooseElement() {
        val labels = elements.mapIndexed { index, element ->
            val snippet = element.text.take(12)
            "${index + 1}. ${getString(element.kind.label)}" + if (snippet.isBlank()) "" else " · $snippet"
        }.toTypedArray()
        choiceDialog(R.string.wf_element_select, labels, elements.indexOfFirst { it.id == selectedId }) { index ->
            select(elements[index].id)
        }
    }

    private fun editSize() {
        val element = selected ?: return
        val content = column()
        addSlider(content, R.string.wf_element_size, (element.size * 100).roundToInt(), 2, 50) {
            changeSelected(persist = false) { old -> old.copy(size = it / 100f) }
        }
        sliderDialog(R.string.wf_element_size, content)
    }

    private fun editPosition() {
        val element = selected ?: return
        val content = column()
        addSlider(content, R.string.wf_element_x, (element.x * 100).roundToInt(), 0, 100) {
            changeSelected(persist = false) { old -> old.copy(x = it / 100f) }
        }
        addSlider(content, R.string.wf_element_y, (element.y * 100).roundToInt(), 0, 100) {
            changeSelected(persist = false) { old -> old.copy(y = it / 100f) }
        }
        sliderDialog(R.string.wf_element_position, content, allowDelete = true)
    }

    private fun confirmDelete() {
        val target = selected ?: return
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.wf_element_delete_confirm, getString(target.kind.label)))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                elements = elements.filterNot { it.id == target.id }
                selectedId = elements.lastOrNull()?.id
                save()
            }.show()
    }

    private fun sliderDialog(title: Int, content: LinearLayout, allowDelete: Boolean = false) {
        content.setPadding(dp(16), 0, dp(16), 0)
        WearDialog(this).apply {
            setTitle(title)
            setView(content)
            if (allowDelete) {
                setNegativeButtonIcon(R.drawable.ic_local_image_delete) { dialog, _ ->
                    dialog.dismiss()
                    confirmDelete()
                }
            }
            setPositiveButtonIcon(R.drawable.ic_dialog_confirm) { dialog, _ -> dialog.dismiss() }
        }.show()
    }

    private fun addSlider(content: LinearLayout, title: Int, value: Int, min: Int, max: Int, update: (Int) -> Unit) {
        val label = TextView(this).apply { text = "${getString(title)}  $value%" }
        content.addView(label)
        content.addView(SeekBar(this).apply {
            this.max = max - min
            progress = value - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    label.text = "${getString(title)}  ${progress + min}%"
                    if (fromUser) update(progress + min)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar) {}
                override fun onStopTrackingTouch(seekBar: SeekBar) { save() }
            })
        })
    }

    private fun editFont() {
        val fonts = ElementFont.values()
        choiceDialog(R.string.wf_element_font, fonts.map { getString(it.label) }.toTypedArray(), selected?.font?.ordinal ?: 0) { index ->
            changeSelected { it.copy(font = fonts[index]) }
        }
    }

    private fun editColor() {
        val palette = arrayOf("#FFFFFF", "#000000", "#FF5252", "#FFB74D", "#FFEB3B", "#69F0AE", "#4DD0E1", "#82B1FF", "#EA80FC")
        val labels = palette.map { hex -> android.text.SpannableString("●  $hex").apply {
            setSpan(android.text.style.ForegroundColorSpan(Color.parseColor(hex)), 0, 1, 0)
        } } + getString(R.string.wf_element_hex)
        choiceDialog(R.string.wf_element_color, labels.toTypedArray(), -1) { index ->
            if (index == palette.size) editHex() else changeSelected { it.copy(color = Color.parseColor(palette[index])) }
        }
    }

    private fun choiceDialog(title: Int, labels: Array<out CharSequence>, checked: Int, action: (Int) -> Unit) {
        WearDialog(this).apply {
            setTitle(title)
            setSingleChoiceItems(labels, checked) { dialog, index ->
                dialog.dismiss()
                action(index)
            }
        }.show()
    }

    private fun editHex() {
        val element = selected ?: return
        val input = EditText(this).apply { setSingleLine(); setText(String.format("#%06X", element.color and 0xFFFFFF)) }
        val dialog = AlertDialog.Builder(this).setTitle(R.string.wf_element_hex).setView(input)
            .setNegativeButton(android.R.string.cancel, null).setPositiveButton(android.R.string.ok, null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val hex = input.text.toString().trim().removePrefix("#")
                val color = if (hex.length == 6) runCatching { Color.parseColor("#$hex") }.getOrNull() else null
                if (color == null) input.error = getString(R.string.wf_preference_color_error)
                else { changeSelected { it.copy(color = color) }; dialog.dismiss() }
            }
        }
        dialog.show()
    }

    private fun pickTime(start: Boolean) {
        val element = selected ?: return
        val value = if (start) element.dailyStart else Countdown.parseTime(element.text) ?: 18 * 60
        fun wheel(limit: Int, initial: Int) = NumberPicker(this).apply {
            minValue = 0
            maxValue = limit
            setFormatter { number -> number.toString().padStart(2, '0') }
            this.value = initial
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }
        val hours = wheel(23, value / 60)
        val minutes = wheel(59, value % 60)
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(hours)
            addView(TextView(context).apply { text = ":" })
            addView(minutes)
        }
        WearDialog(this).apply {
            setTitle(if (start) R.string.wf_start_label else R.string.wf_end_label)
            setView(row)
            setPositiveButtonIcon(R.drawable.ic_dialog_confirm) { dialog, _ ->
                val result = hours.value * 60 + minutes.value
                changeSelected {
                    if (start) it.copy(dailyStart = result) else it.copy(text = Countdown.clockText(result))
                }
                dialog.dismiss()
            }
        }.show()
    }

    private fun editText() {
        val element = selected ?: return
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setText(element.text)
        }
        AlertDialog.Builder(this).setTitle(R.string.wf_element_edit_text).setView(input)
            .setMessage(R.string.wf_element_text_hint)
            .setNegativeButton(android.R.string.cancel, null).setPositiveButton(android.R.string.ok) { _, _ ->
                changeSelected { it.copy(text = input.text.toString().take(200)) }
            }.show()
    }

    private fun chooseSource() {
        val id = selected?.slotId ?: return
        val intent = ComplicationHelperActivity.createProviderChooserHelperIntent(this,
            ComponentName(this, WatchFaceService::class.java), id,
            ComplicationData.TYPE_SHORT_TEXT, ComplicationData.TYPE_LONG_TEXT, ComplicationData.TYPE_RANGED_VALUE)
        runCatching { startActivity(intent) }.onFailure {
            Toast.makeText(this, R.string.wf_element_source_unavailable, Toast.LENGTH_LONG).show()
        }
    }

    private inner class Preview(context: Context) : View(context) {
        var ambient = false
        private val bounds = Rect()
        private val circle = Path()
        private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = dp(1).toFloat() }
        private val calendar = Calendar.getInstance()
        private var painter: DigitalPainter? = null
        private var dragging = false
        private var offsetX = 0f
        private var offsetY = 0f
        private val capacity = object : Painter.Capacity {
            override fun isInAmbientMode() = ambient
            override fun getCalendar() = calendar
            override fun is24Hour() = DateFormat.is24HourFormat(context)
            override fun displayImageInDim() = PreferenceManager.getDefaultSharedPreferences(context).getBoolean("preference_watchface_dim", true)
            override fun invalidate() = this@Preview.invalidate()
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            painter = DigitalPainter(context, capacity, false).also {
                it.previewAmbientGhosts = true
                it.onCreate()
            }
            if (width > 0 && height > 0) painter?.onSurfaceChanged(width, height)
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            bounds.set(0, 0, w, h)
            circle.reset()
            circle.addCircle(w / 2f, h / 2f, minOf(w, h) / 2f, Path.Direction.CW)
            painter?.onSurfaceChanged(w, h)
        }

        override fun onDraw(canvas: Canvas) {
            canvas.save()
            canvas.clipPath(circle)
            calendar.timeInMillis = System.currentTimeMillis()
            painter?.let {
                it.elements = elements
                it.onDraw(canvas, bounds)
                it.elementBounds[selectedId]?.let { rect -> canvas.drawRoundRect(rect, dp(2).toFloat(), dp(2).toFloat(), outline) }
            }
            canvas.restore()
            postInvalidateDelayed(1000)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (width == 0 || height == 0) return false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val hit = elements.lastOrNull { element ->
                        painter?.elementBounds?.get(element.id)?.let { rect ->
                            RectF(rect).apply { inset(-dp(8).toFloat(), -dp(8).toFloat()) }.contains(event.x, event.y)
                        } == true
                    } ?: return false
                    select(hit.id)
                    offsetX = hit.x - event.x / width
                    offsetY = hit.y - event.y / height
                    dragging = true
                    parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_MOVE -> if (dragging) {
                    elements = elements.map { if (it.id == selectedId) it.copy(
                        x = (event.x / width + offsetX).coerceIn(0f, 1f),
                        y = (event.y / height + offsetY).coerceIn(0f, 1f)) else it }
                    invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                    dragging = false
                    parent.requestDisallowInterceptTouchEvent(false)
                    save()
                    performClick()
                }
            }
            return true
        }

        override fun performClick(): Boolean { super.performClick(); return true }
        override fun onDetachedFromWindow() { painter?.onDestroy(); painter = null; super.onDetachedFromWindow() }
    }
}
