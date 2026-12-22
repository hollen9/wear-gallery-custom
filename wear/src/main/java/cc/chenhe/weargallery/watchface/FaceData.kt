package cc.chenhe.weargallery.watchface

import android.app.PendingIntent
import android.content.Context
import android.os.BatteryManager
import android.support.wearable.complications.ComplicationData
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/** Latest data delivered by Wear OS in this process. The system controls update cadence. */
object FaceData {
    private val complications = ConcurrentHashMap<Int, ComplicationData>()

    fun update(id: Int, data: ComplicationData) {
        // Drop stale values when the provider is removed or permission is revoked.
        if (data.type == ComplicationData.TYPE_EMPTY ||
            data.type == ComplicationData.TYPE_NOT_CONFIGURED ||
            data.type == ComplicationData.TYPE_NO_PERMISSION
        ) {
            complications.remove(id)
        } else {
            complications[id] = data
        }
    }

    fun tapAction(slotId: Int?): PendingIntent? =
        slotId?.let { complications[it]?.tapAction }

    fun text(context: Context, element: FaceElement, calendar: Calendar): String {
        if (element.kind == ElementKind.BATTERY) {
            val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            return if (level in 0..100) "$level%" else "—%"
        }
        val data = element.slotId?.let(complications::get) ?: return "—"
        val timestamp = calendar.timeInMillis
        if (!data.isActive(timestamp)) return "—"
        // getText can reference resources of a provider that has since been removed.
        return runCatching {
            val body = when (data.type) {
                ComplicationData.TYPE_SHORT_TEXT ->
                    data.shortText?.getText(context, timestamp)?.toString()
                ComplicationData.TYPE_LONG_TEXT ->
                    data.longText?.getText(context, timestamp)?.toString()
                ComplicationData.TYPE_RANGED_VALUE ->
                    data.shortText?.getText(context, timestamp)?.toString()
                        ?: data.value.toInt().toString()
                else -> null
            }
            val title = when (data.type) {
                ComplicationData.TYPE_SHORT_TEXT, ComplicationData.TYPE_RANGED_VALUE ->
                    data.shortTitle?.getText(context, timestamp)?.toString()
                ComplicationData.TYPE_LONG_TEXT ->
                    data.longTitle?.getText(context, timestamp)?.toString()
                else -> null
            }
            listOfNotNull(title?.takeIf { it.isNotBlank() }, body?.takeIf { it.isNotBlank() })
                .joinToString(" ")
                .ifBlank { null }
        }.getOrNull() ?: "—"
    }
}
