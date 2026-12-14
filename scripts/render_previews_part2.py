#!/usr/bin/env python3
"""
Wizards Keyboard — Phase 1 Visual Design Preview Generator (Part 2)
Generates Boards 05-08: Illumination & Modifiers, 7 Themes Showcase, Companion App, and App Icon.
"""

from pathlib import Path
from render_previews import BASE_CSS, OUT_DIR, render_html_to_png, wrap_page, k, row_html


def build_board_05_illumination_and_modifiers():
    """Board 05: Signature Effects (Arcane Glow, Spell Pulse, Enchanted Border) & Modifier States"""
    extra_css = """
    .effect-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 20px;
      flex: 1;
    }
    .key-demo-stage {
      background: #080a09;
      border: 1px solid #202823;
      border-radius: 10px;
      padding: 20px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 14px;
      position: relative;
      overflow: hidden;
    }
    .arcane-key {
      width: 96px;
      height: 78px;
      border-radius: 12px;
      background:
        linear-gradient(180deg, #1b3823 0%, #122417 100%) padding-box,
        conic-gradient(from 40deg, #00ff41, #00ffff, #00ff41, #194d26, #00ff41) border-box;
      border: 2.5px solid transparent;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      font-family: var(--font-mono);
      font-size: 28px;
      font-weight: 700;
      color: #ffffff;
      box-shadow: 0 0 26px rgba(0, 255, 65, 0.55), 0 0 10px rgba(0, 255, 255, 0.25), 0 3px 0 rgba(0,0,0,0.6);
      transform: translateY(2px) scale(0.96);
      position: relative;
    }
    .pulse-cluster {
      display: grid;
      grid-template-columns: repeat(3, 66px);
      gap: 8px;
      position: relative;
    }
    .pulse-ring {
      position: absolute;
      inset: -18px;
      background: radial-gradient(circle at center, rgba(0, 255, 65, 0.22) 0%, rgba(0, 255, 255, 0.08) 38%, transparent 70%);
      pointer-events: none;
    }
    .p-key {
      height: 52px;
      border-radius: 8px;
      background: #252525;
      border: 1px solid #353a37;
      display: flex;
      align-items: center;
      justify-content: center;
      font-family: var(--font-mono);
      font-size: 16px;
      color: #e0e0e0;
      z-index: 1;
    }
    .p-key.near {
      border-color: rgba(0, 255, 65, 0.50);
      box-shadow: 0 0 10px rgba(0, 255, 65, 0.18);
      background: #222a24;
    }
    .p-key.diag {
      border-color: rgba(0, 255, 65, 0.26);
    }
    .p-key.center {
      background: linear-gradient(180deg, #1b3823 0%, #122417 100%);
      border: 2px solid #00ff41;
      color: #fff;
      box-shadow: 0 0 18px rgba(0, 255, 65, 0.55);
      transform: scale(0.95);
    }
    .mod-row {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 12px;
      width: 100%;
    }
    .mod-cell {
      background: #0d100e;
      border: 1px solid #222924;
      border-radius: 8px;
      padding: 12px 10px;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
    }
    .mod-key {
      width: 82px;
      height: 44px;
      border-radius: 7px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-family: var(--font-mono);
      font-size: 13px;
      font-weight: 600;
      position: relative;
    }
    .mod-key.rest {
      background: #1a1a1a;
      border: 1px solid #333333;
      color: #cfd6d2;
    }
    .mod-key.latched {
      background: #14281a;
      border: 1.5px solid #00ff41;
      color: #00ff41;
      box-shadow: 0 0 12px rgba(0, 255, 65, 0.35);
    }
    .mod-key.latched::after {
      content: "";
      position: absolute;
      bottom: 4px; left: 22%; right: 22%;
      height: 2.5px; border-radius: 2px;
      background: #00ff41;
    }
    .mod-key.locked {
      background: #1b3c25;
      border: 2px solid #00ff41;
      color: #f0fff4;
      box-shadow: 0 0 16px rgba(0, 255, 65, 0.45);
    }
    .mod-key.locked::after {
      content: "";
      position: absolute;
      bottom: 4px; left: 14%; right: 14%;
      height: 3.5px; border-radius: 2px;
      background: #00ff41;
    }
    .mod-key.no-motion {
      background: #232a25;
      border: 2px solid #e0e0e0;
      color: #ffffff;
    }
    .mod-key.no-motion::after {
      content: "";
      position: absolute;
      bottom: 4px; left: 14%; right: 14%;
      height: 3.5px; border-radius: 2px;
      background: #e0e0e0;
    }
    .enchanted-frame {
      width: 100%;
      height: 92px;
      border-radius: 12px;
      border: 2px solid transparent;
      background:
        linear-gradient(#0c0e0d, #0c0e0d) padding-box,
        linear-gradient(105deg, #1b221e 0%, #1b221e 22%, #00ff41 44%, #00ffff 54%, #00ff41 64%, #1b221e 84%, #1b221e 100%) border-box;
      box-shadow: 0 0 22px rgba(0, 255, 65, 0.22);
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 10px;
      padding: 0 18px;
    }
    """

    body = """
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 05</div>
          <div class="title">Signature Illumination System &amp; Modifier State Language</div>
          <div class="subtitle">Precision electrical lighting inspired by modern AI/media interactions — fast, restrained, 60–120 FPS budgeted, and completely disableable.</div>
        </div>
        <div class="meta-pill">Frame Budget: <strong>≤ 16.7 ms (60 Hz)</strong> · Zero Idle Draw</div>
      </div>

      <div class="effect-grid">
        <!-- Panel 1: Arcane Glow -->
        <div class="card" style="display:flex; flex-direction:column; gap:12px;">
          <h3>1. Arcane Glow — Keypress Perimeter &amp; Compression</h3>
          <div class="key-demo-stage" style="flex:1;">
            <div style="display:flex; align-items:center; gap:36px;">
              <div style="text-align:center;">
                <div class="p-key" style="width:96px; height:78px; font-size:28px; border-radius:12px;">E</div>
                <div style="font-family:var(--font-mono); font-size:10.5px; color:#8d9991; margin-top:8px;">RESTING</div>
              </div>
              <div style="font-family:var(--font-mono); color:#00ff41; font-size:18px;">──▶</div>
              <div style="text-align:center;">
                <div class="arcane-key">E</div>
                <div style="font-family:var(--font-mono); font-size:10.5px; color:#00ff41; margin-top:8px;">PRESSED (0–180 ms)</div>
              </div>
            </div>
          </div>
          <p>On touch-down, a rotating emerald-to-cyan border gradient illuminates the keycap while the face compresses 4% with a controlled phosphor glow, returning smoothly to rest on release.</p>
        </div>

        <!-- Panel 2: Spell Pulse -->
        <div class="card" style="display:flex; flex-direction:column; gap:12px;">
          <h3>2. Spell Pulse — Neighbor Edge Illumination</h3>
          <div class="key-demo-stage" style="flex:1;">
            <div class="pulse-cluster">
              <div class="pulse-ring"></div>
              <div class="p-key diag">W</div>
              <div class="p-key near">E</div>
              <div class="p-key diag">R</div>
              <div class="p-key near">S</div>
              <div class="p-key center">D</div>
              <div class="p-key near">F</div>
              <div class="p-key diag">X</div>
              <div class="p-key near">C</div>
              <div class="p-key diag">V</div>
            </div>
          </div>
          <p>A subtle luminous ripple propagates outward across adjacent key edges (coalesced during rapid typing) so fast bursts remain calm and legible rather than flashing.</p>
        </div>

        <!-- Panel 3: Enchanted Border & Arcane Wake -->
        <div class="card" style="display:flex; flex-direction:column; gap:12px;">
          <h3>3. Enchanted Border &amp; Arcane Wake</h3>
          <div class="key-demo-stage" style="flex:1;">
            <div class="enchanted-frame">
              <div class="p-key" style="width:54px; height:40px; font-size:11px; background:#1a1a1a;">Esc</div>
              <div class="p-key" style="width:54px; height:40px; font-size:11px; background:#1a1a1a;">Ctrl</div>
              <div class="p-key" style="width:54px; height:40px; font-size:11px; background:#1a1a1a;">Alt</div>
              <div class="p-key" style="flex:1; height:40px; font-size:12px;">Space</div>
              <div class="p-key" style="width:54px; height:40px; font-size:11px; background:#1a1a1a;">Fn</div>
            </div>
            <div style="font-family:var(--font-mono); font-size:10.5px; color:#9a9aa8;">
              Circuit sweep: <span style="color:#00ff41;">#00ff41</span> → <span style="color:#00ffff;">#00ffff</span> → settles to dark graphite when idle
            </div>
          </div>
          <p><strong>Arcane Wake</strong> runs one non-blocking perimeter sweep when the keyboard opens (input is accepted at 0 ms). <strong>Enchanted Border</strong> moves gently during typing and stops completely at rest.</p>
        </div>

        <!-- Panel 4: Modifier Illumination & Accessibility -->
        <div class="card" style="display:flex; flex-direction:column; gap:12px;">
          <h3>4. Modifier Illumination &amp; Non-Color Indicators</h3>
          <div class="key-demo-stage" style="flex:1; padding:14px;">
            <div class="mod-row">
              <div class="mod-cell">
                <div class="mod-key rest">Ctrl</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8; text-align:center;">OFF / REST</div>
              </div>
              <div class="mod-cell">
                <div class="mod-key latched">Ctrl</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#00ff41; text-align:center;">LATCHED<br/>(1-shot bar)</div>
              </div>
              <div class="mod-cell">
                <div class="mod-key locked"><span class="lock-badge" style="font-size:9px; top:3px; left:5px;">🔒</span>Shift</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#eaffef; text-align:center;">LOCKED<br/>(lock + bar)</div>
              </div>
              <div class="mod-cell">
                <div class="mod-key no-motion"><span class="lock-badge" style="font-size:9px; top:3px; left:5px; color:#fff;">🔒</span>Caps</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#e0e0e0; text-align:center;">MOTION OFF<br/>(high contrast)</div>
              </div>
            </div>
          </div>
          <p>Every modifier state pairs luminance with non-color geometry (short underline for latched, thick underline + lock glyph for locked) and remains unmistakable with animations disabled.</p>
        </div>
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body, extra_css), OUT_DIR / "05-illumination-and-modifiers.png", 1320, 820)


def build_board_06_themes():
    """Board 06: Seven Official Themes Showcase"""
    themes = [
        ("EthernetWizard", "Default Official Theme", "#0a0a0a", "#1a1a1a", "#252525", "#353a37", "#e0e0e0", "#00ff41", "rgba(0,255,65,0.45)", "Glow ON"),
        ("Arcane", "Deep Purple + Violet", "#0b0712", "#191229", "#241b38", "#3d2f5c", "#ece6ff", "#a855f7", "rgba(168,85,247,0.48)", "Glow ON"),
        ("Overclock", "Black + Electric Cyan", "#06090f", "#111926", "#1a2538", "#2b3d59", "#e6f2ff", "#00e5ff", "rgba(0,229,255,0.45)", "Glow ON"),
        ("Ember", "Graphite + Red/Amber", "#0e0a09", "#1e1614", "#2b201d", "#473530", "#f5e9e4", "#ff6b2b", "rgba(255,107,43,0.48)", "Glow ON"),
        ("Ghost", "Minimal Monochrome", "#0c0c0d", "#1a1a1c", "#262629", "#3e3e44", "#f2f2f5", "#ffffff", "rgba(255,255,255,0.34)", "Subtle"),
        ("Obsidian", "Pure OLED Stealth", "#000000", "#080808", "#101010", "#222222", "#d4d4d8", "#3ddc84", "rgba(61,220,132,0.22)", "OLED Opt"),
        ("Classic Terminal", "Phosphor CRT · No Motion", "#040804", "#0a140a", "#0d1a0d", "#1e4d1e", "#33ff33", "#33ff33", "rgba(51,255,51,0.0)", "Motion OFF"),
    ]

    cards_html = []
    for name, desc, plate, fn_bg, key_bg, border, text, accent, glow, badge in themes:
        mini_kbd = f"""
        <div style="background:{plate}; border:1px solid {border}; border-radius:8px; padding:8px; display:flex; flex-direction:column; gap:5px; box-shadow:0 0 14px {glow.replace('0.45','0.12').replace('0.48','0.12')};">
          <div style="display:flex; gap:4px;">
            {''.join(f'<div style="flex:1; height:26px; background:{key_bg}; border:1px solid {border}; border-radius:4px; color:{text}; font-family:var(--font-mono); font-size:11px; display:flex; align-items:center; justify-content:center;">{c}</div>' for c in 'QWERTYUIOP')}
          </div>
          <div style="display:flex; gap:4px;">
            <div style="flex:1.2; height:26px; background:{fn_bg}; border:1.5px solid {accent}; border-radius:4px; color:{accent}; font-family:var(--font-mono); font-size:9.5px; font-weight:700; display:flex; align-items:center; justify-content:center; box-shadow:0 0 8px {glow}; position:relative;">Ctrl<span style="position:absolute; bottom:2px; left:24%; right:24%; height:2px; background:{accent};"></span></div>
            {''.join(f'<div style="flex:1; height:26px; background:{key_bg}; border:1px solid {border}; border-radius:4px; color:{text}; font-family:var(--font-mono); font-size:11px; display:flex; align-items:center; justify-content:center;">{c}</div>' for c in 'ASDFGHJ')}
            <div style="flex:1.3; height:26px; background:{fn_bg}; border:1px solid {accent}; border-radius:4px; color:{accent}; font-family:var(--font-mono); font-size:10px; display:flex; align-items:center; justify-content:center;">↵</div>
          </div>
          <div style="display:flex; gap:4px;">
            <div style="flex:1; height:26px; background:{fn_bg}; border:1px solid {border}; border-radius:4px; color:{text}; font-family:var(--font-mono); font-size:9.5px; display:flex; align-items:center; justify-content:center;">Esc</div>
            <div style="flex:1; height:26px; background:{fn_bg}; border:1px solid {border}; border-radius:4px; color:{text}; font-family:var(--font-mono); font-size:9.5px; display:flex; align-items:center; justify-content:center;">Alt</div>
            <div style="flex:4; height:26px; background:{key_bg}; border:1.5px solid {accent}; border-radius:4px; color:{text}; font-family:var(--font-mono); font-size:10px; display:flex; align-items:center; justify-content:center; box-shadow:0 0 12px {glow};">Space</div>
            <div style="flex:1; height:26px; background:{fn_bg}; border:1px solid {border}; border-radius:4px; color:{text}; font-family:var(--font-mono); font-size:9.5px; display:flex; align-items:center; justify-content:center;">Fn</div>
            <div style="flex:1; height:26px; background:{fn_bg}; border:1px solid {border}; border-radius:4px; color:{text}; font-family:var(--font-mono); font-size:9.5px; display:flex; align-items:center; justify-content:center;">◀▶</div>
          </div>
        </div>
        """
        cards_html.append(f"""
        <div class="card" style="padding:14px; display:flex; flex-direction:column; gap:10px;">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <div>
              <div style="font-size:15px; font-weight:700; color:#f0f4f1;">{name}</div>
              <div style="font-size:11.5px; color:#9a9aa8;">{desc}</div>
            </div>
            <span style="font-family:var(--font-mono); font-size:10px; padding:3px 7px; border-radius:4px; border:1px solid {accent}; color:{accent};">{badge}</span>
          </div>
          {mini_kbd}
          <div style="display:flex; gap:6px; align-items:center; font-family:var(--font-mono); font-size:9.5px; color:#8d9991;">
            <span style="display:inline-block; width:11px; height:11px; border-radius:3px; background:{plate}; border:1px solid #444;"></span>{plate}
            <span style="display:inline-block; width:11px; height:11px; border-radius:3px; background:{key_bg}; border:1px solid #444; margin-left:4px;"></span>{key_bg}
            <span style="display:inline-block; width:11px; height:11px; border-radius:3px; background:{accent}; margin-left:4px;"></span>{accent}
          </div>
        </div>
        """)

    # 8th slot: Custom Token Override Card
    cards_html.append("""
    <div class="card" style="padding:14px; display:flex; flex-direction:column; justify-content:space-between; border-style:dashed; border-color:rgba(0,255,65,0.4);">
      <div>
        <h3>Custom Token Overrides</h3>
        <p style="margin-bottom:8px;">All seven themes share one declarative token schema. Users can customize:</p>
        <ul>
          <li>Key surface, backplate, border, text &amp; glow colors</li>
          <li>Portrait &amp; landscape keyboard height</li>
          <li>Label font size, corner radius &amp; key spacing</li>
        </ul>
      </div>
      <div class="badge-row">
        <span class="tag good">Live Contrast Check</span>
        <span class="tag">1-Tap High-Contrast Reset</span>
      </div>
    </div>
    """)

    body = f"""
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 06</div>
          <div class="title">Design-Token Theme System — Seven Official Themes</div>
          <div class="subtitle">Every theme maps semantic roles (backplate, function surface, key surface, legend, accent, glow) without duplicating keyboard code.</div>
        </div>
        <div class="meta-pill">Architecture: <strong>Shared JSON Design Tokens</strong></div>
      </div>

      <div style="display:grid; grid-template-columns:repeat(4, 1fr); gap:16px; flex:1;">
        {''.join(cards_html)}
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body), OUT_DIR / "06-themes-showcase.png", 1420, 820)


def build_board_07_companion_app():
    """Board 07: Companion Settings Application (3 Mobile Screens)"""
    extra_css = """
    .app-phone {
      width: 348px;
      background: #0d0e10;
      border: 2px solid #2a2f2c;
      border-radius: 32px;
      padding: 11px;
      box-shadow: 0 22px 52px rgba(0,0,0,0.7);
    }
    .app-screen {
      background: #0a0b0c;
      border-radius: 22px;
      overflow: hidden;
      border: 1px solid #1b1f1d;
      height: 620px;
      display: flex;
      flex-direction: column;
    }
    .app-body {
      padding: 16px;
      display: flex;
      flex-direction: column;
      gap: 12px;
      flex: 1;
    }
    .ew-btn {
      background: linear-gradient(180deg, #163b21 0%, #0f2917 100%);
      border: 1px solid #00ff41;
      color: #eaffef;
      font-family: var(--font-mono);
      font-size: 12px;
      font-weight: 700;
      padding: 11px 14px;
      border-radius: 8px;
      text-align: center;
      box-shadow: 0 0 14px rgba(0,255,65,0.22);
    }
    .step-row {
      background: #131615;
      border: 1px solid #242b26;
      border-radius: 8px;
      padding: 10px 12px;
      display: flex;
      align-items: center;
      gap: 10px;
    }
    .step-num {
      width: 24px; height: 24px; border-radius: 6px;
      background: rgba(0,255,65,0.12);
      border: 1px solid rgba(0,255,65,0.45);
      color: #00ff41;
      font-family: var(--font-mono);
      font-size: 11px; font-weight: 700;
      display: flex; align-items: center; justify-content: center;
      flex-shrink: 0;
    }
    .setting-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 9px 11px;
      background: #131615;
      border: 1px solid #222924;
      border-radius: 8px;
      font-size: 12px;
    }
    .toggle {
      width: 36px; height: 20px; border-radius: 12px;
      background: #193d23; border: 1px solid #00ff41;
      position: relative;
    }
    .toggle::after {
      content: ""; position: absolute; right: 2px; top: 2px;
      width: 14px; height: 14px; border-radius: 50%;
      background: #00ff41;
    }
    .toggle.off {
      background: #222624; border-color: #3a403d;
    }
    .toggle.off::after {
      right: auto; left: 2px; background: #8a948e;
    }
    .slider-track {
      width: 100%; height: 5px; border-radius: 4px;
      background: #252b27; margin-top: 6px; position: relative;
    }
    .slider-fill {
      height: 100%; border-radius: 4px; background: linear-gradient(90deg, #00ff41, #00ffff);
    }
    .tab-bar {
      display: flex; justify-content: space-around;
      padding: 10px 8px 12px 8px;
      background: #0d100e;
      border-top: 1px solid #1e2420;
      font-family: var(--font-mono);
      font-size: 9.5px;
      color: #828e86;
    }
    .tab-bar .active { color: #00ff41; font-weight: 700; }
    """

    body = """
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 07</div>
          <div class="title">Companion Application — Onboarding, Live Sandbox &amp; Controls</div>
          <div class="subtitle">Native Jetpack Compose (Android) and SwiftUI (iOS) companion app with zero web wrappers and instant preference sync.</div>
        </div>
        <div class="meta-pill">Offline Only · <strong>Zero Permissions Required</strong></div>
      </div>

      <div style="display:flex; justify-content:space-between; gap:24px; align-items:flex-start; flex:1;">
        <!-- Screen 1: Welcome & Activation -->
        <div class="app-phone">
          <div class="app-screen">
            <div class="status-bar"><span>18:40</span><span>OFFLINE · 94%</span></div>
            <div class="app-body">
              <div style="padding:12px; border-radius:10px; background:linear-gradient(145deg, #101d14 0%, #0d100e 100%); border:1px solid rgba(0,255,65,0.35);">
                <div style="font-family:var(--font-mono); font-size:10px; color:#00ff41; letter-spacing:0.12em;">ETHERNETWIZARD</div>
                <div style="font-size:20px; font-weight:700; margin-top:4px;">Wizards Keyboard</div>
                <div style="font-size:11.5px; color:#9a9aa8; margin-top:4px;">Forged in curiosity. Wired for the impossible.</div>
              </div>

              <div style="font-family:var(--font-mono); font-size:10.5px; color:#8d9991; margin-top:2px;">ACTIVATION GUIDE</div>
              <div class="step-row">
                <div class="step-num">✓</div>
                <div>
                  <div style="font-size:12.5px; font-weight:600; color:#e0e0e0;">1. Enable in System Settings</div>
                  <div style="font-size:10.5px; color:#00ff41;">Enabled · Android IME registered</div>
                </div>
              </div>
              <div class="step-row" style="border-color:rgba(0,255,65,0.45);">
                <div class="step-num">2</div>
                <div>
                  <div style="font-size:12.5px; font-weight:600; color:#e0e0e0;">2. Select Wizards Keyboard</div>
                  <div style="font-size:10.5px; color:#9a9aa8;">Open system input method picker</div>
                </div>
              </div>
              <div class="step-row">
                <div class="step-num">3</div>
                <div>
                  <div style="font-size:12.5px; font-weight:600; color:#e0e0e0;">3. Verify in Sandbox</div>
                  <div style="font-size:10.5px; color:#9a9aa8;">Test Wizard, Everyday &amp; Terminal modes</div>
                </div>
              </div>

              <div class="ew-btn" style="margin-top:4px;">SWITCH INPUT METHOD</div>

              <div style="margin-top:auto; background:#111512; border:1px solid #222e26; border-radius:8px; padding:10px 12px;">
                <div style="font-family:var(--font-mono); font-size:10px; color:#00ff41;">PRIVACY GUARANTEE</div>
                <div style="font-size:11px; color:#b8c4bc; margin-top:3px; line-height:1.45;">
                  No INTERNET permission. No Full Access required on iOS. Zero keystroke logging, analytics, or clipboard monitoring.
                </div>
              </div>
            </div>
            <div class="tab-bar">
              <span class="active">SETUP</span><span>THEMES</span><span>EFFECTS</span><span>PRIVACY</span>
            </div>
          </div>
        </div>

        <!-- Screen 2: Live Test Area & Theme/Layout Selector -->
        <div class="app-phone">
          <div class="app-screen">
            <div class="status-bar"><span>18:40</span><span>OFFLINE · 94%</span></div>
            <div class="app-body">
              <div style="font-size:16px; font-weight:700;">Appearance &amp; Test Area</div>

              <div style="background:#0e1210; border:1px solid rgba(0,255,65,0.4); border-radius:8px; padding:10px 12px;">
                <div style="font-family:var(--font-mono); font-size:9.5px; color:#00ff41; margin-bottom:5px;">EPHEMERAL TEST SANDBOX (NEVER SAVED)</div>
                <div style="font-family:var(--font-mono); font-size:12px; color:#e0e0e0;">ssh merlin@ew-core -p 2222<span style="color:#00ff41;">|</span></div>
              </div>

              <div style="font-family:var(--font-mono); font-size:10px; color:#8d9991;">DEFAULT MODE</div>
              <div style="display:flex; gap:6px;">
                <div style="flex:1; text-align:center; padding:8px 4px; border-radius:6px; background:#14281a; border:1px solid #00ff41; color:#00ff41; font-family:var(--font-mono); font-size:10.5px; font-weight:700;">Wizard</div>
                <div style="flex:1; text-align:center; padding:8px 4px; border-radius:6px; background:#151817; border:1px solid #282e2a; color:#b8c2bc; font-family:var(--font-mono); font-size:10.5px;">Everyday</div>
                <div style="flex:1; text-align:center; padding:8px 4px; border-radius:6px; background:#151817; border:1px solid #282e2a; color:#b8c2bc; font-family:var(--font-mono); font-size:10.5px;">Terminal</div>
              </div>

              <div style="font-family:var(--font-mono); font-size:10px; color:#8d9991;">THEME PRESET</div>
              <div style="display:grid; grid-template-columns:1fr 1fr; gap:7px; font-size:11.5px;">
                <div style="padding:8px 10px; border-radius:6px; background:#132318; border:1px solid #00ff41; color:#eaffef; display:flex; align-items:center; gap:7px;"><span style="width:10px;height:10px;border-radius:50%;background:#00ff41;"></span>EthernetWizard</div>
                <div style="padding:8px 10px; border-radius:6px; background:#151817; border:1px solid #282e2a; color:#c8d0cb; display:flex; align-items:center; gap:7px;"><span style="width:10px;height:10px;border-radius:50%;background:#a855f7;"></span>Arcane</div>
                <div style="padding:8px 10px; border-radius:6px; background:#151817; border:1px solid #282e2a; color:#c8d0cb; display:flex; align-items:center; gap:7px;"><span style="width:10px;height:10px;border-radius:50%;background:#00e5ff;"></span>Overclock</div>
                <div style="padding:8px 10px; border-radius:6px; background:#151817; border:1px solid #282e2a; color:#c8d0cb; display:flex; align-items:center; gap:7px;"><span style="width:10px;height:10px;border-radius:50%;background:#ff6b2b;"></span>Ember</div>
                <div style="padding:8px 10px; border-radius:6px; background:#151817; border:1px solid #282e2a; color:#c8d0cb; display:flex; align-items:center; gap:7px;"><span style="width:10px;height:10px;border-radius:50%;background:#ffffff;"></span>Ghost</div>
                <div style="padding:8px 10px; border-radius:6px; background:#151817; border:1px solid #282e2a; color:#c8d0cb; display:flex; align-items:center; gap:7px;"><span style="width:10px;height:10px;border-radius:50%;background:#3ddc84;"></span>Obsidian</div>
              </div>

              <div style="background:#131615; border:1px solid #222924; border-radius:8px; padding:10px 12px;">
                <div style="display:flex; justify-content:space-between; font-size:11.5px;"><span>Keyboard Height (Portrait)</span><span style="font-family:var(--font-mono); color:#00ff41;">105%</span></div>
                <div class="slider-track"><div class="slider-fill" style="width:58%;"></div></div>
                <div style="display:flex; justify-content:space-between; font-size:11.5px; margin-top:10px;"><span>Corner Radius</span><span style="font-family:var(--font-mono); color:#00ff41;">6 dp</span></div>
                <div class="slider-track"><div class="slider-fill" style="width:42%;"></div></div>
              </div>
            </div>
            <div class="tab-bar">
              <span>SETUP</span><span class="active">THEMES</span><span>EFFECTS</span><span>PRIVACY</span>
            </div>
          </div>
        </div>

        <!-- Screen 3: Effects, Accessibility & Privacy -->
        <div class="app-phone">
          <div class="app-screen">
            <div class="status-bar"><span>18:40</span><span>OFFLINE · 94%</span></div>
            <div class="app-body">
              <div style="font-size:16px; font-weight:700;">Illumination &amp; Motion</div>

              <div class="setting-row"><span>Arcane Glow (Keypress)</span><div class="toggle"></div></div>
              <div class="setting-row"><span>Spell Pulse (Neighbor Edge)</span><div class="toggle"></div></div>
              <div class="setting-row"><span>Enchanted Border</span><div class="toggle"></div></div>
              <div class="setting-row"><span>Arcane Wake on Open</span><div class="toggle"></div></div>
              <div class="setting-row"><span>Keypress Haptics</span><div class="toggle"></div></div>
              <div class="setting-row"><span>Battery-Saving / Reduced Motion</span><div class="toggle off"></div></div>

              <div style="background:#131615; border:1px solid #222924; border-radius:8px; padding:10px 12px;">
                <div style="display:flex; justify-content:space-between; font-size:11.5px;"><span>Glow Intensity</span><span style="font-family:var(--font-mono); color:#00ff41;">70%</span></div>
                <div class="slider-track"><div class="slider-fill" style="width:70%;"></div></div>
                <div style="display:flex; justify-content:space-between; font-size:11.5px; margin-top:10px;"><span>Animation Speed</span><span style="font-family:var(--font-mono); color:#00ff41;">1.0×</span></div>
                <div class="slider-track"><div class="slider-fill" style="width:50%;"></div></div>
              </div>

              <div style="margin-top:auto; font-family:var(--font-mono); font-size:10px; color:#7c8880; display:flex; justify-content:space-between; padding-top:4px;">
                <span>v0.1.0-preview</span>
                <span>Open-Source Notices · About</span>
              </div>
            </div>
            <div class="tab-bar">
              <span>SETUP</span><span>THEMES</span><span class="active">EFFECTS</span><span>PRIVACY</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body, extra_css), OUT_DIR / "07-companion-app.png", 1220, 810)


def icon_svg(size=256):
    """Precision-engineered EthernetWizard Wizards Keyboard app icon (SVG)."""
    return f"""
    <svg width="{size}" height="{size}" viewBox="0 0 512 512" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <linearGradient id="bgGrad" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stop-color="#141916"/>
          <stop offset="55%" stop-color="#0a0c0b"/>
          <stop offset="100%" stop-color="#050706"/>
        </linearGradient>
        <linearGradient id="borderGlow" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stop-color="#00ff41"/>
          <stop offset="50%" stop-color="#00ffff"/>
          <stop offset="100%" stop-color="#00cc36"/>
        </linearGradient>
        <linearGradient id="keyCap" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#282d2a"/>
          <stop offset="100%" stop-color="#171b19"/>
        </linearGradient>
        <filter id="neon" x="-30%" y="-30%" width="160%" height="160%">
          <feGaussianBlur stdDeviation="8" result="blur"/>
          <feMerge>
            <feMergeNode in="blur"/>
            <feMergeNode in="SourceGraphic"/>
          </feMerge>
        </filter>
        <radialGradient id="ambient" cx="50%" cy="46%" r="48%">
          <stop offset="0%" stop-color="#00ff41" stop-opacity="0.22"/>
          <stop offset="100%" stop-color="#00ff41" stop-opacity="0"/>
        </radialGradient>
      </defs>
      <!-- Base Plate -->
      <rect width="512" height="512" fill="url(#bgGrad)"/>
      <rect width="512" height="512" fill="url(#ambient)"/>
      <!-- Subtle circuit traces -->
      <g stroke="#00ff41" stroke-opacity="0.16" stroke-width="3" fill="none" stroke-linecap="round">
        <path d="M 64 136 L 116 136 L 136 156"/>
        <path d="M 448 136 L 396 136 L 376 156"/>
        <path d="M 64 376 L 116 376 L 136 356"/>
        <path d="M 448 376 L 396 376 L 376 356"/>
        <circle cx="64" cy="136" r="5" fill="#00ff41" fill-opacity="0.35"/>
        <circle cx="448" cy="136" r="5" fill="#00ffff" fill-opacity="0.35"/>
        <circle cx="64" cy="376" r="5" fill="#00ff41" fill-opacity="0.35"/>
        <circle cx="448" cy="376" r="5" fill="#00ff41" fill-opacity="0.35"/>
      </g>
      <!-- Outer Keycap Bezel -->
      <rect x="92" y="92" width="328" height="328" rx="60" fill="#101311" stroke="url(#borderGlow)" stroke-width="7" filter="url(#neon)"/>
      <!-- Sculpted Keycap Top Dish -->
      <rect x="116" y="112" width="280" height="272" rx="44" fill="url(#keyCap)" stroke="#39443d" stroke-width="2.5"/>
      <!-- Precision Terminal/W Glyph -->
      <g filter="url(#neon)">
        <!-- Geometric W / Signal Wave -->
        <path d="M 164 188 L 200 302 L 256 218 L 312 302 L 348 188"
              fill="none" stroke="url(#borderGlow)" stroke-width="22"
              stroke-linecap="round" stroke-linejoin="round"/>
      </g>
      <!-- Active modifier indicator bar -->
      <rect x="206" y="340" width="100" height="10" rx="5" fill="#00ff41" filter="url(#neon)"/>
    </svg>
    """


def build_board_08_app_icon():
    """Board 08: Application Icon Showcase + standalone 1024x1024 master asset"""
    # Standalone 1024x1024 icon
    standalone_html = f"""<!DOCTYPE html><html><body style="margin:0;padding:0;overflow:hidden;">{icon_svg(512)}</body></html>"""
    render_html_to_png(standalone_html, OUT_DIR / "app-icon-1024.png", 512, 512, scale=2)

    body = f"""
    <div class="board">
      <div class="header">
        <div>
          <div class="brand-eyebrow">EthernetWizard · Phase 1 Visual Review · Board 08</div>
          <div class="title">Application Icon — Precision Keycap Mark</div>
          <div class="subtitle">A sculpted dark-graphite keycap with an illuminated geometric W / circuit glyph and active modifier bar. Zero fantasy clichés.</div>
        </div>
        <div class="meta-pill">Master Asset: <strong>1024×1024 PNG</strong> · Adaptive Ready</div>
      </div>

      <div style="display:grid; grid-template-columns:1.1fr 1fr; gap:24px; flex:1;">
        <!-- Master Mark -->
        <div class="card" style="display:flex; flex-direction:column; align-items:center; justify-content:center; gap:20px;">
          <div style="border-radius:64px; overflow:hidden; box-shadow:0 24px 60px rgba(0,0,0,0.8), 0 0 40px rgba(0,255,65,0.18);">
            {icon_svg(320)}
          </div>
          <div style="text-align:center;">
            <div style="font-size:18px; font-weight:700;">Wizards Keyboard</div>
            <div style="font-family:var(--font-mono); font-size:11.5px; color:#00ff41; margin-top:4px;">com.ethernetwizard.wizardskeyboard</div>
          </div>
        </div>

        <!-- Adaptive & Context Previews -->
        <div style="display:flex; flex-direction:column; gap:18px;">
          <div class="card">
            <h3>Android Adaptive Masks &amp; iOS Rounded Square</h3>
            <div style="display:flex; justify-content:space-around; align-items:center; padding:14px 0;">
              <div style="text-align:center;">
                <div style="width:92px; height:92px; border-radius:22px; overflow:hidden; margin:0 auto; box-shadow:0 8px 20px rgba(0,0,0,0.6);">{icon_svg(92)}</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8; margin-top:8px;">iOS / iPadOS</div>
              </div>
              <div style="text-align:center;">
                <div style="width:92px; height:92px; border-radius:50%; overflow:hidden; margin:0 auto; box-shadow:0 8px 20px rgba(0,0,0,0.6);">{icon_svg(92)}</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8; margin-top:8px;">Android Circle</div>
              </div>
              <div style="text-align:center;">
                <div style="width:92px; height:92px; border-radius:30px; overflow:hidden; margin:0 auto; box-shadow:0 8px 20px rgba(0,0,0,0.6);">{icon_svg(92)}</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8; margin-top:8px;">Android Squircle</div>
              </div>
              <div style="text-align:center;">
                <div style="width:52px; height:52px; border-radius:12px; overflow:hidden; margin:20px auto 0 auto; box-shadow:0 6px 14px rgba(0,0,0,0.6);">{icon_svg(52)}</div>
                <div style="font-family:var(--font-mono); font-size:10px; color:#9a9aa8; margin-top:8px;">Small Launcher</div>
              </div>
            </div>
          </div>

          <div class="card" style="display:grid; grid-template-columns:1fr 1fr; gap:14px;">
            <div style="background:#0d100e; border:1px solid #222924; border-radius:10px; padding:16px; display:flex; align-items:center; gap:14px;">
              <div style="width:56px; height:56px; border-radius:14px; overflow:hidden; flex-shrink:0;">{icon_svg(56)}</div>
              <div>
                <div style="font-size:13px; font-weight:600; color:#f0f4f1;">Wizards</div>
                <div style="font-size:10.5px; color:#8d9991;">Dark Home Screen</div>
              </div>
            </div>
            <div style="background:#e8ecea; border:1px solid #cfd6d2; border-radius:10px; padding:16px; display:flex; align-items:center; gap:14px;">
              <div style="width:56px; height:56px; border-radius:14px; overflow:hidden; flex-shrink:0; box-shadow:0 4px 12px rgba(0,0,0,0.22);">{icon_svg(56)}</div>
              <div>
                <div style="font-size:13px; font-weight:600; color:#111513;">Wizards</div>
                <div style="font-size:10.5px; color:#4f5a53;">Light Home Screen</div>
              </div>
            </div>
          </div>

          <div class="card">
            <h3>Icon Design Notes</h3>
            <ul>
              <li>Safe-zone centered geometric mark survives circle, squircle, teardrop, and rounded-square masks without clipping.</li>
              <li>High contrast silhouette stays recognizable down to 24 dp notification and settings badges.</li>
              <li>Pairs directly with the EthernetWizard phosphor-green wordmark and dark graphite surfaces.</li>
            </ul>
          </div>
        </div>
      </div>
    </div>
    """
    render_html_to_png(wrap_page(body), OUT_DIR / "08-app-icon.png", 1280, 760)


if __name__ == "__main__":
    build_board_05_illumination_and_modifiers()
    build_board_06_themes()
    build_board_07_companion_app()
    build_board_08_app_icon()
