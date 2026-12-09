"""The Unbound Warden (phase 4, the seal warden of boundary 4-5): model, UV layout and textures.

    python tools/textures/unbound_warden_model.py        (from the repository root)

A half-unravelled knight of about eleven blocks, held together by chains only. Following the approved concept plate
docs/design/img/zegelwachter-grens4-5-de-ontbonden-wachter.png: a crown of broken seal teeth (one still whole), a helm
that floats above the gorget with Herobrine's white eyes in the visor, old steel with brass rims and light blue seal
runes, the sky glass lens of the seal lock on his chest, a right arm of steel and a left arm that is only void with loose
plates around it, both hands on the seal key sword, four chains anchored in the floor, six loose plates around him and a
mantle of green poison mist that falls apart into glitch noise.

Model space (Blockbench): he looks to -z (so his left is -x), y is up, 1 block = 16 units, the feet stand at y = 0.

Writes:
- assets/corruptedadventure/geo/entity/unbound_warden.geo.json
- assets/corruptedadventure/textures/entity/unbound_warden.png           awake: steel, brass, void
- assets/corruptedadventure/textures/entity/unbound_warden_glowmask.png  eyes, cracks, runes, lenses, void stars
- assets/corruptedadventure/textures/entity/unbound_warden_mantle.png    the see-through poison mist (translucent pass)
- assets/corruptedadventure/textures/entity/unbound_warden_stone.png     asleep: the statue of seal stone

The generic cube/UV/noise helpers come from lost_keeper_model.py. Deterministic.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import lost_keeper_model as m  # noqa: E402

ASSETS = m.ASSETS
OUT_GEO = os.path.join(ASSETS, "geo/entity/unbound_warden.geo.json")
TEX_DIR = os.path.join(ASSETS, "textures/entity")
OUT_TEX = os.path.join(TEX_DIR, "unbound_warden.png")
OUT_GLOW = os.path.join(TEX_DIR, "unbound_warden_glowmask.png")
OUT_MANTLE = os.path.join(TEX_DIR, "unbound_warden_mantle.png")
OUT_STONE = os.path.join(TEX_DIR, "unbound_warden_stone.png")
ATLAS_W = 512

hexes = m.hexes
# The swatches of the concept plate.
STEEL = hexes("1E222A", "2A2F39", "3A404D", "4D5463", "666D7C", "868D99", "A6ABB4")
BRASS = hexes("2E2418", "453722", "63502F", "846C42", "A38956", "C2A86E")
CHAIN = hexes("0B0B0F", "18181E", "2C2E35", "46484F", "6B6E77", "8C8F97")
GLASS = hexes("2E5F88", "3F7FAE", "5FA9D6", "8FCBEA", "C4E8F8", "EAF8FF")
VOID = hexes("04030A", "0A0714", "130D24", "1E1638", "2E2250", "B8A6E0", "E6E0FF")
WHITE = hexes("C4D2EC", "E6EEFF", "FFFFFF")
MIST = hexes("1E242C", "283226", "304A1C", "45631D", "62841F", "86AA32", "A8CC4E", "C8E476")
GLITCH = hexes("FF2EE0", "2EF0FF", "9BFF3A", "101014")
STONE = hexes("22262C", "2E333B", "3C434C", "4C545E", "5E666F", "717983", "868D96")


# --- geometry -------------------------------------------------------------------------------------------------------

def direction_rotation(a, b):
    """Rotation (Blockbench degrees, y = 0) that turns a cube hanging down from a onto the line a -> b."""
    d = np.array(b, float) - np.array(a, float)
    length = float(np.linalg.norm(d))
    d = d / length
    rx = math.asin(max(-1.0, min(1.0, -d[2])))
    rz = math.asin(max(-1.0, min(1.0, d[0] / max(math.cos(rx), 1e-6))))
    return (math.degrees(rx), 0.0, math.degrees(rz)), length


def box(b, group, name, x, y, z, mat, rot=(0, 0, 0), origin=None, **info):
    return b.cube(group, name, [x[0], y[0], z[0]], [x[1], y[1], z[1]], origin=origin, rot=rot, mat=mat, **info)


def mirrored(side, x):
    """x range for a side: side +1 is his right (+x), -1 his left."""
    return (x[0], x[1]) if side > 0 else (-x[1], -x[0])


def add_leg(b, hips, side):
    name = "right" if side > 0 else "left"
    leg = b.group(f"leg_{name}", [side * 11, 64, 0], parent=hips)
    box(b, leg, f"thigh_core_{name}", mirrored(side, (7, 15)), (30, 66), (-5, 5), "void")
    box(b, leg, f"thigh_{name}", mirrored(side, (3.5, 18.5)), (37, 64), (-8.5, 8.5), "steel", trim="bottom")
    shin = b.group(f"shin_{name}", [side * 11, 34, 0], parent=leg)
    box(b, shin, f"knee_{name}", mirrored(side, (5, 17)), (29, 40), (-11, -7), "steel", trim="all", rune="diamond")
    box(b, shin, f"knee_wing_{name}", mirrored(side, (18, 21)), (30, 39), (-6, 3), "brass")
    box(b, shin, f"greave_{name}", mirrored(side, (3, 19)), (9, 32), (-8, 8), "steel", trim="top", rune="line")
    box(b, shin, f"ankle_{name}", mirrored(side, (2.5, 19.5)), (6, 10), (-9, 9), "brass")
    box(b, shin, f"boot_{name}", mirrored(side, (2, 20)), (0, 7), (-14, 9), "steel", trim="bottom")
    box(b, shin, f"boot_toe_{name}", mirrored(side, (5, 17)), (0, 4), (-18, -13), "brass")


def add_hips(b, root):
    hips = b.group("hips", [0, 66, 0], parent=root)
    box(b, hips, "pelvis_core", (-12, 12), (60, 76), (-7, 7), "void")
    box(b, hips, "belt", (-18, 18), (65, 72), (-10.5, 10.5), "brass", rune="belt")
    box(b, hips, "belt_boss", (-5, 5), (63, 74), (-12, -10), "lens", small=True)
    box(b, hips, "tasset_front_left", (-18, -6), (45, 66), (-12.5, -9), "steel", rot=(-6, 0, -4), origin=[-12, 66, -10], trim="all")
    box(b, hips, "tasset_front_right", (6, 18), (45, 66), (-12.5, -9), "steel", rot=(-6, 0, 4), origin=[12, 66, -10], trim="all")
    box(b, hips, "tasset_side_left", (-21, -18), (46, 66), (-8, 8), "steel", rot=(0, 0, -7), origin=[-19, 66, 0], trim="bottom")
    box(b, hips, "tasset_side_right", (18, 21), (46, 66), (-8, 8), "steel", rot=(0, 0, 7), origin=[19, 66, 0], trim="bottom")
    box(b, hips, "tasset_back", (-16, 16), (43, 66), (9, 12), "steel", rot=(6, 0, 0), origin=[0, 66, 10], trim="bottom")
    add_leg(b, hips, -1)
    add_leg(b, hips, 1)
    return hips


def add_torso(b, hips):
    torso = b.group("torso", [0, 72, 0], parent=hips)
    box(b, torso, "belly_core", (-11, 11), (72, 101), (-7, 7), "void")
    for k, (y0, y1, half) in enumerate(((74, 81, 13), (83, 90, 14), (92, 99, 15))):
        box(b, torso, f"belly_lame_left_{k}", (-half, -1.5), (y0, y1), (-10.5, -7), "steel", rot=(0, 0, -3 + k), trim="bottom")
        box(b, torso, f"belly_lame_right_{k}", (1.5, half), (y0, y1), (-10.5, -7), "steel", rot=(0, 0, 3 - k), trim="bottom")
        box(b, torso, f"belly_back_{k}", (-half, half), (y0, y1), (7, 10), "steel")
    chest = b.group("chest", [0, 100, 0], parent=torso)
    box(b, chest, "chest_core", (-16, 16), (99, 139), (-8, 8), "void")
    left = b.group("chest_plate_left", [-12, 118, -10], parent=chest)
    box(b, left, "breast_left", (-22, -5), (103, 136), (-13, -8), "steel", trim="all", rune="column")
    box(b, left, "breast_left_low", (-17, -2), (100, 107), (-12, -8), "steel", rot=(0, 0, -12), trim="bottom")
    right = b.group("chest_plate_right", [12, 118, -10], parent=chest)
    box(b, right, "breast_right", (5, 22), (103, 136), (-13, -8), "steel", trim="all", rune="column")
    box(b, right, "breast_right_low", (2, 17), (100, 107), (-12, -8), "steel", rot=(0, 0, 12), trim="bottom")
    lock = b.group("seal_lock", [0, 121, -13], parent=chest)
    box(b, lock, "lock_ring_top", (-10, 10), (129, 132), (-14.5, -11), "brass")
    box(b, lock, "lock_ring_bottom", (-10, 10), (110, 113), (-14.5, -11), "brass")
    box(b, lock, "lock_ring_left", (-10, -7), (113, 129), (-14.5, -11), "brass")
    box(b, lock, "lock_ring_right", (7, 10), (113, 129), (-14.5, -11), "brass")
    box(b, lock, "lock_lens", (-7, 7), (114, 128), (-16, -9), "lens")
    box(b, lock, "lock_core", (-4, 4), (117, 125), (-17.5, -15.5), "lens", bright=True)
    box(b, chest, "collar", (-21, 21), (134, 140), (-12, 10), "steel", trim="all")
    box(b, chest, "gorget", (-12, 12), (139, 144), (-11.5, 10), "brass")
    box(b, chest, "back_plate_left", (-20, -3), (101, 134), (8, 13), "steel", trim="all")
    box(b, chest, "back_plate_right", (3, 20), (101, 134), (8, 13), "steel", trim="all")
    box(b, chest, "neck_wisp", (-5, 5), (142, 149), (-5, 5), "void")
    return torso, chest


def add_shoulder(b, chest, side):
    name = "right" if side > 0 else "left"
    sh = b.group(f"shoulder_{name}", [side * 22, 133, 0], parent=chest)
    box(b, sh, f"pauldron_{name}", mirrored(side, (19, 39)), (123, 142), (-13, 13), "steel", trim="all", rune="sigil")
    box(b, sh, f"pauldron_top_{name}", mirrored(side, (21, 36)), (141, 147), (-11, 11), "steel", trim="bottom")
    box(b, sh, f"pauldron_crest_{name}", mirrored(side, (23, 32)), (146, 150), (-4, 4), "brass")
    box(b, sh, f"pauldron_lame_{name}", mirrored(side, (25, 41)), (116, 124), (-11, 11), "steel",
        rot=(0, 0, -side * 9), trim="bottom")


def add_arms(b, chest):
    # His right arm: whole steel, down to the elbow and from there forward and in, to the grip.
    arm = b.group("arm_right", [27, 128, 0], parent=chest)
    box(b, arm, "upper_core_right", (25, 31), (98, 126), (-3, 3), "void")
    box(b, arm, "rerebrace_right", (22, 34), (104, 122), (-6.5, 6.5), "steel", trim="bottom")
    fore = b.group("forearm_right", [28, 100, 0], parent=arm)
    rot, length = direction_rotation((28, 100, 0), (7, 90, -19))
    box(b, fore, "vambrace_right", (23, 33), (100 - length + 3, 101), (-5, 5), "steel", rot=rot, origin=[28, 100, 0],
        trim="all", rune="line")
    box(b, fore, "couter_right", (23, 34), (95, 106), (-6, 6), "brass")
    hand = b.group("hand_right", [5, 91, -20], parent=fore)
    box(b, hand, "gauntlet_right", (-3.5, 8), (86, 95), (-25, -15), "steel", trim="all")

    # His left arm is only void; three loose plates keep its shape.
    arm = b.group("arm_left", [-27, 128, 0], parent=chest)
    box(b, arm, "void_upper_left", (-30, -25), (99, 126), (-2.5, 2.5), "void")
    plate = b.group("arm_plate_1", [-30, 112, 0], parent=arm)
    box(b, plate, "loose_rerebrace", (-36, -26), (106, 119), (-7, 5), "steel", rot=(6, 18, -8), trim="all")
    fore = b.group("forearm_left", [-28, 100, 0], parent=arm)
    rot, length = direction_rotation((-28, 100, 0), (-7, 96, -19))
    box(b, fore, "void_fore_left", (-30.5, -25.5), (100 - length, 101), (-2.5, 2.5), "void", rot=rot, origin=[-28, 100, 0])
    plate = b.group("arm_plate_2", [-26, 99, -4], parent=fore)
    box(b, plate, "loose_couter", (-31, -23), (94, 104), (-9, -1), "steel", rot=(-12, 25, 14), trim="all")
    plate = b.group("arm_plate_3", [-15, 98, -13], parent=fore)
    box(b, plate, "loose_vambrace", (-20, -11), (94, 102), (-19, -9), "steel", rot=(8, 42, -10), trim="all", rune="line")
    hand = b.group("hand_left", [-5, 97, -20], parent=fore)
    box(b, hand, "gauntlet_left", (-8, 3.5), (95, 103), (-25, -15), "steel", trim="all")


def add_sword(b, arm_right):
    sword = b.group("sword", [0, 93, -20], parent=arm_right)
    box(b, sword, "grip", (-2.2, 2.2), (85, 107), (-22.2, -17.8), "grip")
    box(b, sword, "pommel", (-4, 4), (107, 113), (-24, -16), "brass")
    box(b, sword, "pommel_gem", (-2, 2), (108, 112), (-25, -24), "lens", small=True)
    box(b, sword, "guard", (-20, 20), (79, 85), (-23, -17), "brass", rune="belt")
    box(b, sword, "guard_end_left", (-23, -19), (76, 85), (-23.5, -16.5), "brass")
    box(b, sword, "guard_end_right", (19, 23), (76, 85), (-23.5, -16.5), "brass")
    box(b, sword, "guard_lens", (-4.5, 4.5), (77, 86), (-25, -15), "lens")
    box(b, sword, "blade", (-5, 5), (4, 79), (-21.5, -18.5), "blade")
    box(b, sword, "blade_point", (-3, 3), (-2, 4), (-21.3, -18.7), "blade")
    box(b, sword, "blade_tip", (-1.2, 1.2), (-6, -2), (-21, -19), "blade")


def add_head(b, chest):
    head = b.group("head", [0, 148, 0], parent=chest)
    box(b, head, "helm_back", (-13, 13), (148, 169), (-8, 13), "steel", trim="bottom")
    box(b, head, "helm_top", (-12, 12), (169, 173), (-10, 11), "steel", trim="all")
    box(b, head, "face_void", (-11, 11), (149, 168), (-9.2, -8), "void")
    for side in (-1, 1):
        name = "right" if side > 0 else "left"
        half = b.group(f"helm_{name}", [side * 13, 158, -8], parent=head)
        box(b, half, f"visor_upper_{name}", mirrored(side, (0.2, 13.5)), (160, 170), (-13.5, -9), "steel", trim="bottom")
        box(b, half, f"visor_slit_{name}", mirrored(side, (0.2, 13)), (156, 160), (-11, -9.4), "slit")
        box(b, half, f"visor_lower_{name}", mirrored(side, (0.2, 13)), (147, 156), (-13, -9), "steel", trim="bottom", vents=True)
        box(b, half, f"visor_ridge_{name}", mirrored(side, (0.2, 2)), (147, 170), (-14.6, -13), "brass")
        box(b, half, f"visor_cheek_{name}", mirrored(side, (12, 14.5)), (148, 168), (-10, 0), "steel", trim="all")
    eyes = b.group("eyes", [0, 158, -11], parent=head)
    box(b, eyes, "eye_left", (-8, -3.5), (156.8, 159.2), (-11.8, -10.8), "eye")
    box(b, eyes, "eye_right", (3.5, 8), (156.8, 159.2), (-11.8, -10.8), "eye")
    deep = b.group("eyes_deep", [0, 158, -9], parent=head)
    box(b, deep, "deep_eye_left", (-8.5, -2.5), (155, 160), (-9.7, -9.2), "eye")
    box(b, deep, "deep_eye_right", (2.5, 8.5), (155, 160), (-9.7, -9.2), "eye")

    crown = b.group("crown", [0, 170, 0], parent=head)
    box(b, crown, "crown_front", (-14, 14), (168, 172), (-14.2, -12), "brass")
    box(b, crown, "crown_back", (-14, 14), (168, 172), (12, 14.2), "brass")
    box(b, crown, "crown_left", (-14.2, -12), (168, 172), (-12, 12), "brass")
    box(b, crown, "crown_right", (12, 14.2), (168, 172), (-12, 12), "brass")
    # The one tooth that is still whole, in front; the others broke off at different heights.
    box(b, crown, "tooth_whole", (-2.2, 2.2), (172, 184), (-14.2, -12), "brass")
    box(b, crown, "tooth_whole_point", (-1.1, 1.1), (184, 190), (-14, -12.2), "brass")
    for k, (x, z, h) in enumerate(((-12, -13, 8), (-7, -13, 4), (7, -13, 6), (12, -13, 10), (-13, -4, 5), (-13, 5, 9),
                                   (13, -3, 3), (13, 6, 7), (-8, 13, 6), (2, 13, 9), (9, 13, 4))):
        box(b, crown, f"tooth_{k}", (x - 1.6, x + 1.6), (172, 172 + h), (z - 1.1, z + 1.1), "brass",
            rot=(0, 0, (m.h01(k, 5) - 0.5) * 10), origin=[x, 172, z])


CHAINS = (((-24, 126, -9), (-76, 0, -40)), ((24, 126, -9), (76, 0, -40)),
          ((-17, 108, 12), (-58, 0, 62)), ((17, 108, 12), (58, 0, 62)))
LINK = 6.0


def add_chains(b, root):
    for n, (top, anchor) in enumerate(CHAINS):
        chain = b.group(f"chain_{n + 1}", list(top), parent=root)
        rot, length = direction_rotation(top, anchor)
        count = int(length / (LINK - 1.4))
        d = (np.array(anchor, float) - np.array(top, float)) / length
        for k in range(count):
            p = np.array(top, float) + d * (k + 0.5) * (length / count)
            wide = (2.2, 0.9) if k % 2 == 0 else (0.9, 2.2)
            b.cube(chain, f"link_{n}_{k}", [p[0] - wide[0], p[1] - LINK / 2, p[2] - wide[1]],
                   [p[0] + wide[0], p[1] + LINK / 2, p[2] + wide[1]], origin=list(p), rot=rot, mat="chain")
        box(b, chain, f"anchor_{n}", (anchor[0] - 4, anchor[0] + 4), (0, 4), (anchor[2] - 4, anchor[2] + 4), "chain", staple=True)


ORBIT = ((52, 52, 138, (11, 13, 3)), (100, 48, 96, (9, 9, 3)), (140, 55, 122, (13, 10, 4)), (215, 46, 78, (8, 11, 3)),
         (262, 58, 150, (10, 8, 3)), (305, 54, 108, (12, 12, 3)))


def add_orbit(b, root):
    orbit = b.group("orbit", [0, 100, 0], parent=root)
    for k, (angle, radius, y, size) in enumerate(ORBIT):
        a = math.radians(angle)
        x, z = radius * math.sin(a), -radius * math.cos(a)
        plate = b.group(f"plate_{k + 1}", [x, y, z], parent=orbit)
        sx, sy, sz = size
        box(b, plate, f"shard_{k}", (x - sx / 2, x + sx / 2), (y - sy / 2, y + sy / 2), (z - sz / 2, z + sz / 2), "steel",
            rot=(14 * (m.h01(k, 1) - 0.5), -angle, 40 * (m.h01(k, 2) - 0.5)), trim="corner")


# The mantle: sheets of mist that widen towards the floor. Half widths at a height.
def mantle_half(y):
    return 78.0 - np.clip(y, 0, 140) * 0.36


def add_mantle(b, chest):
    sheet = b.group("mantle_1", [0, 136, 13], parent=chest)
    box(b, sheet, "mantle_back_top", (-34, 34), (96, 138), (14, 14.4), "mantle", rot=(-5, 0, 0), origin=[0, 138, 14], sheet="back")
    mid = b.group("mantle_2", [0, 97, 18], parent=sheet)
    box(b, mid, "mantle_back_mid", (-52, 52), (50, 98), (18, 18.4), "mantle", rot=(-8, 0, 0), origin=[0, 98, 18], sheet="back")
    low = b.group("mantle_3", [0, 52, 25], parent=mid)
    box(b, low, "mantle_back_low", (-76, 76), (0, 53), (25, 25.4), "mantle", rot=(-9, 0, 0), origin=[0, 53, 25], sheet="back")
    # Volume from the side: fins across the sheets, seen edge-on from the front, and a second layer inside the lowest.
    for parent, y_range, front, back, xs in ((sheet, (96, 136), 8, 26, (-20, 20)),
                                             (mid, (50, 98), 8, 34, (-34, -8, 8, 34)),
                                             (low, (0, 54), 6, 44, (-52, -18, 18, 52))):
        for x in xs:
            box(b, parent, f"mantle_fin_{y_range[0]}_{x}", (x, x + 0.4), y_range, (front, back), "mantle", sheet="fin")
    box(b, low, "mantle_back_inner", (-54, 54), (4, 60), (34, 34.4), "mantle", rot=(-6, 0, 0), origin=[0, 60, 34], sheet="back")
    for side in (-1, 1):
        name = "right" if side > 0 else "left"
        flap = b.group(f"mantle_flap_{name}", [side * 24, 118, 10], parent=sheet)
        box(b, flap, f"mantle_flap_upper_{name}", mirrored(side, (18, 50)), (62, 122), (10, 10.4), "mantle",
            rot=(0, side * 28, 0), origin=[side * 22, 100, 10], sheet="flap", side=side)
        low_flap = b.group(f"mantle_skirt_{name}", [side * 22, 62, 4], parent=flap)
        box(b, low_flap, f"mantle_flap_lower_{name}", mirrored(side, (20, 74)), (0, 66), (2, 2.4), "mantle",
            rot=(0, side * 42, 0), origin=[side * 22, 40, 2], sheet="flap", side=side)


def build():
    b = m.Builder()
    root = b.group("root", [0, 0, 0])
    hips = add_hips(b, root)
    _, chest = add_torso(b, hips)
    add_shoulder(b, chest, -1)
    add_shoulder(b, chest, 1)
    add_arms(b, chest)
    add_sword(b, next(g for g in b.groups if g.name == "arm_right"))
    add_head(b, chest)
    add_mantle(b, chest)
    add_chains(b, root)
    add_orbit(b, root)
    return b


# --- painting -------------------------------------------------------------------------------------------------------

pick = m.pick
value_noise = m.value_noise
fbm = m.fbm


RUNES = {
    "diamond": ("..#..", ".#.#.", "#...#", ".#.#.", "..#.."),
    "line": ("#..", "##.", "#.#", "#..", "...", "..#", ".##", "#.#", "..#"),
    "column": ("#.#", "##.", "#..", "...", ".#.", "#.#", ".#.", "...", "#..", "##.", "#.#"),
    "sigil": (".###.", "#...#", "..#..", ".###.", "..#..", ".#.#.", "#...#"),
}

# The big fractures, drawn where the plate shows them (front view, model x/y): from the seal lock out over his left side.
FRACTURES = (((-9, 124), (-17, 131), (-24, 133), (-32, 140)), ((-8, 114), (-14, 106), (-12, 97), (-6, 88), (-9, 80)),
             ((-24, 133), (-27, 124), (-35, 120)), ((4, 158), (7, 166), (5, 172)), ((7, 166), (11, 163)),
             ((-14, 106), (-20, 103)), ((9, 112), (14, 108), (15, 101)))


def fracture_distance(world):
    p = world[:, :2]
    best = np.full(len(world), 1e9)
    for line in FRACTURES:
        for a, b in zip(line, line[1:]):
            a, b = np.array(a, float), np.array(b, float)
            d = b - a
            t = np.clip(((p - a) @ d) / (d @ d), 0, 1)
            best = np.minimum(best, np.linalg.norm(p - a - t[:, None] * d, axis=1))
    return best


def corruption_cracks(world):
    """The white cracks where the corruption breaks through: thin branching lines, thick on his left side and chest."""
    reach = np.clip(0.35 + (-world[:, 0]) / 60.0 + (world[:, 1] - 110) / 220.0, 0.0, 1.0)
    field = fbm(world * np.array([1.0, 0.6, 1.0]), (0.085, 0.085, 0.085), 211, octaves=3)
    patch = value_noise(world, (0.045, 0.045, 0.045), 223)
    fine = (np.abs(field - 0.5) < 0.004 + 0.008 * reach) & (patch < 0.18 + 0.42 * reach)
    broad = (fracture_distance(world) < 0.5 + 0.9 * value_noise(world, (0.2, 0.2, 0.2), 229)) & (world[:, 2] < 0)
    return fine | broad


def paint_steel(fc, world, normal, uu, vv, info):
    n = len(world)
    w, h = fc["w"], fc["h"]
    side_u, side_v = uu * w, vv * h
    brushed = fbm(world * np.array([0.35, 1.0, 0.35]), (0.7, 0.7, 0.7), 201)
    wear = fbm(world, (0.12, 0.12, 0.12), 203)
    tone = 3.2 + (brushed - 0.5) * 1.6 + (wear - 0.5) * 1.4 + normal[:, 1] * 0.7 - normal[:, 2] * 0.2
    # Light falls on the top of a plate, its foot lies in shadow.
    tone += 0.9 - 1.5 * vv
    color = pick(STEEL, tone)
    edge = np.minimum(np.minimum(side_u, w - side_u), np.minimum(side_v, h - side_v))
    color[(edge < 1.0)] = STEEL[0]
    color[(side_v >= 1.0) & (side_v < 2.0) & (edge >= 1.0)] = pick(STEEL, tone[(side_v >= 1.0) & (side_v < 2.0) & (edge >= 1.0)] + 1.6)
    glow = np.zeros(n, dtype=bool)

    trim = info.get("trim")
    if trim and fc["face"] not in ("down",) and w >= 6 and h >= 5:
        if trim == "all":
            band = edge < 1.8
        elif trim == "top":
            band = side_v < 2.0
        elif trim == "bottom":
            band = h - side_v < 2.0
        else:
            band = (side_u < 3.5) & (side_v < 3.5)
        color[band] = pick(BRASS, 2.8 + (brushed[band] - 0.5) * 2.0 + normal[band, 1])
        color[band & (edge < 1.0)] = BRASS[1]
        rivet = band & (np.mod(np.floor(side_u), 7) == 3) & (edge >= 1.0) & (edge < 1.8)
        color[rivet] = BRASS[5]

    rune = info.get("rune")
    if rune in RUNES and fc["face"] == "north" and w >= 8:
        pattern = RUNES[rune]
        cell = 2.0 if rune == "sigil" and min(w, h) >= 16 else 1.0
        pw, ph = len(pattern[0]) * cell, len(pattern) * cell
        gx = np.floor((side_u - (w - pw) / 2) / cell).astype(int)
        gy = np.floor((side_v - (h - ph) / 2) / cell).astype(int)
        lit = np.array([0 <= y < len(pattern) and 0 <= x < len(pattern[0]) and pattern[y][x] == "#" for x, y in zip(gx, gy)])
        color[lit] = GLASS[3]
        glow |= lit

    if info.get("vents") and fc["face"] == "north":
        vent = (np.mod(np.floor(side_u), 3) == 1) & (side_v > 2) & (side_v < h - 3)
        color[vent] = STEEL[0] * 0.6

    cracks = corruption_cracks(world) & (fc["face"] != "down")
    halo = ~cracks & (np.abs(fbm(world * np.array([1.0, 0.6, 1.0]), (0.085, 0.085, 0.085), 211, octaves=3) - 0.5) < 0.04) \
        & corruption_halo(world)
    color[halo] = color[halo] * 0.55 + VOID[4] * 0.45
    color[cracks] = pick(WHITE, 1 + value_noise(world[cracks], (0.3, 0.3, 0.3), 227) * 1.6) if cracks.any() else color[cracks]
    glow |= cracks
    dents = value_noise(world, (0.55, 0.55, 0.55), 231) > 0.86
    color[dents & ~glow] *= 0.78
    return color, glow


def corruption_halo(world):
    return value_noise(world, (0.045, 0.045, 0.045), 223) < 0.25 + 0.55 * np.clip(
        0.35 + (-world[:, 0]) / 60.0 + (world[:, 1] - 110) / 220.0, 0.0, 1.0)


def paint_brass(fc, world, normal, uu, vv, info):
    w, h = fc["w"], fc["h"]
    side_u, side_v = uu * w, vv * h
    grain = fbm(world, (0.5, 0.5, 0.5), 241)
    patina = value_noise(world, (0.14, 0.14, 0.14), 243)
    tone = 2.5 + (grain - 0.5) * 2.4 + normal[:, 1] * 0.8 + 0.7 - 1.2 * vv
    color = pick(BRASS, tone)
    color[patina > 0.68] *= 0.72
    edge = np.minimum(np.minimum(side_u, w - side_u), np.minimum(side_v, h - side_v))
    if min(w, h) >= 4:
        color[edge < 1.0] = BRASS[1]
    glow = np.zeros(len(world), dtype=bool)
    if info.get("rune") == "belt" and fc["face"] == "north" and h >= 5:
        # Small seal marks along the band.
        gx = np.mod(np.floor(side_u), 9).astype(int)
        gy = (np.floor(side_v) - int(h / 2 - 2)).astype(int)
        mark = (((gx == 2) & (gy >= 0) & (gy <= 3)) | ((gy == 1) & (gx >= 1) & (gx <= 3)) | ((gy == 3) & (gx == 3)))
        mark &= (side_u > 3) & (side_u < w - 3)
        color[mark] = GLASS[2]
        glow |= mark
    return color, glow


def paint_void(world):
    n = len(world)
    deep = fbm(world, (0.11, 0.11, 0.11), 251)
    color = pick(VOID[:5], deep * 6.0 - 1.2)
    stars = value_noise(np.floor(world * 0.9) + 0.5, (1.0, 1.0, 1.0), 253)
    bright = stars > 0.83
    color[bright] = VOID[5]
    color[stars > 0.9] = VOID[6]
    glow = np.zeros(n, dtype=bool)
    glow |= bright
    return color, glow


def paint_face(fc, world, normal, uu, vv):
    info = fc["element"]["info"]
    mat = info["mat"]
    n = len(world)
    w, h = fc["w"], fc["h"]
    tone = fbm(world, (0.4, 0.4, 0.4), 7)
    glow = np.zeros(n, dtype=bool)
    if mat == "steel":
        return paint_steel(fc, world, normal, uu, vv, info)
    if mat == "brass":
        return paint_brass(fc, world, normal, uu, vv, info)
    if mat == "void":
        return paint_void(world)
    if mat == "lens":
        r = np.hypot((uu - 0.5) * 2, (vv - 0.5) * 2)
        level = (4.6 if info.get("bright") else 3.9) - r * 2.6 + (tone - 0.5) * 1.4
        color = pick(GLASS, level)
        glint = (uu > 0.2) & (uu < 0.38) & (vv > 0.18) & (vv < 0.34)
        color[glint] = GLASS[5]
        if not info.get("small"):
            color[r > 1.15] = GLASS[0]
        glow[:] = True
        return color, glow
    if mat == "eye":
        color = np.tile(WHITE[2], (n, 1))
        glow[:] = True
        return color, glow
    if mat == "slit":
        color = np.tile(VOID[0], (n, 1))
        return color, glow
    if mat == "grip":
        wrap = np.mod(world[:, 1] + (uu * w) * 0.8, 4.0) < 1.2
        color = pick(BRASS, 0.4 + tone * 1.2)
        color[wrap] = STEEL[0]
        return color, glow
    if mat == "blade":
        across = np.abs(uu - 0.5) * 2
        color = pick(STEEL, 5.4 - across * 1.8 + (tone - 0.5) * 1.6 - 0.6 * (fc["face"] not in ("north", "south")))
        if fc["face"] in ("north", "south"):
            fuller = across < 0.3
            color[fuller] = pick(STEEL, 2.2 + tone[fuller])
            seg = np.mod(world[:, 1], 11.0)
            rune = fuller & (((seg > 2) & (seg < 7)) | ((seg > 8) & (seg < 9))) & (world[:, 1] > 12)
            color[rune] = GLASS[3]
            glow |= rune
            color[across > 0.82] = STEEL[6]
        notch = (across > 0.7) & (value_noise(world, (0.5, 0.5, 0.5), 261) > 0.78)
        color[notch] = STEEL[1]
        return color, glow
    if mat == "chain":
        side_u, side_v = uu * w, vv * h
        color = pick(CHAIN, 2.6 + (tone - 0.5) * 3.0 + normal[:, 1])
        hole = (side_u > 1.2) & (side_u < w - 1.2) & (side_v > 1.4) & (side_v < h - 1.4)
        color[hole] = CHAIN[0]
        color[(side_u < 1.0) & ~hole] = CHAIN[4]
        if info.get("staple"):
            color = pick(CHAIN, 2.0 + tone * 2.5)
            ring = np.hypot(uu - 0.5, vv - 0.5) < 0.2
            color[ring] = CHAIN[0]
        return color, glow
    raise ValueError(f"unknown material {mat}")


def paint_mantle(fc, world, uu, vv):
    """RGBA of one mantle face: dark cloth at the shoulders, poison mist below, falling apart into glitch pixels."""
    info = fc["element"]["info"]
    n = len(world)
    x, y = world[:, 0], world[:, 1]
    height = np.clip(y / 138.0, 0, 1)
    swirl = fbm(world * np.array([1.0, 0.5, 1.0]), (0.07, 0.07, 0.07), 271, octaves=3)
    streak = fbm(world * np.array([1.0, 0.16, 1.0]), (0.16, 0.16, 0.16), 273, octaves=2)
    level = 6.4 - height * 6.6 + (swirl - 0.5) * 6.0 + (streak - 0.5) * 3.0
    color = pick(MIST, level)
    alpha = 232.0 - (1 - height) * 70.0 + (swirl - 0.5) * 90.0

    ragged = (fbm(world, (0.12, 0.12, 0.12), 277) - 0.5) * 26.0
    if info["sheet"] == "back":
        inside = np.abs(x) < mantle_half(y) + ragged - 4
    elif info["sheet"] == "fin":
        inside = world[:, 2] < 20.0 + (138.0 - y) * 0.17 + ragged * 0.7
    else:
        inside = (uu if info["side"] > 0 else 1 - uu) < 0.55 + 0.45 * (1 - vv) + ragged / 60.0
    holes = value_noise(world, (0.13, 0.09, 0.13), 279)
    inside &= holes < 0.86 - 0.34 * (1 - height) ** 2
    inside &= y > ragged * 0.2

    # The glitch: little horizontal blocks of pure colour, ever more of them towards the floor and past the edges.
    block = np.stack([np.floor(x / 5.0), np.floor(y / 2.0), np.floor(world[:, 2] / 8.0)], axis=1).astype(np.int64)
    h = m.hash3(block[:, 0], block[:, 1], block[:, 2], 281)
    share = 0.13 * np.clip((0.5 - height) / 0.5, 0, 1) + 0.004
    glitch = h < share
    kind = (m.hash3(block[:, 0], block[:, 1], block[:, 2], 283) * 4).astype(int).clip(0, 3)
    color[glitch] = GLITCH[kind[glitch]]
    alpha[glitch] = 255
    glow = glitch & (kind < 3)

    rgba = np.zeros((n, 4))
    rgba[:, :3] = color
    rgba[:, 3] = np.where(inside | (glitch & (y > 0) & (np.abs(x) < mantle_half(y) + 8)), np.clip(alpha, 0, 255), 0)
    return rgba, glow & (rgba[:, 3] > 0)


def stone_of(color, world):
    """The sleeping statue: the same shapes in seal stone, with old seams."""
    light = color @ np.array([0.299, 0.587, 0.114])
    grain = fbm(world, (0.33, 0.33, 0.33), 291)
    out = pick(STONE, 1.7 + light / 255.0 * 6.5 + (grain - 0.5) * 2.2)
    seam = np.abs(fbm(world, (0.07, 0.07, 0.07), 293, octaves=2) - 0.5) < 0.008
    out[seam] = STONE[0]
    moss = (value_noise(world, (0.09, 0.09, 0.09), 295) > 0.76) & (world[:, 1] < 60)
    out[moss] = out[moss] * 0.6 + MIST[2] * 0.4
    return out


# --- output ---------------------------------------------------------------------------------------------------------

def write_geo(b, faces, atlas_h, path=OUT_GEO, identifier="geometry.unbound_warden"):
    by_element = {}
    for fc in faces:
        by_element.setdefault(fc["element"]["uuid"], {})[fc["face"]] = fc["uv"]
    out_bones = []
    for g in b.groups:
        o = g.origin
        bone = {"name": g.name}
        if g.parent:
            bone["parent"] = g.parent.name
        bone["pivot"] = m.rounded([-o[0], o[1], o[2]])
        r = g.rotation
        if any(r):
            bone["rotation"] = m.rounded([-r[0], -r[1], r[2]])
        cubes = []
        for el in g.elements:
            f, t = el["from"], el["to"]
            cube = {"origin": m.rounded([-t[0], f[1], f[2]]), "size": m.rounded([t[i] - f[i] for i in range(3)])}
            r = el["rotation"]
            if any(r):
                eo = el["origin"]
                cube["pivot"] = m.rounded([-eo[0], eo[1], eo[2]])
                cube["rotation"] = m.rounded([-r[0], -r[1], r[2]])
            uv = {}
            for face in ("north", "east", "south", "west", "up", "down"):
                u0, v0, u1, v1 = by_element[el["uuid"]][face]
                if face in ("up", "down"):
                    uv[face] = {"uv": m.rounded([u1, v1]), "uv_size": m.rounded([u0 - u1, v0 - v1])}
                else:
                    uv[face] = {"uv": m.rounded([u0, v0]), "uv_size": m.rounded([u1 - u0, v1 - v0])}
            cube["uv"] = uv
            cubes.append(cube)
        if cubes:
            bone["cubes"] = cubes
        out_bones.append(bone)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": identifier, "texture_width": ATLAS_W, "texture_height": atlas_h,
                        "visible_bounds_width": 12, "visible_bounds_height": 14, "visible_bounds_offset": [0, 6, 0]},
        "bones": out_bones}]}
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(geo, f, indent="\t")
        f.write("\n")


def make_faces(b):
    nodes = m.nodes_of(b)
    faces = []
    for g in b.groups:
        for el in g.elements:
            node = m.Node(el["name"], el["origin"], el["rotation"], nodes[g.name])
            for face in ("north", "east", "south", "west", "up", "down"):
                corner, uax, vax, nrm = m.face_frame(face, el["from"], el["to"])
                w, h = np.linalg.norm(uax), np.linalg.norm(vax)
                faces.append({"element": el, "face": face, "node": node, "corner": np.array(corner, float),
                              "u": np.array(uax, float), "v": np.array(vax, float), "normal": np.array(nrm, float),
                              "w": w, "h": h, "sw": max(1, int(math.ceil(w - 1e-6))), "sh": max(1, int(math.ceil(h - 1e-6)))})
    m.ATLAS_W = ATLAS_W
    return faces, m.pack(faces)


def build_plate():
    """The plate he throws in phase 2 (entity unbound_plate): one of the loose pieces, with a brass rim."""
    b = m.Builder()
    root = b.group("root", [0, 0, 0])
    plate = b.group("plate", [0, 8, 0], parent=root)
    box(b, plate, "thrown_body", (-9, 9), (2, 14), (-2.5, 2.5), "steel", trim="all", rune="diamond")
    box(b, plate, "thrown_ridge", (-2, 2), (1, 16), (-3.5, -2), "brass")
    box(b, plate, "thrown_edge", (-12, -9), (5, 11), (-1.5, 1.5), "steel", rot=(0, 0, 18))
    return b


def write_plate():
    b = build_plate()
    faces, atlas_h = make_faces(b)
    base = np.zeros((atlas_h, ATLAS_W, 4), dtype=np.uint8)
    glowmap = np.zeros_like(base)
    for fc in faces:
        sw, sh = fc["sw"], fc["sh"]
        jj, ii = np.meshgrid(np.arange(sh), np.arange(sw), indexing="ij")
        uu = (ii.reshape(-1) + 0.5) / sw
        vv = (jj.reshape(-1) + 0.5) / sh
        world = fc["node"].to_world(fc["corner"] + uu[:, None] * fc["u"] + vv[:, None] * fc["v"])
        normal = np.repeat(fc["node"].dir_to_world(fc["normal"][None, :]), len(world), axis=0)
        ys, xs = jj.reshape(-1) + fc["sy"], ii.reshape(-1) + fc["sx"]
        fc["uv"] = [fc["sx"], fc["sy"], fc["sx"] + fc["w"], fc["sy"] + fc["h"]]
        # Painted as if on his left shoulder, where the corruption has cracked the steel.
        color, glow = paint_face(fc, world + np.array([-26.0, 120.0, -6.0]), normal, uu, vv)
        base[ys, xs, :3] = np.clip(color, 0, 255).astype(np.uint8)
        base[ys, xs, 3] = 255
        glowmap[ys[glow], xs[glow], :3] = np.clip(color[glow], 0, 255).astype(np.uint8)
        glowmap[ys[glow], xs[glow], 3] = 255
    Image.fromarray(base, "RGBA").save(os.path.join(TEX_DIR, "unbound_plate.png"), optimize=True)
    Image.fromarray(glowmap, "RGBA").save(os.path.join(TEX_DIR, "unbound_plate_glowmask.png"), optimize=True)
    write_geo(b, faces, atlas_h, os.path.join(ASSETS, "geo/entity/unbound_plate.geo.json"), "geometry.unbound_plate")


def main():
    write_plate()
    b = build()
    faces, atlas_h = make_faces(b)
    base = np.zeros((atlas_h, ATLAS_W, 4), dtype=np.uint8)
    glowmap = np.zeros_like(base)
    mantle = np.zeros_like(base)
    stone = np.zeros_like(base)
    for fc in faces:
        sw, sh = fc["sw"], fc["sh"]
        jj, ii = np.meshgrid(np.arange(sh), np.arange(sw), indexing="ij")
        uu = (ii.reshape(-1) + 0.5) / sw
        vv = (jj.reshape(-1) + 0.5) / sh
        local = fc["corner"] + uu[:, None] * fc["u"] + vv[:, None] * fc["v"]
        world = fc["node"].to_world(local)
        normal = np.repeat(fc["node"].dir_to_world(fc["normal"][None, :]), len(world), axis=0)
        ys, xs = jj.reshape(-1) + fc["sy"], ii.reshape(-1) + fc["sx"]
        fc["uv"] = [fc["sx"], fc["sy"], fc["sx"] + fc["w"], fc["sy"] + fc["h"]]
        if fc["element"]["info"]["mat"] == "mantle":
            if fc["face"] in (("east", "west") if fc["element"]["info"]["sheet"] == "fin" else ("north", "south")):
                rgba, glow = paint_mantle(fc, world, uu, vv)
                mantle[ys, xs] = np.clip(rgba, 0, 255).astype(np.uint8)
                glowmap[ys[glow], xs[glow], :3] = rgba[glow, :3].astype(np.uint8)
                glowmap[ys[glow], xs[glow], 3] = 255
                solid = rgba[:, 3] > 120
                stone[ys[solid], xs[solid], :3] = np.clip(stone_of(rgba[solid, :3] * 0.8, world[solid]), 0, 255).astype(np.uint8)
                stone[ys[solid], xs[solid], 3] = 255
            continue
        color, glow = paint_face(fc, world, normal, uu, vv)
        base[ys, xs, :3] = np.clip(color, 0, 255).astype(np.uint8)
        base[ys, xs, 3] = 255
        glowmap[ys[glow], xs[glow], :3] = np.clip(color[glow], 0, 255).astype(np.uint8)
        glowmap[ys[glow], xs[glow], 3] = 255
        stone[ys, xs, :3] = np.clip(stone_of(color, world), 0, 255).astype(np.uint8)
        stone[ys, xs, 3] = 255

    os.makedirs(TEX_DIR, exist_ok=True)
    Image.fromarray(base, "RGBA").save(OUT_TEX, optimize=True)
    Image.fromarray(glowmap, "RGBA").save(OUT_GLOW, optimize=True)
    Image.fromarray(mantle, "RGBA").save(OUT_MANTLE, optimize=True)
    Image.fromarray(stone, "RGBA").save(OUT_STONE, optimize=True)
    write_geo(b, faces, atlas_h)
    n_cubes = sum(len(g.elements) for g in b.groups)
    print(f"atlas {ATLAS_W}x{atlas_h}, {n_cubes} cubes, {len(b.groups)} bones")


if __name__ == "__main__":
    sys.exit(main())
