package cc.chenhe.weargallery.watchface.painter

import cc.chenhe.weargallery.watchface.ITimeHolder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class TagParserTest {
    private val calendar = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 22, 14, 5, 0)
    }
    private val holder = object : ITimeHolder {
        override fun calendar() = this@TagParserTest.calendar
        override fun is24HourFormat() = true
    }

    @Test fun legacyFormatAndUnicodeText() {
        val parser = TagParser(holder)
        assertEquals("14:05\n2026/12/22", parser.parseString("{h}{colon}{m}{nl}{y}{slash}{mo}{slash}{d}"))
        assertEquals("今天 14 點 🌙 {未知} {h中}", parser.parseString("今天 {h} 點 🌙 {未知} {h中}"))
    }

    @Test fun updatesEachFrame() {
        val parser = TagParser(holder)
        assertEquals("05", parser.parseString("{m}"))
        calendar.set(Calendar.MINUTE, 6)
        parser.onFrameStart()
        assertEquals("06", parser.parseString("{m}"))
    }
}
