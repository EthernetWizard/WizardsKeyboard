package com.ethernetwizard.wizardskeyboard.engine

sealed class OutputAction {
    data class CommitText(val text: String) : OutputAction()

    data class KeyEventAction(
        val key: String,
        val ctrl: Boolean = false,
        val alt: Boolean = false,
        val shift: Boolean = false,
        val superKey: Boolean = false
    ) : OutputAction()

    data class SpecialKey(
        val code: String,
        val ctrl: Boolean = false,
        val alt: Boolean = false,
        val shift: Boolean = false,
        val superKey: Boolean = false
    ) : OutputAction()

    data object SwitchIme : OutputAction()
    data object CycleMode : OutputAction()
    data class SwitchLayer(val layerCode: String) : OutputAction()
}
