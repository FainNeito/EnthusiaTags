"""Draws the pixel-art title frames for the Duels collection. Run with Python and Pillow.

One texture pixel is one GUI pixel, as in Minecraft's own font. Every pixel is fully solid or fully clear.
"""
import json
from pathlib import Path
from PIL import Image

OUT = Path(__file__).parents[2] / 'resource-pack/assets/duels'
N, H, TOP = 16, 14, 4                       # frames, row height, first letter row
G = {k: v.split() for k, v in {
 'A': '.####. ##..## ##..## ###### ##..## ##..## ##..## ##..##', 'B': '#####. ##..## ##..## #####. ##..## ##..## ##..## #####.',
 'C': '.####. ##..## ##.... ##.... ##.... ##.... ##..## .####.', 'D': '#####. ##..## ##..## ##..## ##..## ##..## ##..## #####.',
 'E': '###### ##.... ##.... #####. ##.... ##.... ##.... ######', 'F': '###### ##.... ##.... #####. ##.... ##.... ##.... ##....',
 'G': '.####. ##..## ##.... ##.### ##..## ##..## ##..## .####.', 'H': '##..## ##..## ##..## ###### ##..## ##..## ##..## ##..##',
 'I': '#### .##. .##. .##. .##. .##. .##. ####', 'K': '##..## ##..## ##.##. ####.. ####.. ##.##. ##..## ##..##',
 'L': '##.... ##.... ##.... ##.... ##.... ##.... ##.... ######', 'M': '##....## ###..### ######## ##.##.## ##....## ##....## ##....## ##....##',
 'N': '##...## ###..## ####.## ##.#### ##..### ##...## ##...## ##...##', 'O': '.####. ##..## ##..## ##..## ##..## ##..## ##..## .####.',
 'P': '#####. ##..## ##..## #####. ##.... ##.... ##.... ##....', 'Q': '.####. ##..## ##..## ##..## ##..## ##.### ##..## .###.#',
 'R': '#####. ##..## ##..## #####. ####.. ##.##. ##..## ##..##', 'S': '.####. ##..## ##.... .####. ....## ....## ##..## .####.',
 'T': '###### ..##.. ..##.. ..##.. ..##.. ..##.. ..##.. ..##..', 'U': '##..## ##..## ##..## ##..## ##..## ##..## ##..## .####.',
 'V': '##..## ##..## ##..## ##..## ##..## .####. .####. ..##..', 'W': '##....## ##....## ##....## ##.##.## ##.##.## ######## ###..### ##....##',
 'X': '##..## ##..## .####. ..##.. ..##.. .####. ##..## ##..##'}.items()}
CROWN = '#..#..# ##.#.## ####### #######'.split()
def runs(row):
    out, k = [], 0
    while k < len(row):
        if row[k] == '#':
            e = k
            while e < len(row) and row[e] == '#': e += 1
            out.append((k, e)); k = e
        else: k += 1
    return out
def cut(name, rows):
    """Different letter cuts, so each title has its own face."""
    if name in ('last_standing', 'eternal_champion'):  # serifs
        rows = ['.' + row + '.' for row in rows]
        for r in (0, 7): rows[r] = ''.join('#' if any(a - 1 <= k <= e for a, e in runs(rows[r])) else '.' for k in range(len(rows[r])))
        return rows
    return rows
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (1, 3, 5))
def shade(c, k): return tuple(min(255, int(v * k)) for v in c)

# title: (light, base, dark, side margin). Flat Minecraft-like tones.
TITLES = {
 'last_standing': ('#FF8F82', '#E0382E', '#9C1D17', 2),
 'apex': ('#E3B5FF', '#A945E8', '#6A1FA8', 6),
 'unbroken': ('#DDFFFB', '#4DE6DA', '#1C9C98', 2),
 'pit_champion': ('#FFF9B0', '#FCD92D', '#D08A12', 11),
 'eternal_champion': ('#FFF9B0', '#FCD92D', '#D08A12', 11)}
RAINBOW = ['#FF5555', '#FFAA00', '#FFFF55', '#55FF55', '#55FFFF', '#5C8CFF', '#D86BFF', '#FF77CC']

def frame(name, f):
    light, base, dark, margin = TITLES[name]; light, base, dark = map(rgb, (light, base, dark)); word = name.upper().replace('_', ' ')
    px, x, i = {}, margin, 0; count = len(word.replace(' ', '')); cells = []
    for c in word:
        if c == ' ': x += 4; continue
        g = cut(name, G[c]); cells.append((i, x, g)); x += len(g[0]) + 1; i += 1
    width = x - 1 + margin
    def put(a, b, c):
        if 0 <= a < width - 1 and 0 <= b < H - 1: px[a, b] = c
    for i, left, rows in cells:
        tones = (light, base, dark)
        if name == 'last_standing' and i < count - 1 and i <= f and f < 13: tones = (dark, shade(dark, .7), shade(dark, .5))
        if name == 'last_standing' and i == count - 1 and f in (12, 13): tones = ((255, 255, 255),) * 2 + (light,)
        if name == 'eternal_champion': h = rgb(RAINBOW[(i - f // 2) % 8]); tones = (tuple((v + 255) // 2 for v in h), h, shade(h, .65))
        for r, row in enumerate(rows):
            for k, bit in enumerate(row):
                if bit != '#': continue
                a, b = left + k, TOP + r; tone = tones[0 if r < 2 else 1 if r < 6 else 2]
                if name in ('unbroken', 'pit_champion', 'eternal_champion') and 0 <= a + r - (f * 14 - 20) < 4: tone = (255, 255, 255)
                if name == 'apex': tone = tones[(r + f // 2) // 2 % 4 % 3]
                if name == 'unbroken' and f < 12 and k == [2, 3, 2, 3, 3, 4, 3, 4][r] and (i * 3) % 5 <= f // 2 and i % 2 == 0: tone = shade(dark, .45)
                put(a, b, tone)
    end = width - margin
    def icon(art, a, b, c, flip=False):
        for r, row in enumerate(art):
            for k, bit in enumerate(row[::-1] if flip else row):
                if bit == '#': put(a + k, b + r, c if r < len(art) - 1 else shade(c, .75))
    if name == 'apex':                       # one pair of horns around the word
        horn = '#... ##.. ###. .### ..##'.split(); icon(horn, 1, TOP - 1, light); icon(horn, end + 1, TOP - 1, light, True)
    if name in ('pit_champion', 'eternal_champion'):
        for a in (2, end + 2): icon(CROWN, a, TOP + 2 - (f // 4 % 2), rgb('#FCD92D')); put(a + [0, 3, 6][f // 3 % 3], TOP + 1 - (f // 4 % 2), rgb('#FF5555'))
    im = Image.new('RGBA', (width, H))
    for (a, b), c in px.items(): im.putpixel((a + 1, b + 1), shade(c, .25) + (255,))
    for (a, b), c in px.items(): im.putpixel((a, b), tuple(c) + (255,))
    return im

for d in ('textures', 'font', 'lang'): (OUT / d).mkdir(parents=True, exist_ok=True)
for name in TITLES:
    art = [frame(name, f) for f in range(N)]
    sheet = Image.new('RGBA', (art[0].width, H * N))
    for f, im in enumerate(art): sheet.paste(im, (0, f * H))
    sheet.save(OUT / f'textures/{name}.png', optimize=True)
    (OUT / f'font/{name}.json').write_text(json.dumps({'providers': [{'type': 'bitmap', 'file': f'duels:{name}.png', 'ascent': 11,
        'height': H, 'chars': [chr(0xE000 + i) for i in range(N)]}]}) + '\n')
    print(name, art[0].width, end='  ')
(OUT / 'lang/en_us.json').write_text(json.dumps({f'duels.title.{k}': '%s' for k in TITLES}, indent=2) + '\n')
