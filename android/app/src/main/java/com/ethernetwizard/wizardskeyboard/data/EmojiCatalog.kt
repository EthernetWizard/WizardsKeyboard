package com.ethernetwizard.wizardskeyboard.data

import com.ethernetwizard.wizardskeyboard.model.KeyKind
import com.ethernetwizard.wizardskeyboard.model.KeyRowSpec
import com.ethernetwizard.wizardskeyboard.model.KeySpec
import com.ethernetwizard.wizardskeyboard.model.KeyboardMode
import com.ethernetwizard.wizardskeyboard.model.LayoutSpec

data class EmojiCategory(
    val icon: String,
    val name: String,
    val emojis: List<String>
)

/**
 * 100% offline curated emoji catalog rendered directly inside KeyboardCanvasView.
 */
object EmojiCatalog {
    val categories: List<EmojiCategory> = listOf(
        EmojiCategory(
            icon = "😀",
            name = "Smileys",
            emojis = listOf(
                "😀", "😂", "🤣", "😊", "😍", "🥰",
                "😎", "🤔", "😅", "😭", "😤", "😡",
                "🤯", "🥳", "😴", "🤮", "💀", "👻",
                "🫡", "🥹", "😏", "🙄", "😬", "❤️"
            )
        ),
        EmojiCategory(
            icon = "👋",
            name = "Hands",
            emojis = listOf(
                "👍", "👎", "👏", "🙌", "🙏", "🤝",
                "👋", "✌️", "🤞", "🤘", "👌", "🤙",
                "💪", "🫶", "👀", "🧠", "🧙", "👨‍💻",
                "🔥", "💯", "✨", "🎉", "🏆", "🚀"
            )
        ),
        EmojiCategory(
            icon = "⚡",
            name = "Tech",
            emojis = listOf(
                "⚡", "💻", "📱", "🖥️", "⌨️", "🖱️",
                "🔌", "🔋", "📡", "🛰️", "🔐", "🔑",
                "🛠️", "⚙️", "🧪", "🧬", "💡", "🧲",
                "🌐", "📶", "💾", "💿", "🤖", "🕹️"
            )
        ),
        EmojiCategory(
            icon = "🌙",
            name = "Nature",
            emojis = listOf(
                "🌟", "🌙", "☀️", "⛈️", "🌈", "🌊",
                "🌲", "🍀", "🌵", "🌹", "🍄", "🌍",
                "🐉", "🐺", "🦅", "🦉", "🐱", "🐶",
                "🦊", "🐻", "🦈", "🐙", "🦋", "🐝"
            )
        ),
        EmojiCategory(
            icon = "🍕",
            name = "Food",
            emojis = listOf(
                "☕", "🍕", "🍔", "🌮", "🌯", "🍣",
                "🍜", "🍟", "🥩", "🍗", "🥓", "🥚",
                "🍩", "🍪", "🎂", "🍦", "🍺", "🥃",
                "🍷", "🥤", "🍎", "🥑", "🌶️", "🍿"
            )
        ),
        EmojiCategory(
            icon = "✅",
            name = "Symbols",
            emojis = listOf(
                "✅", "❌", "⚠️", "ℹ️", "❓", "❗",
                "➡️", "⬅️", "⬆️", "⬇️", "🔄", "➕",
                "➖", "🔒", "🔓", "🛡️", "🏴‍☠️", "🏁",
                "💜", "💚", "💙", "🖤", "🤍", "⭐"
            )
        )
    )

    fun buildEmojiLayout(categoryIndex: Int): LayoutSpec {
        val safeIdx = categoryIndex.coerceIn(0, categories.lastIndex)
        val cat = categories[safeIdx]

        val rows = mutableListOf<KeyRowSpec>()

        // Row 1: Category selector tabs
        val catKeys = categories.mapIndexed { idx, c ->
            KeySpec(
                id = "emoji_cat_$idx",
                label = c.icon,
                kind = KeyKind.MODE_SWITCH,
                code = "EMOJI_CAT_$idx",
                width = 1.0f,
                repeatable = false,
                a11y = "${c.name} emojis"
            )
        }
        rows.add(KeyRowSpec(compact = true, keys = catKeys))

        // Rows 2-5: 4 rows x 6 emojis
        cat.emojis.chunked(6).forEachIndexed { rIdx, chunk ->
            val keys = chunk.mapIndexed { cIdx, emoji ->
                KeySpec(
                    id = "em_${safeIdx}_${rIdx}_$cIdx",
                    label = emoji,
                    kind = KeyKind.CHAR,
                    text = emoji,
                    width = 1.0f,
                    repeatable = false,
                    a11y = emoji
                )
            }
            rows.add(KeyRowSpec(compact = false, keys = keys))
        }

        // Row 6: Bottom controls (ABC | Space | Backspace)
        rows.add(
            KeyRowSpec(
                compact = false,
                keys = listOf(
                    KeySpec("emoji_abc", "ABC", KeyKind.MODE_SWITCH, code = "LAYER_ALPHA", width = 1.6f, a11y = "Back to letters"),
                    KeySpec("emoji_space", "Space", KeyKind.ACTION, code = "KEY_SPACE", width = 4.8f, repeatable = true, a11y = "Space"),
                    KeySpec("emoji_bksp", "⌫", KeyKind.ACTION, code = "KEY_BACKSPACE", width = 1.6f, repeatable = true, a11y = "Backspace")
                )
            )
        )

        return LayoutSpec(
            id = "emoji_cat_$safeIdx",
            name = "Emoji — ${cat.name}",
            mode = KeyboardMode.EVERYDAY,
            dense = false,
            rows = rows
        )
    }
}
