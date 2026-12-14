package com.ethernetwizard.wizardskeyboard.model

enum class KeyboardMode(val displayName: String) {
    WIZARD("WIZARD"),
    EVERYDAY("EVERYDAY"),
    TERMINAL("TERMINAL");

    fun next(): KeyboardMode = when (this) {
        WIZARD -> EVERYDAY
        EVERYDAY -> TERMINAL
        TERMINAL -> WIZARD
    }

    fun previous(): KeyboardMode = when (this) {
        WIZARD -> TERMINAL
        EVERYDAY -> WIZARD
        TERMINAL -> EVERYDAY
    }

    companion object {
        fun fromString(value: String?): KeyboardMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: WIZARD
    }
}

enum class KeyKind {
    CHAR,
    MODIFIER,
    ACTION,
    NAVIGATION,
    FUNCTION,
    MODE_SWITCH,
    OS_SWITCH,
    SPACER;

    companion object {
        fun fromString(value: String?): KeyKind =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTION
    }
}

data class KeySpec(
    val id: String,
    val label: String,
    val kind: KeyKind,
    val text: String? = null,
    val shiftLabel: String? = null,
    val shiftText: String? = null,
    val longPressText: String? = null,
    val code: String? = null,
    val width: Float = 1.0f,
    val repeatable: Boolean = false,
    val a11y: String = label
)

data class KeyRowSpec(
    val compact: Boolean = false,
    val keys: List<KeySpec>
)

data class LayoutSpec(
    val id: String,
    val name: String,
    val mode: KeyboardMode,
    val dense: Boolean,
    val rows: List<KeyRowSpec>
) {
    val keysById: Map<String, KeySpec> = rows.flatMap { it.keys }.associateBy { it.id }
}
