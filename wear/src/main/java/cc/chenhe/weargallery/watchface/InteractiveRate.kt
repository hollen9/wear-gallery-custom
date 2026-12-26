package cc.chenhe.weargallery.watchface

/** Select the timer interval without changing any element's rendering. */
internal object InteractiveRate {
    const val KEY = "watchface_power_mode"

    fun interval(smoothSeconds: Boolean, kinds: List<ElementKind>, mode: String = "balanced"): Int {
        if (smoothSeconds) return when (mode) {
            "eco" -> 1000
            "performance" -> 17
            else -> 50
        }
        val needsSeconds = kinds.any {
            when (it) {
                ElementKind.TIME, ElementKind.HOUR, ElementKind.MINUTE, ElementKind.AM_PM,
                ElementKind.DATE, ElementKind.DAY, ElementKind.MONTH, ElementKind.YEAR,
                ElementKind.WEEKDAY, ElementKind.MONTH_DAY, ElementKind.TEXT -> false
                else -> true
            }
        }
        return if (needsSeconds) 1000 else 60_000
    }
}
