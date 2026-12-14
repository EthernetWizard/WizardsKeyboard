package com.ethernetwizard.wizardskeyboard.engine

enum class ModifierKey {
    SHIFT,
    CTRL,
    ALT,
    SUPER,
    FN,
    CAPS;

    companion object {
        fun fromCode(code: String?): ModifierKey? = when (code) {
            "MOD_SHIFT" -> SHIFT
            "MOD_CTRL" -> CTRL
            "MOD_ALT" -> ALT
            "MOD_SUPER" -> SUPER
            "MOD_FN" -> FN
            "MOD_CAPS" -> CAPS
            else -> null
        }
    }
}

enum class ModifierState {
    OFF,
    LATCHED,
    LOCKED,
    HELD;

    val isActive: Boolean get() = this != OFF
}

data class ModifierSnapshot(
    val shift: ModifierState = ModifierState.OFF,
    val ctrl: ModifierState = ModifierState.OFF,
    val alt: ModifierState = ModifierState.OFF,
    val superKey: ModifierState = ModifierState.OFF,
    val fn: ModifierState = ModifierState.OFF,
    val caps: ModifierState = ModifierState.OFF
) {
    fun stateOf(key: ModifierKey): ModifierState = when (key) {
        ModifierKey.SHIFT -> shift
        ModifierKey.CTRL -> ctrl
        ModifierKey.ALT -> alt
        ModifierKey.SUPER -> superKey
        ModifierKey.FN -> fn
        ModifierKey.CAPS -> caps
    }

    val hasHardwareModifier: Boolean
        get() = ctrl.isActive || alt.isActive || superKey.isActive
}
