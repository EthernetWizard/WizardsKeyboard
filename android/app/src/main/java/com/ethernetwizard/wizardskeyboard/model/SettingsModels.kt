package com.ethernetwizard.wizardskeyboard.model

data class WizardsSettings(
    val defaultMode: KeyboardMode = KeyboardMode.WIZARD,
    val densePortraitWizard: Boolean = false,
    val themeId: String = "ethernetwizard",
    val heightScalePortrait: Float = 1.0f,
    val heightScaleLandscape: Float = 1.0f,
    val bottomChinDp: Float = 28.0f,
    val cornerRadiusDp: Float = 6.0f,
    val labelScale: Float = 1.0f,
    val animationsMasterEnabled: Boolean = true,
    val arcaneGlowEnabled: Boolean = true,
    val spellPulseEnabled: Boolean = true,
    val enchantedBorderEnabled: Boolean = true,
    val arcaneWakeEnabled: Boolean = true,
    val glowIntensity: Float = 0.75f,
    val animationSpeed: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val batterySaverMode: Boolean = false,
    val everydaySuggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = false
) {
    val effectiveAnimationsEnabled: Boolean
        get() = animationsMasterEnabled && !reducedMotion && !batterySaverMode
}
