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

package cc.chenhe.weargallery.watchface

import android.app.Activity
import android.content.Context
import cc.chenhe.weargallery.common.AppLanguage
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.view.View
import androidx.activity.result.contract.ActivityResultContract
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.navigation.fragment.findNavController
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import cc.chenhe.weargallery.R
import cc.chenhe.weargallery.uilts.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.chenhe.wearvision.dialog.AlertDialog
import me.chenhe.wearvision.preference.PreferenceFragmentCompat
import org.koin.android.ext.android.get
import org.koin.androidx.viewmodel.ext.android.viewModel
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

private const val TAG = "WfPreference"

private const val URI_APP_AW = "market://details?id=com.cotwf.watchfaceplatform.wearos"
private const val URI_APP_TW = "market://details?id=com.cotwf.watchfaceplatform.ticwear"

class PreferenceFr : PreferenceFragmentCompat() {

    private lateinit var analogStyle: String
    private lateinit var digitalStyle: String

    private val model by viewModel<PreferenceViewModel>()

    private lateinit var elementsPreference: Preference
    private var analogPreferences: List<Preference> = emptyList()
    private var digitalVisible = false
    private lateinit var positionPreference: Preference
    private lateinit var textPreference: Preference
    private lateinit var textColorPreference: Preference
    private lateinit var dimPreference: SwitchPreferenceCompat
    private var dimFlag = false

    private val selectBgImageLauncher =
        registerForActivityResult(object : ActivityResultContract<Unit, Uri?>() {
            override fun createIntent(context: Context, input: Unit): Intent {
                return Intent(Intent.ACTION_PICK).apply {
                    setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
                }
            }

            override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
                return if (resultCode == Activity.RESULT_OK) intent?.data else null
            }
        }) { uri ->
            if (uri != null) {
                ProcessLifecycleOwner.get().lifecycleScope.launch {
                    copyBackground(uri)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        analogStyle = getString(R.string.wf_preference_type_entry_value_analog)
        digitalStyle = getString(R.string.wf_preference_type_entry_value_digital)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preference_wf_main, rootKey)
        findPreference<Preference>("app_language")?.apply {
            summary = AppLanguage.summary(requireContext())
            setOnPreferenceClickListener {
                AppLanguage.show(requireContext())
                true
            }
        }

        dimPreference = requireNotNull(findPreference("preference_watchface_dim"))
        elementsPreference = requireNotNull(findPreference("watchface_elements_editor"))
        positionPreference = requireNotNull(findPreference("preference_watchface_text_position"))
        textPreference = requireNotNull(findPreference("preference_watchface_text"))
        textColorPreference = requireNotNull(findPreference("preference_watchface_text_color"))
        analogPreferences = listOf(
            "analog_zone_hands", "analog_hour_color", "analog_minute_color", "analog_second_color",
            "analog_hour_width", "analog_minute_width", "analog_second_width",
            "analog_hand_cap", "analog_show_second", "analog_show_ticks",
            "analog_tick_color", "analog_tick_style", "analog_tick_length",
            "analog_tick_width", "analog_tick_dot_size", "analog_tick_number_size",
            "analog_tick_number_font", "analog_show_detail_ticks",
            "analog_detail_tick_style", "analog_detail_tick_length",
            "analog_detail_tick_width", "analog_detail_tick_dot_size"
        ).mapNotNull { findPreference<Preference>(it) }

        // Free-form px fields: numeric keyboard, summary shows value + px.
        listOf(
            "analog_hour_width", "analog_minute_width", "analog_second_width",
            "analog_tick_length", "analog_tick_width", "analog_tick_dot_size",
            "analog_tick_number_size", "analog_detail_tick_length",
            "analog_detail_tick_width", "analog_detail_tick_dot_size"
        ).mapNotNull { findPreference<EditTextPreference>(it) }.forEach { pref ->
            pref.setOnBindEditTextListener { editText ->
                editText.inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
                editText.setSelectAllOnFocus(true)
            }
            pref.summaryProvider =
                Preference.SummaryProvider<EditTextPreference> { "${it.text.orEmpty()} px" }
        }

        dimPreference.setOnPreferenceChangeListener { _, newValue ->
            if (newValue == false || dimFlag)
                return@setOnPreferenceChangeListener true
            AlertDialog(requireContext()).apply {
                setTitle(R.string.tip)
                setMessage(R.string.wf_dim_dialog)
                setPositiveButtonIcon(R.drawable.ic_dialog_confirm) { dialog, _ ->
                    dimFlag = true
                    dimPreference.isChecked = true
                    dialog.dismiss()
                }
            }.show()
            false
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        model.styleType.observe(viewLifecycleOwner) { style ->
            when (style) {
                digitalStyle -> setDigitalPreferencesVisible(true)
                analogStyle -> setDigitalPreferencesVisible(false)
                else -> setDigitalPreferencesVisible(false)
            }
        }
    }

    private fun setDigitalPreferencesVisible(visible: Boolean) {
        digitalVisible = visible
        // Elements editor is available in both modes; analog hand options only in analog.
        elementsPreference.isVisible = true
        analogPreferences.forEach { it.isVisible = !visible }
        val legacyVisible = visible && FaceElements.read(requireContext()) == null
        positionPreference.isVisible = legacyVisible
        textPreference.isVisible = legacyVisible
        textColorPreference.isVisible = legacyVisible
    }

    override fun onResume() {
        super.onResume()
        setDigitalPreferencesVisible(digitalVisible)
    }

    override fun onPreferenceTreeClick(preference: Preference?): Boolean {
        when (preference?.key) {
            "analog_zone_hands" -> {
                startActivity(Intent(requireContext(), ZoneHandsAty::class.java))
            }
            "watchface_elements_editor" -> {
                startActivity(Intent(requireContext(), ElementsEditorAty::class.java))
            }
            "preference_watchface_image" -> {
                selectBgImageLauncher.launch(Unit)
            }
            "preference_watchface_text_position" -> {
                findNavController().navigate(PreferenceFrDirections.actionPreferenceFrToTimeTextStyleFr())
            }
            "preference_watchface_text" -> {
                findNavController().navigate(PreferenceFrDirections.actionPreferenceFrToTimeTextFr())
            }
            "preference_watchface_text_color" -> {
                findNavController().navigate(PreferenceFrDirections.actionPreferenceFrToTimeTextColorFr())
            }
            "preference_cot" -> {
                val uri = Uri.parse(if (isTicwear()) URI_APP_TW else URI_APP_AW)
                startIntent(Intent(Intent.ACTION_VIEW, uri)) {
                    toast(R.string.wf_preference_intent_err)
                }
            }
            else -> return super.onPreferenceTreeClick(preference)
        }
        return true
    }

    @Suppress("BlockingMethodInNonBlockingContext") // IO Dispatcher
    private suspend fun copyBackground(uri: Uri) = withContext(Dispatchers.IO) {
        Timber.tag(TAG).d("Copying background image, uri=%s", uri)
        val folder = getWatchFaceResFolder(requireContext())
        val targetFile = File(folder, WATCH_FACE_BACKGROUND)
        val tmpFile = File(folder, "$WATCH_FACE_BACKGROUND.tmp")
        try {
            val ins = requireContext().contentResolver.openInputStream(uri)
                ?: throw java.io.IOException("Cannot open $uri")
            ins.use { input ->
                FileOutputStream(tmpFile).use { fos -> input.copyTo(fos) }
            }
            if (tmpFile.length() == 0L) throw java.io.IOException("Empty image")
            if (targetFile.isFile) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Copy background image failed")
            tmpFile.delete()
            withContext(Dispatchers.Main) {
                android.widget.Toast.makeText(
                    requireContext(), R.string.wf_background_copy_failed,
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            return@withContext
        }
        LocalBroadcastManager.getInstance(get())
            .sendBroadcast(Intent(ACTION_WATCH_FACE_BACKGROUND_CHANGED))
        Timber.tag(TAG).d("Copy background image complete.")
    }

    private fun testIntent(intent: Intent): Boolean {
        return context?.let { intent.resolveActivity(it.packageManager) != null } ?: false
    }

    private inline fun startIntent(intent: Intent, err: () -> Unit) {
        try {
            if (testIntent(intent)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } else {
                err()
            }
        } catch (e: Exception) {
            err()
        }
    }

}
