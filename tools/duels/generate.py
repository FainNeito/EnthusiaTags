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
WING = ['.....### ..#####. ####### .#####.. ...##...', '........ ........ ..###### ######## .######.']
WING = [w.replace('####### ', '#######. ').split() for w in WING]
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
    if name == 'untouched':                  # slim strokes
        return [''.join('#' if any(a <= k < e and (e - a > 2 or k == a) for a, e in runs(row)) else '.' for k in range(len(row))) for row in rows]
    if name in ('last_standing', 'eternal_champion'):  # serifs
        rows = ['.' + row + '.' for row in rows]
        for r in (0, 7): rows[r] = ''.join('#' if any(a - 1 <= k <= e for a, e in runs(rows[r])) else '.' for k in range(len(rows[r])))
        return rows
    if name == 'war_band': return [row if r != 4 else '.' * len(row) for r, row in enumerate(rows)]   # stencil
    if name == 'known_threat': return [row[1:] + '.' if r > 3 else row for r, row in enumerate(['.' + row for row in rows])]  # sliced
    return rows
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (1, 3, 5))
def shade(c, k): return tuple(min(255, int(v * k)) for v in c)

# title: (light, base, dark, side margin). Flat Minecraft-like tones.
TITLES = {
 'quickdraw': ('#FFFFA0', '#FFD83D', '#D89B1D', 9), 'untouched': ('#FFFFFF', '#C6F1FF', '#7CC5E0', 4),
 'last_standing': ('#FF8F82', '#E0382E', '#9C1D17', 2), 'known_threat': ('#FFD08A', '#F28C28', '#A9560F', 2),
 'apex': ('#E3B5FF', '#A945E8', '#6A1FA8', 6), 'drifter': ('#D3F0B0', '#84C04C', '#4E8428', 8),
 'wingman': ('#C4E8FF', '#4FA8F0', '#2468B0', 11), 'war_band': ('#FFCF9A', '#E8732C', '#9C3F12', 2),
 'nine_lives': ('#F4FFB0', '#5EDB5A', '#26933A', 2), 'untamed': ('#FFE45C', '#FF8A1F', '#D93A10', 2),
 'unbroken': ('#DDFFFB', '#4DE6DA', '#1C9C98', 2), 'pit_champion': ('#FFF9B0', '#FCD92D', '#D08A12', 11),
 'eternal_champion': ('#FFF9B0', '#FCD92D', '#D08A12', 11)}
RAINBOW = ['#FF5555', '#FFAA00', '#FFFF55', '#55FF55', '#55FFFF', '#5C8CFF', '#D86BFF', '#FF77CC']

def frame(name, f):
    light, base, dark, margin = TITLES[name]; light, base, dark = map(rgb, (light, base, dark)); word = name.upper().replace('_', ' ')
    px, x, i = {}, margin, 0; count = len(word.replace(' ', '')); cells = []
    for c in word:
        if c == ' ': x += 4; continue
        g = cut(name, G[c]); cells.append((i, x, g)); x += len(g[0]) + (0 if name == 'known_threat' else 1); i += 1
    width = x - 1 + margin
    def put(a, b, c):
        if 0 <= a < width - 1 and 0 <= b < H - 1: px[a, b] = c
    for i, left, rows in cells:
        lift, tones = 0, (light, base, dark)
        if name == 'drifter': lift = [0, 1, 1, 0, 0, 0, 0, 0][(f - i) % 8]
        if name == 'war_band': lift = 2 if f // 2 == i else 0
        if name == 'known_threat' and f < 12 and i > f: tones = (dark, shade(dark, .7), shade(dark, .5))
        if name == 'last_standing' and i < count - 1 and i <= f and f < 13: tones = (dark, shade(dark, .7), shade(dark, .5))
        if name == 'last_standing' and i == count - 1 and f in (12, 13): tones = ((255, 255, 255),) * 2 + (light,)
        if name == 'nine_lives' and f < 10 and i == f - 1: tones = (light, light, light); lift = 1
        if name == 'eternal_champion': h = rgb(RAINBOW[(i - f // 2) % 8]); tones = (tuple((v + 255) // 2 for v in h), h, shade(h, .65))
        for r, row in enumerate(rows):
            for k, bit in enumerate(row):
                if bit != '#': continue
                a, b = left + k, TOP + r - lift; tone = tones[0 if r < 2 else 1 if r < 6 else 2]
                if name == 'quickdraw': a += (7 - r) // 3
                if name in ('untouched', 'unbroken', 'pit_champion', 'eternal_champion') and 0 <= a + r - (f * 14 - 20) < 4: tone = (255, 255, 255)
                if name == 'apex': tone = tones[(r + f // 2) // 2 % 4 % 3]
                if name == 'unbroken' and f < 12 and k == [2, 3, 2, 3, 3, 4, 3, 4][r] and (i * 3) % 5 <= f // 2 and i % 2 == 0: tone = shade(dark, .45)
                if name == 'known_threat' and r == 4: tone = shade(tone, .6)
                put(a, b, tone)
        if name == 'untamed':                # stepped fire over the letters
            for k in range(len(rows[0])):
                tall = [0, 2, 1, 0, 3, 0, 1, 0][(k * 3 + i * 5 + f * 3) % 8]
                for t in range(tall): put(left + k, TOP - 1 - t, [rgb('#D93A10'), rgb('#B02A0A'), rgb('#7A1806')][t])
    end = width - margin
    def icon(art, a, b, c, flip=False):
        for r, row in enumerate(art):
            for k, bit in enumerate(row[::-1] if flip else row):
                if bit == '#': put(a + k, b + r, c if r < len(art) - 1 else shade(c, .75))
    if name == 'apex':                       # one pair of horns around the word
        horn = '#... ##.. ###. .### ..##'.split(); icon(horn, 1, TOP - 1, light); icon(horn, end + 1, TOP - 1, light, True)
    if name == 'quickdraw':
        for r, off in ((TOP + 1, 0), (TOP + 4, 5), (TOP + 6, 2)):
            for k in range(4): put((off - f) % 8 + k - 1, r, light if k < 2 else base) if (off - f) % 8 + k < 9 else None
    if name == 'drifter':
        for k, r in ((0, 9), (3, 11), (5, 8), (6, 10)): put(end + 1 + (k + f // 2) % 7, r, light if k % 2 else base); put(7 - (k + f // 2) % 7, r + (k % 2), dark)
    if name == 'untouched':
        a, b = [(3, 5), (end - 9, 3), (end // 2, 3), (end + 1, 9)][f // 4]; s = f % 4
        for d in range(0, [1, 2, 3, 1][s]):
            for u, v in ((d, 0), (-d, 0), (0, d), (0, -d)): put(a + u, b + v, (255, 255, 255))
    if name == 'wingman':
        w = WING[f // 4 % 2]; icon(w, 1, TOP + 1, light); icon(w, end + 2, TOP + 1, light, True)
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
