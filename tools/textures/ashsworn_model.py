"""The Ashsworn (seal warden of border 3-4): model, UV layout and textures, built from the approved concept plate.

    python tools/textures/ashsworn_model.py [--preview DIR]        (from the repository root)

A fallen king of charred bronze, about 11.5 blocks with his crown: a seven pointed crown helm with a visor slit, three
layered pauldrons, a breastplate with the seal disc (two doors over the seal heart: the weak spot), four tassets, a
sword of about 7 blocks with a groove of lava, the empty spring jug on its chain and a mantle of black ash in six
strips.

Model space (Blockbench): he looks to -z, y is up, 16 units = 1 block, his right hand is at +x. The rest pose is the
statue's: the right forearm held forward with the hand on the sword that stands planted in the floor.

Writes:
- assets/corruptedadventure/geo/entity/ashsworn.geo.json            Bedrock geometry 1.12.0 (x mirrored, x/y rotations
                                                                    negated, as Blockbench exports)
- assets/corruptedadventure/textures/entity/ashsworn.png            awake
- assets/corruptedadventure/textures/entity/ashsworn_crust.png      asleep: the statue under its crust of ash
- assets/corruptedadventure/textures/entity/ashsworn_glowmask.png   emissive seams, runes, seal, lava groove and eyes
- assets/corruptedadventure/textures/entity/ashsworn_cracks_{1,2,3}.png   the white corruption per phase (emissive)

Every face gets its own place in the atlas (1 texel per model unit) and is painted from where its texels are in the
rest pose, so seams and cracks run on across cubes. Deterministic: the same input gives the same output.
Palette: the concept plate docs/design/img/zegelwachter-grens3-4-de-asgezworene.png.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from hollow_model import Node, face_frame, fbm, hash3, plates, rounded, value_noise  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure")
OUT_GEO = os.path.join(ASSETS, "geo/entity/ashsworn.geo.json")
TEXTURES = os.path.join(ASSETS, "textures/entity")

ATLAS_W = 512


def hexes(*values):
    return np.array([[int(v[i:i + 2], 16) for i in (0, 2, 4)] for v in values], dtype=np.float64)


CHARRED = hexes("14100D", "1D1713", "281F18", "35281D", "463424", "5C432B")
BRONZE = hexes("4E3820", "6B4C2A", "8A6434", "A87D40", "C49A50", "DCB766")
PATINA = hexes("1E2F28", "2A4236", "375546", "476A57", "5C8269")
EMBER = hexes("8A2410", "C2400F", "E8641A", "FF9A2A", "FFC54A", "FFE9A0")
ASHEN = hexes("0A0A0B", "111112", "191819", "222022", "2C2829", "383233")
CRUST = hexes("2E2C2B", "3B3937", "494643", "575450", "66625D", "76716B")
IRON = hexes("17161A", "232228", "313038", "42414A")
WHITE = np.array([255.0, 255.0, 255.0])
VOID = hexes("070505")[0]


# --- the skeleton and its cubes ---------------------------------------------------------------------------------------

class Bone:
    def __init__(self, name, pivot, rotation=(0, 0, 0), parent=None):
        self.name = name
        self.pivot = [float(v) for v in pivot]
        self.rotation = [float(v) for v in rotation]
        self.parent = parent
        self.cubes = []
        self.node = Node(name, self.pivot, self.rotation, parent.node if parent else None)


class Model:
    def __init__(self):
        self.bones = []

    def bone(self, name, pivot, rotation=(0, 0, 0), parent=None):
        b = Bone(name, pivot, rotation, parent)
        self.bones.append(b)
        return b

    @staticmethod
    def cube(bone, name, frm, size, mat, rot=(0, 0, 0), pivot=None, **info):
        frm = [float(v) for v in frm]
        to = [f + float(s) for f, s in zip(frm, size)]
        if pivot is None:
            pivot = [(a + b) / 2 for a, b in zip(frm, to)]
        bone.cubes.append({"name": name, "from": frm, "to": to, "pivot": [float(v) for v in pivot],
                           "rotation": [float(v) for v in rot], "mat": mat, "info": info})


def build():
    m = Model()
    c = m.cube
    root = m.bone("root", (0, 0, 0))
    waist = m.bone("waist", (0, 84, 0), parent=root)
    torso = m.bone("torso", (0, 98, 0), parent=waist)

    # --- legs
    for side, s in (("right", 1), ("left", -1)):
        leg = m.bone(f"leg_{side}", (s * 19, 80, 0), parent=root)
        c(leg, f"thigh_{side}", (s * 19 - 11, 44, -11), (22, 38, 22), "armor")
        c(leg, f"thigh_band_{side}", (s * 19 - 12, 60, -12), (24, 6, 24), "trim")
        shin = m.bone(f"shin_{side}", (s * 19, 46, 0), parent=leg)
        c(shin, f"shin_{side}", (s * 19 - 11, 9, -11), (22, 36, 22), "armor")
        c(shin, f"knee_{side}", (s * 19 - 9, 38, -15), (18, 16, 5), "trim")
        c(shin, f"knee_spike_{side}", (s * 19 - 3, 50, -16), (6, 10, 4), "trim", rot=(12, 0, 0))
        c(shin, f"greave_{side}", (s * 19 - 13, 12, -13), (26, 8, 26), "trim")
        c(shin, f"foot_{side}", (s * 19 - 13, 0, -19), (26, 10, 34), "armor")
        c(shin, f"toe_{side}", (s * 19 - 10, 0, -25), (20, 7, 6), "trim")

    # --- hips, belt, tassets
    c(waist, "pelvis", (-27, 76, -15), (54, 16, 30), "armor")
    c(waist, "belt", (-30, 86, -18), (60, 8, 36), "trim")
    c(waist, "buckle", (-8, 83, -21), (16, 13, 3), "patina")
    tf = m.bone("tasset_front", (0, 86, -18), parent=waist)
    c(tf, "tasset_front", (-12, 52, -20), (24, 34, 4), "tasset")
    c(tf, "tasset_front_tip", (-7, 44, -20), (14, 8, 4), "tasset")
    tb = m.bone("tasset_back", (0, 86, 18), parent=waist)
    c(tb, "tasset_back", (-18, 50, 16), (36, 36, 4), "tasset")
    for side, s in (("right", 1), ("left", -1)):
        ts = m.bone(f"tasset_{side}", (s * 30, 86, 0), (0, 0, s * 8), parent=waist)
        c(ts, f"tasset_{side}", (s * 30 - 3, 56, -14), (6, 32, 28), "tasset")
        c(ts, f"tasset_{side}_edge", (s * 30 - 4, 56, -15), (8, 5, 30), "trim")

    # --- torso: waist, breastplate with the seal disc
    c(torso, "abdomen", (-22, 92, -14), (44, 14, 28), "armor")
    c(torso, "abdomen_band", (-24, 97, -16), (48, 4, 32), "trim")
    c(torso, "chest_low", (-31, 104, -18), (62, 14, 36), "armor")
    c(torso, "chest", (-36, 116, -20), (72, 32, 40), "armor")
    c(torso, "chest_band", (-37, 141, -21), (74, 4, 42), "trim")
    c(torso, "collar", (-22, 146, -17), (44, 8, 32), "trim")
    c(torso, "backplate", (-28, 112, 18), (56, 32, 6), "armor")
    for i, (x, y, h) in enumerate(((-20, 140, 14), (0, 142, 18), (20, 140, 14))):
        c(torso, f"back_spine_{i}", (x - 4, y, 20), (8, h, 6), "trim", rot=(-22, 0, 0))
    # The seal disc: an octagon ring round the opening, the heart behind two doors.
    c(torso, "seal_hole", (-11, 115, -20.5), (22, 22, 0.5), "hole")
    c(torso, "seal_ring_top", (-9, 137, -23), (18, 4, 3), "seal")
    c(torso, "seal_ring_bottom", (-9, 111, -23), (18, 4, 3), "seal")
    c(torso, "seal_ring_right", (11, 117, -23), (4, 18, 3), "seal")
    c(torso, "seal_ring_left", (-15, 117, -23), (4, 18, 3), "seal")
    for i, (x, y) in enumerate(((7, 133), (-13, 133), (7, 113), (-13, 113))):
        c(torso, f"seal_ring_corner_{i}", (x, y, -22.5), (6, 6, 2.5), "seal")
    heart = m.bone("seal_heart", (0, 126, -21), parent=torso)
    c(heart, "heart_core", (-5, 121, -22), (10, 10, 2), "heart")
    c(heart, "heart_flare_v", (-2, 117, -21.5), (4, 18, 1.5), "heart")
    c(heart, "heart_flare_h", (-9, 124, -21.5), (18, 4, 1.5), "heart")
    for side, s in (("right", 1), ("left", -1)):
        door = m.bone(f"seal_door_{side}", (s * 11, 126, -23), parent=torso)
        c(door, f"seal_door_{side}", (min(0, s * 11), 115, -23.8), (11, 22, 1.6), "seal_door")
        c(door, f"seal_door_{side}_boss", (min(0, s * 5), 121, -25), (5, 10, 1.4), "trim")

    # --- head: crown helm
    head = m.bone("head", (0, 150, 0), parent=torso)
    c(head, "neck", (-9, 146, -9), (18, 8, 18), "armor")
    c(head, "helm", (-13, 150, -13), (26, 25, 26), "armor")
    c(head, "visor_slit", (-11, 161, -13.6), (22, 4, 0.8), "hole")
    c(head, "eye_right", (3, 161.5, -14), (4, 3, 0.6), "eye")
    c(head, "eye_left", (-7, 161.5, -14), (4, 3, 0.6), "eye")
    c(head, "brow", (-14, 165, -15), (28, 4, 3), "trim")
    c(head, "nasal", (-2, 150, -15), (4, 11, 2.5), "trim")
    c(head, "cheek_right", (10, 150, -14.5), (4, 11, 4), "trim")
    c(head, "cheek_left", (-14, 150, -14.5), (4, 11, 4), "trim")
    c(head, "crown_band", (-15, 173, -15), (30, 5, 30), "crown")
    # Seven points: the tall one in front, two beside it, two at the front corners and two behind.
    points = (((0, -13), 15), ((-7, -13), 10), ((7, -13), 10), ((-13, -9), 12), ((13, -9), 12), ((-11, 11), 9),
              ((11, 11), 9))
    for i, ((x, z), h) in enumerate(points):
        c(head, f"crown_point_{i}", (x - 2.5, 178, z - 1.5), (5, h * 0.6, 3), "crown")
        c(head, f"crown_tip_{i}", (x - 1.5, 178 + h * 0.6, z - 1), (3, h * 0.4, 2), "crown")

    # --- shoulders: three layers a side
    for side, s in (("right", 1), ("left", -1)):
        p = m.bone(f"pauldron_{side}", (s * 36, 144, 0), (0, 0, -s * 6), parent=torso)
        c(p, f"pauldron_{side}_low", (s * 43 - 13, 130, -22), (26, 11, 44), "armor")
        c(p, f"pauldron_{side}_mid", (s * 41 - 14, 140, -19), (28, 10, 38), "armor")
        c(p, f"pauldron_{side}_top", (s * 38 - 12, 149, -15), (24, 9, 30), "armor")
        c(p, f"pauldron_{side}_rim_low", (s * 43 - 14, 130, -23), (28, 3, 46), "trim")
        c(p, f"pauldron_{side}_rim_mid", (s * 41 - 15, 140, -20), (30, 3, 40), "trim")
        c(p, f"pauldron_{side}_rim_top", (s * 38 - 13, 149, -16), (26, 3, 32), "trim")
        c(p, f"pauldron_{side}_horn", (s * 50 - 3, 156, -4), (6, 12, 8), "trim", rot=(0, 0, -s * 24))

        # --- arms
        arm = m.bone(f"arm_{side}", (s * 44, 138, 0), parent=torso)
        c(arm, f"upper_arm_{side}", (s * 46 - 9, 104, -10), (18, 34, 20), "armor")
        c(arm, f"arm_band_{side}", (s * 46 - 10, 116, -11), (20, 5, 22), "trim")
        fore = m.bone(f"forearm_{side}", (s * 47, 106, 0), (78, 0, 0) if side == "right" else (8, 0, 0), parent=arm)
        c(fore, f"elbow_{side}", (s * 47 - 10, 100, -11), (20, 12, 22), "trim")
        c(fore, f"vambrace_{side}", (s * 47 - 11, 70, -12), (22, 32, 24), "armor")
        c(fore, f"cuff_{side}", (s * 47 - 12, 70, -13), (24, 6, 26), "trim")
        hand = m.bone(f"hand_{side}", (s * 47, 70, 0), parent=fore)
        c(hand, f"gauntlet_{side}", (s * 47 - 10, 54, -11), (20, 17, 22), "armor")
        c(hand, f"knuckles_{side}", (s * 47 - 11, 57, -13), (22, 5, 4), "trim")

    # --- sword: upright in the planted pose, whatever the forearm does
    grip = (47, 62, 0)
    sword = m.bone("sword", grip, (-78, 0, 0), parent=next(b for b in m.bones if b.name == "hand_right"))
    gx, gy = 47, 62
    # Model space under the sword bone's own turn: the grip stays at the hand, the blade hangs gy + 40 units down.
    c(sword, "pommel", (gx - 5, gy + 11, -5), (10, 9, 10), "crown")
    c(sword, "hilt", (gx - 3, gy - 9, -3), (6, 20, 6), "grip")
    c(sword, "guard", (gx - 19, gy - 15, -4), (38, 6, 8), "trim")
    c(sword, "guard_tip_a", (gx + 17, gy - 19, -3), (5, 10, 6), "trim")
    c(sword, "guard_tip_b", (gx - 22, gy - 19, -3), (5, 10, 6), "trim")
    c(sword, "blade", (gx - 6, gy - 91, -2), (12, 76, 4), "blade")
    c(sword, "blade_point", (gx - 4, gy - 99, -1.5), (8, 8, 3), "blade")

    # --- the empty spring jug on its chain, at the left hip
    chain = m.bone("chain", (-27, 86, -18), parent=waist)
    for i in range(5):
        c(chain, f"link_{i}", (-31 - i * 1.4 + (i % 2), 79 - i * 7, -23 - (i % 2)), (6 - 3 * (i % 2), 9, 3 + 3 * (i % 2)),
          "iron")
    jug = m.bone("jug", (-34, 48, -23), parent=chain)
    c(jug, "jug_mouth", (-39, 45, -28), (10, 4, 10), "jug_rim")
    c(jug, "jug_neck", (-37, 37, -26), (6, 8, 6), "jug")
    c(jug, "jug_shoulder", (-41, 31, -30), (14, 6, 14), "jug")
    c(jug, "jug_belly", (-44, 15, -33), (20, 16, 20), "jug")
    c(jug, "jug_band", (-45, 22, -34), (22, 4, 22), "jug_rim")
    c(jug, "jug_base", (-40, 10, -29), (12, 5, 12), "jug")

    # --- the mantle of ash: six strips of two pieces
    widths = (18, 17, 17, 17, 17, 18)
    x = -52.0
    for i, w in enumerate(widths):
        mid = x + w / 2
        spread = mid / 52.0
        z = 24 + (i % 2) * 1.5 - abs(spread) * 5
        top = m.bone(f"cloak_{i + 1}", (mid, 146, z), (-9, 0, -spread * 5), parent=torso)
        c(top, f"cloak_{i + 1}_upper", (x, 82, z - 1), (w, 66, 2), "cloak", strip=i, lower=False)
        low = m.bone(f"cloak_{i + 1}_tail", (mid, 83, z), (-3, 0, 0), parent=top)
        length = 64 + (7 * i) % 13
        c(low, f"cloak_{i + 1}_lower", (x - 1, 83 - length, z - 1.2), (w + 2, length, 2), "cloak", strip=i, lower=True)
        x += w - 1.4
    return m


# --- painting --------------------------------------------------------------------------------------------------------

# World heights (rest pose) where embers glow in the seams of the armour, as on the plate.
EMBER_BANDS = (18.5, 35.0, 66.5, 95.5, 102.5, 119.0, 139.5)


def paint_armor(world, normal, u, v, w, h, bronze_trim, clean=False):
    """Charred bronze in big plates (or the brighter trim), a worn rim round every face, soot low, patina in corners."""
    n = len(world)
    palette = BRONZE if bronze_trim else CHARRED
    tone, gap, _ = plates(world, (14.0, 11.0, 14.0), 11 if bronze_trim else 5)
    grime = fbm(world, (0.09, 0.09, 0.09), 17, octaves=3)
    shade = (1.0 if bronze_trim else 1.4) + tone * 1.7 + (grime - 0.5) * 2.4 + np.clip(normal[:, 1], -1, 1) * 0.7
    shade -= np.clip((40.0 - world[:, 1]) / 40.0, 0, 1) * 0.7
    if bronze_trim:
        shade += 0.3
    edge = np.minimum(np.minimum(u, w - u), np.minimum(v, h - v))
    shade = np.where((edge < 1.0) & (v < h / 2), shade + 1.4, shade)
    shade = np.where((edge < 1.0) & (v >= h / 2), shade - 1.2, shade)
    color = palette[np.clip(np.round(shade), 0, len(palette) - 1).astype(int)].copy()
    color[gap < 0.045] = CHARRED[0]
    soot = fbm(world, (0.07, 0.05, 0.07), 23) > (0.62 if bronze_trim else 0.7)
    soot &= not clean
    color[soot] = CHARRED[np.clip((grime[soot] * 4).astype(int), 0, 3)]
    green = fbm(world, (0.12, 0.12, 0.12), 29) + np.where(edge < 2.5, 0.08, 0.0) > 0.7
    green &= ~soot
    if not bronze_trim:
        green &= value_noise(world, (0.5, 0.5, 0.5), 31) > 0.6
    color[green] = PATINA[np.clip((grime[green] * 6 - 1).astype(int), 0, 4)]
    pits = value_noise(world, (0.8, 0.8, 0.8), 37) > 0.93
    color[pits] = CHARRED[1]
    glow = np.zeros(n, dtype=bool)
    # Embers in the seams: a thin glowing line at fixed heights, broken up along it.
    side_face = np.abs(normal[:, 1]) < 0.6
    for k, y in enumerate(EMBER_BANDS):
        band = side_face & (np.abs(world[:, 1] - y) < 1.01)
        if not band.any():
            continue
        along = world[:, 0] + world[:, 2] * 1.3
        run = value_noise(np.stack([along * 0.14, np.full(n, k * 7.0), np.zeros(n)], axis=1), (1, 1, 1), 41)
        hot = band & (run > 0.34)
        idx = np.clip(((run - 0.34) * 9 + 1).astype(int), 1, 5)
        color[band] = CHARRED[0]
        color[hot] = EMBER[idx[hot]]
        glow |= hot
    # Stray embers in the cracks between the plates.
    sparks = (gap < 0.045) & (fbm(world, (0.11, 0.11, 0.11), 43) > 0.67) & (not clean)
    color[sparks] = EMBER[2]
    glow |= sparks
    return color, glow


def paint(cube, face, world, normal, u, v, w, h):
    """(colour, glow, alpha) of one face's texels."""
    n = len(world)
    mat = cube["mat"]
    alpha = np.full(n, 255)
    glow = np.zeros(n, dtype=bool)
    if mat in ("armor", "trim", "crown", "tasset"):
        color, glow = paint_armor(world, normal, u, v, w, h, mat in ("trim", "crown"), clean=mat == "crown")
        if mat == "tasset" and face in ("north", "south", "east", "west"):
            # A runed border and a ragged, burnt hem.
            runes = (np.abs(v - (h - 7)) < 2.0) & (np.mod(u, 5.0) < 3.0) & (w > 8)
            color[runes] = EMBER[3]
            glow |= runes
            jag = h - 3.5 * value_noise(world * np.array([1.0, 0.0, 1.0]), (0.4, 1, 0.4), 47)
            alpha[(v > jag) & (h > 12)] = 0
        if mat == "crown" and face in ("north", "south", "east", "west") and h <= 6 and w > 12:
            gems = (np.mod(u, 7.0) < 2.0) & (np.abs(v - h / 2) < 1.0)
            color[gems] = EMBER[4]
            glow |= gems
    elif mat == "patina":
        t = fbm(world, (0.2, 0.2, 0.2), 53)
        color = PATINA[np.clip((t * 7 - 1.4).astype(int), 0, 4)].copy()
        edge = np.minimum(np.minimum(u, w - u), np.minimum(v, h - v)) < 1.0
        color[edge] = BRONZE[3]
    elif mat in ("jug", "jug_rim"):
        t = fbm(world, (0.16, 0.2, 0.16), 59)
        bumps = value_noise(world, (0.7, 0.7, 0.7), 61)
        palette = PATINA if mat == "jug" else BRONZE
        color = palette[np.clip((t * 6 - 0.8 + normal[:, 1] * 0.7).astype(int), 0, len(palette) - 1)].copy()
        color[bumps > 0.9] = CHARRED[2]
        # The crack the water left through.
        crack = (np.abs(world[:, 0] + 34 + 4 * np.sin(world[:, 1] * 0.5)) < 0.8) & (normal[:, 2] < -0.5)
        color[crack] = VOID
    elif mat == "iron":
        t = value_noise(world, (0.6, 0.6, 0.6), 63)
        color = IRON[np.clip((t * 4 + normal[:, 1]).astype(int), 0, 3)].copy()
    elif mat == "grip":
        wrap = np.mod(v + u * 0.6, 4.0) < 1.2
        color = np.where(wrap[:, None], BRONZE[1], CHARRED[1])
    elif mat == "blade":
        t = fbm(world * np.array([1.0, 0.25, 1.0]), (0.4, 0.4, 0.4), 67)
        color = IRON[np.clip((t * 5 - 0.8).astype(int), 0, 3)].copy()
        flat = face in ("north", "south")
        if flat:
            mid = np.abs(u - w / 2)
            color[(mid > w / 2 - 1.01)] = BRONZE[2]
            wave = np.sin(world[:, 1] * 0.35) * 0.7
            groove = np.abs(u - w / 2 - wave) < 2.2
            heat = value_noise(world * np.array([1.0, 0.35, 1.0]), (0.6, 0.6, 0.6), 69)
            core = np.abs(u - w / 2 - wave) < 1.0
            idx = np.clip((heat * 4 + core * 2).astype(int), 1, 5)
            color[groove] = EMBER[idx[groove]]
            glow |= groove
    elif mat == "seal":
        t = fbm(world, (0.2, 0.2, 0.2), 71)
        color = PATINA[np.clip((t * 6 - 0.8).astype(int), 0, 4)].copy()
        rim = np.minimum(np.minimum(u, w - u), np.minimum(v, h - v)) < 1.0
        color[rim] = BRONZE[4]
        runes = face == "north"
        if runes:
            mark = (hash3(np.floor(world[:, 0] / 2).astype(np.int64), np.floor(world[:, 1] / 2).astype(np.int64), 0, 73)
                    > 0.7) & ~rim
            color[mark] = BRONZE[5]
            glow |= mark
    elif mat == "seal_door":
        t = fbm(world, (0.25, 0.25, 0.25), 75)
        color = PATINA[np.clip((t * 6 - 1.2).astype(int), 0, 4)].copy()
        d = np.hypot(world[:, 0], world[:, 1] - 126.0)
        ring = (np.abs(d - 8.5) < 1.0) | (np.abs(d - 4.5) < 0.6)
        color[ring] = BRONZE[3]
        spoke = (np.abs(np.mod(np.arctan2(world[:, 1] - 126.0, world[:, 0]), math.pi / 4) - math.pi / 8) < 0.12) & (d > 5)
        color[spoke] = BRONZE[2]
        color[np.abs(world[:, 0]) < 1.0] = CHARRED[0]
        seam = (np.abs(world[:, 0]) < 0.6) & (face == "north")
        color[seam] = EMBER[3]
        glow |= seam
        core = (d < 3.2) & (face == "north")
        color[core] = EMBER[5]
        color[core & (d < 1.8)] = WHITE
        glow |= core
    elif mat == "heart":
        d = np.hypot(world[:, 0], world[:, 1] - 126.0)
        color = np.where((d < 3.5)[:, None], WHITE, np.where((d < 6)[:, None], EMBER[5], EMBER[4]))
        glow = np.ones(n, dtype=bool)
    elif mat == "eye":
        color = np.repeat(WHITE[None, :], n, axis=0)
        glow = np.ones(n, dtype=bool)
    elif mat == "hole":
        color = np.repeat(VOID[None, :], n, axis=0)
        deep = value_noise(world, (0.5, 0.5, 0.5), 77) > 0.75
        color[deep] = CHARRED[1]
    elif mat == "cloak":
        color, glow, alpha = paint_cloak(cube, world, u, v, w, h)
        if face not in ("north", "south"):
            alpha[:] = 0
    else:
        raise ValueError(mat)
    return color, glow, alpha


def paint_cloak(cube, world, u, v, w, h):
    """Black ash cloth: folds, grey flakes, sparks; the edges and the hem fray away into holes."""
    n = len(world)
    strip, lower = cube["info"]["strip"], cube["info"]["lower"]
    flat = np.stack([world[:, 0], world[:, 1], np.zeros(n)], axis=1)
    fold = np.sin(world[:, 0] * 0.55 + 3 * value_noise(flat, (0.05, 0.03, 1), 81 + strip))
    t = fbm(flat, (0.14, 0.07, 1), 83)
    color = ASHEN[np.clip((t * 5 + fold * 1.3 - 0.4).astype(int), 0, 5)].copy()
    flakes = value_noise(flat, (0.8, 0.8, 1), 85) > 0.9
    color[flakes] = CRUST[1]
    glow = (hash3(np.floor(world[:, 0]).astype(np.int64), np.floor(world[:, 1]).astype(np.int64), strip, 87) > 0.993)
    color[glow] = EMBER[3]
    alpha = np.full(n, 255)
    edge = np.minimum(u, w - u)
    fray = value_noise(flat, (0.3, 0.16, 1), 89)
    alpha[edge < (fray - 0.45) * (11 if lower else 5)] = 0
    if lower:
        down = v / h
        holes = value_noise(flat, (0.22, 0.16, 1), 91) < (down - 0.35) * 0.75
        alpha[holes] = 0
        tongue = h * (0.7 + 0.3 * value_noise(np.stack([world[:, 0], np.zeros(n), np.zeros(n)], axis=1), (0.28, 1, 1), 93))
        alpha[v > tongue] = 0
        rim = (alpha > 0) & (v > tongue - 2.0) & (value_noise(flat, (0.5, 0.5, 1), 95) > 0.55)
        color[rim] = EMBER[2]
        glow |= rim
    return color, glow & (alpha > 0), alpha


def paint_crust(color, world, alpha_mat):
    """The sleeping statue: everything under a grey crust of ash, no light anywhere."""
    lum = color @ np.array([0.3, 0.55, 0.15])
    grain = fbm(world, (0.13, 0.13, 0.13), 101)
    flake = value_noise(world, (0.55, 0.55, 0.55), 103)
    shade = np.clip(lum / 55.0 + (grain - 0.5) * 3.6 + 1.2, 0, 5)
    out = CRUST[shade.astype(int)].copy()
    out[flake > 0.87] = CRUST[5]
    out[flake < 0.12] = CRUST[0]
    cracked = np.abs(fbm(world, (0.045, 0.045, 0.045), 105, octaves=2) - 0.5) < 0.006
    out[cracked] = CRUST[0]
    if alpha_mat in ("eye", "heart", "hole"):
        out[:] = CRUST[0]
    return out


# The corruption: polylines in the front view of the rest pose (x, y), as on the plate: from the helm over the left half
# of the breast down the left arm; each phase adds its own.
CRACKS = {
    1: [[(-1, 184), (-3, 171), (2, 164), (-6, 150), (-12, 143), (-22, 141), (-33, 146), (-44, 142)],
        [(-12, 143), (-14, 130), (-24, 118), (-22, 104)],
        [(-33, 146), (-40, 128), (-47, 112), (-46, 96)]],
    2: [[(-22, 141), (-28, 130), (-34, 126)],
        [(-44, 142), (-53, 134), (-52, 120), (-57, 108)],
        [(-46, 96), (-52, 84), (-46, 70), (-50, 58)],
        [(-22, 104), (-14, 94), (-20, 80), (-16, 62), (-24, 46)],
        [(-6, 150), (4, 146), (12, 150), (22, 144)]],
    3: [[(22, 144), (30, 132), (26, 118), (34, 106)],
        [(30, 132), (44, 138), (50, 122), (46, 108)],
        [(-24, 46), (-17, 32), (-22, 16), (-15, 4)],
        [(-16, 62), (-6, 78), (2, 90), (12, 100), (10, 110)],
        [(12, 100), (20, 80), (16, 64), (24, 44), (20, 22)],
        [(-3, 171), (-10, 168), (-13, 158)], [(2, 164), (11, 169), (13, 177)]],
}


def crack_distance(world, lines):
    jag = np.stack([value_noise(world, (0.22, 0.22, 0.22), 111) - 0.5, value_noise(world, (0.22, 0.22, 0.22), 113) - 0.5],
                   axis=1) * 6.0
    p = world[:, :2] + jag
    best = np.full(len(world), 1e9)
    for line in lines:
        for a, b in zip(line, line[1:]):
            a, b = np.array(a, float), np.array(b, float)
            ab = b - a
            t = np.clip((p - a) @ ab / (ab @ ab), 0, 1)
            best = np.minimum(best, np.linalg.norm(p - a - t[:, None] * ab, axis=1))
    return best


def paint_cracks(phase, cube, world, alpha):
    lines = [line for k in range(1, phase + 1) for line in CRACKS[k]]
    d = crack_distance(world, lines)
    core = 0.8 + 0.25 * phase
    out = np.zeros((len(world), 4))
    halo = (d < core + 1.2) & (alpha > 0)
    out[halo] = [150, 170, 215, 120]
    hot = (d < core) & (alpha > 0)
    out[hot] = [255, 255, 255, 255]
    if cube["mat"] == "cloak" or cube["name"].startswith(("blade", "jug", "link_")):
        out[:] = 0
    if phase == 3 and cube["name"] == "visor_slit":
        out[:] = [255, 255, 255, 255]
    return out.astype(np.uint8)


# --- atlas -----------------------------------------------------------------------------------------------------------

def pack(faces):
    order = sorted(range(len(faces)), key=lambda i: (-faces[i]["sh"], -faces[i]["sw"]))
    x = y = shelf = 0
    for i in order:
        f = faces[i]
        if x + f["sw"] > ATLAS_W:
            x, y, shelf = 0, y + shelf, 0
        f["sx"], f["sy"] = x, y
        x += f["sw"]
        shelf = max(shelf, f["sh"])
    return int(math.ceil((y + shelf) / 16.0) * 16)


def paint_all(model):
    faces = []
    for bone in model.bones:
        for cube in bone.cubes:
            node = Node(cube["name"], cube["pivot"], cube["rotation"], bone.node)
            for face in ("north", "east", "south", "west", "up", "down"):
                corner, uax, vax, nrm = face_frame(face, cube["from"], cube["to"])
                w, h = float(np.linalg.norm(uax)), float(np.linalg.norm(vax))
                faces.append({"bone": bone, "cube": cube, "face": face, "node": node,
                              "corner": np.array(corner, float), "u": np.array(uax, float), "v": np.array(vax, float),
                              "normal": np.array(nrm, float), "w": w, "h": h,
                              "sw": max(1, int(math.ceil(w - 1e-6))), "sh": max(1, int(math.ceil(h - 1e-6)))})
    atlas_h = pack(faces)
    sheets = {name: np.zeros((atlas_h, ATLAS_W, 4), dtype=np.uint8)
              for name in ("", "_crust", "_glowmask", "_cracks_1", "_cracks_2", "_cracks_3")}
    for fc in faces:
        cube = fc["cube"]
        sw, sh = fc["sw"], fc["sh"]
        jj, ii = np.meshgrid(np.arange(sh), np.arange(sw), indexing="ij")
        uu = ((ii + 0.5) / sw).reshape(-1, 1)
        vv = ((jj + 0.5) / sh).reshape(-1, 1)
        local = fc["corner"] + uu * fc["u"] + vv * fc["v"]
        world = fc["node"].to_world(local)
        normal = np.repeat(fc["node"].dir_to_world(fc["normal"][None, :]), len(world), axis=0)
        color, glow, alpha = paint(cube, fc["face"], world, normal, uu[:, 0] * fc["w"], vv[:, 0] * fc["h"],
                                   fc["w"], fc["h"])
        ys, xs = jj.reshape(-1) + fc["sy"], ii.reshape(-1) + fc["sx"]
        rgb = np.clip(color, 0, 255).astype(np.uint8)
        sheets[""][ys, xs, :3] = rgb
        sheets[""][ys, xs, 3] = alpha
        sheets["_crust"][ys, xs, :3] = np.clip(paint_crust(color, world, cube["mat"]), 0, 255).astype(np.uint8)
        sheets["_crust"][ys, xs, 3] = alpha
        lit = glow & (alpha > 0)
        sheets["_glowmask"][ys[lit], xs[lit], :3] = rgb[lit]
        sheets["_glowmask"][ys[lit], xs[lit], 3] = 255
        for phase in (1, 2, 3):
            sheets[f"_cracks_{phase}"][ys, xs] = paint_cracks(phase, cube, world, alpha)
        fc["uv"] = [fc["sx"], fc["sy"], fc["sx"] + fc["w"], fc["sy"] + fc["h"]]
    return faces, sheets, atlas_h


def write_geo(model, faces, atlas_h):
    uvs = {}
    for fc in faces:
        uvs.setdefault(id(fc["cube"]), {})[fc["face"]] = fc["uv"]
    bones = []
    for b in model.bones:
        o = b.pivot
        bone = {"name": b.name}
        if b.parent:
            bone["parent"] = b.parent.name
        bone["pivot"] = rounded([-o[0], o[1], o[2]])
        r = b.rotation
        if any(r):
            bone["rotation"] = rounded([-r[0], -r[1], r[2]])
        cubes = []
        for el in b.cubes:
            f, t = el["from"], el["to"]
            cube = {"origin": rounded([-t[0], f[1], f[2]]), "size": rounded([t[i] - f[i] for i in range(3)])}
            r = el["rotation"]
            if any(r):
                p = el["pivot"]
                cube["pivot"] = rounded([-p[0], p[1], p[2]])
                cube["rotation"] = rounded([-r[0], -r[1], r[2]])
            uv = {}
            for face in ("north", "east", "south", "west", "up", "down"):
                u0, v0, u1, v1 = uvs[id(el)][face]
                if face in ("up", "down"):
                    uv[face] = {"uv": rounded([u1, v1]), "uv_size": rounded([u0 - u1, v0 - v1])}
                else:
                    uv[face] = {"uv": rounded([u0, v0]), "uv_size": rounded([u1 - u0, v1 - v0])}
            cube["uv"] = uv
            cubes.append(cube)
        if cubes:
            bone["cubes"] = cubes
        bones.append(bone)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.ashsworn", "texture_width": ATLAS_W, "texture_height": atlas_h,
                        "visible_bounds_width": 24, "visible_bounds_height": 16, "visible_bounds_offset": [0, 7, 0]},
        "bones": bones}]}
    os.makedirs(os.path.dirname(OUT_GEO), exist_ok=True)
    with open(OUT_GEO, "w", encoding="utf-8", newline="\n") as f:
        json.dump(geo, f, indent="\t")
        f.write("\n")


# --- preview: a small orthographic renderer, to judge shapes and animations without the game -------------------------

def posed_nodes(model, pose):
    """Bone name -> Node with the animation offsets of {bone: {"rotation": [...], "position": [...]}} (Bedrock signs)."""
    nodes = {}

    class Moved(Node):
        def __init__(self, name, origin, rot, parent, offset):
            super().__init__(name, origin, rot, parent)
            self.offset = offset

        def to_world(self, points):
            q = (points - self.origin) @ self.rot.T + self.origin + self.offset
            return self.parent.to_world(q) if self.parent else q

    for b in model.bones:
        ch = pose.get(b.name, {})
        r = ch.get("rotation", [0, 0, 0])
        p = ch.get("position", [0, 0, 0])
        rot = [b.rotation[0] - r[0], b.rotation[1] - r[1], b.rotation[2] + r[2]]
        nodes[b.name] = Moved(b.name, b.pivot, rot, nodes[b.parent.name] if b.parent else None,
                              np.array([-p[0], p[1], p[2]], float))
    return nodes


def render(model, faces, layers, atlas_h, yaw, pose=None, scale=3.0, size=(150, 210)):
    """layers: list of (sheet, emissive). Looks at the front for yaw 0."""
    width, height = int(size[0] * scale), int(size[1] * scale)
    image = np.zeros((height, width, 3)) + np.array([34, 30, 34])
    depth = np.full((height, width), 1e9)
    nodes = posed_nodes(model, pose or {})
    a = math.radians(yaw)
    view = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    for fc in faces:
        cube = fc["cube"]
        node = Node(cube["name"], cube["pivot"], cube["rotation"], nodes[fc["bone"].name])
        normal = view @ node.dir_to_world(fc["normal"][None, :])[0]
        sw, sh = max(2, int(fc["w"] * scale * 1.5)), max(2, int(fc["h"] * scale * 1.5))
        jj, ii = np.meshgrid(np.arange(sh), np.arange(sw), indexing="ij")
        uu = ((ii + 0.5) / sw).reshape(-1)
        vv = ((jj + 0.5) / sh).reshape(-1)
        local = fc["corner"] + uu[:, None] * fc["u"] + vv[:, None] * fc["v"]
        p = node.to_world(local) @ view.T
        # Looking along +z with his front (-z) towards us; screen x mirrors model x.
        px = (width / 2 - p[:, 0] * scale).astype(int)
        py = (height - 10 * scale - p[:, 1] * scale).astype(int)
        tx = (fc["sx"] + uu * fc["w"]).astype(int).clip(0, ATLAS_W - 1)
        ty = (fc["sy"] + vv * fc["h"]).astype(int).clip(0, atlas_h - 1)
        light = 0.55 + 0.45 * max(0.0, float(normal @ np.array([0.35, 0.55, -0.75])))
        color = np.zeros((len(p), 3))
        mask = np.zeros(len(p), dtype=bool)
        for sheet, emissive in layers:
            texel = sheet[ty, tx].astype(float)
            on = texel[:, 3] > 20
            alpha = texel[:, 3:4] / 255.0
            shaded = texel[:, :3] * (1.0 if emissive else light)
            color = np.where(on[:, None], shaded * alpha + color * (1 - alpha), color)
            mask |= on
        inside = mask & (px >= 0) & (px < width) & (py >= 0) & (py < height)
        px, py, z, color = px[inside], py[inside], p[inside, 2], color[inside]
        order = np.argsort(-z)
        px, py, z, color = px[order], py[order], z[order], color[order]
        near = z < depth[py, px]
        image[py[near], px[near]] = color[near]
        depth[py[near], px[near]] = z[near]
    return Image.fromarray(image.clip(0, 255).astype(np.uint8), "RGB")


def main():
    model = build()
    faces, sheets, atlas_h = paint_all(model)
    os.makedirs(TEXTURES, exist_ok=True)
    for suffix, sheet in sheets.items():
        Image.fromarray(sheet, "RGBA").save(os.path.join(TEXTURES, f"ashsworn{suffix}.png"), optimize=True)
    write_geo(model, faces, atlas_h)
    print(f"atlas {ATLAS_W}x{atlas_h}, {len(faces)} faces, {len(model.bones)} bones")
    if "--preview" in sys.argv:
        out = sys.argv[sys.argv.index("--preview") + 1]
        os.makedirs(out, exist_ok=True)
        awake = [(sheets[""], False), (sheets["_glowmask"], True), (sheets["_cracks_1"], True)]
        shots = [render(model, faces, awake, atlas_h, 0), render(model, faces, awake, atlas_h, 35),
                 render(model, faces, awake, atlas_h, 90), render(model, faces, awake, atlas_h, 180),
                 render(model, faces, [(sheets["_crust"], False)], atlas_h, 20),
                 render(model, faces, awake[:2] + [(sheets["_cracks_3"], True)], atlas_h, 0)]
        sheet = Image.new("RGB", (shots[0].width * 3, shots[0].height * 2))
        for i, shot in enumerate(shots):
            sheet.paste(shot, ((i % 3) * shot.width, (i // 3) * shot.height))
        sheet.save(os.path.join(out, "model.png"))


if __name__ == "__main__":
    sys.exit(main())
