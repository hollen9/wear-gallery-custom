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

import cc.chenhe.weargallery.uilts.*
import cc.chenhe.weargallery.watchface.ITimeHolder
import java.util.Calendar

/** The cache is cleared at each frame so all elements share the same time. */
internal class TagParser(private val timeHolder: ITimeHolder) {
    private val tags = listOf(
        TIME_TAG_LINE, TIME_TAG_HOUR, TIME_TAG_MIN, TIME_TAG_COLON,
        TIME_TAG_YEAR, TIME_TAG_MONTH, TIME_TAG_DAY, TIME_TAG_SLASH
    )
    private val pattern = Regex(tags.joinToString("|") { Regex.escape(it) })
    private val values = mutableMapOf<String, String>()

    fun parseString(str: String?): String? = str?.let { text ->
        pattern.replace(text) { match -> values.getOrPut(match.value) { valueFor(match.value) } }
    }

    fun onFrameStart() = values.clear()

    private fun valueFor(tag: String): String {
        val calendar = timeHolder.calendar()
        return when (tag) {
            TIME_TAG_HOUR -> timeHolder.getLeadingZero(timeHolder.getHourAuto(timeHolder.is24HourFormat()))
            TIME_TAG_MIN -> timeHolder.getLeadingZero(calendar.get(Calendar.MINUTE))
            TIME_TAG_YEAR -> calendar.get(Calendar.YEAR).toString()
            TIME_TAG_MONTH -> timeHolder.getLeadingZero(calendar.get(Calendar.MONTH) + 1)
            TIME_TAG_DAY -> timeHolder.getLeadingZero(calendar.get(Calendar.DAY_OF_MONTH))
            TIME_TAG_LINE -> "\n"
            TIME_TAG_COLON -> ":"
            TIME_TAG_SLASH -> "/"
            else -> tag
        }
    }
}
