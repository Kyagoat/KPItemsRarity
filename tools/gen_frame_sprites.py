"""Génère les images par défaut des fenêtres RPG (textures/gui/sprites/frame/) et leur .mcmeta.

Elles reproduisent le dessin d'origine en aplats. Les blanches sont teintées en jeu (couleur de la rareté ou du
palier) : leur gris et leur transparence donnent seulement la forme et l'opacité. Relancer après une modification :
    python tools/gen_frame_sprites.py
"""
import json
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'kpitemsrarity',
                   'textures', 'gui', 'sprites', 'frame')
WHITE = (255, 255, 255)
# Côté des images en 9 cases. Minecraft remplit leurs bords et leur centre en RÉPÉTANT ces morceaux, un dessin par
# répétition : une petite image (3 px) donnerait des milliers de dessins par infobulle. 64 px : quelques-uns.
NINE = 64


def rgb(hex_):
    return ((hex_ >> 16) & 0xFF, (hex_ >> 8) & 0xFF, hex_ & 0xFF)


def save(name, img, scaling=None):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + '.png'))
    meta = os.path.join(OUT, name + '.png.mcmeta')
    if scaling:
        with open(meta, 'w') as f:
            json.dump({'gui': {'scaling': scaling}}, f, indent=2)
            f.write('\n')
    elif os.path.exists(meta):
        os.remove(meta)


def nine(w, h, border):
    return {'type': 'nine_slice', 'width': w, 'height': h, 'border': border}


def solid(color, alpha):
    img = Image.new('RGBA', (1, 1), color + (alpha,))
    return img


def ring(size, edge, center):
    """Carré size x size : bord d'un pixel (couleur, alpha), centre (couleur, alpha) ou transparent."""
    img = Image.new('RGBA', (size, size), center)
    for i in range(size):
        for p in ((i, 0), (i, size - 1), (0, i), (size - 1, i)):
            img.putpixel(p, edge)
    return img


def pixels(w, h, points, color):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    for p in points:
        img.putpixel(p, color)
    return img


# Ombre portée, fond en dégradé, en-tête, reflet
save('shadow', solid((0, 0, 0), 0x55))
top, bottom = rgb(0x161B2A), rgb(0x0D1019)
fill = Image.new('RGBA', (1, 32))
for y in range(32):
    t = y / 31
    fill.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip(top, bottom)) + (255,))
save('background_fill', fill)
save('header', solid(rgb(0x1C2234), 255))
glow = Image.new('RGBA', (1, 25))
for y in range(25):
    glow.putpixel((0, y), WHITE + (round(0x46 * (1 - y / 24)),))
save('header_glow', glow)
save('sheen', solid(WHITE, 0x14))

# Contour sombre et bordure (teintée), en 9 cases : un pixel de bord, centre vide
save('outline', ring(NINE, rgb(0x05070C) + (255,), (0, 0, 0, 0)), nine(NINE, NINE, 1))
save('border', ring(NINE, WHITE + (0xB4,), (0, 0, 0, 0)), nine(NINE, NINE, 1))

# Équerres d'angle : un L de 6 px et un point, dans chaque coin d'une image en 9 cases
corners = Image.new('RGBA', (NINE, NINE), (0, 0, 0, 0))
for cx, cy, dx, dy in ((0, 0, 1, 1), (NINE - 1, 0, -1, 1), (0, NINE - 1, 1, -1), (NINE - 1, NINE - 1, -1, -1)):
    for i in range(6):
        corners.putpixel((cx + dx * i, cy), WHITE + (255,))
        corners.putpixel((cx, cy + dy * i), WHITE + (255,))
    corners.putpixel((cx + dx * 2, cy + dy * 2), WHITE + (255,))
save('corners', corners, nine(NINE, NINE, 6))
save('corners_inner', corners, nine(NINE, NINE, 6))

# Losange des côtés (7 x 7)
gem = [(x + 3, y + 3) for x in range(-1, 2) for y in range(-2, 3)] + \
      [(x + 3, y + 3) for x in range(-2, 3) for y in range(-1, 2)] + [(3, y + 3) for y in range(-3, 4)]
save('gem', pixels(7, 7, set(gem), WHITE + (255,)))

# Blason : barre (teinte du cadre) et losange (teinte claire)
save('crest', pixels(15, 3, {(x, 1) for x in range(15)} | {(x, y) for x in range(4, 11) for y in range(3)}, WHITE + (255,)))
save('crest_gem', pixels(3, 7, {(x, y) for x in range(3) for y in range(1, 6)} | {(1, y) for y in range(7)}, WHITE + (255,)))

# Traits
save('separator', solid(WHITE, 0x60))
save('separator_gem', pixels(4, 3, {(1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (3, 1), (1, 2), (2, 2)}, WHITE + (0xD0,)))
save('rule', solid(WHITE, 0x60))
save('section_line', solid(WHITE, 0x50))

# Encadré (passif, case d'objet) et socle de l'aperçu
save('box', ring(NINE, WHITE + (0xB8,), WHITE + (0x30,)), nine(NINE, NINE, 1))
pedestal = Image.new('RGBA', (NINE, NINE), WHITE + (0x22,))
for x in range(1, NINE - 1):
    pedestal.putpixel((x, NINE - 1), WHITE + (0x80,))
save('pedestal', pedestal, nine(NINE, NINE, 1))

# Barre de défilement : rail (tel quel) et curseur (teinté)
track = Image.new('RGBA', (3, 1))
track.putpixel((0, 0), (0, 0, 0, 0x60))
track.putpixel((1, 0), rgb(0x2A2E38) + (0x98,))
track.putpixel((2, 0), (0, 0, 0, 0x60))
save('scroll_track', track)
thumb = Image.new('RGBA', (3, 1))
thumb.putpixel((0, 0), WHITE + (255,))
thumb.putpixel((1, 0), (0xC8, 0xC8, 0xC8, 255))
thumb.putpixel((2, 0), (0xC8, 0xC8, 0xC8, 255))
save('scroll_thumb', thumb)
print('ok', len([f for f in os.listdir(OUT) if f.endswith('.png')]), 'images')
