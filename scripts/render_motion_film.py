#!/usr/bin/env python3
"""
Wizards Keyboard — Phase 1 Animated Motion Film Generator
Renders a 60 FPS demonstration of:
  1. Arcane Wake (keyboard open perimeter sweep)
  2. Arcane Glow + Spell Pulse (keypress illumination, compression & neighbor edge pulse)
  3. Enchanted Border (circuit-like perimeter gradient)
  4. Modifier Illumination (Ctrl latch -> Ctrl+C chord -> Shift lock -> settle to rest)
"""

import math
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "assets" / "previews"
OUT_DIR.mkdir(parents=True, exist_ok=True)

W, H = 1280, 720
FPS = 60
DURATION = 8.5
TOTAL_FRAMES = int(FPS * DURATION)

FONT_MONO_BOLD = "/usr/share/fonts/TTF/JetBrainsMonoNerdFont-Bold.ttf"
FONT_MONO_REG = "/usr/share/fonts/TTF/JetBrainsMonoNerdFont-Regular.ttf"
FONT_UI = "/usr/share/fonts/Adwaita/AdwaitaSans-Regular.ttf"

f_title = ImageFont.truetype(FONT_MONO_BOLD, 22)
f_sub = ImageFont.truetype(FONT_UI, 15)
f_hud = ImageFont.truetype(FONT_MONO_BOLD, 14)
f_term = ImageFont.truetype(FONT_MONO_REG, 19)
f_key = ImageFont.truetype(FONT_MONO_BOLD, 18)
f_key_fn = ImageFont.truetype(FONT_MONO_BOLD, 13)
f_key_sub = ImageFont.truetype(FONT_MONO_REG, 10)

# Verified EthernetWizard colors
C_BG = (5, 7, 6)
C_PLATE = (10, 10, 10)
C_KEY = (37, 37, 37)       # #252525
C_FN = (26, 26, 26)        # #1a1a1a
C_BORDER = (53, 58, 55)
C_TEXT = (224, 224, 224)   # #e0e0e0
C_SUB = (154, 154, 168)    # #9a9aa8
C_GREEN = (0, 255, 65)     # #00ff41
C_CYAN = (0, 255, 255)     # #00ffff


def lerp(a, b, t):
    return a + (b - a) * max(0.0, min(1.0, t))


def lerp_color(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3))


# Build 5-row 14-unit Wizard Landscape keyboard geometry
ROWS_SPEC = [
    [("`", "~", 1), ("1", "!", 1), ("2", "@", 1), ("3", "#", 1), ("4", "$", 1),
     ("5", "%", 1), ("6", "^", 1), ("7", "&", 1), ("8", "*", 1), ("9", "(", 1),
     ("0", ")", 1), ("-", "_", 1), ("=", "+", 1), ("BKSP", "", 1)],
    [("Tab", "", 1.25), ("Q", "", 1), ("W", "", 1), ("E", "", 1), ("R", "", 1),
     ("T", "", 1), ("Y", "", 1), ("U", "", 1), ("I", "", 1), ("O", "", 1),
     ("P", "", 1), ("[", "{", 0.9), ("]", "}", 0.9), ("\\", "|", 0.95)],
    [("Ctrl", "", 1.35), ("A", "", 1), ("S", "", 1), ("D", "", 1), ("F", "", 1),
     ("G", "", 1), ("H", "", 1), ("J", "", 1), ("K", "", 1), ("L", "", 1),
     (";", ":", 1), ("'", '"', 1), ("Enter", "", 1.65)],
    [("Shift", "", 1.5), ("Z", "", 1), ("X", "", 1), ("C", "", 1), ("V", "", 1),
     ("B", "", 1), ("N", "", 1), ("M", "", 1), (",", "<", 1), (".", ">", 1),
     ("/", "?", 1), ("UP", "", 1), ("RShift", "", 1.5)],
    [("Esc", "", 1.1), ("Globe", "", 1.0), ("Alt", "", 1.1), ("Super", "", 1.1),
     ("Space", "", 4.6), ("Fn", "", 1.1), ("LT", "", 1), ("DN", "", 1),
     ("RT", "", 1), ("Del", "", 1)],
]

FN_LABELS = {"BKSP", "Tab", "Ctrl", "Enter", "Shift", "RShift", "Esc", "Globe", "Alt", "Super", "Fn", "Del", "UP", "LT", "DN", "RT"}
DISPLAY_MAP = {"BKSP": "⌫", "Globe": "IME", "RShift": "Shift", "UP": "▲", "LT": "◀", "DN": "▼", "RT": "▶"}

KBD_X, KBD_Y = 72, 266
KBD_W, KBD_H = 1136, 396
PAD_X, PAD_Y = 18, 42
GAP_X, GAP_Y = 7, 8


def build_key_rects():
    keys = []
    inner_w = KBD_W - 2 * PAD_X
    inner_h = KBD_H - PAD_Y - 18
    row_h = (inner_h - 4 * GAP_Y) / 5.0
    for r_idx, row in enumerate(ROWS_SPEC):
        total_u = sum(u for _, _, u in row)
        avail_w = inner_w - (len(row) - 1) * GAP_X
        x = KBD_X + PAD_X
        y = KBD_Y + PAD_Y + r_idx * (row_h + GAP_Y)
        for label, sub, u in row:
            w = avail_w * (u / total_u)
            keys.append({
                "id": label,
                "disp": DISPLAY_MAP.get(label, label),
                "sub": sub,
                "is_fn": label in FN_LABELS,
                "x": x, "y": y, "w": w, "h": row_h,
                "cx": x + w / 2.0, "cy": y + row_h / 2.0,
            })
            x += w + GAP_X
    return keys


KEYS = build_key_rects()
KEY_BY_ID = {k["id"]: k for k in KEYS}

# Choreographed timeline (seconds)
# 0.0 - 1.2: Arcane Wake perimeter sweep
# 1.2 - 4.1: Typing "ssh root@ew" with Arcane Glow + Spell Pulse + Enchanted Border
# 4.3 - 5.6: Ctrl latch (4.3), then C press (4.9) -> ^C chord -> Ctrl clears
# 5.8 - 7.2: Shift double-tap lock (5.8, 6.05), type "EW", unlock Shift (6.95)
# 7.3 - 8.5: Settle smoothly to rest (zero idle motion)

KEY_EVENTS = [
    (1.25, "S", "s"),
    (1.50, "S", "s"),
    (1.75, "H", "h"),
    (2.00, "Space", " "),
    (2.25, "R", "r"),
    (2.50, "O", "o"),
    (2.75, "O", "o"),
    (3.00, "T", "t"),
    (3.30, "2", "@"),
    (3.60, "E", "e"),
    (3.85, "W", "w"),
    (4.35, "Ctrl", ""),   # latches Ctrl
    (4.95, "C", "^C"),    # fires Ctrl+C, clears Ctrl
    (5.75, "Shift", ""),  # 1st tap -> latched
    (6.00, "Shift", ""),  # 2nd tap -> locked
    (6.35, "E", "E"),
    (6.65, "W", "W"),
    (7.00, "Shift", ""),  # clears Shift lock
]


def get_phase_label(t):
    if t < 1.2:
        return "PHASE 1 · ARCANE WAKE (NON-BLOCKING OPEN SWEEP)"
    elif t < 4.2:
        return "PHASE 2 · ARCANE GLOW + SPELL PULSE + ENCHANTED BORDER"
    elif t < 5.6:
        return "PHASE 3 · MODIFIER LATCH & CHORD (CTRL + C → KEY_EVENT)"
    elif t < 7.25:
        return "PHASE 4 · MODIFIER LOCK (DOUBLE-TAP SHIFT + LOCK GLYPH)"
    else:
        return "PHASE 5 · QUIESCENT REST (ZERO IDLE RENDERING)"


def get_typed_text(t):
    line1 = ""
    line2 = ""
    hit_ctrl_c = False
    for et, kid, ch in KEY_EVENTS:
        if t >= et + 0.04:
            if ch == "^C":
                hit_ctrl_c = True
            elif not hit_ctrl_c:
                line1 += ch
            else:
                line2 += ch
    return line1, hit_ctrl_c, line2


def perimeter_point(rect, s):
    """Map s in [0, 1) around the perimeter of rect (x0, y0, x1, y1)."""
    x0, y0, x1, y1 = rect
    w = x1 - x0
    h = y1 - y0
    perim = 2 * (w + h)
    d = (s % 1.0) * perim
    if d < w:
        return (x0 + d, y0)
    d -= w
    if d < h:
        return (x1, y0 + d)
    d -= h
    if d < w:
        return (x1 - d, y1)
    d -= w
    return (x0, y1 - d)


def draw_perimeter_arc(draw, rect, s_start, arc_len, color_start, color_end, width=4, steps=28):
    pts = [perimeter_point(rect, s_start + (i / steps) * arc_len) for i in range(steps + 1)]
    for i in range(steps):
        frac = i / max(1, steps - 1)
        # Fade in and out along arc
        alpha_env = math.sin(frac * math.pi)
        c = lerp_color(color_start, color_end, frac)
        c = lerp_color((16, 22, 18), c, alpha_env)
        draw.line([pts[i], pts[i + 1]], fill=c, width=width)


def render_frame(frame_idx):
    t = frame_idx / FPS
    img = Image.new("RGB", (W, H), C_BG)
    glow_layer = Image.new("RGB", (W, H), (0, 0, 0))
    draw = ImageDraw.Draw(img)
    gdraw = ImageDraw.Draw(glow_layer)

    # Header bar
    draw.text((72, 24), "WIZARDS KEYBOARD  ·  MOTION PREVIEW", font=f_title, fill=(235, 242, 237))
    draw.text((72, 54), "EthernetWizard Design System · 60 FPS Timing Reference · Forged in curiosity. Wired for the impossible.", font=f_sub, fill=C_SUB)
    # Phase pill top-right
    phase_txt = get_phase_label(t)
    bbox = draw.textbbox((0, 0), phase_txt, font=f_hud)
    pw = bbox[2] - bbox[0] + 24
    px = W - 72 - pw
    draw.rounded_rectangle([px, 26, W - 72, 56], radius=6, fill=(14, 24, 17), outline=(0, 200, 55), width=1)
    draw.text((px + 12, 33), phase_txt, font=f_hud, fill=C_GREEN)

    # Terminal viewport above keyboard
    term_rect = [72, 92, W - 72, 244]
    draw.rounded_rectangle(term_rect, radius=12, fill=(9, 12, 10), outline=(36, 46, 40), width=1)
    draw.text((94, 106), "TERMUX · ew-node (10.42.0.1) · AUTOCORRECT OFF", font=f_hud, fill=(110, 130, 118))
    line1, hit_ctrl_c, line2 = get_typed_text(t)
    cursor_on = int(t * 2.2) % 2 == 0
    prompt = "merlin@ew-node:~$ "
    if not hit_ctrl_c:
        draw.text((94, 138), prompt, font=f_term, fill=C_GREEN)
        pw_txt = draw.textlength(prompt, font=f_term)
        draw.text((94 + pw_txt, 138), line1 + ("█" if cursor_on else ""), font=f_term, fill=C_TEXT)
    else:
        draw.text((94, 138), prompt, font=f_term, fill=C_GREEN)
        pw_txt = draw.textlength(prompt, font=f_term)
        draw.text((94 + pw_txt, 138), line1, font=f_term, fill=C_TEXT)
        l1w = draw.textlength(line1, font=f_term)
        draw.text((94 + pw_txt + l1w, 138), "^C", font=f_term, fill=C_GREEN)
        draw.text((94, 174), prompt, font=f_term, fill=C_GREEN)
        draw.text((94 + pw_txt, 174), line2 + ("█" if cursor_on else ""), font=f_term, fill=C_TEXT)

    # Compute active key glows & neighbor pulses
    key_press_intensity = {}
    pulses = []  # (cx, cy, age)
    for et, kid, _ in KEY_EVENTS:
        age = t - et
        if 0.0 <= age <= 0.42:
            # Fast attack (0.04s), smooth exponential decay
            if age < 0.04:
                val = age / 0.04
            else:
                val = math.exp(-7.5 * (age - 0.04))
            key_press_intensity[kid] = max(key_press_intensity.get(kid, 0.0), val)
            kobj = KEY_BY_ID[kid]
            pulses.append((kobj["cx"], kobj["cy"], age))

    # Modifier states
    ctrl_state = "latched" if 4.35 <= t < 4.98 else "off"
    if 5.75 <= t < 6.00:
        shift_state = "latched"
    elif 6.00 <= t < 7.00:
        shift_state = "locked"
    else:
        shift_state = "off"

    # Keyboard backplate
    kbd_rect = [KBD_X, KBD_Y, KBD_X + KBD_W, KBD_Y + KBD_H]
    draw.rounded_rectangle(kbd_rect, radius=16, fill=C_PLATE, outline=(36, 44, 39), width=2)

    # Top mode strip inside keyboard
    draw.rounded_rectangle([KBD_X + 18, KBD_Y + 10, KBD_X + 116, KBD_Y + 32], radius=5, fill=(14, 36, 20), outline=(0, 200, 55), width=1)
    draw.text((KBD_X + 28, KBD_Y + 14), "WIZARD ▾", font=f_hud, fill=C_GREEN)
    status_mid = "CTRL LATCHED" if ctrl_state == "latched" else ("SHIFT LOCKED" if shift_state == "locked" else ("SHIFT LATCHED" if shift_state == "latched" else "ETHERNETWIZARD · 60 FPS"))
    draw.text((KBD_X + 136, KBD_Y + 14), status_mid, font=f_hud, fill=C_GREEN if (ctrl_state != "off" or shift_state != "off") else (120, 134, 125))

    # Arcane Wake (0.0 - 1.15s) or Enchanted Border during activity (1.15 - 7.5s)
    if t < 1.15:
        prog = t / 1.15
        # Dual symmetric wake sweep around perimeter
        draw_perimeter_arc(gdraw, kbd_rect, prog * 0.5, 0.22, C_GREEN, C_CYAN, width=6)
        draw_perimeter_arc(gdraw, kbd_rect, 0.5 + prog * 0.5, 0.22, C_CYAN, C_GREEN, width=6)
        draw_perimeter_arc(draw, kbd_rect, prog * 0.5, 0.22, C_GREEN, C_CYAN, width=3)
        draw_perimeter_arc(draw, kbd_rect, 0.5 + prog * 0.5, 0.22, C_CYAN, C_GREEN, width=3)
    elif t < 7.6:
        fade = 1.0 if t < 7.1 else max(0.0, 1.0 - (t - 7.1) / 0.5)
        pos = (t * 0.16) % 1.0
        c1 = lerp_color((14, 20, 16), C_GREEN, fade)
        c2 = lerp_color((14, 20, 16), C_CYAN, fade)
        draw_perimeter_arc(gdraw, kbd_rect, pos, 0.24, c1, c2, width=5)
        draw_perimeter_arc(draw, kbd_rect, pos, 0.24, c1, c2, width=2)

    # Render keys
    for ko in KEYS:
        kid = ko["id"]
        press = key_press_intensity.get(kid, 0.0)
        mod_st = "off"
        if kid == "Ctrl":
            mod_st = ctrl_state
        elif kid == "Shift":
            mod_st = shift_state

        # Compute Spell Pulse from nearby pressed keys
        neighbor_glow = 0.0
        for pcx, pcy, age in pulses:
            dist = math.hypot(ko["cx"] - pcx, ko["cy"] - pcy)
            if 10.0 < dist < 190.0:
                wave_r = 25.0 + age * 420.0
                ring = math.exp(-((dist - wave_r) ** 2) / (2 * 48.0 ** 2))
                decay = math.exp(-6.0 * age)
                neighbor_glow = max(neighbor_glow, ring * decay * 0.72)

        # Physical compression on press
        shrink = 2.2 * press
        dy = 1.6 * press
        x0 = ko["x"] + shrink
        y0 = ko["y"] + shrink + dy
        x1 = ko["x"] + ko["w"] - shrink
        y1 = ko["y"] + ko["h"] - shrink + dy

        base_fill = C_FN if ko["is_fn"] else C_KEY
        if mod_st == "locked":
            fill = (26, 62, 36)
            outline = C_GREEN
            ow = 2
        elif mod_st == "latched":
            fill = (18, 42, 26)
            outline = C_GREEN
            ow = 2
        elif press > 0.02:
            fill = lerp_color(base_fill, (24, 58, 34), press)
            outline = lerp_color(C_BORDER, C_GREEN, min(1.0, press * 1.4))
            ow = 2
        elif neighbor_glow > 0.03:
            fill = lerp_color(base_fill, (26, 44, 32), neighbor_glow)
            outline = lerp_color(C_BORDER, C_GREEN, neighbor_glow)
            ow = 1
        elif kid == "Enter":
            fill = (18, 42, 25)
            outline = (0, 170, 48)
            ow = 1
        else:
            fill = base_fill
            outline = C_BORDER
            ow = 1

        # Add glow halo on glow_layer
        if press > 0.05:
            gc = lerp_color((0, 0, 0), C_GREEN, press * 0.9)
            gdraw.rounded_rectangle([x0 - 2, y0 - 2, x1 + 2, y1 + 2], radius=9, outline=gc, width=5)
            # Animated rotating highlight arc along key border
            arc_pos = (t * 2.8) % 1.0
            draw_perimeter_arc(gdraw, [x0, y0, x1, y1], arc_pos, 0.35, C_GREEN, C_CYAN, width=4, steps=12)
        elif mod_st in ("latched", "locked"):
            gc = lerp_color((0, 0, 0), C_GREEN, 0.55 if mod_st == "latched" else 0.78)
            gdraw.rounded_rectangle([x0 - 1, y0 - 1, x1 + 1, y1 + 1], radius=8, outline=gc, width=4)
        elif neighbor_glow > 0.08:
            gc = lerp_color((0, 0, 0), C_GREEN, neighbor_glow * 0.45)
            gdraw.rounded_rectangle([x0, y0, x1, y1], radius=8, outline=gc, width=2)

        # Draw keycap
        draw.rounded_rectangle([x0, y0, x1, y1], radius=7, fill=fill, outline=outline, width=ow)

        # Non-color modifier bars & lock indicator
        if mod_st == "latched":
            bw = (x1 - x0) * 0.48
            bx = (x0 + x1 - bw) / 2
            draw.rounded_rectangle([bx, y1 - 6, bx + bw, y1 - 3], radius=2, fill=C_GREEN)
        elif mod_st == "locked":
            bw = (x1 - x0) * 0.68
            bx = (x0 + x1 - bw) / 2
            draw.rounded_rectangle([bx, y1 - 7, bx + bw, y1 - 3], radius=2, fill=C_GREEN)
            # Minimal geometric lock glyph top-left
            lx, ly = x0 + 7, y0 + 6
            draw.rectangle([lx, ly + 4, lx + 8, ly + 10], fill=C_GREEN)
            draw.arc([lx + 1, ly, lx + 7, ly + 7], 180, 360, fill=C_GREEN, width=2)

        # Secondary legend
        if ko["sub"]:
            draw.text((x1 - 12, y0 + 4), ko["sub"], font=f_key_sub, fill=C_SUB)

        # Primary legend
        font_use = f_key_fn if ko["is_fn"] else f_key
        tcolor = (255, 255, 255) if press > 0.2 else (C_GREEN if (mod_st != "off" or kid == "Enter") else C_TEXT)
        tb = draw.textbbox((0, 0), ko["disp"], font=font_use)
        tw = tb[2] - tb[0]
        th = tb[3] - tb[1]
        draw.text((x0 + (x1 - x0 - tw) / 2, y0 + (y1 - y0 - th) / 2 - 2), ko["disp"], font=font_use, fill=tcolor)

    # Composite blurred glow layer additively
    blurred = glow_layer.filter(ImageFilter.GaussianBlur(radius=7))
    # Fast additive screen-like blend via PIL point/composite
    # ImageChops.add is C-speed and perfect for luminous phosphor glow!
    from PIL import ImageChops
    final = ImageChops.add(img, blurred)

    # Subtle bottom timeline progress bar
    fdraw = ImageDraw.Draw(final)
    fdraw.rectangle([72, 684, W - 72, 688], fill=(24, 30, 26))
    prog_w = int((W - 144) * (t / DURATION))
    fdraw.rectangle([72, 684, 72 + prog_w, 688], fill=C_GREEN)
    fdraw.text((72, 694), f"t = {t:04.2f}s / {DURATION:.1f}s · 60 FPS", font=f_key_sub, fill=C_SUB)
    fdraw.text((W - 352, 694), "Design timing preview · Hardware benchmark in Phase 3", font=f_key_sub, fill=C_SUB)

    return final


def main():
    mp4_path = OUT_DIR / "wizards-keyboard-motion.mp4"
    gif_path = OUT_DIR / "wizards-keyboard-motion.gif"

    cmd = [
        "ffmpeg", "-y",
        "-f", "rawvideo",
        "-vcodec", "rawvideo",
        "-pix_fmt", "rgb24",
        "-s", f"{W}x{H}",
        "-r", str(FPS),
        "-i", "-",
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-crf", "18",
        "-preset", "fast",
        "-movflags", "+faststart",
        str(mp4_path),
    ]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for i in range(TOTAL_FRAMES):
        frame = render_frame(i)
        proc.stdin.write(frame.tobytes())
        # Save 3 inspection keyframes to /tmp
        if i in (36, 150, 300, 385):
            frame.save(f"/tmp/wk_motion_f{i}.png")
    proc.stdin.close()
    ret = proc.wait()
    if ret != 0:
        raise RuntimeError(f"ffmpeg failed with exit code {ret}")
    print(f"Rendered {mp4_path.name} ({TOTAL_FRAMES} frames @ {FPS} FPS)")

    # Also produce a clean 20 FPS GIF preview for markdown/quick viewing
    gif_cmd = [
        "ffmpeg", "-y", "-i", str(mp4_path),
        "-vf", "fps=20,scale=960:-1:flags=lanczos,split[s0][s1];[s0]palettegen=max_colors=128[p];[s1][p]paletteuse=dither=bayer",
        str(gif_path),
    ]
    subprocess.run(gif_cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    print(f"Rendered {gif_path.name}")


if __name__ == "__main__":
    main()
