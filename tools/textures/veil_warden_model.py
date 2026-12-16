"""The Veil Warden (phase 4, seal warden of border 1-2): model, UV layout and textures.

    python tools/textures/veil_warden_model.py        (from the repository root)

Built after the approved plate docs/design/img/zegelwachter-grens1-2-de-sluierwachter.png: a fallen mist knight about 9.5
blocks tall (staff about 10.5) in old steel with seal runes, a stone mask cracked by the corruption, a broken seal halo,
a grave sword and a black iron staff with a soul crystal lantern, wrapped in a veil mantle of eight strips whose hem
dissolves into mist. Model space (Blockbench): it looks to -z, y is up, 1 block = 16 units; its right hand (staff) is +x.

Writes, under src/main/resources/assets/corruptedadventure:
- geo/entity/the_veil_warden.geo.json
- textures/entity/the_veil_warden.png            the solid parts: steel, mask, cloth cape, iron, crystal
- textures/entity/the_veil_warden_veil.png       the see-through mantle strips, 8 frames (.mcmeta): the hem drifts
- textures/entity/the_veil_warden_glowmask.png   emissive: white eye, cracks, soul runes, lantern, core
- textures/entity/the_veil_warden_cracks2.png    the corruption grown in phase 2 (emissive overlay)
- textures/entity/the_veil_warden_cracks3.png    and in phase 3
- textures/entity/the_veil_warden_statue.png     asleep: the whole figure as weathered stone

Every face has its own place in the atlas (1 texel per model unit) and is painted from where its texels are in the rest
pose. Deterministic. The geometry helpers come from lost_keeper_model.py.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import lost_keeper_model as k  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure")
OUT_GEO = os.path.join(ASSETS, "geo/entity/the_veil_warden.geo.json")
TEX = os.path.join(ASSETS, "textures/entity/the_veil_warden")
ATLAS_W = 512
VEIL_FRAMES = 8

h = k.hexes
VEIL = h("8E8C84", "A8A69C", "C2BFB4", "DAD7CC", "EAE8E0", "F8F6F0")
STEEL = h("22242C", "30343E", "40444E", "50565F", "6A707C", "868C98")
IRON = h("16171C", "22242A", "303238", "42444C", "565A64")
MASK = h("5C584E", "6E6A60", "8A857A", "A6A093", "BEB8A8", "D8D3C2")
SOUL = h("083040", "1A7890", "30B8C8", "60E0E8", "A8F8F8", "E8FFFF")
VOID = h("000000", "0A0810", "14101A")
WHITE = h("D8DCE8", "F0F2FA", "FFFFFF")
LEATHER = h("241A12", "3A2C22", "4C3A2C")
STONE = h("3C3C40", "4E4E52", "606064", "727276", "86868A", "9A9A9C", "B0AEAC")


# --- geometry ---------------------------------------------------------------------------------------------------------

def box(b, g, name, x0, y0, z0, x1, y1, z1, mat, rot=(0, 0, 0), origin=None, **info):
    return b.cube(g, name, [min(x0, x1), min(y0, y1), min(z0, z1)], [max(x0, x1), max(y0, y1), max(z0, z1)],
                  origin=origin, rot=rot, mat=mat, **info)


def add_legs(b, root):
    for side, name in ((1, "leg_right"), (-1, "leg_left")):
        g = b.group(name, [side * 7, 56, 0], parent=root)
        box(b, g, f"{name}_thigh", side * 2, 30, -6, side * 13, 58, 6, "steel", seams=9)
        box(b, g, f"{name}_knee", side * 3, 26, -8, side * 12, 34, 5, "steel", trim=True)
        box(b, g, f"{name}_shin", side * 2.5, 6, -5, side * 12.5, 27, 5, "steel", seams=10)
        box(b, g, f"{name}_boot", side * 1.5, 0, -10, side * 14, 8, 7, "iron")
        box(b, g, f"{name}_toe", side * 3.5, 0, -13, side * 12, 5, -10, "iron")


def add_skirt(b, body):
    skirt = b.group("skirt", [0, 76, 0], parent=body)
    box(b, skirt, "skirt_core", -13, 58, -8, 13, 76, 8, "iron")
    # Six tassets in front and behind, each its own plate with a rune.
    for i, cx in enumerate((15.6, 9.6, 3.6, -3.6, -9.6, -15.6)):
        drop = 2 if i in (1, 4) else 0
        box(b, skirt, f"tasset_front_{i}", cx - 2.9, 54 - drop, -11, cx + 2.9, 75, -8, "tasset", rune=(cx, 66 + (i % 3)),
            rot=(-3, 0, cx * 0.22), origin=[cx, 75, -9])
        box(b, skirt, f"tasset_back_{i}", cx - 2.9, 55 - drop, 8, cx + 2.9, 75, 11, "tasset", rot=(3, 0, cx * 0.22),
            origin=[cx, 75, 9])
    for side in (1, -1):
        box(b, skirt, f"tasset_side_{side}", side * 14, 55, -8, side * 19, 75, 8, "tasset", rot=(0, 0, side * 6),
            origin=[side * 15, 75, 0])
    box(b, skirt, "tabard", -3, 26, -9.6, 3, 56, -8.4, "tabard")


def add_torso(b, body):
    torso = b.group("torso", [0, 78, 0], parent=body)
    box(b, torso, "belt", -15, 73.5, -11.6, 15, 80, 10, "leather")
    box(b, torso, "buckle", -3, 73, -12.6, 3, 80.5, -11, "iron")
    box(b, torso, "waist", -13, 79, -8.5, 13, 92, 8.5, "steel", seams=6)
    box(b, torso, "chest", -16, 91, -10, 16, 114, 10, "steel", seams=12)
    box(b, torso, "collar", -12, 113, -9, 12, 120, 9, "steel", trim=True)
    box(b, torso, "back_ridge", -3, 82, 9, 3, 114, 12, "iron")
    # The core lies in a hollow under the seal plate; the plate hides it until phase 3.
    core = b.group("core", [0, 102, -10], parent=torso)
    box(b, core, "core_hollow", -6, 96, -10.4, 6, 108, -10.1, "void")
    box(b, core, "core_heart", -3.5, 98.5, -11.2, 3.5, 105.5, -10.2, "core", rot=(0, 0, 45), origin=[0, 102, -11])
    seal = b.group("seal_plate", [0, 102, -11], parent=torso)
    box(b, seal, "seal_a", -8, 98, -12.4, 8, 106, -11.4, "seal")
    box(b, seal, "seal_b", -4, 94, -12.5, 4, 110, -11.5, "seal")
    box(b, seal, "seal_c", -6.5, 95.5, -12.6, 6.5, 108.5, -11.6, "seal")
    return torso


def add_head(b, torso):
    head = b.group("head", [0, 119, 0], parent=torso)
    box(b, head, "hood_back", -15, 117, 4, 15, 144, 13, "cloth")
    for side in (1, -1):
        box(b, head, f"hood_side_{side}", side * 10, 117, -9, side * 16, 140, 6, "cloth")
        box(b, head, f"hood_slope_{side}", side * 6, 137, -10, side * 13.5, 146, 8, "cloth", rot=(0, 0, side * -10))
        box(b, head, f"hood_drape_{side}", side * 9, 110, -11, side * 17, 122, 2, "cloth", rot=(0, 0, side * 14))
    box(b, head, "hood_top", -9, 141, -10, 9, 148, 10, "cloth")
    box(b, head, "hood_peak", -5, 147, -9, 5, 151, 6, "cloth")
    box(b, head, "hood_tip", -2, 150, -8, 2, 153.5, 1, "cloth")
    box(b, head, "face_dark", -11, 118, -3, 11, 141, 4, "void")
    mask_r = b.group("mask_right", [4, 130, -6], parent=head)
    box(b, mask_r, "mask_r", 0.2, 122, -9, 9, 141, -4, "mask")
    box(b, mask_r, "mask_r_brow", 0.2, 135.5, -10, 9.4, 138.5, -9, "mask")
    box(b, mask_r, "mask_r_chin", 0.2, 119, -8.4, 6, 123, -4, "mask")
    box(b, mask_r, "mask_r_nose", 0.2, 126, -10.6, 2, 136, -9, "mask")
    # The corrupted half: darker, broken, with the white eye.
    mask_l = b.group("mask_left", [-4, 130, -6], parent=head)
    box(b, mask_l, "mask_l", -9, 123, -8.6, -0.2, 140, -4, "mask_rot")
    box(b, mask_l, "mask_l_chin", -5, 120, -8, -0.2, 123, -4, "mask_rot")
    box(b, mask_l, "mask_l_shard", -10.5, 134, -9.4, -6.5, 142, -7.6, "mask", rot=(0, 0, 12))
    box(b, mask_l, "white_eye", -6.8, 130.6, -9.3, -2.8, 133.6, -8.5, "eye")


def add_halo(b, torso):
    centre = [0, 135, 9]
    halo = b.group("halo", centre, parent=torso)
    segments = 20
    radius = 22.0
    for i in range(segments):
        angle = i * 360.0 / segments
        # Broken at the upper left of its own side: two pieces float loose as shards.
        if 108 <= angle <= 146:
            continue
        a = math.radians(angle)
        cx, cy = centre[0] + radius * math.cos(a), centre[1] + radius * math.sin(a)
        thick = 2.0 if i % 4 else 3.0
        box(b, halo, f"halo_{i}", cx - thick / 2 - 0.2, cy - 3.8, 8, cx + thick / 2 + 0.2, cy + 3.8, 11, "halo",
            rot=(0, 0, angle), origin=[cx, cy, 9.5])
    shards = b.group("halo_shards", centre, parent=torso)
    box(b, shards, "shard_0", -15, 153, 7, -9, 159, 11, "halo", rot=(0, 0, 18))
    box(b, shards, "shard_1", -23, 149, 8, -17, 155, 11, "halo", rot=(0, 0, 40))
    box(b, shards, "shard_2", -20, 160, 8, -17, 163, 10, "halo", rot=(20, 0, 10))


def add_shoulders(b, torso):
    for side, name in ((1, "right"), (-1, "left")):
        g = b.group(f"pauldron_{name}", [side * 18, 112, 0], parent=torso)
        box(b, g, f"pauldron_{name}_a", side * 14, 108, -11, side * 29, 119, 11, "steel", trim=True,
            rot=(0, 0, side * -12), origin=[side * 18, 112, 0])
        box(b, g, f"pauldron_{name}_b", side * 22, 102, -10, side * 32, 112, 10, "steel", trim=True,
            rot=(0, 0, side * -20), origin=[side * 24, 108, 0])
        # The cloth of the mantle over the shoulders.
        box(b, g, f"cape_{name}_a", side * 11, 116, -9, side * 28, 123, 15, "cloth", rot=(0, 0, side * -10),
            origin=[side * 12, 120, 0])
        box(b, g, f"cape_{name}_b", side * 25, 109, -7, side * 36, 118, 14, "cloth", rot=(0, 0, side * -34),
            origin=[side * 26, 115, 0])
    box(b, torso, "cape_back", -22, 100, 11, 22, 121, 16, "cloth")


def add_arms(b, torso):
    for side, name in ((1, "right"), (-1, "left")):
        shoulder = [side * 22, 111, 0]
        elbow_len, fore_len = 27.0, 24.0
        arm = b.group(f"arm_{name}", shoulder, (0, 0, side * 27), torso)
        sx, sy = shoulder[0], shoulder[1]
        box(b, arm, f"arm_{name}_upper", sx - 5, sy - elbow_len, -5, sx + 5, sy, 5, "steel", seams=9)
        elbow = [sx, sy - elbow_len, 0]
        fore = b.group(f"forearm_{name}", elbow, (24, 0, side * -12), arm)
        box(b, fore, f"elbow_{name}", sx - 6, elbow[1] - 3, -6, sx + 6, elbow[1] + 3, 6, "iron")
        box(b, fore, f"vambrace_{name}", sx - 4.5, elbow[1] - fore_len, -4.5, sx + 4.5, elbow[1], 4.5, "steel", seams=8,
            trim=True)
        wrist = [sx, elbow[1] - fore_len, 0]
        hand = b.group(f"hand_{name}", wrist, (-24, 0, side * -15), fore)
        box(b, hand, f"hand_{name}_fist", sx - 5.5, wrist[1] - 9, -5.5, sx + 5.5, wrist[1] + 1, 5.5, "iron")
        # A veil sleeve hanging off the arm.
        box(b, arm, f"sleeve_{name}", sx - 7, sy - elbow_len - 6, 5.2, sx + 7, sy + 2, 6.2, "veil", veil="sleeve",
            top=sy + 2, bottom=sy - elbow_len - 6)
        box(b, fore, f"cuff_{name}", sx - 7, elbow[1] - 22, 4.8, sx + 7, elbow[1] + 4, 5.8, "veil", veil="sleeve",
            top=elbow[1] + 4, bottom=elbow[1] - 22)
        yield name, hand, wrist


def world_of(b, group_name, point):
    return k.nodes_of(b)[group_name].to_world(np.array([point], float))[0]


def inverse_rotation(b, group_name):
    """The ZYX euler angles (degrees) that undo a bone's accumulated rest rotation, so held weapons stand upright."""
    node = k.nodes_of(b)[group_name]
    m = node.dir_to_world(np.eye(3)).T  # columns = world images of the local axes
    inv = m.T
    ry = math.asin(max(-1.0, min(1.0, -inv[2, 0])))
    rx = math.atan2(inv[2, 1], inv[2, 2])
    rz = math.atan2(inv[1, 0], inv[0, 0])
    return (math.degrees(rx), math.degrees(ry), math.degrees(rz))


def add_staff(b, wrist):
    pivot = [wrist[0], wrist[1] - 4, 0]
    staff = b.group("staff", pivot, inverse_rotation(b, "hand_right"), b_group(b, "hand_right"))
    grip = world_of(b, "hand_right", pivot)
    x, y, z = pivot
    # Local y of the floor under the grip: the pole stands on it in the rest pose.
    foot, top = y - grip[1], y - grip[1] + 164
    box(b, staff, "staff_pole", x - 2, foot, z - 2, x + 2, top, z + 2, "iron", grain=True)
    for i, yy in enumerate((foot + 2, y - 14, y + 12, top - 14)):
        box(b, staff, f"staff_band_{i}", x - 3, yy, z - 3, x + 3, yy + 3, z + 3, "iron")
    box(b, staff, "staff_hook_arm", x, top - 4, z - 1.5, x + 14, top - 1, z + 1.5, "iron")
    box(b, staff, "staff_hook_drop", x + 11, top - 8, z - 1.2, x + 14, top - 4, z + 1.2, "iron")
    box(b, staff, "staff_finial", x - 1.5, top, z - 1.5, x + 1.5, top + 4, z + 1.5, "iron")
    hang = [x + 12, top - 8, z]
    lantern = b.group("lantern", hang, parent=staff)
    lx, ly = hang[0], hang[1]
    box(b, lantern, "lantern_chain", lx - 0.8, ly - 5, z - 0.8, lx + 0.8, ly, z + 0.8, "iron")
    box(b, lantern, "lantern_cap", lx - 6, ly - 8, z - 6, lx + 6, ly - 5, z + 6, "iron")
    box(b, lantern, "lantern_crown", lx - 7.5, ly - 10, z - 7.5, lx + 7.5, ly - 8, z + 7.5, "iron")
    for i, (dx, dz) in enumerate(((-6, -6), (4.5, -6), (-6, 4.5), (4.5, 4.5))):
        box(b, lantern, f"lantern_post_{i}", lx + dx, ly - 28, z + dz, lx + dx + 1.5, ly - 10, z + dz + 1.5, "iron")
    box(b, lantern, "lantern_crystal", lx - 4.5, ly - 27, z - 4.5, lx + 4.5, ly - 11, z + 4.5, "crystal",
        top=ly - 11 - (y - grip[1]), bottom=ly - 27 - (y - grip[1]))
    box(b, lantern, "lantern_base", lx - 7.5, ly - 31, z - 7.5, lx + 7.5, ly - 28, z + 7.5, "iron")


def add_sword(b, wrist):
    pivot = [wrist[0], wrist[1] - 4, 0]
    sword = b.group("sword", pivot, inverse_rotation(b, "hand_left"), b_group(b, "hand_left"))
    grip = world_of(b, "hand_left", pivot)
    x, y, z = pivot
    floor = y - grip[1]
    guard = y - 7
    box(b, sword, "sword_pommel", x - 3, y + 11, z - 3, x + 3, y + 16, z + 3, "iron")
    box(b, sword, "sword_grip", x - 1.8, guard + 2, z - 1.8, x + 1.8, y + 11, z + 1.8, "leather")
    box(b, sword, "sword_guard", x - 10, guard - 2, z - 2.5, x + 10, guard + 2, z + 2.5, "iron")
    box(b, sword, "sword_blade", x - 4.5, floor + 7, z - 1.2, x + 4.5, guard - 2, z + 1.2, "blade", base=0.0,
        centre=grip[0], length=guard - 2 - floor)
    box(b, sword, "sword_point", x - 3, floor + 3, z - 1, x + 3, floor + 7, z + 1, "blade", base=0.0, centre=grip[0],
        length=guard - 2 - floor)
    box(b, sword, "sword_tip", x - 1.5, floor, z - 0.8, x + 1.5, floor + 3, z + 0.8, "blade", base=0.0, centre=grip[0],
        length=guard - 2 - floor)


def b_group(b, name):
    return next(g for g in b.groups if g.name == name)


# The eight strips of the mantle: name, top centre (x, z), top width, yaw, outward drift (x, z) over the whole length.
SLIPS = [
    ("slip_front_right", (21, -11.5), 16, -8, (11, -3)),
    ("slip_front_left", (-21, -11.5), 16, 8, (-11, -3)),
    ("slip_side_right", (31, -1), 17, -42, (16, 0)),
    ("slip_side_left", (-31, -1), 17, 42, (-16, 0)),
    ("slip_back_right", (24, 11), 20, 28, (13, 9)),
    ("slip_back_left", (-24, 11), 20, -28, (-13, 9)),
    ("slip_back_mid_right", (8, 14.5), 19, 6, (3, 13)),
    ("slip_back_mid_left", (-8, 15.5), 19, -6, (-3, 13)),
]


def add_mantle(b, torso):
    for name, (x, z), width, yaw, (dx, dz) in SLIPS:
        top = 117.0 if "front" not in name else 115.0
        cuts = [top, 78.0, 40.0, 0.0]
        parent = torso
        for i, part in enumerate(("a", "b", "c")):
            y1, y0 = cuts[i], cuts[i + 1]
            t = (i + 0.5) / 3.0
            cx, cz = x + dx * t, z + dz * t
            w = width * (1.0 + 0.22 * i)
            g = b.group(f"{name}_{part}", [x + dx * (i / 3.0), y1, z + dz * (i / 3.0)], parent=parent)
            box(b, g, f"{name}_{part}_cloth", cx - w / 2, y0 - (2 if i < 2 else 0), cz - 0.6, cx + w / 2, y1, cz + 0.6,
                "veil", rot=(0, yaw, 3.5 * np.sign(dx)), origin=[cx, y1, cz], veil="slip", top=top, bottom=0.0, half=w / 2)
            parent = g


def build():
    b = k.Builder()
    root = b.group("root", [0, 0, 0])
    body = b.group("body", [0, 56, 0], parent=root)
    add_legs(b, root)
    add_skirt(b, body)
    torso = add_torso(b, body)
    add_head(b, torso)
    add_halo(b, torso)
    add_shoulders(b, torso)
    hands = {name: wrist for name, _, wrist in add_arms(b, torso)}
    add_staff(b, hands["right"])
    add_sword(b, hands["left"])
    add_mantle(b, torso)
    return b


# --- painting ---------------------------------------------------------------------------------------------------------

def plate_xy(px, py):
    """A point measured on the enlarged crop of the plate (front view) in model units."""
    return (-(px - 665) / 7.76, (1380 - py) / 7.76)


def lines(*paths):
    return [[plate_xy(*p) for p in path] for path in paths]


CRACKS_1 = lines(
    [(690, 262), (678, 300), (696, 345), (680, 400), (702, 428), (694, 480), (706, 515), (690, 545), (702, 575)],
    [(706, 505), (742, 492), (766, 497), (800, 470), (850, 452)],
    [(692, 610), (708, 640), (726, 650), (734, 690), (752, 720), (766, 764)],
    [(742, 962), (732, 1000), (746, 1030), (736, 1082)])
CRACKS_2 = lines(
    [(702, 575), (660, 640), (628, 662), (612, 720), (586, 770)],
    [(800, 470), (858, 520), (880, 600), (930, 640)],
    [(730, 690), (778, 720), (792, 800), (780, 870), (800, 930)],
    [(682, 330), (640, 300), (622, 255)],
    [(736, 1082), (754, 1150), (730, 1230), (744, 1300)])
CRACKS_3 = lines(
    [(612, 720), (560, 700), (520, 640), (470, 610), (430, 540)],
    [(690, 545), (620, 520), (590, 470), (520, 455), (470, 480)],
    [(626, 662), (640, 760), (600, 830), (616, 900), (570, 960), (590, 1060), (560, 1150)],
    [(930, 640), (940, 720), (900, 800)],
    [(766, 764), (720, 830), (700, 900), (742, 962)],
    [(678, 400), (640, 430), (616, 420)],
    [(706, 515), (770, 560), (760, 640), (800, 700)])


def crack_distance(world, paths):
    p = world[:, :2]
    best = np.full(len(world), 1e9)
    for path in paths:
        for a, c in zip(path[:-1], path[1:]):
            a, c = np.array(a), np.array(c)
            d = c - a
            t = np.clip((p - a) @ d / max(float(d @ d), 1e-9), 0, 1)
            best = np.minimum(best, np.linalg.norm(p - (a + t[:, None] * d), axis=1))
    return best


def edge_mask(uu, vv, sw, sh, width=1.0):
    return (uu * sw < width) | (uu * sw > sw - width) | (vv * sh < width) | (vv * sh > sh - width)


def paint_veil(world, info, uu, vv, frame):
    """The mantle: ivory cloth with long dark folds, greying downwards into a ragged, drifting hem of mist."""
    n = len(world)
    x, y, z = world[:, 0], world[:, 1], world[:, 2]
    speck = k.value_noise(world, (0.55, 0.55, 0.55), 211)
    drift = k.fbm(world * np.array([1.0, 0.45, 1.0]), (0.09, 0.09, 0.09), 213)
    tone = 4.1 + (speck - 0.5) * 1.6 + (drift - 0.5) * 2.4
    fold = np.abs(np.sin((x + z * 0.6) * 0.42 + k.value_noise(world, (0.05, 0.02, 0.05), 217) * 7.0))
    tone = np.where(fold < 0.16, tone - 2.0, tone)
    tone = np.where(fold > 0.93, tone + 0.9, tone)
    low = np.clip((46.0 - y) / 46.0, 0, 1)
    color = k.pick(VEIL, tone - low * 1.2)
    angle = 2 * math.pi * frame / VEIL_FRAMES
    shift = world + np.array([math.cos(angle) * 4.0, math.sin(angle) * 5.0, math.sin(angle) * 3.0])
    if info["veil"] == "sleeve":
        span = max(info["top"] - info["bottom"], 1.0)
        local = np.clip((y - info["bottom"]) / span, 0, 1)
        ragged = local < 0.08 + 0.3 * k.value_noise(shift * np.array([1.0, 0.1, 1.0]), (0.45, 0.45, 0.45), 219)
        alpha = np.where(ragged, 0.0, 215.0)
    else:
        # Teeth along the hem, longer and shorter, that sway with the frames.
        teeth = k.value_noise(shift * np.array([1.0, 0.0, 1.0]), (0.28, 0.28, 0.28), 221)
        edge = 1.0 + 24.0 * teeth
        alpha = np.where(y < edge, 0.0, 250.0 - 150.0 * low)
        wisps = (k.value_noise(shift, (0.16, 0.1, 0.16), 223) > 0.66) & (y < 40)
        alpha = np.where(wisps, alpha * 0.35, alpha)
        # Ragged side edges.
        side = np.abs(uu - 0.5) * 2
        torn = side > 0.94 - 0.5 * low * k.value_noise(shift, (0.3, 0.25, 0.3), 227)
        alpha = np.where(torn & (y < 96), 0.0, alpha)
    rgba = np.zeros((n, 4))
    rgba[:, :3] = color
    rgba[:, 3] = alpha
    return rgba


def paint_face(fc, world, normal, uu, vv):
    el = fc["element"]
    info = el["info"]
    mat = info["mat"]
    n = len(world)
    x, y = world[:, 0], world[:, 1]
    sw, sh = fc["sw"], fc["sh"]
    glow = np.zeros(n, dtype=bool)
    tone = k.fbm(world, (0.22, 0.22, 0.22), 201)
    speck = k.value_noise(world, (0.9, 0.9, 0.9), 203)
    light = normal[:, 1] * 0.8 - normal[:, 2] * 0.3
    edge = edge_mask(uu, vv, sw, sh)

    if mat in ("steel", "tasset"):
        color = k.pick(STEEL, 2.4 + (tone - 0.5) * 3.2 + (speck - 0.5) * 0.9 + light)
        color[edge] = k.pick(STEEL, 4.2 + (speck[edge] - 0.5) * 1.5 + light[edge])
        if info.get("seams"):
            seam = np.mod(y, info["seams"]) < 1.0
            color[seam] = STEEL[0]
            color[np.mod(y - 1.0, info["seams"]) < 1.0] = STEEL[4]
        if info.get("trim"):
            low = (vv * sh > sh - 2.5) & (np.abs(normal[:, 1]) < 0.5)
            color[low] = k.pick(STEEL, 0.6 + speck[low])
        pits = k.value_noise(world, (0.55, 0.55, 0.55), 205) > 0.84
        color[pits & ~edge] *= 0.78
        if mat == "tasset":
            groove = (uu * sw < 1.2)
            color[groove] = STEEL[0]
            if "rune" in info and normal[0, 2] < -0.5:
                cx, cy = info["rune"]
                rune = (np.abs(x - cx) < 1.4) & (np.abs(y - cy) < 3.6) & ~((np.abs(x - cx) > 0.4) & (np.abs(y - cy - 0.8) < 0.9))
                color[rune] = k.pick(SOUL, 2.6 + speck[rune] * 1.6)
                glow = rune
        return color, glow
    if mat == "iron":
        color = k.pick(IRON, 2.0 + (tone - 0.5) * 2.4 + (speck - 0.5) * 0.8 + light)
        color[edge] = k.pick(IRON, 3.2 + speck[edge])
        if info.get("grain"):
            color[k.value_noise(world * np.array([1.0, 0.15, 1.0]), (1.0, 1.0, 1.0), 207) > 0.68] *= 0.72
        return color, glow
    if mat == "leather":
        color = k.pick(LEATHER, 1.0 + (tone - 0.5) * 2.5 + (speck - 0.5))
        color[np.mod(y, 3.0) < 0.7] *= 0.75
        return color, glow
    if mat == "tabard":
        color = k.pick(IRON, 2.4 + (tone - 0.5) * 2)
        color[y < 28 + 6 * k.value_noise(world, (0.6, 0.1, 0.6), 209)] *= 0.7
        return color, glow
    if mat == "cloth":
        drift = k.fbm(world * np.array([1.0, 0.4, 1.0]), (0.1, 0.1, 0.1), 213)
        value = 3.9 + (speck - 0.5) * 1.5 + (drift - 0.5) * 2.4 + normal[:, 1] * 0.8 - np.abs(normal[:, 0]) * 0.4
        fold = np.abs(np.sin(x * 0.55 + y * 0.12 + k.value_noise(world, (0.07, 0.07, 0.07), 217) * 6.0))
        value = np.where(fold < 0.14, value - 1.7, value)
        color = k.pick(VEIL, value)
        color[edge] = color[edge] * 0.86
        return color, glow
    if mat == "mask":
        color = k.pick(MASK, 3.6 + (tone - 0.5) * 2.6 + (speck - 0.5) + light)
        color[edge] = color[edge] * 0.75
        crack = np.abs(k.fbm(world, (0.3, 0.3, 0.3), 215, octaves=2) - 0.5) < 0.012
        color[crack] = MASK[0]
        if normal[0, 2] < -0.5:
            # The dead slit on the sound half, with a sooty tear under it.
            slit = (x > 2.4) & (x < 7.6) & (y > 131.2) & (y < 133.4)
            color[slit] = VOID[1]
            color[(x > 4.2) & (x < 5.4) & (y > 126) & (y <= 131.2)] *= 0.72
        return color, glow
    if mat == "mask_rot":
        color = k.pick(VOID, 1.0 + (tone - 0.5) * 3)
        stone = k.fbm(world, (0.28, 0.28, 0.28), 225) > 0.56
        color[stone] = k.pick(MASK, 0.5 + speck[stone] * 1.5)
        return color, glow
    if mat == "eye":
        color = np.repeat(WHITE[2][None, :], n, axis=0)
        return color, np.ones(n, dtype=bool)
    if mat == "void":
        return k.pick(VOID, speck * 2.2), glow
    if mat == "halo":
        color = k.pick(MASK, 1.8 + (tone - 0.5) * 3 + (speck - 0.5) + light)
        color[edge] = color[edge] * 0.8
        rune = (np.abs(normal[:, 2]) > 0.5) & (k.value_noise(world, (0.55, 0.55, 0.1), 229) > 0.8)
        color[rune] = SOUL[1]
        glow = rune & (speck > 0.6)
        return color, glow
    if mat == "seal":
        r = np.hypot(x, y - 102)
        color = k.pick(SOUL, 0.2 + speck * 0.7) * 0.8
        ring = (r > 6.0) & (r < 7.6)
        color[ring] = k.pick(SOUL, 2.6 + speck[ring] * 1.4)
        a = np.arctan2(y - 102, x)
        dots = (r > 3.2) & (r < 4.8) & (np.mod(a / (math.pi / 3) + 0.2, 1.0) < 0.3)
        color[dots] = k.pick(SOUL, 3.0 + speck[dots])
        hub = r < 1.4
        color[hub] = SOUL[2]
        color[r > 8.0] = IRON[3]
        glow = (ring | dots | hub) & (normal[:, 2] < -0.5)
        return color, glow
    if mat == "core":
        r = np.hypot(x, y - 102)
        color = np.where((r < 2.2)[:, None], WHITE[2], np.where((r < 3.8)[:, None], SOUL[5], SOUL[3]))
        return color, np.ones(n, dtype=bool)
    if mat == "crystal":
        t = np.clip((y - info["bottom"]) / (info["top"] - info["bottom"]), 0, 1)
        color = k.pick(SOUL, 3.0 + (speck - 0.5) * 1.6 + (tone - 0.5) * 2 + t * 0.8)
        vein = np.abs(uu - 0.5) * sw < 0.8
        color[vein] = SOUL[2]
        color[edge] = SOUL[2]
        return color, np.ones(n, dtype=bool)
    if mat == "blade":
        color = k.pick(STEEL, 3.4 + (tone - 0.5) * 3 + (speck - 0.5) + light)
        dx = np.abs(x - info["centre"])
        color[dx > 3.4] = k.pick(STEEL, 4.6 + speck[dx > 3.4])
        color[dx < 0.8] = STEEL[1]
        rel = (y - info["base"]) / info["length"]
        rune = np.zeros(n, dtype=bool)
        for centre in (0.52, 0.68, 0.83):
            rune |= (np.abs(rel - centre) * info["length"] < 3.0) & (dx < 1.8)
        rune &= np.abs(normal[:, 2]) > 0.5
        color[rune] = k.pick(SOUL, 2.5 + speck[rune] * 1.5)
        return color, rune
    raise ValueError(f"unknown material {mat} for {el['name']}")


def apply_cracks(color, glow, world, normal, paths):
    if normal[0, 2] > -0.5:
        return color, glow, np.zeros(len(world), dtype=bool)
    d = crack_distance(world, paths) + (k.value_noise(world, (0.7, 0.7, 0.7), 231) - 0.5) * 0.9
    hot = d < 1.1
    rim = (d >= 1.1) & (d < 2.1)
    color[rim] = color[rim] * 0.45
    color[hot] = WHITE[1]
    color[d < 0.5] = WHITE[2]
    return color, glow | hot, hot


CRACKED = ("steel", "tasset", "mask", "mask_rot", "cloth", "leather")


def to_stone(world, color, shade=1.0):
    """Asleep: the same shapes and lines, in weathered grey stone."""
    lum = (color @ np.array([0.3, 0.55, 0.15])) / 255.0
    grain = k.fbm(world, (0.2, 0.2, 0.2), 241)
    speck = k.value_noise(world, (0.9, 0.9, 0.9), 243)
    stone = k.pick(STONE, 0.6 + lum * 3.4 + (grain - 0.5) * 3.2 + (speck - 0.5) * 1.1) * shade
    moss = (k.fbm(world, (0.07, 0.07, 0.07), 245) > 0.64) & (speck > 0.45)
    stone[moss] = stone[moss] * 0.55 + np.array([92.0, 100.0, 62.0]) * 0.45
    crack = np.abs(k.fbm(world, (0.09, 0.09, 0.09), 247, octaves=2) - 0.5) < 0.006
    stone[crack] = STONE[0]
    return stone


def faces_of(b, nodes):
    faces = []
    for g in b.groups:
        for el in g.elements:
            e_node = k.Node(el["name"], el["origin"], el["rotation"], nodes[g.name])
            for face in ("north", "east", "south", "west", "up", "down"):
                corner, uax, vax, nrm = k.face_frame(face, el["from"], el["to"])
                w, hh = np.linalg.norm(uax), np.linalg.norm(vax)
                faces.append({"element": el, "face": face, "node": e_node, "corner": np.array(corner, float),
                              "u": np.array(uax, float), "v": np.array(vax, float), "normal": np.array(nrm, float),
                              "w": w, "h": hh, "sw": max(1, int(math.ceil(w - 1e-6))),
                              "sh": max(1, int(math.ceil(hh - 1e-6)))})
    return faces


def main():
    b = build()
    nodes = k.nodes_of(b)
    faces = faces_of(b, nodes)
    k.ATLAS_W = ATLAS_W
    atlas_h = k.pack(faces)
    base = np.zeros((atlas_h, ATLAS_W, 4), dtype=np.uint8)
    glowmap, statue, cracks2, cracks3 = (np.zeros_like(base) for _ in range(4))
    veil = np.zeros((atlas_h * VEIL_FRAMES, ATLAS_W, 4), dtype=np.uint8)

    for fc in faces:
        el = fc["element"]
        info = el["info"]
        sw, sh = fc["sw"], fc["sh"]
        jj, ii = np.meshgrid(np.arange(sh), np.arange(sw), indexing="ij")
        uu = ((ii + 0.5) / sw).reshape(-1)
        vv = ((jj + 0.5) / sh).reshape(-1)
        local = fc["corner"] + uu[:, None] * fc["u"] + vv[:, None] * fc["v"]
        world = fc["node"].to_world(local)
        normal = np.repeat(fc["node"].dir_to_world(fc["normal"][None, :]), len(world), axis=0)
        ys, xs = jj.reshape(-1) + fc["sy"], ii.reshape(-1) + fc["sx"]
        fc["uv"] = [fc["sx"], fc["sy"], fc["sx"] + fc["w"], fc["sy"] + fc["h"]]
        if info["mat"] == "veil":
            if fc["face"] not in ("north", "south"):
                continue
            for frame in range(VEIL_FRAMES):
                rgba = paint_veil(world, info, uu, vv, frame)
                veil[ys + frame * atlas_h, xs] = np.clip(rgba, 0, 255).astype(np.uint8)
                if frame == 0:
                    statue[ys, xs, :3] = np.clip(to_stone(world, rgba[:, :3], 0.92), 0, 255).astype(np.uint8)
                    statue[ys, xs, 3] = np.where(rgba[:, 3] > 0, 255, 0)
            # The corruption also runs over the front of the mantle in the later phases.
            continue
        color, glow = paint_face(fc, world, normal, uu, vv)
        if info["mat"] in CRACKED:
            color, glow, _ = apply_cracks(color, glow, world, normal, CRACKS_1)
            for target, paths in ((cracks2, CRACKS_2), (cracks3, CRACKS_2 + CRACKS_3)):
                if normal[0, 2] < -0.5:
                    d = crack_distance(world, paths) + (k.value_noise(world, (0.7, 0.7, 0.7), 233) - 0.5) * 0.9
                    hot = d < 1.15
                    target[ys[hot], xs[hot]] = [240, 242, 250, 255]
        base[ys, xs, :3] = np.clip(color, 0, 255).astype(np.uint8)
        base[ys, xs, 3] = 255
        statue[ys, xs, :3] = np.clip(to_stone(world, color), 0, 255).astype(np.uint8)
        statue[ys, xs, 3] = 255
        glowmap[ys, xs, :3] = np.clip(color, 0, 255).astype(np.uint8)
        glowmap[ys, xs, 3] = np.where(glow, 255, 0)

    os.makedirs(os.path.dirname(OUT_GEO), exist_ok=True)
    for suffix, image in (("", base), ("_veil", veil), ("_glowmask", glowmap), ("_statue", statue),
                          ("_cracks2", cracks2), ("_cracks3", cracks3)):
        Image.fromarray(image, "RGBA").save(f"{TEX}{suffix}.png", optimize=True)
    with open(f"{TEX}_veil.png.mcmeta", "w", encoding="utf-8", newline="\n") as f:
        # The frames are not square: give their size, or GeckoLib takes square ones and rejects the animation.
        json.dump({"animation": {"frametime": 4, "interpolate": True, "width": ATLAS_W, "height": atlas_h}}, f, indent=2)
        f.write("\n")
    write_geo(b, faces, atlas_h)
    n_cubes = sum(len(g.elements) for g in b.groups)
    print(f"atlas {ATLAS_W}x{atlas_h}, {n_cubes} cubes, {len(b.groups)} bones")


def write_geo(b, faces, atlas_h):
    by_element = {}
    for fc in faces:
        by_element.setdefault(fc["element"]["uuid"], {})[fc["face"]] = fc["uv"]
    r = k.rounded
    out_bones = []
    for g in b.groups:
        o = g.origin
        bone = {"name": g.name}
        if g.parent:
            bone["parent"] = g.parent.name
        bone["pivot"] = r([-o[0], o[1], o[2]])
        if any(abs(v) > 1e-6 for v in g.rotation):
            rot = g.rotation
            bone["rotation"] = r([-rot[0], -rot[1], rot[2]])
        cubes = []
        for el in g.elements:
            f, t = el["from"], el["to"]
            cube = {"origin": r([-t[0], f[1], f[2]]), "size": r([t[i] - f[i] for i in range(3)])}
            rot = el["rotation"]
            if any(rot):
                eo = el["origin"]
                cube["pivot"] = r([-eo[0], eo[1], eo[2]])
                cube["rotation"] = r([-rot[0], -rot[1], rot[2]])
            uv = {}
            for face in ("north", "east", "south", "west", "up", "down"):
                u0, v0, u1, v1 = by_element[el["uuid"]][face]
                if face in ("up", "down"):
                    uv[face] = {"uv": r([u1, v1]), "uv_size": r([u0 - u1, v0 - v1])}
                else:
                    uv[face] = {"uv": r([u0, v0]), "uv_size": r([u1 - u0, v1 - v0])}
            cube["uv"] = uv
            cubes.append(cube)
        if cubes:
            bone["cubes"] = cubes
        out_bones.append(bone)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.the_veil_warden", "texture_width": ATLAS_W, "texture_height": atlas_h,
                        "visible_bounds_width": 12, "visible_bounds_height": 12, "visible_bounds_offset": [0, 5.5, 0]},
        "bones": out_bones}]}
    with open(OUT_GEO, "w", encoding="utf-8", newline="\n") as f:
        json.dump(geo, f, indent="\t")
        f.write("\n")


if __name__ == "__main__":
    main()
