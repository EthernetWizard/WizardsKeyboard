#!/usr/bin/env python3
"""Render a GitHub-friendly layout illustration from the canonical current assets."""
import colorsys
import html
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
layouts = json.loads((ROOT / 'shared/layouts/layouts.json').read_text())['layouts']
themes = json.loads((ROOT / 'shared/themes/themes.json').read_text())['themes']
c = next(t['colors'] for t in themes if t['id'] == 'rgb')
out = ['<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="920" viewBox="0 0 1200 920">', '<rect width="1200" height="920" fill="#08090d"/>']
def text(x, y, value, size=18, color='#F4F6FF', anchor='middle'):
    out.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" fill="{color}" font-family="DejaVu Sans, sans-serif" font-size="{size}">{html.escape(value)}</text>')
text(600, 56, 'WIZARDS KEYBOARD · RGB', 32)
text(600, 89, 'Current shared layouts · static rainbow accents', 17, '#ABB4C8')
for column, mode in enumerate(['WIZARD', 'EVERYDAY', 'TERMINAL']):
    layout = next(l for l in layouts if l['mode'] == mode and 'portrait' in l['id'] and not l['dense'])
    x0 = 24 + column * 396
    text(x0 + 180, 146, mode, 22)
    text(x0 + 180, 174, layout['id'], 11, '#ABB4C8')
    for ri, row in enumerate(layout['rows']):
        total = sum(k['width'] for k in row['keys'])
        x = x0
        for key in row['keys']:
            w = key['width'] / total * 360
            if key['kind'] != 'SPACER':
                hue = ((x - x0 + w / 2) / 360) * 300 / 360
                rgb = tuple(round(v * 255) for v in colorsys.hsv_to_rgb(hue, .8, 1))
                border = '#%02x%02x%02x' % rgb
                fill = c['keyPrimary'] if key['kind'] == 'CHAR' else c['keyFunction']
                y = 205 + ri * 69
                out.append(f'<rect x="{x+2:.1f}" y="{y}" width="{w-4:.1f}" height="61" rx="8" fill="{fill}" stroke="{border}" stroke-opacity=".65"/>')
                label = key['label']
                text(x + w/2, y + 36, label, min(17, max(7, (w-7)/max(len(label), 1)*1.5)))
            x += w
text(600, 847, 'Layout illustration generated from shared/layouts/layouts.json and shared/themes/themes.json', 16, '#ABB4C8')
text(600, 877, 'Device rendering varies by platform, screen size and settings.', 15, '#ABB4C8')
out.append('</svg>')
(ROOT / 'assets/previews/current-keyboard.svg').write_text('\n'.join(out) + '\n')
