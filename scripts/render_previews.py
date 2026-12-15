#!/usr/bin/env python3
"""
Wizards Keyboard — Phase 1 Visual Design Preview Generator
Generates high-DPI static visual boards using headless Chromium.
"""

import os
import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "assets" / "previews"
OUT_DIR.mkdir(parents=True, exist_ok=True)

# Verified EthernetWizard Design Tokens (from docs/architecture-review.md)
BASE_CSS = """
* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}
:root {
  --bg-canvas: #050607;
  --bg-plate: #0a0a0a;
  --bg-fn: #1a1a1a;
  --bg-key: #252525;
  --bg-card: #121416;
  --border-quiet: #333333;
  --border-meaningful: #777777;
  --text-primary: #e0e0e0;
  --text-secondary: #9a9aa8;
  --accent: #00ff41;
  --accent-dim: rgba(0, 255, 65, 0.16);
  --accent-glow: rgba(0, 255, 65, 0.50);
  --cyan: #00ffff;
  --font-ui: 'Adwaita Sans', 'Noto Sans', 'Liberation Sans', sans-serif;
  --font-mono: 'JetBrainsMono Nerd Font', 'Adwaita Mono', 'Liberation Mono', monospace;
}
body {
  background: radial-gradient(circle at 20% 0%, #0d1610 0%, #050607 55%, #040506 100%);
  color: var(--text-primary);
  font-family: var(--font-ui);
  -webkit-font-smoothing: antialiased;
  overflow: hidden;
}
.board {
  width: 100%;
  height: 100%;
  padding: 36px 44px;
  display: flex;
  flex-direction: column;
  gap: 24px;
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  border-bottom: 1px solid #222824;
  padding-bottom: 16px;
}
.brand-eyebrow {
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--accent);
  margin-bottom: 6px;
}
.title {
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: #f2f5f3;
}
.subtitle {
  font-size: 13.5px;
  color: var(--text-secondary);
  margin-top: 4px;
}
.meta-pill {
  font-family: var(--font-mono);
  font-size: 11px;
  color: #b8c4bc;
  background: #121614;
  border: 1px solid #26332a;
  padding: 6px 12px;
  border-radius: 6px;
}
.meta-pill strong {
  color: var(--accent);
}
/* Device Frames */
.phone-frame {
  width: 392px;
  background: #0d0e10;
  border: 2px solid #2a2f2c;
  border-radius: 34px;
  padding: 12px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.72), 0 0 0 1px rgba(255,255,255,0.03) inset;
  display: flex;
  flex-direction: column;
}
.phone-screen {
  background: #0a0b0c;
  border-radius: 24px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  border: 1px solid #1b1e1d;
}
.status-bar {
  height: 28px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-family: var(--font-mono);
  font-size: 11px;
  color: #b0b8b3;
  background: #0d0f10;
}
.app-area {
  padding: 14px 16px;
  min-height: 156px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  background: #0c0e0f;
}
/* Keyboard Container */
.kbd-shell {
  background: var(--bg-plate);
  border-top: 1px solid #242a26;
  padding: 6px 5px 10px 5px;
  position: relative;
}
.kbd-shell.enchanted {
  border-top: 1.5px solid transparent;
  background:
    linear-gradient(#0a0a0a, #0a0a0a) padding-box,
    linear-gradient(90deg, #1a241d 0%, #00ff41 35%, #00ffff 55%, #00ff41 72%, #1a241d 100%) border-box;
  box-shadow: 0 -4px 18px rgba(0, 255, 65, 0.14);
}
.kbd-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
  padding: 2px 3px 6px 3px;
}
.mode-chip {
  font-family: var(--font-mono);
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: var(--accent);
  background: rgba(0, 255, 65, 0.10);
  border: 1px solid rgba(0, 255, 65, 0.42);
  border-radius: 4px;
  padding: 3px 7px;
  white-space: nowrap;
}
.kbd-rows {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.kbd-row {
  display: flex;
  gap: 4px;
  width: 100%;
}
.key {
  background: var(--bg-key);
  border: 1px solid #353a37;
  border-radius: 6px;
  height: 40px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
  color: var(--text-primary);
  font-family: var(--font-mono);
  font-size: 14px;
  font-weight: 500;
  box-shadow: 0 1px 0 rgba(255,255,255,0.04) inset, 0 2px 3px rgba(0,0,0,0.45);
  user-select: none;
}
.key.fn {
  background: var(--bg-fn);
  border-color: #2c312e;
  color: #cfd6d2;
  font-size: 11px;
  font-weight: 600;
}
.key.compact {
  height: 30px;
  font-size: 10.5px;
  border-radius: 5px;
}
.key.dense {
  height: 34px;
  font-size: 11px;
  border-radius: 4px;
}
.key.dense.fn {
  font-size: 8.5px;
}
.key .sub {
  position: absolute;
  top: 2px;
  right: 4px;
  font-size: 8.5px;
  color: var(--text-secondary);
  font-weight: 400;
}
.key.dense .sub {
  font-size: 7px;
  top: 1px;
  right: 2px;
}
.key.accent-enter {
  background: linear-gradient(180deg, #16331e 0%, #102416 100%);
  border-color: rgba(0, 255, 65, 0.55);
  color: var(--accent);
}
/* Active / Illuminated States */
.key.pressed {
  background: linear-gradient(180deg, #1b3622 0%, #15261a 100%);
  border: 1.5px solid var(--accent);
  color: #ffffff;
  transform: translateY(1px) scale(0.97);
  box-shadow: 0 0 14px rgba(0, 255, 65, 0.55), 0 0 4px rgba(0, 255, 255, 0.35) inset;
}
.key.neighbor {
  border-color: rgba(0, 255, 65, 0.45);
  box-shadow: 0 0 8px rgba(0, 255, 65, 0.16);
}
.key.latched {
  background: #14281a;
  border: 1.5px solid var(--accent);
  color: var(--accent);
  box-shadow: 0 0 10px rgba(0, 255, 65, 0.35);
}
.key.latched::after {
  content: "";
  position: absolute;
  bottom: 3px;
  left: 22%;
  right: 22%;
  height: 2px;
  border-radius: 2px;
  background: var(--accent);
}
.key.locked {
  background: #193822;
  border: 1.5px solid var(--accent);
  color: #eaffef;
  box-shadow: 0 0 14px rgba(0, 255, 65, 0.45);
}
.key.locked::after {
  content: "";
  position: absolute;
  bottom: 3px;
  left: 14%;
  right: 14%;
  height: 3px;
  border-radius: 2px;
  background: var(--accent);
}
.lock-badge {
  position: absolute;
  top: 2px;
  left: 3px;
  font-size: 7.5px;
  color: var(--accent);
}
/* Info / Spec Cards */
.card {
  background: var(--bg-card);
  border: 1px solid #242a26;
  border-radius: 10px;
  padding: 16px 18px;
}
.card h3 {
  font-family: var(--font-mono);
  font-size: 12px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--accent);
  margin-bottom: 10px;
}
.card p, .card li {
  font-size: 12.5px;
  line-height: 1.55;
  color: #c7d0ca;
}
.card ul {
  padding-left: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.badge-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 10px;
}
.tag {
  font-family: var(--font-mono);
  font-size: 10.5px;
  padding: 3px 8px;
  border-radius: 4px;
  background: #181d1a;
  border: 1px solid #2d3831;
  color: #d0dbd3;
}
.tag.good {
  border-color: rgba(0, 255, 65, 0.45);
  color: var(--accent);
  background: rgba(0, 255, 65, 0.08);
}
.tag.warn {
  border-color: rgba(255, 190, 60, 0.45);
  color: #ffc857;
  background: rgba(255, 190, 60, 0.08);
}
.nav-pill {
  width: 108px;
  height: 4px;
  border-radius: 4px;
  background: #3a403d;
  margin: 8px auto 2px auto;
}
"""


def render_html_to_png(html: str, out_path: Path, width: int, height: int, scale: int = 2):
    with tempfile.NamedTemporaryFile("w", suffix=".html", delete=False, encoding="utf-8") as f:
        f.write(html)
        tmp_path = f.name
    try:
        cmd = [
            "chromium",
            "--headless=new",
            "--disable-gpu",
            "--no-sandbox",
            f"--window-size={width},{height}",
            f"--force-device-scale-factor={scale}",
            f"--screenshot={out_path}",
            f"file://{tmp_path}",
        ]
        subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        print(f"Rendered {out_path.name} ({width*scale}x{height*scale})")
    finally:
        os.unlink(tmp_path)


def k(label, sub="", flex=1.0, cls="", badge=""):
    sub_html = f'<span class="sub">{sub}</span>' if sub else ""
    badge_html = f'<span class="lock-badge">{badge}</span>' if badge else ""
    return f'<div class="key {cls}" style="flex:{flex}">{badge_html}{sub_html}<span>{label}</span></div>'


def row_html(keys, gap=4):
    return f'<div class="kbd-row" style="gap:{gap}px">' + "".join(keys) + "</div>"


def wrap_page(body_html: str, extra_css: str = "") -> str:
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<style>
{BASE_CSS}
{extra_css}
</style>
</head>
<body>
{body_html}
</body>
</html>
"""


def build_board_01_wizard_portrait():
    """Board 01: Wizard Mode Portrait — Recommended 10-col Adaptive vs Dense 14-unit Hacker's Grid"""
    # Left phone: Recommended 10-column Adaptive Wizard Portrait
    util_row = row_html([
        k("Esc", flex=1.0, cls="fn compact"),
        k("Tab", flex=1.0, cls="fn compact"),
        k("Ctrl", flex=1.1, cls="fn compact latched"),
        k("Alt", flex=1.0, cls="fn compact"),
        k("Super", flex=1.15, cls="fn compact"),
        k("◀", flex=0.85, cls="fn compact"),
        k("▲", flex=0.85, cls="fn compact"),
        k("▼", flex=0.85, cls="fn compact"),
        k("▶", flex=0.85, cls="fn compact"),
    ], gap=3)

    num_row = row_html([
        k("1", "!"), k("2", "@"), k("3", "#"), k("4", "$"), k("5", "%"),
        k("6", "^"), k("7", "&"), k("8", "*"), k("9", "("), k("0", ")"),
    ])
    q_row = row_html([
        k("Q", "`"), k("W", "~"), k("E", "-"), k("R", "="), k("T", "["),
        k("Y", "]"), k("U", "\\"), k("I", ";"), k("O", "'"), k("P", "/"),
    ])
    a_row = row_html([
        '<div style="flex:0.45"></div>',
        k("A"), k("S"), k("D", cls="neighbor"), k("F", cls="pressed"), k("G", cls="neighbor"),
        k("H"), k("J"), k("K"), k("L"),
        '<div style="flex:0.45"></div>',
    ])
    z_row = row_html([
        k("⇧", flex=1.45, cls="fn"),
        k("Z"), k("X"), k("C"), k("V"), k("B"), k("N"), k("M"),
        k("⌫", flex=1.55, cls="fn"),
    ])
    bot_row = row_html([
        k("Fn", flex=1.25, cls="fn"),
        k("🌐", flex=1.0, cls="fn"),
        k(",", "<", flex=0.9),
        k("Space", flex=3.45),
        k(".", ">", flex=0.9),
        k("-", "_", flex=0.9),
        k("↵", flex=1.6, cls="fn accent-enter"),
    ])

    build_portrait_layer_study(util_row, num_row, q_row, a_row, z_row, bot_row)

    # Right phone: Dense 14-unit Hacker's Keyboard Portrait Grid
    d_r1 = row_html([
        k("`", "~", cls="dense"), k("1", "!", cls="dense"), k("2", "@", cls="dense"),
        k("3", "#", cls="dense"), k("4", "$", cls="dense"), k("5", "%", cls="dense"),
        k("6", "^", cls="dense"), k("7", "&", cls="dense"), k("8", "*", cls="dense"),
        k("9", "(", cls="dense"), k("0", ")", cls="dense"), k("-", "_", cls="dense"),
        k("=", "+", cls="dense"), k("⌫", cls="dense fn"),
    ], gap=2)
    d_r2 = row_html([
        k("Tab", flex=1.25, cls="dense fn"),
        k("Q", cls="dense"), k("W", cls="dense"), k("E", cls="dense"), k("R", cls="dense"),
        k("T", cls="dense"), k("Y", cls="dense"), k("U", cls="dense"), k("I", cls="dense"),
        k("O", cls="dense"), k("P", cls="dense"),
        k("[", "{", flex=0.9, cls="dense"), k("]", "}", flex=0.9, cls="dense"),
        k("\\", "|", flex=0.95, cls="dense"),
    ], gap=2)
    d_r3 = row_html([
        k("Ctrl", flex=1.35, cls="dense fn latched"),
        k("A", cls="dense"), k("S", cls="dense"), k("D", cls="dense"), k("F", cls="dense"),
        k("G", cls="dense"), k("H", cls="dense"), k("J", cls="dense"), k("K", cls="dense"),
        k("L", cls="dense"), k(";", ":", cls="dense"), k("'", "\"", cls="dense"),
        k("↵", flex=1.65, cls="dense fn accent-enter"),
    ], gap=2)
    d_r4 = row_html([
        k("⇧", flex=1.5, cls="dense fn"),
        k("Z", cls="dense"), k("X", cls="dense"), k("C", cls="dense"), k("V", cls="dense"),
        k("B", cls="dense"), k("N", cls="dense"), k("M", cls="dense"),
        k(",", "<", cls="dense"), k(".", ">", cls="dense"), k("/", "?", cls="dense"),
        k("▲", cls="dense fn"), k("⇧", flex=1.5, cls="dense fn"),
    ], gap=2)
    d_r5 = row_html([
        k("Esc", flex=1.1, cls="dense fn"), k("🌐", flex=1.0, cls="dense fn"),
        k("Alt", flex=1.1, cls="dense fn"), k("Sup", flex=1.1, cls="dense fn"),
        k("Space", flex=4.6, cls="dense"),
        k("Fn", flex=1.1, cls="dense fn"),
        k("◀", cls="dense fn"), k("▼", cls="dense fn"), k("▶", cls="dense fn"),
        k("Del", cls="dense fn"),
    ], gap=2)

    body = f"""
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 01</div>
          <div class="title">Wizard Mode — Portrait Layout Comparison</div>
          <div class="subtitle">Comparing the recommended 10-column adaptive portrait layout against the classic 14-unit Hacker’s Keyboard grid at 360 dp phone width.</div>
        </div>
        <div class="meta-pill">Theme: <strong>EthernetWizard</strong> · Width: <strong>360 dp</strong></div>
      </div>

      <div style="display:flex; gap:32px; align-items:flex-start; flex:1;">
        <!-- Phone 1: Recommended -->
        <div style="display:flex; flex-direction:column; gap:12px; align-items:center;">
          <div class="phone-frame">
            <div class="phone-screen">
              <div class="status-bar"><span>18:30</span><span>5G · 94%</span></div>
              <div class="app-area">
                <div style="font-family:var(--font-mono); font-size:11px; color:#77847c;">NOTES · SCRATCHPAD</div>
                <div style="font-family:var(--font-mono); font-size:13px; line-height:1.6; color:#dce4df;">
                  <div>const host = "ew-edge-01";</div>
                  <div>ssh -i ~/.ssh/ew_ed25519 root@<span style="color:var(--accent);">|</span></div>
                </div>
                <div style="font-size:10.5px; color:#6d7871;">Ctrl latched · tap F to find</div>
              </div>
              <div class="kbd-shell enchanted">
                <div class="kbd-strip">
                  <span class="mode-chip">WIZARD ▾</span>
                  <span style="font-family:var(--font-mono); font-size:9.5px; color:#7f8c84;">CTRL LATCHED · 10-COL ADAPTIVE</span>
                  <span style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8;">⚙</span>
                </div>
                <div class="kbd-rows">
                  {util_row}
                  {num_row}
                  {q_row}
                  {a_row}
                  {z_row}
                  {bot_row}
                </div>
                <div class="nav-pill"></div>
              </div>
            </div>
          </div>
          <div class="tag good">RECOMMENDED DEFAULT · ~34.5 dp key width</div>
        </div>

        <!-- Phone 2: Dense 14-unit -->
        <div style="display:flex; flex-direction:column; gap:12px; align-items:center;">
          <div class="phone-frame">
            <div class="phone-screen">
              <div class="status-bar"><span>18:30</span><span>5G · 94%</span></div>
              <div class="app-area" style="min-height:208px;">
                <div style="font-family:var(--font-mono); font-size:11px; color:#77847c;">NOTES · SCRATCHPAD</div>
                <div style="font-family:var(--font-mono); font-size:13px; line-height:1.6; color:#dce4df;">
                  <div>const host = "ew-edge-01";</div>
                  <div>ssh -i ~/.ssh/ew_ed25519 root@<span style="color:var(--accent);">|</span></div>
                </div>
                <div style="font-size:10.5px; color:#6d7871;">Full 14-unit PC grid · optional density mode</div>
              </div>
              <div class="kbd-shell">
                <div class="kbd-strip">
                  <span class="mode-chip">WIZARD 14U ▾</span>
                  <span style="font-family:var(--font-mono); font-size:9.5px; color:#7f8c84;">CLASSIC HACKER'S 5-ROW</span>
                  <span style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8;">⚙</span>
                </div>
                <div class="kbd-rows" style="gap:4px;">
                  {d_r1}
                  {d_r2}
                  {d_r3}
                  {d_r4}
                  {d_r5}
                </div>
                <div class="nav-pill"></div>
              </div>
            </div>
          </div>
          <div class="tag warn">OPT-IN DENSITY CHOICE · ~24.8 dp key width</div>
        </div>

        <!-- Right column: Decision notes -->
        <div style="flex:1; display:flex; flex-direction:column; gap:16px;">
          <div class="card">
            <h3>Ergonomic Rationale</h3>
            <ul>
              <li><strong>Dedicated number row</strong> preserved on both portrait options for fast numeric and symbol entry.</li>
              <li><strong>10-column adaptive default</strong> keeps thumb targets near 34–36 dp on a 360 dp phone while keeping <code>Esc</code>, <code>Tab</code>, <code>Ctrl</code>, <code>Alt</code>, <code>Super</code>, and arrows one tap away.</li>
              <li><strong>14-unit dense mode</strong> remains an opt-in setting for power users and wide phones who want exact Hacker’s Keyboard muscle memory in portrait.</li>
              <li><strong>Fn page</strong> provides one-tap access to <code>F1–F12</code>, <code>Home/End</code>, <code>PgUp/PgDn</code>, <code>Ins/Del</code>, and numpad without crowding portrait keys.</li>
            </ul>
          </div>
          <div class="card">
            <h3>Active Visual Details Shown</h3>
            <ul>
              <li><strong>Arcane Glow</strong> on pressed <code>F</code> key with subtle physical compression and border illumination.</li>
              <li><strong>Spell Pulse</strong> gently lighting adjacent <code>D</code> and <code>G</code> borders.</li>
              <li><strong>Modifier Illumination</strong> on latched <code>Ctrl</code> with green outline + non-color underline bar.</li>
              <li><strong>Enchanted Border</strong> along the top perimeter of the recommended keyboard.</li>
            </ul>
            <div class="badge-row">
              <span class="tag good">11.61:1 Primary Legend</span>
              <span class="tag good">5.52:1 Sub Legend</span>
              <span class="tag">OS Switch Always Visible</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body), OUT_DIR / "01-wizard-mode-portrait.png", 1320, 820)


def build_portrait_layer_study(utilities, numbers, qwerty, home, shift, bottom):
    """Compare a chord across layers at identical portrait dimensions."""
    def function_row(start, navigation, digits):
        functions = [k(f"F{i}", cls="fn") for i in range(start, start + 4)]
        return row_html(functions + [k(label, cls="fn") for label in navigation]
                        + [k(digit) for digit in digits])

    active_bottom = bottom.replace(k("Fn", flex=1.25, cls="fn"),
                                   k("Fn", flex=1.25, cls="fn latched"))
    layers = [
        ("Letters", [utilities, numbers, qwerty, home, shift, bottom]),
        ("Function layer", [
            utilities,
            function_row(1, ["Ins", "Home", "PgUp"], "789"),
            function_row(5, ["Del", "End", "PgDn"], "456"),
            function_row(9, ["Caps", "×", "÷"], "123"),
            row_html([k("⇧", flex=1.45, cls="fn"), k("0", flex=2), k("."),
                      k("+"), k("−"), k("="), k("/"), k("⌫", flex=1.55, cls="fn")]),
            active_bottom,
        ]),
    ]
    panels = []
    for name, rows in layers:
        panels.append(f"""
          <section><h3>{name}</h3>
            <div class="kbd-shell">
              <div class="kbd-strip"><span class="mode-chip">WIZARD ▾</span>
                <span>Ctrl + {("F" if name == "Letters" else "Fn")}</span></div>
              <div class="kbd-rows">{"".join(rows)}</div>
            </div>
          </section>""")
    body = f"""
      <main class="board">
        <div class="brand-eyebrow">EthernetWizard · Wizard mode · Android portrait</div>
        <div class="title">One thumb position for both layers</div>
        <div class="pair">{"".join(panels)}</div>
        <p>Tap Fn for one key, double-tap to lock, or hold it while pressing a second key.</p>
        <p class="note">The top controls and bottom row stay in place. Ctrl and Fn can be combined in compatible editors.</p>
      </main>"""
    style = """
      .pair {display:grid;grid-template-columns:1fr 1fr;gap:28px}
      section {min-width:0}
      h3 {margin:0 0 14px;font-size:18px}
      .kbd-shell {border:1px solid #454848;border-radius:14px;padding:12px}
      .kbd-strip {font:12px var(--font-mono);color:var(--accent)}
      .key {height:48px}
      .key.fn {font-size:11px}
      .key.compact {height:36px}
      .board {gap:18px}
      .note {color:#b9bac4;font-size:14px}
    """
    render_html_to_png(wrap_page(body, style), OUT_DIR / "09-portrait-fn.png", 1060, 636)


def build_board_02_wizard_landscape():
    """Board 02: Wizard Mode Landscape — Full 14-unit 5-row Hacker's Keyboard + Fn Layer"""
    # Primary 5-row 14-unit layout
    r1 = row_html([
        k("`", "~"), k("1", "!"), k("2", "@"), k("3", "#"), k("4", "$"),
        k("5", "%"), k("6", "^"), k("7", "&"), k("8", "*"), k("9", "("),
        k("0", ")"), k("-", "_"), k("=", "+"), k("⌫", cls="fn"),
    ], gap=5)
    r2 = row_html([
        k("Tab", flex=1.25, cls="fn"),
        k("Q"), k("W"), k("E"), k("R"), k("T"), k("Y"), k("U"), k("I"), k("O"), k("P"),
        k("[", "{", flex=0.9), k("]", "}", flex=0.9), k("\\", "|", flex=0.95),
    ], gap=5)
    r3 = row_html([
        k("Ctrl", flex=1.35, cls="fn latched"),
        k("A"), k("S"), k("D"), k("F"), k("G"), k("H"), k("J"), k("K"), k("L"),
        k(";", ":"), k("'", "\""), k("Enter ↵", flex=1.65, cls="fn accent-enter"),
    ], gap=5)
    r4 = row_html([
        k("Shift ⇧", flex=1.5, cls="fn"),
        k("Z"), k("X"), k("C", cls="pressed"), k("V", cls="neighbor"), k("B"), k("N"), k("M"),
        k(",", "<"), k(".", ">"), k("/", "?"), k("▲", cls="fn"), k("Shift ⇧", flex=1.5, cls="fn"),
    ], gap=5)
    r5 = row_html([
        k("Esc", flex=1.1, cls="fn"), k("🌐", flex=1.0, cls="fn"),
        k("Alt", flex=1.1, cls="fn"), k("Super", flex=1.1, cls="fn"),
        k("Space", flex=4.6),
        k("Fn", flex=1.1, cls="fn"),
        k("◀", cls="fn"), k("▼", cls="fn"), k("▶", cls="fn"), k("Del", cls="fn"),
    ], gap=5)

    # Fn Layer (Hacker's Keyboard landmark block: F1-F12 4x3 + Nav cluster + Numpad)
    fn_r1 = row_html([
        k("F1", cls="fn"), k("F2", cls="fn"), k("F3", cls="fn"), k("F4", cls="fn"),
        '<div style="flex:0.25"></div>',
        k("Ins", cls="fn"), k("Home", cls="fn"), k("PgUp", cls="fn"),
        '<div style="flex:0.25"></div>',
        k("7"), k("8"), k("9"), k("/", cls="fn"), k("⌫", cls="fn"),
    ], gap=5)
    fn_r2 = row_html([
        k("F5", cls="fn"), k("F6", cls="fn"), k("F7", cls="fn"), k("F8", cls="fn"),
        '<div style="flex:0.25"></div>',
        k("Del", cls="fn"), k("End", cls="fn"), k("PgDn", cls="fn"),
        '<div style="flex:0.25"></div>',
        k("4"), k("5"), k("6"), k("*", cls="fn"), k("-", cls="fn"),
    ], gap=5)
    fn_r3 = row_html([
        k("F9", cls="fn"), k("F10", cls="fn"), k("F11", cls="fn"), k("F12", cls="fn"),
        '<div style="flex:0.25"></div>',
        k("Caps", cls="fn locked", badge="🔒"), k("ScrLk", cls="fn"), k("Pause", cls="fn"),
        '<div style="flex:0.25"></div>',
        k("1"), k("2"), k("3"), k("+", cls="fn"), k("Enter", cls="fn accent-enter"),
    ], gap=5)
    fn_r4 = row_html([
        k("Shift ⇧", flex=1.5, cls="fn"), k("Ctrl", cls="fn"),
        k("PrtSc", cls="fn"), k("←", cls="fn"), k("↑", cls="fn"),
        k("↓", cls="fn"), k("→", cls="fn"), k("Tab", cls="fn"),
        k("0", flex=2), k("."), k("="), k("Shift ⇧", flex=2, cls="fn"),
    ], gap=5)
    fn_r5 = r5.replace(k("Fn", flex=1.1, cls="fn"),
                       k("Fn", flex=1.1, cls="fn locked", badge="🔒"))

    body = f"""
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 02</div>
          <div class="title">Wizard Mode — Landscape 14-Unit Full PC Layout &amp; Fn Layer</div>
          <div class="subtitle">Preserves Hacker’s Keyboard landmark positions across 5 full rows in landscape and tablet widths, with a stable bottom bar when Fn is active.</div>
        </div>
        <div class="meta-pill">Geometry: <strong>14 Units × 5 Rows</strong> · Chord: <strong>Ctrl + C</strong></div>
      </div>

      <!-- Landscape Primary -->
      <div class="card" style="padding:14px 18px 16px 18px;">
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">
          <h3 style="margin:0;">Primary Layer — Landscape / Tablet (Full 14-Unit Grid)</h3>
          <span class="tag good">~54 dp/unit on 800 dp landscape · Ctrl+C chord active</span>
        </div>
        <div class="kbd-shell enchanted" style="border-radius:10px; padding:10px 10px 12px 10px;">
          <div class="kbd-strip" style="padding-bottom:8px;">
            <span class="mode-chip">WIZARD ▾</span>
            <span style="font-family:var(--font-mono); font-size:10.5px; color:#8d9c93;">ANDROID CONCEPT · CTRL LATCHED · HOST SUPPORT REQUIRED</span>
            <span style="font-family:var(--font-mono); font-size:10.5px; color:#9a9aa8;">LAYOUT · THEME · ⚙</span>
          </div>
          <div class="kbd-rows" style="gap:6px;">
            {r1}
            {r2}
            {r3}
            {r4}
            {r5}
          </div>
        </div>
      </div>

      <!-- Fn Layer -->
      <div class="card" style="padding:14px 18px 16px 18px;">
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">
          <h3 style="margin:0;">Fn Layer — F1–F12 Block, Navigation Cluster &amp; Numeric Pad</h3>
          <span class="tag">Bottom modifiers &amp; arrows stay pinned when holding or locking Fn</span>
        </div>
        <div class="kbd-shell" style="border-radius:10px; padding:10px 10px 12px 10px; border:1px solid #263029;">
          <div class="kbd-rows" style="gap:6px;">
            {fn_r1}
            {fn_r2}
            {fn_r3}
            {fn_r4}
            {fn_r5}
          </div>
        </div>
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body), OUT_DIR / "02-wizard-mode-landscape.png", 1360, 940)


def build_board_03_everyday_and_terminal():
    """Board 03: Everyday Mode Portrait & Board 04: Terminal Mode Portrait"""
    # --- Board 03: Everyday Mode ---
    e_q = row_html([k(c, str((i+1)%10)) for i, c in enumerate("QWERTYUIOP")])
    e_a = row_html([
        '<div style="flex:0.45"></div>',
        k("A"), k("S"), k("D"), k("F"), k("G"), k("H"), k("J"), k("K"), k("L"),
        '<div style="flex:0.45"></div>',
    ])
    e_z = row_html([
        k("⇧", flex=1.45, cls="fn"),
        k("Z"), k("X"), k("C"), k("V"), k("B"), k("N"), k("M"),
        k("⌫", flex=1.55, cls="fn"),
    ])
    e_b = row_html([
        k("?123", flex=1.35, cls="fn"),
        k("☺", flex=0.95, cls="fn"),
        k("🌐", flex=0.95, cls="fn"),
        k("Space", flex=4.1),
        k(".", ",", flex=0.95),
        k("↵", flex=1.7, cls="fn accent-enter"),
    ])

    body_03 = f"""
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 03</div>
          <div class="title">Everyday Mode — Compact Mobile Typing</div>
          <div class="subtitle">Streamlined 4-row layout for messaging, email, and browsing with optional offline lexicon suggestions and generous touch targets.</div>
        </div>
        <div class="meta-pill">Offline Only · <strong>Zero Cloud Sync</strong></div>
      </div>

      <div style="display:flex; gap:36px; align-items:flex-start; flex:1;">
        <div class="phone-frame">
          <div class="phone-screen">
            <div class="status-bar"><span>18:32</span><span>5G · 94%</span></div>
            <div class="app-area" style="min-height:244px;">
              <div style="display:flex; justify-content:space-between; border-bottom:1px solid #1d221f; padding-bottom:8px;">
                <span style="font-weight:600; font-size:13px;">Merlin · Signal</span>
                <span style="font-family:var(--font-mono); font-size:10px; color:var(--accent);">ENCRYPTED</span>
              </div>
              <div style="display:flex; flex-direction:column; gap:10px; margin:14px 0;">
                <div style="align-self:flex-start; background:#191d1b; border:1px solid #262e29; border-radius:12px 12px 12px 4px; padding:9px 12px; font-size:12.5px; max-width:85%;">
                  How is the new keyboard feeling on daily messages?
                </div>
                <div style="align-self:flex-end; background:#122819; border:1px solid rgba(0,255,65,0.35); border-radius:12px 12px 4px 12px; padding:9px 12px; font-size:12.5px; max-width:85%;">
                  Super crisp. Zero lag and one tap back to Wizard mode.
                </div>
              </div>
              <div style="background:#141716; border:1px solid #2a332d; border-radius:20px; padding:8px 14px; font-size:12.5px; color:#e0e0e0;">
                Forged in curio<span style="color:var(--accent);">|</span>
              </div>
            </div>
            <div class="kbd-shell enchanted">
              <!-- Suggestion strip -->
              <div class="kbd-strip" style="padding:3px 4px 7px 4px; border-bottom:1px solid #1a201c; margin-bottom:6px;">
                <span class="mode-chip">EVERYDAY ▾</span>
                <div style="display:flex; gap:6px; flex:1; justify-content:center; font-size:12px;">
                  <span style="color:#cfd6d2; background:#191e1b; padding:3px 10px; border-radius:5px; border:1px solid #2b342e;">curious</span>
                  <span style="color:var(--accent); background:#14281a; padding:3px 10px; border-radius:5px; border:1px solid rgba(0,255,65,0.45); font-weight:600;">curiosity</span>
                  <span style="color:#9a9aa8; padding:3px 8px;">curio</span>
                </div>
                <span style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8;">⚙</span>
              </div>
              <div class="kbd-rows" style="gap:6px;">
                {e_q}
                {e_a}
                {e_z}
                {e_b}
              </div>
              <div class="nav-pill"></div>
            </div>
          </div>
        </div>

        <div style="flex:1; display:flex; flex-direction:column; gap:16px;">
          <div class="card">
            <h3>Everyday Mode Priorities</h3>
            <ul>
              <li><strong>Generous key height (44 dp+)</strong> and broad spacebar for fast, low-error thumb typing.</li>
              <li><strong>Optional offline suggestions</strong> backed by a fixed, vetted lexicon. Corrections are single-tap undoable via Backspace.</li>
              <li><strong>Zero personal learning persistence</strong> — no keystroke history, no inferred passwords, and automatic suppression in password / OTP / URL / terminal fields.</li>
              <li><strong>Instant mode switching</strong> via the top-left <code>EVERYDAY ▾</code> chip to jump straight into Wizard or Terminal mode.</li>
            </ul>
          </div>
          <div class="card">
            <h3>Quick Access &amp; Accessibility</h3>
            <ul>
              <li>Long-press top row for digits <code>1–0</code> (or toggle dedicated number row in settings).</li>
              <li>Dedicated emoji picker key <code>☺</code> and OS-compliant keyboard switcher <code>🌐</code>.</li>
              <li>Full TalkBack &amp; VoiceOver support with <code>keyboardKey</code> traits and tap-accessible alternatives for every long-press symbol.</li>
            </ul>
            <div class="badge-row">
              <span class="tag good">Offline Lexicon</span>
              <span class="tag good">Auto-Suppressed in Passwords</span>
              <span class="tag">Android &amp; iOS Parity</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body_03), OUT_DIR / "03-everyday-mode-portrait.png", 1180, 780)

    # --- Board 04: Terminal Mode ---
    t_bar = row_html([
        k("Esc", flex=1.1, cls="fn compact"),
        k("Tab", flex=1.1, cls="fn compact"),
        k("Ctrl", flex=1.15, cls="fn compact latched"),
        k("Alt", flex=1.0, cls="fn compact"),
        k("|", flex=0.85, cls="compact"),
        k("~", flex=0.85, cls="compact"),
        k("/", flex=0.85, cls="compact"),
        k("-", flex=0.85, cls="compact"),
        k("◀", flex=0.8, cls="fn compact"),
        k("▲", flex=0.8, cls="fn compact"),
        k("▼", flex=0.8, cls="fn compact"),
        k("▶", flex=0.8, cls="fn compact"),
    ], gap=3)
    t_num = row_html([
        k("1", "!"), k("2", "@"), k("3", "#"), k("4", "$"), k("5", "%"),
        k("6", "^"), k("7", "&"), k("8", "*"), k("9", "("), k("0", ")"),
    ])
    t_q = row_html([
        k("q", "`"), k("w", "~"), k("e", "_"), k("r", "="), k("t", "["),
        k("y", "]"), k("u", "{"), k("i", "}"), k("o", "\\"), k("p", "|"),
    ])
    t_a = row_html([
        k("a", ";"), k("s", ":"), k("d", "'"), k("f", "\""), k("g", "<"),
        k("h", ">"), k("j", "("), k("k", ")"), k("l", "?"), k(";", ":"),
    ])
    t_z = row_html([
        k("⇧", flex=1.35, cls="fn"),
        k("z"), k("x"), k("c", cls="pressed"), k("v", cls="neighbor"), k("b"), k("n"), k("m"),
        k("⌫", flex=1.65, cls="fn"),
    ])
    t_bot = row_html([
        k("Fn", flex=1.2, cls="fn"),
        k("🌐", flex=0.95, cls="fn"),
        k("[", "{", flex=0.85),
        k("]", "}", flex=0.85),
        k("Space", flex=2.9),
        k("/", "\\", flex=0.85),
        k(".", flex=0.85),
        k("↵", flex=1.55, cls="fn accent-enter"),
    ])

    body_04 = f"""
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 04</div>
          <div class="title">Terminal Mode — Termux, SSH &amp; Remote Administration</div>
          <div class="subtitle">Engineered for zero-friction shell commands, vim/tmux workflows, reliable modifier chords, and literal input with autocorrect disabled.</div>
        </div>
        <div class="meta-pill">Profile: <strong>Termux / SSH</strong> · Literal Input</div>
      </div>

      <div style="display:flex; gap:36px; align-items:flex-start; flex:1;">
        <div class="phone-frame">
          <div class="phone-screen">
            <div class="status-bar"><span>18:35</span><span>SSH · 93%</span></div>
            <div class="app-area" style="background:#060807; min-height:178px; font-family:var(--font-mono); font-size:11px; line-height:1.55;">
              <div>
                <div style="color:#6d8074;">Termux · session 0 · ew-core</div>
                <div style="color:#00ff41;">merlin@ew-node:~$ <span style="color:#e0e0e0;">journalctl -u wg-quick@wg0 -f</span></div>
                <div style="color:#9a9aa8;">Dec 13 18:34:58 wg0: handshake ok (14.2 ms)</div>
                <div style="color:#9a9aa8;">Dec 13 18:35:01 wg0: peer 10.42.0.7 active</div>
                <div style="color:#00ff41;">^C</div>
                <div style="color:#00ff41;">merlin@ew-node:~$ <span style="background:#00ff41; color:#060807;"> </span></div>
              </div>
              <div style="background:#102216; color:#00ff41; padding:2px 6px; font-size:9.5px; display:flex; justify-content:space-between; border-radius:3px;">
                <span>[0] 0:zsh* 1:htop</span>
                <span>ew-node 18:35</span>
              </div>
            </div>
            <div class="kbd-shell enchanted">
              <div class="kbd-strip">
                <span class="mode-chip">TERMINAL ▾</span>
                <span style="font-family:var(--font-mono); font-size:9.5px; color:#00ff41;">CTRL+C → KEY_EVENT</span>
                <span style="font-family:var(--font-mono); font-size:9.5px; color:#7f8c84;">AUTOCORRECT OFF</span>
              </div>
              <div class="kbd-rows">
                {t_bar}
                {t_num}
                {t_q}
                {t_a}
                {t_z}
                {t_bot}
              </div>
              <div class="nav-pill"></div>
            </div>
          </div>
        </div>

        <div style="flex:1; display:flex; flex-direction:column; gap:16px;">
          <div class="card">
            <h3>Terminal Engineering Highlights</h3>
            <ul>
              <li><strong>One-tap command strip</strong> puts <code>Esc</code>, <code>Tab</code>, <code>Ctrl</code>, <code>Alt</code>, <code>|</code>, <code>~</code>, <code>/</code>, <code>-</code>, and full directional arrows directly above the number row.</li>
              <li><strong>Literal, uncomposed input</strong> — autocorrect, auto-capitalization, and suggestions are strictly off so flags, regexes, and paths are never mangled.</li>
              <li><strong>Android genuine KeyEvents</strong> — balanced down/up events with exact meta state and timestamps for Termux, SSH clients, and raw <code>TYPE_NULL</code> editors.</li>
              <li><strong>Honest iOS behavior</strong> — hardware-only shortcuts are never faked on iOS; unsupported controls are hidden in standard iOS editors and only verified text-based conventions are offered.</li>
            </ul>
          </div>
          <div class="card">
            <h3>Punctuation &amp; Chord Ergonomics</h3>
            <ul>
              <li>Direct bottom-row access to <code>[</code>, <code>]</code>, <code>/</code>, and <code>.</code> with <code>{{</code>, <code>}}</code>, and <code>\\</code> via Shift or long-press.</li>
              <li>Supports both <strong>held multitouch chords</strong> (hold <code>Ctrl</code> + tap <code>C</code>) and <strong>sticky one-shot latch</strong> for single-hand SSH administration.</li>
            </ul>
            <div class="badge-row">
              <span class="tag good">Termux Verified Target</span>
              <span class="tag good">Multitouch + Sticky</span>
              <span class="tag">Zero Composing Lag</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body_04), OUT_DIR / "04-terminal-mode-portrait.png", 1180, 780)


if __name__ == "__main__":
    build_board_01_wizard_portrait()
    build_board_02_wizard_landscape()
    build_board_03_everyday_and_terminal()
