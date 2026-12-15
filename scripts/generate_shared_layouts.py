#!/usr/bin/env python3
"""
Generates and validates shared/layouts/layouts.json for Wizards Keyboard (Android & iOS).
"""
import json
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "shared" / "layouts" / "layouts.json"
OUT.parent.mkdir(parents=True, exist_ok=True)


def ch(key_id, label, shift=None, lp=None, width=1.0, a11y=None):
    k = {
        "id": key_id,
        "label": label,
        "kind": "CHAR",
        "text": label,
        "width": width,
        "repeatable": False,
        "a11y": a11y or label,
    }
    if shift is not None:
        k["shiftLabel"] = shift
        k["shiftText"] = shift
    if lp is not None:
        k["longPressText"] = lp
    return k


def fn(key_id, label, code, kind="ACTION", width=1.0, repeatable=False, a11y=None, lp=None):
    k = {
        "id": key_id,
        "label": label,
        "kind": kind,
        "code": code,
        "width": width,
        "repeatable": repeatable,
        "a11y": a11y or label,
    }
    if lp is not None:
        k["longPressText"] = lp
    return k


def mod(key_id, label, code, width=1.0, a11y=None):
    return fn(key_id, label, code, kind="MODIFIER", width=width, repeatable=False, a11y=a11y or label)


def nav(key_id, label, code, width=1.0, repeatable=True, a11y=None):
    return fn(key_id, label, code, kind="NAVIGATION", width=width, repeatable=repeatable, a11y=a11y or label)


def spacer(key_id, width=0.5):
    return {"id": key_id, "label": "", "kind": "SPACER", "width": width, "repeatable": False, "a11y": ""}


def build_wizard_portrait_adaptive():
    return {
        "id": "wizard_portrait_adaptive",
        "name": "Wizard (Everyday + Terminal Hybrid)",
        "mode": "WIZARD",
        "dense": False,
        "rows": [
            {"compact": True, "keys": [
                fn("esc", "Esc", "KEY_ESC", width=1.0, a11y="Escape"),
                fn("tab", "Tab", "KEY_TAB", width=1.0, a11y="Tab"),
                mod("ctrl", "Ctrl", "MOD_CTRL", width=1.05, a11y="Control"),
                mod("alt", "Alt", "MOD_ALT", width=0.95, a11y="Alt"),
                fn("sym", "?123", "LAYER_SYMBOLS", kind="MODE_SWITCH", width=0.95, a11y="Symbols"),
                nav("left", "◀", "KEY_LEFT", width=0.85, a11y="Left arrow"),
                nav("up", "▲", "KEY_UP", width=0.85, a11y="Up arrow"),
                nav("down", "▼", "KEY_DOWN", width=0.85, a11y="Down arrow"),
                nav("right", "▶", "KEY_RIGHT", width=0.85, a11y="Right arrow"),
                fn("mic", "🎤", "VOICE_INPUT", width=1.0, a11y="Voice input"),
            ]},
            {"keys": [
                ch("n1", "1", "!", "!"), ch("n2", "2", "@", "@"), ch("n3", "3", "#", "#"),
                ch("n4", "4", "$", "$"), ch("n5", "5", "%", "%"), ch("n6", "6", "^", "^"),
                ch("n7", "7", "&", "&"), ch("n8", "8", "*", "*"), ch("n9", "9", "(", "("),
                ch("n0", "0", ")", ")"),
            ]},
            {"keys": [
                ch("q", "q", "Q", "`"), ch("w", "w", "W", "~"), ch("e", "e", "E", "-"),
                ch("r", "r", "R", "="), ch("t", "t", "T", "["), ch("y", "y", "Y", "]"),
                ch("u", "u", "U", "\\"), ch("i", "i", "I", ";"), ch("o", "o", "O", "'"),
                ch("p", "p", "P", "/"),
            ]},
            {"keys": [
                spacer("sp_al", 0.5),
                ch("a", "a", "A", "{"), ch("s", "s", "S", "}"), ch("d", "d", "D", "|"),
                ch("f", "f", "F", ":"), ch("g", "g", "G", "\""), ch("h", "h", "H", "_"),
                ch("j", "j", "J", "+"), ch("k", "k", "K", "<"), ch("l", "l", "L", ">"),
                spacer("sp_ar", 0.5),
            ]},
            {"keys": [
                mod("shift", "⇧", "MOD_SHIFT", width=1.5, a11y="Shift"),
                ch("z", "z", "Z"), ch("x", "x", "X"), ch("c", "c", "C"), ch("v", "v", "V"),
                ch("b", "b", "B"), ch("n", "n", "N"), ch("m", "m", "M", "?"),
                fn("bksp", "⌫", "KEY_BACKSPACE", width=1.5, repeatable=True, a11y="Backspace"),
            ]},
            {"keys": [
                mod("fn", "Fn", "MOD_FN", width=1.5, a11y="Function layer"),
                ch("comma", ",", "<", "<", width=1.0, a11y="Comma"),
                mod("super", "Super", "MOD_SUPER", width=1.0, a11y="Super"),
                fn("space", "Space", "KEY_SPACE", width=4.0, repeatable=True, a11y="Space"),
                ch("period", ".", ">", ">", width=1.0, a11y="Period"),
                fn("enter", "↵", "KEY_ENTER", width=1.5, a11y="Enter"),
            ]},
        ],
    }


def build_wizard_14u():
    return {
        "id": "wizard_14u",
        "name": "Wizard (14-Unit Hacker's 5-Row)",
        "mode": "WIZARD",
        "dense": True,
        "rows": [
            {"keys": [
                ch("grave", "`", "~", "~"), ch("n1", "1", "!", "!"), ch("n2", "2", "@", "@"),
                ch("n3", "3", "#", "#"), ch("n4", "4", "$", "$"), ch("n5", "5", "%", "%"),
                ch("n6", "6", "^", "^"), ch("n7", "7", "&", "&"), ch("n8", "8", "*", "*"),
                ch("n9", "9", "(", "("), ch("n0", "0", ")", ")"), ch("minus", "-", "_", "_"),
                ch("equal", "=", "+", "+"),
                fn("bksp", "⌫", "KEY_BACKSPACE", repeatable=True, a11y="Backspace"),
            ]},
            {"keys": [
                fn("tab", "Tab", "KEY_TAB", width=1.25, a11y="Tab"),
                ch("q", "q", "Q"), ch("w", "w", "W"), ch("e", "e", "E"), ch("r", "r", "R"),
                ch("t", "t", "T"), ch("y", "y", "Y"), ch("u", "u", "U"), ch("i", "i", "I"),
                ch("o", "o", "O"), ch("p", "p", "P"),
                ch("lbrack", "[", "{", "{", width=0.9), ch("rbrack", "]", "}", "}", width=0.9),
                ch("bslash", "\\", "|", "|", width=0.95),
            ]},
            {"keys": [
                mod("ctrl", "Ctrl", "MOD_CTRL", width=1.35, a11y="Control"),
                ch("a", "a", "A"), ch("s", "s", "S"), ch("d", "d", "D"), ch("f", "f", "F"),
                ch("g", "g", "G"), ch("h", "h", "H"), ch("j", "j", "J"), ch("k", "k", "K"),
                ch("l", "l", "L"), ch("semi", ";", ":", ":"), ch("apos", "'", "\"", "\""),
                fn("enter", "Enter", "KEY_ENTER", width=1.65, a11y="Enter"),
            ]},
            {"keys": [
                mod("lshift", "Shift", "MOD_SHIFT", width=1.5, a11y="Left Shift"),
                ch("z", "z", "Z"), ch("x", "x", "X"), ch("c", "c", "C"), ch("v", "v", "V"),
                ch("b", "b", "B"), ch("n", "n", "N"), ch("m", "m", "M"),
                ch("comma", ",", "<", "<"), ch("period", ".", ">", ">"), ch("slash", "/", "?", "?"),
                nav("up", "▲", "KEY_UP", a11y="Up arrow"),
                mod("rshift", "Shift", "MOD_SHIFT", width=1.5, a11y="Right Shift"),
            ]},
            {"keys": [
                fn("esc", "Esc", "KEY_ESC", width=1.3, a11y="Escape"),
                mod("super", "Super", "MOD_SUPER", width=1.2, a11y="Super"),
                mod("alt", "Alt", "MOD_ALT", width=1.2, a11y="Alt"),
                fn("space", "Space", "KEY_SPACE", width=5.2, repeatable=True, a11y="Space"),
                mod("fn", "Fn", "MOD_FN", width=1.1, a11y="Function layer"),
                nav("left", "◀", "KEY_LEFT", a11y="Left arrow"),
                nav("down", "▼", "KEY_DOWN", a11y="Down arrow"),
                nav("right", "▶", "KEY_RIGHT", a11y="Right arrow"),
                fn("del", "Del", "KEY_DELETE", repeatable=True, a11y="Forward delete"),
            ]},
        ],
    }


def build_fn_layer(base, layer_id):
    layer = {
        "id": layer_id,
        "name": "Wizard Fn Layer (F1-F12, Nav, Numpad)",
        "mode": base["mode"],
        "dense": base["dense"],
        "rows": [
            {"keys": [
                fn("f1", "F1", "KEY_F1", kind="FUNCTION"), fn("f2", "F2", "KEY_F2", kind="FUNCTION"),
                fn("f3", "F3", "KEY_F3", kind="FUNCTION"), fn("f4", "F4", "KEY_F4", kind="FUNCTION"),
                spacer("fn_sp1", 0.25),
                nav("ins", "Ins", "KEY_INSERT", repeatable=False, a11y="Insert"),
                nav("home", "Home", "KEY_HOME", repeatable=False, a11y="Home"),
                nav("pgup", "PgUp", "KEY_PGUP", a11y="Page Up"),
                spacer("fn_sp2", 0.25),
                ch("np7", "7"), ch("np8", "8"), ch("np9", "9"), ch("npdiv", "/"),
                fn("bksp", "⌫", "KEY_BACKSPACE", repeatable=True, a11y="Backspace"),
            ]},
            {"keys": [
                fn("f5", "F5", "KEY_F5", kind="FUNCTION"), fn("f6", "F6", "KEY_F6", kind="FUNCTION"),
                fn("f7", "F7", "KEY_F7", kind="FUNCTION"), fn("f8", "F8", "KEY_F8", kind="FUNCTION"),
                spacer("fn_sp3", 0.25),
                fn("del", "Del", "KEY_DELETE", repeatable=True, a11y="Forward delete"),
                nav("end", "End", "KEY_END", repeatable=False, a11y="End"),
                nav("pgdn", "PgDn", "KEY_PGDN", a11y="Page Down"),
                spacer("fn_sp4", 0.25),
                ch("np4", "4"), ch("np5", "5"), ch("np6", "6"), ch("npmul", "*"), ch("npmin", "-"),
            ]},
            {"keys": [
                fn("f9", "F9", "KEY_F9", kind="FUNCTION"), fn("f10", "F10", "KEY_F10", kind="FUNCTION"),
                fn("f11", "F11", "KEY_F11", kind="FUNCTION"), fn("f12", "F12", "KEY_F12", kind="FUNCTION"),
                spacer("fn_sp5", 0.25),
                mod("caps", "Caps", "MOD_CAPS", a11y="Caps Lock"),
                fn("tab", "Tab", "KEY_TAB", a11y="Tab"),
                fn("esc", "Esc", "KEY_ESC", a11y="Escape"),
                spacer("fn_sp6", 0.25),
                ch("np1", "1"), ch("np2", "2"), ch("np3", "3"), ch("npadd", "+"),
                fn("enter", "↵", "KEY_ENTER", a11y="Enter"),
            ]},
            {"keys": [
                mod("ctrl", "Ctrl", "MOD_CTRL", a11y="Control"),
                mod("shift", "Shift", "MOD_SHIFT"),
                mod("alt", "Alt", "MOD_ALT"),
                fn("prtsc", "PrtSc", "KEY_PRTSC", kind="FUNCTION", a11y="Print Screen"),
                ch("np0", "0"), ch("npdot", "."),
            ]},
        ],
    }
    # Keep the function page at exactly the same height and reuse the key row
    # under the user's thumb, including its siblings' hit-target widths.
    if base["rows"][0].get("compact"):
        layer["rows"].insert(0, base["rows"][0])
    layer["rows"].append(base["rows"][-1])
    # A duplicate action can occur in both a pinned row and the function pad.
    # Each rendered key needs its own stable ID for touch and accessibility.
    pinned_ids = {key["id"] for row in (base["rows"][0], base["rows"][-1])
                  if row is base["rows"][-1] or row.get("compact")
                  for key in row["keys"]}
    for row in layer["rows"]:
        if row is base["rows"][-1] or row is base["rows"][0]:
            continue
        for key in row["keys"]:
            if key["id"] in pinned_ids:
                key["id"] = "pad_" + key["id"]
    return layer


def build_everyday_portrait():
    return {
        "id": "everyday_portrait",
        "name": "Everyday (Portrait)",
        "mode": "EVERYDAY",
        "dense": False,
        "rows": [
            {"keys": [
                ch("n1", "1", "!", "!"), ch("n2", "2", "@", "@"), ch("n3", "3", "#", "#"),
                ch("n4", "4", "$", "$"), ch("n5", "5", "%", "%"), ch("n6", "6", "^", "^"),
                ch("n7", "7", "&", "&"), ch("n8", "8", "*", "*"), ch("n9", "9", "(", "("),
                ch("n0", "0", ")", ")"),
            ]},
            {"keys": [
                ch("q", "q", "Q"), ch("w", "w", "W"), ch("e", "e", "E"),
                ch("r", "r", "R"), ch("t", "t", "T"), ch("y", "y", "Y"),
                ch("u", "u", "U"), ch("i", "i", "I"), ch("o", "o", "O"),
                ch("p", "p", "P"),
            ]},
            {"keys": [
                spacer("ev_al", 0.5),
                ch("a", "a", "A", "@"), ch("s", "s", "S", "#"), ch("d", "d", "D", "$"),
                ch("f", "f", "F", "_"), ch("g", "g", "G", "&"), ch("h", "h", "H", "-"),
                ch("j", "j", "J", "+"), ch("k", "k", "K", "("), ch("l", "l", "L", ")"),
                spacer("ev_ar", 0.5),
            ]},
            {"keys": [
                mod("shift", "⇧", "MOD_SHIFT", width=1.5, a11y="Shift"),
                ch("z", "z", "Z", "*"), ch("x", "x", "X", "\""), ch("c", "c", "C", "'"),
                ch("v", "v", "V", ":"), ch("b", "b", "B", ";"), ch("n", "n", "N", "!"),
                ch("m", "m", "M", "?"),
                fn("bksp", "⌫", "KEY_BACKSPACE", width=1.5, repeatable=True, a11y="Backspace"),
            ]},
            {"keys": [
                fn("sym", "?123", "LAYER_SYMBOLS", kind="MODE_SWITCH", width=1.5, a11y="Symbols"),
                ch("comma", ",", "<", "<", width=1.0, a11y="Comma"),
                fn("emoji", "☺", "LAYER_EMOJI", kind="MODE_SWITCH", width=1.0, a11y="Emoji"),
                fn("space", "Space", "KEY_SPACE", width=4.0, repeatable=True, a11y="Space"),
                ch("period", ".", ",", ",", width=1.0, a11y="Period"),
                fn("enter", "↵", "KEY_ENTER", width=1.5, a11y="Enter"),
            ]},
        ],
    }


def build_everyday_symbols():
    return {
        "id": "everyday_symbols",
        "name": "Everyday Symbols",
        "mode": "EVERYDAY",
        "dense": False,
        "rows": [
            {"keys": [ch(f"s{d}", d) for d in "1234567890"]},
            {"keys": [
                ch("at", "@"), ch("hash", "#"), ch("dlr", "$"), ch("und", "_"), ch("amp", "&"),
                ch("min", "-"), ch("pls", "+"), ch("lp", "("), ch("rp", ")"), ch("sl", "/"),
            ]},
            {"keys": [
                ch("ast", "*"), ch("dq", "\""), ch("sq", "'"), ch("col", ":"), ch("sem", ";"),
                ch("exc", "!"), ch("qst", "?"), ch("pct", "%"), ch("eq", "="),
                fn("bksp", "⌫", "KEY_BACKSPACE", width=1.35, repeatable=True, a11y="Backspace"),
            ]},
            {"keys": [
                fn("abc", "ABC", "LAYER_ALPHA", kind="MODE_SWITCH", width=1.5, a11y="Letters"),
                ch("comma", ",", width=1.0),
                fn("space", "Space", "KEY_SPACE", width=4.8, repeatable=True, a11y="Space"),
                ch("period", ".", width=1.0),
                fn("enter", "↵", "KEY_ENTER", width=1.7, a11y="Enter"),
            ]},
        ],
    }


def build_terminal_portrait():
    return {
        "id": "terminal_portrait",
        "name": "Terminal (Termux / SSH)",
        "mode": "TERMINAL",
        "dense": False,
        "rows": [
            {"compact": True, "keys": [
                fn("esc", "Esc", "KEY_ESC", width=1.1, a11y="Escape"),
                fn("tab", "Tab", "KEY_TAB", width=1.1, a11y="Tab"),
                mod("ctrl", "Ctrl", "MOD_CTRL", width=1.15, a11y="Control"),
                mod("alt", "Alt", "MOD_ALT", width=1.0, a11y="Alt"),
                ch("pipe", "|", width=0.85, a11y="Pipe"),
                ch("tilde", "~", width=0.85, a11y="Tilde"),
                ch("slash", "/", width=0.85, a11y="Slash"),
                ch("dash", "-", width=0.85, a11y="Hyphen"),
                nav("left", "◀", "KEY_LEFT", width=0.8, a11y="Left arrow"),
                nav("up", "▲", "KEY_UP", width=0.8, a11y="Up arrow"),
                nav("down", "▼", "KEY_DOWN", width=0.8, a11y="Down arrow"),
                nav("right", "▶", "KEY_RIGHT", width=0.8, a11y="Right arrow"),
            ]},
            {"keys": [
                ch("n1", "1", "!", "!"), ch("n2", "2", "@", "@"), ch("n3", "3", "#", "#"),
                ch("n4", "4", "$", "$"), ch("n5", "5", "%", "%"), ch("n6", "6", "^", "^"),
                ch("n7", "7", "&", "&"), ch("n8", "8", "*", "*"), ch("n9", "9", "(", "("),
                ch("n0", "0", ")", ")"),
            ]},
            {"keys": [
                ch("q", "q", "Q", "`"), ch("w", "w", "W", "~"), ch("e", "e", "E", "_"),
                ch("r", "r", "R", "="), ch("t", "t", "T", "["), ch("y", "y", "Y", "]"),
                ch("u", "u", "U", "{"), ch("i", "i", "I", "}"), ch("o", "o", "O", "\\"),
                ch("p", "p", "P", "|"),
            ]},
            {"keys": [
                ch("a", "a", "A", ";"), ch("s", "s", "S", ":"), ch("d", "d", "D", "'"),
                ch("f", "f", "F", "\""), ch("g", "g", "G", "<"), ch("h", "h", "H", ">"),
                ch("j", "j", "J", "("), ch("k", "k", "K", ")"), ch("l", "l", "L", "?"),
                ch("semi", ";", ":", ":"),
            ]},
            {"keys": [
                mod("shift", "⇧", "MOD_SHIFT", width=1.5, a11y="Shift"),
                ch("z", "z", "Z"), ch("x", "x", "X"), ch("c", "c", "C"), ch("v", "v", "V"),
                ch("b", "b", "B"), ch("n", "n", "N"), ch("m", "m", "M"),
                fn("bksp", "⌫", "KEY_BACKSPACE", width=1.5, repeatable=True, a11y="Backspace"),
            ]},
            {"keys": [
                mod("fn", "Fn", "MOD_FN", width=1.35, a11y="Function layer"),
                ch("lbrack", "[", "{", "{", width=0.95, a11y="Left bracket"),
                ch("rbrack", "]", "}", "}", width=0.95, a11y="Right bracket"),
                fn("space", "Space", "KEY_SPACE", width=3.35, repeatable=True, a11y="Space"),
                ch("bslash", "/", "\\", "\\", width=0.95, a11y="Slash"),
                ch("dot", ".", width=0.95, a11y="Period"),
                fn("enter", "↵", "KEY_ENTER", width=1.5, a11y="Enter"),
            ]},
        ],
    }


def main():
    layouts = [
        build_wizard_portrait_adaptive(),
        build_wizard_14u(),
        build_fn_layer(build_wizard_14u(), "wizard_fn"),
        build_fn_layer(build_wizard_portrait_adaptive(), "wizard_portrait_fn"),
        build_fn_layer(build_terminal_portrait(), "terminal_fn"),
        build_everyday_portrait(),
        build_everyday_symbols(),
        build_terminal_portrait(),
    ]
    # Validate unique IDs within each layout
    for lay in layouts:
        seen = set()
        for row in lay["rows"]:
            for key in row["keys"]:
                kid = key["id"]
                assert kid not in seen, f"Duplicate key id {kid} in {lay['id']}"
                seen.add(kid)
    payload = {"schemaVersion": 1, "layouts": layouts}
    OUT.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Wrote {OUT} ({len(layouts)} layouts validated)")


if __name__ == "__main__":
    main()
