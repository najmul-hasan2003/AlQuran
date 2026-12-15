package com.example.alquran

import android.content.Intent
import android.os.Bundle
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.alquran.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    private val preferences by lazy {
        getSharedPreferences("QURAN_SETTINGS", MODE_PRIVATE)
    }

    companion object {
        const val KEY_THEME_MODE = "theme_mode"

        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_SYSTEM = "system"

        const val KEY_ARABIC_FONT_SIZE = "arabic_font_size"
        const val KEY_PRONUNCIATION_FONT_SIZE = "pronunciation_font_size"
        const val KEY_TRANSLATION_FONT_SIZE = "translation_font_size"
        const val KEY_TAFSIR_FONT_SIZE = "tafsir_font_size"

        const val KEY_SHOW_PRONUNCIATION = "show_pronunciation"
        const val KEY_SHOW_TRANSLATION = "show_translation"
        const val KEY_SHOW_TAFSIR = "show_tafsir"

        const val DEFAULT_ARABIC_FONT_SIZE = 30
        const val DEFAULT_PRONUNCIATION_FONT_SIZE = 16
        const val DEFAULT_TRANSLATION_FONT_SIZE = 16
        const val DEFAULT_TAFSIR_FONT_SIZE = 16
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBackButton()
        setupThemeSelection()
        setupReadingSettings()
        setupBackupRestore()
        setupPrivacyPolicy()
    }

    private fun setupBackButton() {
        binding.backButton.setOnClickListener {
            finish()
        }
    }

    private fun setupThemeSelection() {

        val savedTheme = preferences.getString(
            KEY_THEME_MODE,
            THEME_SYSTEM
        ) ?: THEME_SYSTEM

        when (savedTheme) {
            THEME_DARK -> binding.darkThemeRadio.isChecked = true
            THEME_LIGHT -> binding.lightThemeRadio.isChecked = true
            else -> binding.systemThemeRadio.isChecked = true
        }

        binding.themeRadioGroup.setOnCheckedChangeListener { _, checkedId ->

            val selectedTheme = when (checkedId) {
                binding.darkThemeRadio.id -> THEME_DARK
                binding.lightThemeRadio.id -> THEME_LIGHT
                binding.systemThemeRadio.id -> THEME_SYSTEM
                else -> return@setOnCheckedChangeListener
            }

            saveAndApplyTheme(selectedTheme)
        }
    }

    private fun saveAndApplyTheme(theme: String) {

        preferences.edit()
            .putString(KEY_THEME_MODE, theme)
            .apply()

        val nightMode = when (theme) {
            THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }

        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    private fun setupReadingSettings() {

        val arabicSize = preferences.getInt(
            KEY_ARABIC_FONT_SIZE,
            DEFAULT_ARABIC_FONT_SIZE
        ).coerceIn(24, 40)

        val pronunciationSize = preferences.getInt(
            KEY_PRONUNCIATION_FONT_SIZE,
            DEFAULT_PRONUNCIATION_FONT_SIZE
        ).coerceIn(12, 24)

        val translationSize = preferences.getInt(
            KEY_TRANSLATION_FONT_SIZE,
            DEFAULT_TRANSLATION_FONT_SIZE
        ).coerceIn(12, 24)

        val tafsirSize = preferences.getInt(
            KEY_TAFSIR_FONT_SIZE,
            DEFAULT_TAFSIR_FONT_SIZE
        ).coerceIn(12, 22)

        binding.arabicFontSizeSeekBar.progress = arabicSize - 24
        binding.pronunciationFontSizeSeekBar.progress = pronunciationSize - 12
        binding.translationFontSizeSeekBar.progress = translationSize - 12
        binding.tafsirFontSizeSeekBar.progress = tafsirSize - 12

        updateFontSizeLabels()

        binding.showPronunciationCheckBox.isChecked =
            preferences.getBoolean(KEY_SHOW_PRONUNCIATION, true)

        binding.showTranslationCheckBox.isChecked =
            preferences.getBoolean(KEY_SHOW_TRANSLATION, true)

        binding.showTafsirCheckBox.isChecked =
            preferences.getBoolean(KEY_SHOW_TAFSIR, true)

        setupFontSizeListener(
            binding.arabicFontSizeSeekBar,
            24,
            KEY_ARABIC_FONT_SIZE,
            binding.arabicFontSizeValue
        )

        setupFontSizeListener(
            binding.pronunciationFontSizeSeekBar,
            12,
            KEY_PRONUNCIATION_FONT_SIZE,
            binding.pronunciationFontSizeValue
        )

        setupFontSizeListener(
            binding.translationFontSizeSeekBar,
            12,
            KEY_TRANSLATION_FONT_SIZE,
            binding.translationFontSizeValue
        )

        setupFontSizeListener(
            binding.tafsirFontSizeSeekBar,
            12,
            KEY_TAFSIR_FONT_SIZE,
            binding.tafsirFontSizeValue
        )

        binding.showPronunciationCheckBox.setOnCheckedChangeListener { _, checked ->
            preferences.edit()
                .putBoolean(KEY_SHOW_PRONUNCIATION, checked)
                .apply()
        }

        binding.showTranslationCheckBox.setOnCheckedChangeListener { _, checked ->
            preferences.edit()
                .putBoolean(KEY_SHOW_TRANSLATION, checked)
                .apply()
        }

        binding.showTafsirCheckBox.setOnCheckedChangeListener { _, checked ->
            preferences.edit()
                .putBoolean(KEY_SHOW_TAFSIR, checked)
                .apply()
        }
    }

    private fun setupFontSizeListener(
        seekBar: SeekBar,
        minimumSize: Int,
        preferenceKey: String,
        valueText: android.widget.TextView
    ) {

        seekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    val fontSize = minimumSize + progress

                    valueText.text = fontSize.toString()

                    if (fromUser) {
                        preferences.edit()
                            .putInt(preferenceKey, fontSize)
                            .apply()
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) = Unit

                override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
            }
        )
    }

    private fun updateFontSizeLabels() {

        binding.arabicFontSizeValue.text =
            (binding.arabicFontSizeSeekBar.progress + 24).toString()

        binding.pronunciationFontSizeValue.text =
            (binding.pronunciationFontSizeSeekBar.progress + 12).toString()

        binding.translationFontSizeValue.text =
            (binding.translationFontSizeSeekBar.progress + 12).toString()

        binding.tafsirFontSizeValue.text =
            (binding.tafsirFontSizeSeekBar.progress + 12).toString()
    }

    private fun setupBackupRestore() {
        binding.backupRestoreButton.setOnClickListener {
            startActivity(
                Intent(this, BackupRestoreActivity::class.java)
            )
        }
    }

    private fun setupPrivacyPolicy() {
        binding.privacyPolicyButton.setOnClickListener {
            startActivity(
                Intent(this, PrivacyPolicyActivity::class.java)
            )
        }
    }
}