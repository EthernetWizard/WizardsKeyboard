package com.ethernetwizard.wizardskeyboard.engine

import com.ethernetwizard.wizardskeyboard.model.KeyKind
import com.ethernetwizard.wizardskeyboard.model.KeySpec

/**
 * Pure Kotlin input state machine for Wizards Keyboard.
 * Deterministic, platform-independent, and verified against shared/test-fixtures/conformance_suite.json.
 */
class KeyboardEngine {
    private val latchStates = mutableMapOf<ModifierKey, ModifierState>()
    private val heldModifierPointers = mutableMapOf<Int, ModifierKey>()
    private val chordConsumedPointers = mutableSetOf<Int>()
    private val longPressConsumedPointers = mutableSetOf<Int>()

    var symbolsLayerActive: Boolean = false
        private set

    var emojiLayerActive: Boolean = false
        private set

    var emojiCategoryIndex: Int = 0
        private set

    fun snapshot(): ModifierSnapshot {
        fun effective(mod: ModifierKey): ModifierState {
            if (heldModifierPointers.values.contains(mod)) return ModifierState.HELD
            return latchStates[mod] ?: ModifierState.OFF
        }
        return ModifierSnapshot(
            shift = effective(ModifierKey.SHIFT),
            ctrl = effective(ModifierKey.CTRL),
            alt = effective(ModifierKey.ALT),
            superKey = effective(ModifierKey.SUPER),
            fn = effective(ModifierKey.FN),
            caps = effective(ModifierKey.CAPS)
        )
    }

    fun onPointerDown(pointerId: Int, key: KeySpec) {
        longPressConsumedPointers.remove(pointerId)
        if (key.kind == KeyKind.MODIFIER) {
            val mod = ModifierKey.fromCode(key.code) ?: return
            heldModifierPointers[pointerId] = mod
            chordConsumedPointers.remove(pointerId)
        } else if (key.kind != KeyKind.SPACER) {
            chordConsumedPointers.addAll(heldModifierPointers.keys)
        }
    }

    fun onLongPress(pointerId: Int, key: KeySpec): List<OutputAction> {
        val altText = key.longPressText ?: return emptyList()
        longPressConsumedPointers.add(pointerId)
        return listOf(OutputAction.CommitText(altText))
    }

    fun onPointerUp(pointerId: Int, key: KeySpec): List<OutputAction> {
        if (longPressConsumedPointers.remove(pointerId)) {
            return emptyList()
        }

        if (key.kind == KeyKind.MODIFIER) {
            val mod = heldModifierPointers.remove(pointerId) ?: return emptyList()
            val wasChord = chordConsumedPointers.remove(pointerId)
            if (!wasChord) {
                cycleModifierTap(mod)
            }
            return emptyList()
        }

        return fireActionableKey(key)
    }

    fun onKeyRepeat(key: KeySpec): List<OutputAction> {
        if (!key.repeatable) return emptyList()
        return fireActionableKey(key, consumeLatches = false)
    }

    fun onTap(key: KeySpec): List<OutputAction> {
        val syntheticPointer = -1
        onPointerDown(syntheticPointer, key)
        return onPointerUp(syntheticPointer, key)
    }

    fun cancelPointers() {
        heldModifierPointers.clear()
        chordConsumedPointers.clear()
        longPressConsumedPointers.clear()
    }

    fun onFocusLost() {
        cancelPointers()
        latchStates.clear()
        symbolsLayerActive = false
        emojiLayerActive = false
    }

    fun clearSymbolsLayer() {
        symbolsLayerActive = false
        emojiLayerActive = false
    }

    private fun cycleModifierTap(mod: ModifierKey) {
        val current = latchStates[mod] ?: ModifierState.OFF
        val next = if (mod == ModifierKey.CAPS) {
            if (current == ModifierState.LOCKED) ModifierState.OFF else ModifierState.LOCKED
        } else {
            when (current) {
                ModifierState.OFF -> ModifierState.LATCHED
                ModifierState.LATCHED -> ModifierState.LOCKED
                ModifierState.LOCKED, ModifierState.HELD -> ModifierState.OFF
            }
        }
        if (next == ModifierState.OFF) {
            latchStates.remove(mod)
        } else {
            latchStates[mod] = next
        }
    }

    private fun fireActionableKey(key: KeySpec, consumeLatches: Boolean = true): List<OutputAction> {
        val snap = snapshot()

        // Mark any currently held modifier pointers as having participated in a chord
        if (heldModifierPointers.isNotEmpty()) {
            chordConsumedPointers.addAll(heldModifierPointers.keys)
        }

        val outputs = mutableListOf<OutputAction>()

        when (key.kind) {
            KeyKind.SPACER -> return emptyList()
            KeyKind.OS_SWITCH -> {
                outputs.add(OutputAction.SwitchIme)
            }
            KeyKind.MODE_SWITCH -> {
                val code = key.code ?: ""
                when {
                    code == "LAYER_SYMBOLS" -> {
                        symbolsLayerActive = true
                        emojiLayerActive = false
                        outputs.add(OutputAction.SwitchLayer(code))
                    }
                    code == "LAYER_ALPHA" -> {
                        symbolsLayerActive = false
                        emojiLayerActive = false
                        outputs.add(OutputAction.SwitchLayer(code))
                    }
                    code == "LAYER_EMOJI" -> {
                        emojiLayerActive = !emojiLayerActive
                        symbolsLayerActive = false
                        outputs.add(OutputAction.SwitchLayer(code))
                    }
                    code.startsWith("EMOJI_CAT_") -> {
                        emojiCategoryIndex = code.removePrefix("EMOJI_CAT_").toIntOrNull() ?: 0
                        emojiLayerActive = true
                        outputs.add(OutputAction.SwitchLayer(code))
                    }
                    else -> outputs.add(OutputAction.CycleMode)
                }
            }
            KeyKind.CHAR -> {
                val baseText = key.text ?: key.label
                if (snap.hasHardwareModifier) {
                    outputs.add(
                        OutputAction.KeyEventAction(
                            key = baseText,
                            ctrl = snap.ctrl.isActive,
                            alt = snap.alt.isActive,
                            shift = snap.shift.isActive,
                            superKey = snap.superKey.isActive
                        )
                    )
                } else {
                    val outText = resolveCharacterText(key, baseText, snap)
                    outputs.add(OutputAction.CommitText(outText))
                }
            }
            KeyKind.ACTION, KeyKind.NAVIGATION, KeyKind.FUNCTION -> {
                val code = key.code ?: key.id
                outputs.add(
                    OutputAction.SpecialKey(
                        code = code,
                        ctrl = snap.ctrl.isActive,
                        alt = snap.alt.isActive,
                        shift = snap.shift.isActive,
                        superKey = snap.superKey.isActive
                    )
                )
            }
            KeyKind.MODIFIER -> return emptyList()
        }

        if (consumeLatches) {
            clearOneShotLatches()
        }
        return outputs
    }

    private fun resolveCharacterText(key: KeySpec, baseText: String, snap: ModifierSnapshot): String {
        if (snap.shift.isActive) {
            return key.shiftText ?: key.shiftLabel ?: baseText.uppercase()
        }
        if (snap.caps == ModifierState.LOCKED && baseText.length == 1 && baseText[0].isLetter()) {
            return baseText.uppercase()
        }
        return baseText
    }

    private fun clearOneShotLatches() {
        val toClear = latchStates.filterValues { it == ModifierState.LATCHED }.keys.toList()
        for (mod in toClear) {
            latchStates.remove(mod)
        }
    }
}
