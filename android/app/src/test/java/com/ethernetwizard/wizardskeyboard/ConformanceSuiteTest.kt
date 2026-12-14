package com.ethernetwizard.wizardskeyboard

import com.ethernetwizard.wizardskeyboard.data.SharedJsonParser
import com.ethernetwizard.wizardskeyboard.engine.KeyboardEngine
import com.ethernetwizard.wizardskeyboard.engine.OutputAction
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class ConformanceSuiteTest {

    private fun sharedFile(relPath: String): File {
        val candidates = listOf(
            File("../shared/$relPath"),
            File("../../shared/$relPath"),
            File("shared/$relPath")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun replaySharedConformanceFixtures() {
        val layouts = SharedJsonParser.parseLayouts(sharedFile("layouts/layouts.json").readText())
        val suite = JSONObject(sharedFile("test-fixtures/conformance_suite.json").readText())
        val cases = suite.getJSONArray("cases")

        for (i in 0 until cases.length()) {
            val c = cases.getJSONObject(i)
            val caseId = c.getString("id")
            val layoutId = c.getString("layout")
            val layout = layouts[layoutId]
            assertNotNull("Missing layout $layoutId for case $caseId", layout)

            val engine = KeyboardEngine()
            val outputs = mutableListOf<OutputAction>()
            val events = c.getJSONArray("events")

            for (eIdx in 0 until events.length()) {
                val ev = events.getJSONObject(eIdx)
                when (val type = ev.getString("type")) {
                    "tap" -> {
                        val key = layout!!.keysById[ev.getString("keyId")]!!
                        outputs.addAll(engine.onTap(key))
                    }
                    "down" -> {
                        val key = layout!!.keysById[ev.getString("keyId")]!!
                        engine.onPointerDown(ev.getInt("pointerId"), key)
                    }
                    "up" -> {
                        val key = layout!!.keysById[ev.getString("keyId")]!!
                        outputs.addAll(engine.onPointerUp(ev.getInt("pointerId"), key))
                    }
                    "long_press" -> {
                        val key = layout!!.keysById[ev.getString("keyId")]!!
                        outputs.addAll(engine.onLongPress(ev.getInt("pointerId"), key))
                    }
                    "focus_lost" -> {
                        engine.onFocusLost()
                    }
                    else -> throw IllegalArgumentException("Unknown event type: $type")
                }
            }

            val expected = c.getJSONArray("expectedOutputs")
            assertEquals("Output count mismatch in $caseId", expected.length(), outputs.size)

            for (oIdx in 0 until expected.length()) {
                val exp = expected.getJSONObject(oIdx)
                val actual = outputs[oIdx]
                when (exp.getString("type")) {
                    "commit_text" -> {
                        assertEquals("Case $caseId output $oIdx", OutputAction.CommitText(exp.getString("text")), actual)
                    }
                    "key_event" -> {
                        val expAction = OutputAction.KeyEventAction(
                            key = exp.getString("key"),
                            ctrl = exp.optBoolean("ctrl", false),
                            alt = exp.optBoolean("alt", false),
                            shift = exp.optBoolean("shift", false),
                            superKey = exp.optBoolean("super", false)
                        )
                        assertEquals("Case $caseId output $oIdx", expAction, actual)
                    }
                }
            }

            if (c.has("expectedModifiers")) {
                val expMods = c.getJSONObject("expectedModifiers")
                val snap = engine.snapshot()
                if (expMods.has("ctrl")) assertEquals(expMods.getString("ctrl"), snap.ctrl.name)
                if (expMods.has("shift")) assertEquals(expMods.getString("shift"), snap.shift.name)
                if (expMods.has("alt")) assertEquals(expMods.getString("alt"), snap.alt.name)
                if (expMods.has("super")) assertEquals(expMods.getString("super"), snap.superKey.name)
            }
        }
    }
}
