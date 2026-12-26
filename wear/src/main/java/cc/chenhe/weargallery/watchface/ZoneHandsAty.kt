package cc.chenhe.weargallery.watchface

import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import cc.chenhe.weargallery.R
import cc.chenhe.weargallery.watchface.painter.resolveHandColor
import me.chenhe.wearvision.dialog.AlertDialog as WearDialog
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

class ZoneHandsAty : AppCompatActivity() {
    private lateinit var content: LinearLayout
    private lateinit var scroll: ScrollView
    private var hands = listOf<ZoneHand>()
    private val palette by lazy { resources.getStringArray(R.array.wf_analog_color_values).drop(1) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hands = ZoneHands.read(this)
        val padding = (24 * resources.displayMetrics.density).roundToInt()
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding * 2, padding, padding * 2)
        }
        scroll = ScrollView(this).apply { addView(content) }
        setContentView(scroll)
        showList()
    }

    private fun heading(label: CharSequence) {
        content.addView(TextView(this).apply {
            text = label
            textSize = 16f
            gravity = Gravity.CENTER
        })
    }

    private fun button(label: CharSequence, click: () -> Unit) {
        content.addView(Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { click() }
        }, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun showList() {
        content.removeAllViews()
        heading(getString(R.string.wf_zones))
        button(getString(R.string.wf_add_zone)) { chooseZone(null) }
        hands.forEachIndexed { index, hand ->
            val clock = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = hand.zone }
            val time = clock.format(java.util.Date())
            val status = if (hand.enabled) time else getString(R.string.wf_hand_off)
            button(swatch(hand.color, "${city(hand.zoneId)}  $status")) { edit(index) }
        }
        button(getString(R.string.wf_elements_done)) { finish() }
        scroll.scrollTo(0, 0)
    }

    private fun edit(index: Int) {
        val hand = hands[index]
        content.removeAllViews()
        heading(city(hand.zoneId))
        fun toggle(label: Int, checked: Boolean, change: (ZoneHand, Boolean) -> ZoneHand) {
            content.addView(CheckBox(this).apply {
                setText(label)
                isChecked = checked
                setOnClickListener { update(index, change(hands[index], isChecked)) }
            })
        }
        toggle(R.string.wf_zone_enabled, hand.enabled) { old, value -> old.copy(enabled = value) }
        toggle(R.string.wf_zone_minute, hand.showMinute) { old, value -> old.copy(showMinute = value) }
        button(getString(R.string.wf_change_zone)) { chooseZone(index) }
        button(swatch(hand.color, getString(R.string.wf_zone_color))) {
            val names = resources.getStringArray(R.array.wf_analog_color_entries).drop(1)
            val colors = palette.mapIndexed { i, key -> swatch(key, names[i]) }
            choose(R.string.wf_zone_color, colors, palette.indexOf(hand.color)) { choice ->
                update(index, hands[index].copy(color = palette[choice]))
                edit(index)
            }
        }
        button(getString(R.string.wf_remove_zone)) {
            WearDialog(this).apply {
                message = getString(R.string.wf_remove_zone_confirm, city(hand.zoneId))
                setPositiveButtonIcon(R.drawable.ic_dialog_confirm) { dialog, _ ->
                    hands = hands.filterIndexed { i, _ -> i != index }
                    ZoneHands.write(this@ZoneHandsAty, hands)
                    dialog.dismiss()
                    showList()
                }
                setNegativeButtonIcon(R.drawable.ic_dialog_close) { dialog, _ -> dialog.dismiss() }
            }.show()
        }
        button(getString(R.string.wf_elements_done)) { showList() }
        scroll.scrollTo(0, 0)
    }

    private fun update(index: Int, hand: ZoneHand) {
        hands = hands.toMutableList().apply { set(index, hand) }
        ZoneHands.write(this, hands)
    }

    private fun swatch(color: String, label: String) = SpannableString("●  $label").apply {
        setSpan(ForegroundColorSpan(resolveHandColor(color, Color.WHITE)), 0, 1, 0)
    }

    private val zoneNames by lazy {
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            android.icu.text.TimeZoneNames.getInstance(resources.configuration.locales[0])
        } else null
    }

    private fun city(id: String): String {
        if (id == "UTC") return id
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            zoneNames?.getExemplarLocationName(id)?.let { return it }
        }
        return id.substringAfter('/').replace('_', ' ')
    }

    private fun chooseZone(index: Int?) {
        val used = hands.map { it.zoneId }.toSet()
        val candidates = ZoneHands.available.filter { id ->
            id !in used && ('/' in id || id == "UTC")
        }
        val regions = candidates.groupBy { it.substringBefore('/') }
        val shortcuts = listOf("Asia/Taipei", "Asia/Tokyo", "America/New_York", "Europe/London", "UTC")
            .filter { it in candidates }
        val groups = regions.keys.filter { it != "UTC" }.sorted()
        val regionNames = resources.getStringArray(R.array.wf_zone_region_ids)
            .zip(resources.getStringArray(R.array.wf_zone_regions)).toMap()
        val labels = shortcuts.map { city(it) } + groups.map { "${regionNames[it] ?: it} ›" }
        choose(R.string.wf_change_zone, labels) { choice ->
            if (choice < shortcuts.size) {
                setZone(index, shortcuts[choice])
            } else {
                val group = groups[choice - shortcuts.size]
                val ids = regions.getValue(group).sorted()
                val instant = System.currentTimeMillis()
                val cities = ids.map { id ->
                    val offset = TimeZone.getTimeZone(id).getOffset(instant) / 60_000
                    val sign = if (offset < 0) "−" else "+"
                    "${city(id)}\nUTC$sign${Countdown.clockText(kotlin.math.abs(offset))}"
                }
                choose(R.string.wf_change_zone, cities) { selected -> setZone(index, ids[selected]) }
            }
        }
    }

    private fun setZone(index: Int?, id: String) {
        if (index == null) {
            val firstColors = listOf("cyan", "orange", "pink", "green", "purple", "yellow")
            val color = (firstColors + palette).firstOrNull { key -> hands.none { it.color == key } }
                ?: palette[hands.size % palette.size]
            hands = hands + ZoneHand(id, color)
            ZoneHands.write(this, hands)
            edit(hands.lastIndex)
        } else {
            update(index, hands[index].copy(zoneId = id))
            edit(index)
        }
    }

    private fun choose(title: Int, options: List<CharSequence>, selected: Int = -1, action: (Int) -> Unit) {
        WearDialog(this).apply {
            setTitle(title)
            setSingleChoiceItems(options.toTypedArray(), selected) { dialog, item ->
                dialog.dismiss()
                action(item)
            }
        }.show()
    }
}
