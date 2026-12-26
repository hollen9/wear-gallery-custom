package cc.chenhe.weargallery.watchface

/** Select the timer interval without changing any element's rendering. */
internal object InteractiveRate {
    fun interval(smoothSeconds: Boolean, kinds: List<ElementKind>): Int {
        if (smoothSeconds) return 50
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
