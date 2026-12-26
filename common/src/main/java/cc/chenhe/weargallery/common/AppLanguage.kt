package cc.chenhe.weargallery.common

import android.app.AlertDialog
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object AppLanguage {
    private const val SERVICE_LOCALE = "service_locale"

    // Native names stay readable even when the current language is unfamiliar.
    private val names = mapOf(
        "en" to "English", "zh-TW" to "繁體中文", "zh-CN" to "简体中文",
        "ja" to "日本語", "ko" to "한국어", "th" to "ไทย", "vi" to "Tiếng Việt",
        "id" to "Bahasa Indonesia", "uk" to "Українська", "de" to "Deutsch",
        "fr" to "Français", "es" to "Español", "it" to "Italiano",
        "pt" to "Português", "nl" to "Nederlands", "ru" to "Русский"
    )

    private fun currentTag() = AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()

    // Before Android 13 AppCompat only localizes activity contexts. The watch face
    // can start in a fresh process before any activity restores AppCompat's locales.
    @Suppress("DEPRECATION")
    fun displayLocale(context: Context): Locale {
        if (Build.VERSION.SDK_INT < 33) {
            val prefs = context.getSharedPreferences(SERVICE_LOCALE, Context.MODE_PRIVATE)
            prefs.getString(SERVICE_LOCALE, null)?.let { return Locale.forLanguageTag(it) }
        }
        return context.resources.configuration.locale ?: Locale.getDefault()
    }

    fun summary(context: Context): String =
        names[currentTag()] ?: context.getString(R.string.lib_system_language)

    fun show(context: Context) {
        val tags = listOf("") + names.keys
        val labels = listOf(context.getString(R.string.lib_system_language)) + names.values
        val current = tags.indexOf(currentTag().orEmpty())
        AlertDialog.Builder(context)
            .setTitle(R.string.lib_language)
            .setSingleChoiceItems(labels.toTypedArray(), current) { dialog, index ->
                dialog.dismiss()
                if (index != current) {
                    val tag = tags[index]
                    if (Build.VERSION.SDK_INT < 33) {
                        context.getSharedPreferences(SERVICE_LOCALE, Context.MODE_PRIVATE)
                            .edit().putString(SERVICE_LOCALE, tag.ifEmpty { null }).apply()
                    }
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                }
            }.show()
    }
}
