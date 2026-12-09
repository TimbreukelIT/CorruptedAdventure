"""Textures and models of the seal dungeon blocks (D5c): seal hearth, veil lamp and veil mist.

    python tools/textures/dungeon_blocks.py [--preview FILE]      (from the repository root)

Writes into src/main/resources/assets/corruptedadventure/:
  textures/block/seal_hearth.png         sides of the brazier: rune band, plinth, foot and neck (plain and cracked),
                                         bowl inside, the soul crystal in the bowl
  textures/block/seal_hearth_top.png     top view: rim, foot and plinth top, the ash bed with its embers
  textures/block/seal_hearth_glow.png    the light in the rune grooves and in the vein, on the same layout as
                                         seal_hearth.png (transparent elsewhere): an emissive overlay
  textures/block/seal_hearth_flame.png   (+ .mcmeta) the soul crystal flame, 8 frames
  textures/block/veil_lamp_{off,on}.png  the iron cage with its soul crystal, dead and lit
  textures/block/veil_lamp_flicker.png   (+ .mcmeta) the dim flicker steps, 3 brightness levels
  textures/block/veil_mist_barrier.png   (+ .mcmeta) slow white mist, 32 frames, translucent
  models/block/seal_hearth.json, models/block/veil_lamp_{off,on,flicker}{,_hanging}.json

The datagen (DungeonBlockModels) points the blockstates at these models; the mist's cube model stays in the datagen.
Palettes come from the plate docs/design/img/zegelwachter-grens1-2-de-sluierwachter.png (steel, soul crystal,
corruption, veil) and soul_crystal_block; the hearth is dark weathered stone in the tones of the dungeon's deepslate and
tuff. Light only from soul crystal: the flame, the crystals, the embers and the hearth's rune grooves and vein are
emissive (neoforge_data), the stone is not. Every random draw comes from a generator seeded with the CRC of a fixed
name, so two runs write the same bytes. --preview writes an enlarged contact sheet of the first frames.
"""
import json
import math
import os
import sys
import zlib

import numpy as np
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure")
TEXTURES = os.path.join(ASSETS, "textures/block")
MODELS = os.path.join(ASSETS, "models/block")
NS = "corruptedadventure:block/"


def rgb(code):
    return np.array([int(code[1:3], 16), int(code[3:5], 16), int(code[5:7], 16)], dtype=np.float64)


# The hearth's stone, dark to light: old, weathered, cool grey like the deepslate tiles and tuff round it.
STONE = [rgb(c) for c in ("#17171B", "#202025", "#2A2A30", "#35353B", "#414147", "#4E4E54", "#5D5D63", "#6F6F74")]
# A rune groove that still holds the seal's light: pale white-blue, shown at full light by the glow overlay.
RUNE = rgb("#B4EEF3")
RUNE_GLOW = (0.72, 0.56)  # brightness of the staves and of the groove that runs round the bowl
# Soot and ash in the bowl.
SOOT = [rgb(c) for c in ("#141216", "#1F1C20", "#2C2829", "#3B3633", "#55504A")]
# Soul crystal (plate "zielkristal"), deep to core.
CRYSTAL = [rgb(c) for c in ("#0B3446", "#17758C", "#2DB8C8", "#5FE3E6", "#A8F7F4", "#E6FFFF")]
# The lamp's empty crystal: cloudy, cold, without light. Same roles as CRYSTAL[1:].
DEAD = [rgb(c) for c in ("#1A2226", "#26343A", "#36474D", "#4B5C61", "#66767A")]
# Wrought iron (plate "staal" plus two darker steps).
STEEL = [rgb(c) for c in ("#121418", "#1B1D23", "#23262D", "#30343C", "#3F444E", "#525862", "#69707B", "#858C97")]
# The corruption: a black vein with white light in it.
VEIN_DARK = rgb("#0B0910")
VEIN_LIGHT = rgb("#EEF0F7")
# The veil (plate "sluier"), grey to white.
VEIL = [rgb(c) for c in ("#8F8C84", "#A9A69D", "#C4C1B8", "#D8D6CF", "#E9E8E3", "#F6F5F1")]


def rng_for(name):
    return np.random.default_rng(zlib.crc32(name.encode("ascii")))


def canvas(width, height):
    """RGBA float canvas, fully transparent."""
    return np.zeros((height, width, 4), dtype=np.float64)


def put(image, x, y, colour, alpha=255.0):
    image[y, x, :3] = colour
    image[y, x, 3] = alpha


def mix(a, b, t):
    return a * (1.0 - t) + b * t


def to_image(image):
    return Image.fromarray(np.clip(np.rint(image), 0, 255).astype(np.uint8), "RGBA")


def stone_field(image, x0, y0, width, height, rng, base, grime=0.0):
    """Weathered stone: shade `base` with lighter and darker flecks, a few pits; `grime` darkens towards the bottom."""
    for y in range(height):
        for x in range(width):
            roll = rng.random()
            shade = base
            if roll < 0.05:
                shade = base - 2
            elif roll < 0.22:
                shade = base - 1
            elif roll > 0.9:
                shade = base + 1
            colour = STONE[max(0, min(len(STONE) - 1, shade))]
            if grime > 0 and height > 1:
                colour = mix(colour, SOOT[2], grime * y / (height - 1))
            put(image, x0 + x, y0 + y, colour)


def chip(image, x, y):
    """A chipped edge: the fresher stone under the weathered skin shows lighter."""
    image[y, x, :3] = mix(image[y, x, :3], STONE[6], 0.6)


def vein(image, points, u0, u1):
    """The corruption vein: white light in the crack, black lips either side (kept within columns u0..u1-1 of the
    region, since the regions are packed tight)."""
    for x, y in points:
        put(image, x, y, VEIN_LIGHT)
    for x, y in points:
        for side in (x - 1, x + 1):
            if (side, y) not in points and u0 <= side < u1:
                image[y, side, :3] = mix(image[y, side, :3], VEIN_DARK, 0.9)


# ---------------------------------------------------------------- seal hearth: layout of seal_hearth.png (u, v, w, h)

BAND = (0, 0, 12, 4)            # outer side of the bowl: worn lip, then three rows with the rune grooves
SHARD_SIDE = (12, 0, 2, 4)      # the soul crystal in the bowl
SHARD_TOP = (14, 0, 2, 2)
PLINTH = (0, 4, 14, 1)          # side of the wide bottom rim
PLINTH_CRACKED = (0, 5, 14, 1)  # the same with the vein (north and south)
FOOT = (0, 6, 12, 2)
FOOT_CRACKED = (0, 8, 12, 2)
NECK = (0, 10, 10, 1)           # the short neck under the bowl, in its shadow
NECK_CRACKED = (0, 11, 10, 1)
INNER = (0, 12, 12, 2)          # inside of the bowl wall, above the ash

# Rune grooves of the band rows 1-3: a broken groove that runs round the whole bowl with staves through it. "g" still
# holds light, "w" is worn dark. The same band on all four sides, so the groove closes round the corners.
RUNES = (
    ".g...g.g..g.",
    "gg.ggg.gw.gg",
    ".g..g.....g.",
)
# The vein in block pixels (x from the west, y from the bottom) on the south side; the north side shows it mirrored.
VEIN = ((7, 0), (8, 1), (8, 2), (9, 3))
# (region, west edge x, bottom y) of the cracked pieces.
CRACKED = ((PLINTH_CRACKED, 1, 0), (FOOT_CRACKED, 2, 1), (NECK_CRACKED, 3, 3))


def seal_hearth_sides():
    rng = rng_for("seal_hearth")
    image = canvas(16, 16)
    stone_field(image, 0, 0, 16, 16, rng, 3)

    # Bowl band: a worn lip blackened by the flame over a weathered face with fine rune grooves.
    u, v, w, _ = BAND
    stone_field(image, u, v, w, 1, rng, 5)
    for x in range(w):
        if rng.random() < 0.45:
            image[v, u + x, :3] = mix(image[v, u + x, :3], SOOT[1], 0.4)
    stone_field(image, u, v + 1, w, 3, rng, 3)
    for x in (3, 10):
        chip(image, u + x, v)
    for row, line in enumerate(RUNES):
        for x, cell in enumerate(line):
            if cell != ".":
                image[v + 1 + row, u + x, :3] = STONE[1]  # the groove; seal_hearth_glow lights the live ones

    # Plinth, foot and neck: lit top edges, grime towards the floor, the neck in the bowl's shadow.
    for region in (PLINTH, PLINTH_CRACKED):
        u, v, w, _ = region
        stone_field(image, u, v, w, 1, rng, 3)
        for x in (2, 9, 12):
            chip(image, u + x, v)
    for region in (FOOT, FOOT_CRACKED):
        u, v, w, _ = region
        stone_field(image, u, v, w, 1, rng, 4)
        stone_field(image, u, v + 1, w, 1, rng, 3)
        for x in range(w):
            image[v + 1, u + x, :3] = mix(image[v + 1, u + x, :3], SOOT[1], 0.3)
        chip(image, u + 4, v)
    for region in (NECK, NECK_CRACKED):
        u, v, w, _ = region
        stone_field(image, u, v, w, 1, rng, 1)
    for (u, v, w, h), west, bottom in CRACKED:
        points = [(u + x - west, v + h - 1 - (y - bottom)) for x, y in VEIN if bottom <= y < bottom + h]
        vein(image, points, u, u + w)

    # Inside of the bowl: soot-black stone, the flame's light on the lower edge.
    u, v, w, _ = INNER
    for x in range(w):
        put(image, u + x, v, mix(STONE[2], SOOT[1], 0.5 + 0.2 * rng.random()))
        glow = 0.35 if 3 <= x <= 8 else 0.18
        put(image, u + x, v + 1, mix(SOOT[1 + int(rng.random() < 0.3)], CRYSTAL[1], glow))

    # The soul crystal in the bowl, brightest at its tip.
    u, v, _, _ = SHARD_SIDE
    for y, row in enumerate(((5, 4), (4, 3), (3, 2), (2, 1))):
        for x, role in enumerate(row):
            put(image, u + x, v + y, CRYSTAL[role])
    u, v, _, _ = SHARD_TOP
    for y, row in enumerate(((4, 5), (5, 4))):
        for x, role in enumerate(row):
            put(image, u + x, v + y, CRYSTAL[role])
    return image


def seal_hearth_glow():
    """The light of the seal_hearth.png grooves and vein, pixel for pixel on the same layout; transparent elsewhere."""
    rng = rng_for("seal_hearth_glow")
    image = canvas(16, 16)
    u, v, _, _ = BAND
    for row, line in enumerate(RUNES):
        for x, cell in enumerate(line):
            if cell == "g":
                level = RUNE_GLOW[1] if row == 1 else RUNE_GLOW[0]
                put(image, u + x, v + 1 + row, mix(STONE[1], RUNE, level + 0.1 * (rng.random() - 0.5)))
    for (u, v, _, h), west, bottom in CRACKED:
        for x, y in VEIN:
            if bottom <= y < bottom + h:
                put(image, u + x - west, v + h - 1 - (y - bottom), VEIN_LIGHT)
    return image


def seal_hearth_top():
    """Top view in block pixels: plinth (ring 1..2), foot (2..3) and rim (2..4) share one worn surface; the ash bed
    lies on 4..12."""
    rng = rng_for("seal_hearth_top")
    image = canvas(16, 16)
    stone_field(image, 0, 0, 16, 16, rng, 4)
    for i in range(2, 14):
        for x, y in ((i, 2), (i, 13), (2, i), (13, i)):  # the rim's outer arris, worn smooth
            if rng.random() > 0.35:
                image[y, x, :3] = STONE[5]
        for x, y in ((i, 3), (i, 12), (3, i), (12, i)):  # the inner arris, black from the flame
            if 3 <= i <= 12:
                image[y, x, :3] = mix(image[y, x, :3], SOOT[1], 0.5 + 0.2 * rng.random())
    # The vein comes out on the plinth top, south and (mirrored) north.
    for x, y in ((7, 14), (8, 1)):
        put(image, x, y, VEIN_LIGHT)

    # The ash bed: white-blue under the crystal, cooling to grey ash with a few live embers.
    for y in range(4, 12):
        for x in range(4, 12):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            roll = rng.random()
            if d < 1.5:
                colour = CRYSTAL[4] if roll < 0.6 else CRYSTAL[5]
            elif d < 2.5:
                colour = CRYSTAL[3] if roll < 0.5 else CRYSTAL[2]
            elif d < 3.3:
                colour = CRYSTAL[1] if roll < 0.55 else SOOT[2]
            else:
                colour = SOOT[1] if roll < 0.55 else SOOT[3] if roll < 0.85 else SOOT[4]
                if roll > 0.93:
                    colour = CRYSTAL[2]
            put(image, x, y, colour)
    return image


def value_noise(rng, cells_x, cells_y=None):
    """A periodic value-noise lattice (cells_x by cells_y), sampled smoothly with period 16 in x and y."""
    cells_y = cells_y or cells_x
    lattice = rng.random((cells_y, cells_x))

    def sample(x, y):
        fx, fy = x / 16.0 * cells_x, y / 16.0 * cells_y
        x0, y0 = math.floor(fx), math.floor(fy)
        tx, ty = fx - x0, fy - y0
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = lattice[y0 % cells_y, x0 % cells_x]
        b = lattice[y0 % cells_y, (x0 + 1) % cells_x]
        c = lattice[(y0 + 1) % cells_y, x0 % cells_x]
        d = lattice[(y0 + 1) % cells_y, (x0 + 1) % cells_x]
        return mix(mix(a, b, tx), mix(c, d, tx), ty)

    return sample


FLAME_FRAMES = 8
# Tongues of the flame: centre column, height in rows above the base, half width at the base, phase.
TONGUES = ((7.5, 9.0, 2.4, 0.0), (5.2, 5.5, 1.3, 0.37), (10.0, 6.5, 1.4, 0.71), (8.9, 4.0, 1.0, 0.55))
FLAME_BASE = 15  # bottom row of the texture = block y 7, in the bowl; the rim top is row 14
# Sparks that come loose above the tongues: column and frame offset; each rises a row per frame.
SPARKS = ((6, 0), (10, 4))


def seal_hearth_flame():
    """The soul crystal flame on the crossed planes (uv 3..13 x 6..16): ragged tongues with a white heart low in the
    bowl, cyan to deep teal at the edges, rising and swaying, a spark now and then."""
    noise = value_noise(rng_for("seal_hearth_flame"), 4)
    image = canvas(16, 16 * FLAME_FRAMES)
    for frame in range(FLAME_FRAMES):
        phase = frame / FLAME_FRAMES
        top = frame * 16
        for y in range(6, 16):
            for x in range(3, 13):
                best = 0.0
                for centre, height, width, offset in TONGUES:
                    tall = height * (1.0 + 0.16 * math.sin(2 * math.pi * (phase + offset)))
                    h = (FLAME_BASE - y + 0.5) / tall
                    if h > 1.0:
                        continue
                    sway = 0.8 * h * math.sin(2 * math.pi * (phase + offset) + h * 2.5)
                    half = width * (1.0 - h) ** 0.8 + 0.3
                    shape = 1.0 - abs(x + 0.5 - centre - sway) / half
                    grain = noise(x + 0.5, y + 0.5 + phase * 16.0)
                    heart = 0.3 * max(0.0, 1.0 - (FLAME_BASE - y) / 2.5)
                    best = max(best, shape - 0.8 * h * grain + heart)
                if best <= 0.07:
                    continue
                if best > 1.0:
                    colour = rgb("#F7FFFF")
                elif best > 0.82:
                    colour = CRYSTAL[5]
                elif best > 0.62:
                    colour = CRYSTAL[4]
                elif best > 0.4:
                    colour = CRYSTAL[3]
                elif best > 0.2:
                    colour = CRYSTAL[2]
                else:
                    colour = CRYSTAL[1]
                put(image, x, top + y, colour)
        for column, offset in SPARKS:
            y = 12 - (frame + offset) % FLAME_FRAMES
            x = column + (1 if (frame + offset) % 4 == 3 else 0)
            if y >= 6 and image[top + y, x, 3] == 0:
                put(image, x, top + y, CRYSTAL[3] if y > 8 else CRYSTAL[2])
    return image


# ---------------------------------------------------------------- veil lamp: layout of veil_lamp_*.png

CAGE = (0, 0)          # 6 x 6, a side of the cage with its pointed window
FOOT_SIDE = (0, 6)     # 6 x 1
PLATE = (0, 10)        # 6 x 6, base and top plate
ROOF_SIDE = (6, 0)     # 4 x 1
ROOF_TOP = (6, 1)      # 4 x 4
FINIAL_SIDE = (10, 0)  # 2 x 1
FINIAL_TOP = (10, 1)   # 2 x 2
HOOK = (12, 0)         # 3 x 2, the ring a standing lamp is carried by
CHAIN_A = (12, 2)      # 3 x 6, the hanging lamp's chain, face on
CHAIN_B = (12, 8)      # 3 x 6, the same chain a quarter turn on
GEM_SIDE = (6, 5)      # 3 x 5, the crystal
GEM_TOP = (9, 5)       # 3 x 3

# Iron pieces as maps: letters are steel shades (0-7), "e" an inner edge that catches the crystal's light, "." empty.
IRON = {
    CAGE: ("767767", "5e..e4", "5....4", "5....4", "5....4", "655556"),
    FOOT_SIDE: ("455554",),
    PLATE: ("444444", "433334", "432234", "432234", "433334", "444444"),
    ROOF_SIDE: ("4554",),
    ROOF_TOP: ("4554", "5665", "5665", "4554"),
    FINIAL_SIDE: ("65",),
    FINIAL_TOP: ("76", "65"),
    HOOK: ("464", "3.3"),
    CHAIN_A: ("464", "3.3", "353", ".4.", ".3.", ".5."),
    CHAIN_B: (".4.", ".3.", "464", "3.3", "353", ".5."),
}
# The crystal: roles 0 (edge) to 4 (core).
GEM = {
    GEM_SIDE: ("232", "342", "341", "231", "120"),
    GEM_TOP: ("232", "343", "232"),
}


def veil_lamp(glow):
    """The lamp at `glow` 0 (off: dull cage, empty crystal) to 1 (lit: white-blue crystal, its light on the iron)."""
    image = canvas(16, 16)
    for (u, v), rows in IRON.items():
        for y, row in enumerate(rows):
            for x, cell in enumerate(row):
                if cell == ".":
                    continue
                if cell == "e":
                    colour = mix(STEEL[4], CRYSTAL[2], 0.5 * glow)
                else:
                    shade = int(cell)
                    if glow == 0 and shade >= 6:  # a dull cage: no bright edges
                        shade -= 1
                    colour = mix(STEEL[shade], CRYSTAL[2], 0.08 * glow)
                put(image, u + x, v + y, colour)
    for (u, v), rows in GEM.items():
        for y, row in enumerate(rows):
            for x, cell in enumerate(row):
                role = int(cell)
                put(image, u + x, v + y, mix(DEAD[role], CRYSTAL[role + 1], glow))
    if glow == 0:
        # The empty crystal carries a hairline of the corruption.
        u, v = GEM_SIDE
        put(image, u, v + 2, mix(DEAD[3], VEIN_LIGHT, 0.6))
    return image


FLICKER_LEVELS = (0.18, 0.38, 0.6)
# Frame order and ticks: a restless stutter over about half a second (one dim flicker step).
FLICKER_FRAMES = ((0, 2), (1, 1), (0, 3), (2, 1), (1, 2), (0, 1), (1, 1))


def veil_lamp_flicker():
    image = canvas(16, 16 * len(FLICKER_LEVELS))
    for index, level in enumerate(FLICKER_LEVELS):
        image[index * 16:(index + 1) * 16] = veil_lamp(level)
    return image


# ---------------------------------------------------------------- veil mist

MIST_FRAMES = 32
# The veil taken cold: a breath of white-blue instead of grey-brown.
MIST = [rgb(c) for c in ("#8296A8", "#98AFC2", "#AFC5D6", "#C4D8E6", "#D8E8F1", "#EAF4F9")]


def veil_mist_barrier():
    """Seamless (period 16 in x, y and the loop) wisps, wider than tall, drifting up and across; white where dense,
    never clear: even the thin spots hold more than half the light back. No gradient over the block height: in a gate
    of stacked blocks it repeats as stripes (a gate-wide gradient needs a blockstate, docs/backlog.md)."""
    rng = rng_for("veil_mist_barrier")
    big = value_noise(rng, 2, 4)
    mid = value_noise(rng, 4, 8)
    fine = value_noise(rng, 8)
    image = canvas(16, 16 * MIST_FRAMES)
    for frame in range(MIST_FRAMES):
        t = frame / MIST_FRAMES
        for y in range(16):
            for x in range(16):
                px, py = x + 0.5, y + 0.5
                warp = 2.0 * math.sin(2 * math.pi * (py / 16.0 + t))
                d = (0.5 * big(px + warp, py + 16.0 * t)
                     + 0.32 * mid(px + 16.0 * t, py + 16.0 * t)
                     + 0.18 * fine(px - 16.0 * t + warp, py))
                d = min(1.0, max(0.0, (d - 0.22) / 0.5))
                shade = 2 + min(3, int(d * 4))
                alpha = 8 * round((148 + 84 * d) / 8)
                put(image, x, frame * 16 + y, MIST[shade], alpha)
    return image


# ---------------------------------------------------------------- models

EMISSIVE = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}


def face(texture, uv, cull=None):
    data = {"uv": list(uv), "texture": "#" + texture}
    if cull:
        data["cullface"] = cull
    return data


def element(start, end, faces, rotate=False, shade=True, emissive=False):
    data = {"from": list(start), "to": list(end)}
    if rotate:
        data["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": 45}
    if not shade:
        data["shade"] = False
    if emissive:
        data["neoforge_data"] = dict(EMISSIVE)
    data["faces"] = faces
    return data


def uv(region, size):
    """Model uv of a texture region (u, v) of `size` (w, h)."""
    u, v = region[:2]
    return (u, v, u + size[0], v + size[1])


def sides(texture, region, size, skip=()):
    return {side: face(texture, uv(region, size)) for side in ("north", "south", "west", "east") if side not in skip}


def seal_hearth_model():
    """Plinth 14 x 1 (the wide bottom rim, a pixel past the 12 x 12 outline), foot 12 x 2, neck 10 x 1, bowl 12 x 4:
    a solid base whose top is the ash bed (glowing) and walls 2 thick and 2 high round it; crystal and flame inside."""
    s, t = "side", "top"
    inner = (INNER[0], INNER[1], INNER[0] + INNER[2], INNER[1] + INNER[3])
    inner_short = (inner[0] + 2, inner[1], inner[2] - 2, inner[3])

    def ring(region, size):
        cracked = {"north": face(s, uv(region[1], size)), "south": face(s, uv(region[1], size))}
        return dict(cracked, west=face(s, uv(region[0], size)), east=face(s, uv(region[0], size)))

    plinth = ring((PLINTH, PLINTH_CRACKED), (14, 1))
    plinth["up"] = face(t, (1, 1, 15, 15))
    plinth["down"] = face(t, (1, 1, 15, 15), "down")
    foot = ring((FOOT, FOOT_CRACKED), (12, 2))
    foot["up"] = face(t, (2, 2, 14, 14))
    neck = ring((NECK, NECK_CRACKED), (10, 1))
    base = sides(s, (0, 2), (12, 2))
    base["up"] = dict(face(t, (2, 2, 14, 14)), neoforge_data=dict(EMISSIVE))
    base["down"] = face(t, (2, 2, 14, 14))
    lip = (0, 0, 12, 2)
    north_wall = {"north": face(s, lip), "south": face(s, inner), "west": face(s, (0, 0, 2, 2)),
                  "east": face(s, (10, 0, 12, 2)), "up": face(t, (2, 2, 14, 4))}
    south_wall = {"south": face(s, lip), "north": face(s, inner), "west": face(s, (10, 0, 12, 2)),
                  "east": face(s, (0, 0, 2, 2)), "up": face(t, (2, 12, 14, 14))}
    west_wall = {"west": face(s, (2, 0, 10, 2)), "east": face(s, inner_short), "up": face(t, (2, 4, 4, 12))}
    east_wall = {"east": face(s, (2, 0, 10, 2)), "west": face(s, inner_short), "up": face(t, (12, 4, 14, 12))}
    flame = {"texture": "#flame", "uv": [3, 6, 13, 16]}
    g = "glow"
    # The glow overlays repeat the faces they light (like vanilla's grass overlay): coplanar, drawn after, cut out
    # except where a groove or the vein shines.
    glow_band = {side: face(g, (0, 0, 12, 4)) for side in ("north", "south", "west", "east")}

    def glow_crack(region, size):
        return {side: face(g, uv(region, size)) for side in ("north", "south")}

    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:cutout",
        "textures": {"particle": NS + "seal_hearth", s: NS + "seal_hearth", t: NS + "seal_hearth_top",
                     g: NS + "seal_hearth_glow", "flame": NS + "seal_hearth_flame"},
        "elements": [
            element((1, 0, 1), (15, 1, 15), plinth),
            element((2, 1, 2), (14, 3, 14), foot),
            element((3, 3, 3), (13, 4, 13), neck),
            element((2, 4, 2), (14, 6, 14), base),
            element((2, 6, 2), (14, 8, 4), north_wall),
            element((2, 6, 12), (14, 8, 14), south_wall),
            element((2, 6, 4), (4, 8, 12), west_wall),
            element((12, 6, 4), (14, 8, 12), east_wall),
            element((2, 4, 2), (14, 8, 14), glow_band, shade=False, emissive=True),
            element((1, 0, 1), (15, 1, 15), glow_crack(PLINTH_CRACKED, (14, 1)), shade=False, emissive=True),
            element((2, 1, 2), (14, 3, 14), glow_crack(FOOT_CRACKED, (12, 2)), shade=False, emissive=True),
            element((3, 3, 3), (13, 4, 13), glow_crack(NECK_CRACKED, (10, 1)), shade=False, emissive=True),
            element((7, 6, 7), (9, 10, 9), dict(sides(s, SHARD_SIDE, (2, 4)), up=face(s, uv(SHARD_TOP, (2, 2)))),
                    rotate=True, shade=False, emissive=True),
            element((3, 6, 8), (13, 16, 8), {"north": dict(flame), "south": dict(flame)},
                    rotate=True, shade=False, emissive=True),
            element((8, 6, 3), (8, 16, 13), {"west": dict(flame), "east": dict(flame)},
                    rotate=True, shade=False, emissive=True),
        ],
    }


def veil_lamp_model(look, hanging):
    """The cage on its foot plate, a crystal inside (rotated a quarter), roof and finial; a ring or a chain on top."""
    lit = look != "off"
    lift = 1 if hanging else 0
    L = "lamp"

    def at(x, y, z):
        return (x, y + lift, z)

    cage = sides(L, CAGE, (6, 6))
    cage["up"] = face(L, uv(PLATE, (6, 6)))
    foot = sides(L, FOOT_SIDE, (6, 1))
    foot["up"] = face(L, uv(PLATE, (6, 6)))
    foot["down"] = face(L, uv(PLATE, (6, 6)), None if hanging else "down")
    roof = sides(L, ROOF_SIDE, (4, 1))
    roof["up"] = face(L, uv(ROOF_TOP, (4, 4)))
    roof["down"] = face(L, uv(ROOF_TOP, (4, 4)))
    finial = sides(L, FINIAL_SIDE, (2, 1))
    finial["up"] = face(L, uv(FINIAL_TOP, (2, 2)))
    gem = sides(L, GEM_SIDE, (3, 5))
    gem["up"] = face(L, uv(GEM_TOP, (3, 3)))
    tip_side = (GEM_SIDE[0] + 1, GEM_SIDE[1], GEM_SIDE[0] + 2, GEM_SIDE[1] + 1)
    tip_top = (GEM_TOP[0] + 1, GEM_TOP[1] + 1, GEM_TOP[0] + 2, GEM_TOP[1] + 2)
    tip = {side: face(L, tip_side) for side in ("north", "south", "west", "east")}
    tip["up"] = face(L, tip_top)
    window = uv(CAGE, (6, 6))
    elements = [
        element(at(5, 0, 5), at(11, 1, 11), foot),
        element(at(5, 1, 5), at(11, 7, 11), cage),
        # The far bars, seen through the windows.
        element(at(5, 1, 11), at(11, 7, 11), {"north": face(L, window)}),
        element(at(5, 1, 5), at(11, 7, 5), {"south": face(L, window)}),
        element(at(11, 1, 5), at(11, 7, 11), {"west": face(L, window)}),
        element(at(5, 1, 5), at(5, 7, 11), {"east": face(L, window)}),
        element(at(6.5, 1, 6.5), at(9.5, 6, 9.5), gem, rotate=True, shade=not lit, emissive=lit),
        element(at(7.5, 6, 7.5), at(8.5, 7, 8.5), tip, rotate=True, shade=not lit, emissive=lit),
        element(at(6, 7, 6), at(10, 8, 10), roof),
        element(at(7, 8, 7), at(9, 9, 9), finial),
    ]
    if hanging:
        chain_a = {side: face(L, uv(CHAIN_A, (3, 6))) for side in ("north", "south")}
        chain_b = {side: face(L, uv(CHAIN_B, (3, 6))) for side in ("west", "east")}
        elements.append(element((6.5, 10, 8), (9.5, 16, 8), chain_a, rotate=True, shade=False))
        elements.append(element((8, 10, 6.5), (8, 16, 9.5), chain_b, rotate=True, shade=False))
    else:
        hook_a = {side: face(L, uv(HOOK, (3, 2))) for side in ("north", "south")}
        hook_b = {side: face(L, uv(HOOK, (3, 2))) for side in ("west", "east")}
        elements.append(element((6.5, 9, 8), (9.5, 11, 8), hook_a, rotate=True, shade=False))
        elements.append(element((8, 9, 6.5), (8, 11, 9.5), hook_b, rotate=True, shade=False))
    texture = NS + "veil_lamp_" + look
    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:cutout",
        "textures": {"particle": texture, L: texture},
        "elements": elements,
    }


# ---------------------------------------------------------------- output

def write_png(name, image):
    to_image(image).save(os.path.join(TEXTURES, name + ".png"))


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as out:
        json.dump(data, out, indent=2)
        out.write("\n")


def animation(name, data):
    write_json(os.path.join(TEXTURES, name + ".png.mcmeta"), {"animation": data})


def preview(path, images):
    """All textures (first frame) side by side at 16x, on the dark of a dungeon."""
    scale, gap = 16, 8
    width = sum(16 * scale + gap for _ in images) + gap
    sheet = Image.new("RGBA", (width, 16 * scale + 2 * gap), (24, 22, 26, 255))
    x = gap
    for image in images:
        tile = to_image(image[:16]).resize((16 * scale, 16 * scale), Image.NEAREST)
        sheet.alpha_composite(tile, (x, gap))
        x += 16 * scale + gap
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    sheet.save(path)


def main(args):
    textures = {
        "seal_hearth": seal_hearth_sides(),
        "seal_hearth_top": seal_hearth_top(),
        "seal_hearth_glow": seal_hearth_glow(),
        "seal_hearth_flame": seal_hearth_flame(),
        "veil_lamp_off": veil_lamp(0.0),
        "veil_lamp_on": veil_lamp(1.0),
        "veil_lamp_flicker": veil_lamp_flicker(),
        "veil_mist_barrier": veil_mist_barrier(),
    }
    for name, image in textures.items():
        write_png(name, image)
    animation("seal_hearth_flame", {"frametime": 2})
    animation("veil_lamp_flicker", {"frames": [{"index": i, "time": t} for i, t in FLICKER_FRAMES]})
    animation("veil_mist_barrier", {"frametime": 4, "interpolate": True})

    write_json(os.path.join(MODELS, "seal_hearth.json"), seal_hearth_model())
    for look in ("off", "on", "flicker"):
        write_json(os.path.join(MODELS, "veil_lamp_%s.json" % look), veil_lamp_model(look, False))
        write_json(os.path.join(MODELS, "veil_lamp_%s_hanging.json" % look), veil_lamp_model(look, True))

    if "--preview" in args:
        preview(args[args.index("--preview") + 1], list(textures.values()))


if __name__ == "__main__":
    main(sys.argv[1:])
