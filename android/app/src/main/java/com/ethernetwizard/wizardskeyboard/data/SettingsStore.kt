package com.ethernetwizard.wizardskeyboard.data

import android.content.Context
import android.content.SharedPreferences
import com.ethernetwizard.wizardskeyboard.model.KeyboardMode
import com.ethernetwizard.wizardskeyboard.model.WizardsSettings

/**
 * Persists only whitelisted appearance, layout, accessibility, and motion settings.
 * Never persists typed text, input history, inferred words, or clipboard data.
 */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateIfNeeded()
    }

    private fun migrateIfNeeded() {
        val currentVersion = prefs.getInt(KEY_SCHEMA_VERSION, 1)
        if (currentVersion < SCHEMA_VERSION) {
            // Upgrade from early dev builds so 5-row motion-preview layout & Pixel bottom lift apply automatically
            prefs.edit()
                .putBoolean(KEY_DENSE_PORTRAIT, true)
                .putFloat(KEY_BOTTOM_CHIN, 28.0f)
                .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
                .apply()
        }
    }

    fun load(): WizardsSettings = WizardsSettings(
        defaultMode = KeyboardMode.fromString(prefs.getString(KEY_DEFAULT_MODE, KeyboardMode.WIZARD.name)),
        densePortraitWizard = prefs.getBoolean(KEY_DENSE_PORTRAIT, true),
        customAccentHex = prefs.getString("custom_accent_hex", "")?.takeIf { it.matches(Regex("#[0-9A-Fa-f]{6}")) } ?: "",
        themeId = (prefs.getString(KEY_THEME_ID, "ethernetwizard") ?: "ethernetwizard").let { if (it !in setOf("ethernetwizard", "overclock", "ghost", "classic_terminal")) "ethernetwizard" else it },
        heightScalePortrait = prefs.getFloat(KEY_HEIGHT_PORTRAIT, 1.0f).coerceIn(0.8f, 1.35f),
        heightScaleLandscape = prefs.getFloat(KEY_HEIGHT_LANDSCAPE, 1.0f).coerceIn(0.8f, 1.35f),
        bottomChinDp = prefs.getFloat(KEY_BOTTOM_CHIN, 28.0f).coerceIn(0.0f, 64.0f),
        cornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, 6.0f).coerceIn(2.0f, 14.0f),
        labelScale = prefs.getFloat(KEY_LABEL_SCALE, 1.0f).coerceIn(0.8f, 1.4f),
        animationsMasterEnabled = prefs.getBoolean(KEY_ANIM_MASTER, true),
        arcaneGlowEnabled = prefs.getBoolean(KEY_ARCANE_GLOW, true),
        spellPulseEnabled = prefs.getBoolean(KEY_SPELL_PULSE, true),
        enchantedBorderEnabled = prefs.getBoolean(KEY_ENCHANTED_BORDER, true),
        arcaneWakeEnabled = prefs.getBoolean(KEY_ARCANE_WAKE, true),
        glowIntensity = prefs.getFloat(KEY_GLOW_INTENSITY, 0.75f).coerceIn(0.1f, 1.0f),
        animationSpeed = prefs.getFloat(KEY_ANIM_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
        batterySaverMode = prefs.getBoolean(KEY_BATTERY_SAVER, false),
        everydaySuggestionsEnabled = prefs.getBoolean(KEY_SUGGESTIONS, true)
    )

    fun save(settings: WizardsSettings) {
        prefs.edit()
            .putString(KEY_DEFAULT_MODE, settings.defaultMode.name)
            .putBoolean(KEY_DENSE_PORTRAIT, settings.densePortraitWizard)
            .putString(KEY_THEME_ID, settings.themeId)
            .putString("custom_accent_hex", settings.customAccentHex)
            .putFloat(KEY_HEIGHT_PORTRAIT, settings.heightScalePortrait.coerceIn(0.8f, 1.35f))
            .putFloat(KEY_HEIGHT_LANDSCAPE, settings.heightScaleLandscape.coerceIn(0.8f, 1.35f))
            .putFloat(KEY_BOTTOM_CHIN, settings.bottomChinDp.coerceIn(0.0f, 64.0f))
            .putFloat(KEY_CORNER_RADIUS, settings.cornerRadiusDp.coerceIn(2.0f, 14.0f))
            .putFloat(KEY_LABEL_SCALE, settings.labelScale.coerceIn(0.8f, 1.4f))
            .putBoolean(KEY_ANIM_MASTER, settings.animationsMasterEnabled)
            .putBoolean(KEY_ARCANE_GLOW, settings.arcaneGlowEnabled)
            .putBoolean(KEY_SPELL_PULSE, settings.spellPulseEnabled)
            .putBoolean(KEY_ENCHANTED_BORDER, settings.enchantedBorderEnabled)
            .putBoolean(KEY_ARCANE_WAKE, settings.arcaneWakeEnabled)
            .putFloat(KEY_GLOW_INTENSITY, settings.glowIntensity.coerceIn(0.1f, 1.0f))
            .putFloat(KEY_ANIM_SPEED, settings.animationSpeed.coerceIn(0.5f, 2.0f))
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_REDUCED_MOTION, settings.reducedMotion)
            .putBoolean(KEY_BATTERY_SAVER, settings.batterySaverMode)
            .putBoolean(KEY_SUGGESTIONS, settings.everydaySuggestionsEnabled)
            .apply()
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "wizards_keyboard_settings"
        private const val SCHEMA_VERSION = 2
        private const val KEY_SCHEMA_VERSION = "settings_schema_version"
        private const val KEY_DEFAULT_MODE = "default_mode"
        private const val KEY_DENSE_PORTRAIT = "dense_portrait_wizard"
        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_HEIGHT_PORTRAIT = "height_scale_portrait"
        private const val KEY_HEIGHT_LANDSCAPE = "height_scale_landscape"
        private const val KEY_BOTTOM_CHIN = "bottom_chin_dp"
        private const val KEY_CORNER_RADIUS = "corner_radius_dp"
        private const val KEY_LABEL_SCALE = "label_scale"
        private const val KEY_ANIM_MASTER = "anim_master"
        private const val KEY_ARCANE_GLOW = "arcane_glow"
        private const val KEY_SPELL_PULSE = "spell_pulse"
        private const val KEY_ENCHANTED_BORDER = "enchanted_border"
        private const val KEY_ARCANE_WAKE = "arcane_wake"
        private const val KEY_GLOW_INTENSITY = "glow_intensity"
        private const val KEY_ANIM_SPEED = "anim_speed"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_REDUCED_MOTION = "reduced_motion"
        private const val KEY_BATTERY_SAVER = "battery_saver"
        private const val KEY_SUGGESTIONS = "everyday_suggestions"
    }
}
