package cc.chenhe.weargallery.watchface

import org.junit.Assert.assertEquals
import org.junit.Test

class InteractiveRateTest {
    @Test fun smoothHandKeepsItsRate() {
        assertEquals(50, InteractiveRate.interval(true, emptyList()))
        assertEquals(50, InteractiveRate.interval(true, listOf(ElementKind.COUNTDOWN)))
    }

    @Test fun powerModesOnlyChangeAnalogSecondsRate() {
        assertEquals(1000, InteractiveRate.interval(true, emptyList(), "eco"))
        assertEquals(50, InteractiveRate.interval(true, emptyList(), "balanced"))
        assertEquals(17, InteractiveRate.interval(true, emptyList(), "performance"))
        assertEquals(50, InteractiveRate.interval(true, emptyList(), "unknown"))
        for (mode in listOf("eco", "balanced", "performance")) {
            assertEquals(60_000, InteractiveRate.interval(false, listOf(ElementKind.TIME), mode))
            assertEquals(1000, InteractiveRate.interval(false, listOf(ElementKind.COUNTDOWN), mode))
            assertEquals(1000, InteractiveRate.interval(false, listOf(ElementKind.TIME_SECONDS), mode))
        }
    }

    @Test fun minuteOnlyLayoutsUseMinuteUpdates() {
        assertEquals(60_000, InteractiveRate.interval(false, emptyList()))
        assertEquals(60_000, InteractiveRate.interval(false, listOf(
            ElementKind.TIME, ElementKind.DATE, ElementKind.TEXT, ElementKind.MONTH_DAY
        )))
    }

    @Test fun dynamicElementsKeepSecondUpdates() {
        for (kind in listOf(ElementKind.TIME_SECONDS, ElementKind.COUNTDOWN, ElementKind.BATTERY,
            ElementKind.ALARM, ElementKind.HEART_RATE, ElementKind.WEATHER,
            ElementKind.STEPS, ElementKind.COMPLICATION)) {
            assertEquals(kind.name, 1000, InteractiveRate.interval(false, listOf(kind)))
        }
    }
}
