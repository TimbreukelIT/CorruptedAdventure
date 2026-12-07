"""The Sun Warden (seal warden 2->3): geometry, UV layout and textures, from the approved plate
docs/design/img/zegelwachter-grens2-3-de-zonnewachter.png.

    python tools/textures/sun_warden_model.py [--preview DIR]       (from the repository root)

Writes:
- assets/corruptedadventure/geo/entity/sun_warden.geo.json
- assets/corruptedadventure/textures/entity/sun_warden.png            phase 1 (+ _glowmask)
- assets/corruptedadventure/textures/entity/sun_warden_p2.png         phase 2: the cracks run on (+ _glowmask)
- assets/corruptedadventure/textures/entity/sun_warden_p3.png         phase 3: both eyes white (+ _glowmask)
- assets/corruptedadventure/textures/entity/sun_warden_statue.png     asleep: dulled, under a crust of sand (+ _glowmask)
- docs/design/models/sun_warden.bbmodel                               the same model for Blockbench

The model is built here in code, in Blockbench's frame: front is -z, the warden's left is -x, 16 units are one block.
Arm segments are aimed by world direction (see aim()); sun_warden_animations.py uses the same call, so a keyframe is
"point this segment there". Deterministic. --preview renders front, side and three quarter views to DIR.
"""
import argparse
import base64
import io
import json
import math
import os
import sys
import uuid

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from hollow_model import Node, face_frame, fbm, hash3, rotation, value_noise  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure")
OUT_GEO = os.path.join(ASSETS, "geo/entity/sun_warden.geo.json")
OUT_TEX = os.path.join(ASSETS, "textures/entity")
OUT_BB = os.path.join(ROOT, "docs/design/models/sun_warden.bbmodel")

ATLAS_W = 512
FACES = ("north", "east", "south", "west", "up", "down")


def hexes(*values):
    return np.array([[int(v[i:i + 2], 16) for i in (0, 2, 4)] for v in values], dtype=np.float64)


STONE = hexes("5A4632", "7A6245", "9C8460", "BFA67C", "E0CBA0")
SCORCH = hexes("4A281A", "6E3A22", "94532F", "B97044", "DC9A66")
CLOTH = hexes("2E160E", "48241A", "663220", "86462A", "A2603A")
CANYON = hexes("7A3022", "A0482C", "BC6024", "D07A26", "D0B48C", "E4CEA4")
SUN = hexes("A02C08", "E0581A", "F88C28", "FFBC50", "FFEEC0")
DEW = hexes("1C4450", "5496A8", "82BCCC", "B0DCE4", "F0FCFF")
SAND = hexes("6E5030", "987848", "BC9C68", "DCC08C", "F0DCAC")
CHAR = hexes("0C0A10", "1A1620", "2A2430")
WOOD = hexes("3A2614", "5A3C1E", "7A5428", "96703A")
WHITE = np.array([255.0, 255.0, 255.0])


# --- rotations -------------------------------------------------------------------------------------------------------

def euler(m):
    """Blockbench Euler angles (order ZYX) of a rotation matrix, in degrees."""
    ry = math.asin(max(-1.0, min(1.0, -m[2, 0])))
    rx = math.atan2(m[2, 1], m[2, 2])
    rz = math.atan2(m[1, 0], m[0, 0])
    return [math.degrees(rx), math.degrees(ry), math.degrees(rz)]


def aim(direction, rest=(0.0, -1.0, 0.0)):
    """The shortest-arc rotation matrix that turns {rest} onto {direction}."""
    a = np.array(rest, float) / np.linalg.norm(rest)
    b = np.array(direction, float) / np.linalg.norm(direction)
    v = np.cross(a, b)
    c = float(a @ b)
    if c < -0.9999:
        return np.diag([1.0, -1.0, -1.0])
    k = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    return np.eye(3) + k + k @ k / (1 + c)


# --- the model -------------------------------------------------------------------------------------------------------

class Model:
    def __init__(self):
        self.bones = []  # dicts in parent-first order
        self.by_name = {}

    def bone(self, name, parent, pivot, rot=(0, 0, 0)):
        bone = {"name": name, "parent": parent, "pivot": list(map(float, pivot)), "rot": list(map(float, rot)), "cubes": []}
        self.bones.append(bone)
        self.by_name[name] = bone
        return name

    def cube(self, bone, frm, to, mat, rot=(0, 0, 0), origin=None, tag=""):
        frm, to = list(map(float, frm)), list(map(float, to))
        origin = list(map(float, origin)) if origin else [(frm[i] + to[i]) / 2 for i in range(3)]
        self.by_name[bone]["cubes"].append(
            {"from": frm, "to": to, "mat": mat, "rot": list(map(float, rot)), "origin": origin, "tag": tag})

    def box(self, bone, centre, size, mat, rot=(0, 0, 0), origin=None, tag=""):
        self.cube(bone, [centre[i] - size[i] / 2 for i in range(3)], [centre[i] + size[i] / 2 for i in range(3)],
                  mat, rot, origin, tag)

    def world_rot(self, name):
        """The cumulative rest rotation matrix of a bone."""
        bone = self.by_name[name]
        own = rotation(bone["rot"])
        return self.world_rot(bone["parent"]) @ own if bone["parent"] else own

    def local_euler(self, name, direction, parent_world=None, rest=(0.0, -1.0, 0.0)):
        """The bone rotation that points the bone's {rest} axis at the world {direction}."""
        parent = self.by_name[name]["parent"]
        if parent_world is None:
            parent_world = self.world_rot(parent) if parent else np.eye(3)
        return euler(aim(parent_world.T @ np.array(direction, float), rest))

    def nodes(self, posed=None):
        """Node chain per bone; posed: name -> (rotation degrees, position offset)."""
        nodes = {}
        for bone in self.bones:
            rot, move = bone["rot"], (0, 0, 0)
            if posed and bone["name"] in posed:
                rot, move = posed[bone["name"]]
            parent = nodes[bone["parent"]] if bone["parent"] else None
            node = Node(bone["name"], bone["pivot"], rot, parent)
            if any(move):
                node = Moved(node, np.array(move, float))
            nodes[bone["name"]] = node
        return nodes


class Moved:
    """A node shifted after its own rotation (GeckoLib's position channel)."""

    def __init__(self, node, move):
        self.node, self.move, self.name, self.parent = node, move, node.name, node.parent

    def to_world(self, points):
        q = (points - self.node.origin) @ self.node.rot.T + self.node.origin + self.move
        return self.parent.to_world(q) if self.parent else q

    def dir_to_world(self, vectors):
        return self.node.dir_to_world(vectors)


# World directions of the resting arms (x, y, z): the right hand raises the sand fist, the left holds the glaive,
# the lower pair crosses its forearms in front of the seal heart.
ARM_REST = {
    "arm_r": (0.94, -0.12, -0.12), "forearm_r": (0.24, 0.95, -0.18),
    "arm_l": (-0.60, -0.78, -0.10), "forearm_l": (-0.20, -0.30, -0.93),
    "arm2_r": (0.22, -0.84, -0.50), "forearm2_r": (-0.88, 0.40, -0.24),
    "arm2_l": (-0.22, -0.86, -0.46), "forearm2_l": (0.89, 0.26, -0.37),
}

SHOULDER = (34, 128, 2)
SHOULDER2 = (26, 110, -3)
UPPER, FORE = 38, 34
UPPER2, FORE2 = 26, 29
DISC = (0.0, 154.0, 15.0)


def arm(model, name, side, shoulder, upper, fore, thick, thin, mats, hand):
    """Upper arm, forearm and hand, built hanging down from the shoulder and then aimed."""
    x, y, z = shoulder[0] * side, shoulder[1], shoulder[2]
    suffix = "r" if side > 0 else "l"
    a = model.bone(f"{name}_{suffix}", "torso", (x, y, z))
    model.by_name[a]["rot"] = model.local_euler(a, ARM_REST[a])
    model.box(a, (x, y - upper / 2 + 2, z), (thick, upper, thick), mats[0], tag="upper")
    model.box(a, (x, y - upper * 0.52, z), (thick + 2, 5, thick + 2), "scorch", tag="band")
    f = model.bone(f"fore{name}_{suffix}", a, (x, y - upper, z))
    model.by_name[f]["rot"] = model.local_euler(f, ARM_REST[f])
    model.box(f, (x, y - upper - fore / 2 + 1, z), (thin, fore, thin), mats[1], tag="fore")
    model.box(f, (x, y - upper, z), (thick, thin, thick), "stone", tag="elbow")
    model.box(f, (x, y - upper - fore * 0.78, z), (thin + 3, 8, thin + 3), "scorch", tag="bracer")
    h = model.bone(hand, f, (x, y - upper - fore, z))
    model.box(h, (x, y - upper - fore - 4, z), (thin + 3, 9, thin + 3), "stone", tag="hand")
    for i in range(3):
        model.box(h, (x - (thin + 3) / 2 + 2.2 + i * ((thin + 3) - 4.4) / 2, y - upper - fore - 10.5, z - 2),
                  (3.2, 6, 4), "stone", tag="finger")
    return a, f, h


def build():
    m = Model()
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, 76, 0))

    # Legs: shins worn like hoodoos, the canyon strata bare; the thighs under the loin plates.
    for side, suffix in ((1, "r"), (-1, "l")):
        x = 14 * side
        leg = m.bone(f"leg_{suffix}", "body", (x, 78, 0))
        m.box(leg, (x, 64, 0), (18, 30, 18), "scorch", tag="thigh")
        m.box(leg, (x, 74, 0), (21, 8, 21), "stone", tag="hip")
        shin = m.bone(f"shin_{suffix}", leg, (x, 50, 0))
        m.box(shin, (x, 49, -2), (19, 9, 19), "stone", tag="knee")
        for y0, y1, w in ((38, 46, 14), (32, 38, 11), (25, 32, 15), (19, 25, 10), (13, 19, 13), (6, 13, 11)):
            jitter = (hash3(y0, side + 2, 0, 5) - 0.5) * 2.5
            m.box(shin, (x + jitter, (y0 + y1) / 2, 0), (w, y1 - y0, w), "canyon", tag="hoodoo")
        m.box(shin, (x, 3, -3), (19, 6, 24), "canyon", tag="foot")
        m.box(shin, (x, 7, -2), (15, 3, 17), "scorch", tag="ankle")

    # Waist, belt with the sunstone buckle, the three loin plates with the four seal runes.
    m.box("body", (0, 82, 0), (38, 14, 22), "scorch", tag="pelvis")
    m.box("body", (0, 90, 0), (42, 7, 25), "stone", tag="belt")
    m.box("body", (0, 90, -13), (10, 9, 3), "sun", tag="buckle")
    m.box("body", (0, 90, -12.5), (15, 12, 2), "stone", tag="buckle_rim")
    for name, x, width, bottom, tilt in (("loin_mid", 0, 16, 38, 6), ("loin_r", 17, 13, 54, 6), ("loin_l", -17, 13, 54, 6)):
        m.bone(name, "body", (x, 88, -12))
        mat = "cloth_red" if name == "loin_mid" else "scorch"
        m.box(name, (x, (88 + bottom) / 2, -13.5), (width, 88 - bottom, 3), mat, tag="loin")
        m.box(name, (x, bottom + 2, -14), (width + 2, 4, 4), "stone", tag="hem")
    for i, y in enumerate((79, 68, 57, 46)):
        rune = m.bone(f"rune_{i + 1}", "loin_mid", (0, y, -15))
        m.box(rune, (0, y, -15.2), (6, 6, 0.6), "rune", tag=f"rune{i}")
        lit = m.bone(f"rune_lit_{i + 1}", "loin_mid", (0, y, -15))
        m.box(lit, (0, y, -15.6), (7.4, 7.4, 0.6), "rune_lit", tag=f"rune{i}")

    # Torso: the cuirass of sandstone and scorched sandstone, weathered and chipped.
    m.bone("torso", "body", (0, 92, 0))
    m.box("torso", (0, 99, 0), (40, 14, 22), "scorch", tag="waist")
    m.box("torso", (0, 106, 0), (44, 5, 24), "stone", tag="waist_band")
    m.box("torso", (0, 120, 0), (54, 26, 28), "stone", tag="chest")
    m.box("torso", (14, 124, -14), (22, 16, 4), "scorch", (0, 0, -6), tag="pec")
    m.box("torso", (-14, 124, -14), (22, 16, 4), "scorch", (0, 0, 6), tag="pec")
    m.box("torso", (0, 134, 0), (46, 5, 30), "scorch", tag="collar")
    m.box("torso", (0, 138, 1), (28, 5, 22), "stone", tag="gorget")
    for dx, dy, dz, s in ((27, 108, -6, 6), (-26, 112, 8, 8), (20, 99, 11, 7), (-18, 100, -11, 5)):
        m.box("torso", (dx, dy, dz), (s, s, s), "stone", (14, 22, 11), tag="chip")
    # The pauldrons.
    for side in (1, -1):
        m.box("torso", (34 * side, 134, 2), (22, 10, 26), "stone", (0, 0, -10 * side), tag="pauldron")
        m.box("torso", (40 * side, 129, 2), (12, 9, 22), "scorch", (0, 0, -24 * side), tag="pauldron_lip")
        m.box("torso", (33 * side, 141, 2), (12, 5, 16), "stone", (0, 0, -14 * side), tag="pauldron_cap")
        m.box("torso", (38 * side, 143, -4), (4, 7, 4), "scorch", (0, 0, -30 * side), tag="pauldron_spike")

    # The seal heart of dew crystal behind the crossed forearms.
    m.bone("heart", "torso", (0, 114, -15))
    m.box("heart", (0, 114, -16), (9, 9, 5), "dew", (0, 0, 45), tag="heart")
    m.box("heart", (0, 122, -15), (5, 8, 4), "dew", tag="heart_tip")
    m.box("heart", (0, 107, -15), (4, 6, 4), "dew", tag="heart_tip")
    m.box("torso", (0, 114, -14.2), (17, 20, 1.5), "socket", tag="heart_socket")

    # Helm with the T visor, crest, two eyes: one still dew blue, the other Herobrine's.
    m.bone("head", "torso", (0, 140, 0))
    m.box("head", (0, 155, 0), (21, 28, 22), "helm", tag="helm")
    m.box("head", (0, 166, -1), (23, 5, 24), "stone", tag="brow_band")
    m.box("head", (0, 171, 1), (17, 5, 18), "helm", tag="dome")
    m.box("head", (0, 175, 2), (4, 6, 18), "scorch", tag="crest")
    m.box("head", (0, 179, 4), (3, 4, 10), "sun", tag="crest_top")
    for side in (1, -1):
        m.box("head", (11 * side, 148, -2), (3, 14, 18), "scorch", tag="cheek")
    m.box("head", (0, 158, -11.3), (17, 4, 0.8), "visor", tag="visor_bar")
    m.box("head", (0, 150, -11.3), (4, 13, 0.8), "visor", tag="visor_stem")
    m.bone("eye_r", "head", (5, 158, -12))
    m.box("eye_r", (5, 158, -12), (4, 2.4, 0.8), "eye_dew", tag="eye")
    m.bone("eye_l", "head", (-5, 158, -12))
    m.box("eye_l", (-5, 158, -12), (4, 2.4, 0.8), "eye_white", tag="eye")

    # The half-broken sun disc behind the head. Angles: 0 = up, positive toward the warden's right (+x).
    m.bone("sun_disc", "torso", DISC)
    m.bone("disc_whole", "sun_disc", DISC)
    m.bone("disc_break", "sun_disc", DISC)
    for angle in range(0, 360, 15):
        broken = 292 <= angle <= 350  # gone since long ago: the shards still hang there
        if broken:
            continue
        bone = "disc_break" if 195 <= angle <= 285 or angle in (15, 30) else "disc_whole"
        ring_segment(m, bone, angle, 38, 10.4, 7, 4, "sun", "ring")
    for angle in range(0, 360, 20):
        if angle in (300, 320, 340, 80, 100):
            continue
        ring_segment(m, "disc_break" if 190 < angle < 290 else "disc_whole", angle, 27, 8.4, 2.6, 2.4, "sun_dim", "inner")
    for i in range(12):
        angle = i * 30 + 8
        if 285 <= angle <= 345:
            continue
        length = 10 if i % 2 == 0 else 6
        ring_segment(m, "disc_break" if 190 < angle < 290 else "disc_whole", angle, 41.5 + length / 2, 3.6, length, 3,
                     "sun", "ray")
    for index, (angle, radius, size, turn) in enumerate(((303, 45, 8, 20), (322, 36, 6, -35), (340, 50, 5, 50))):
        a = math.radians(angle)
        centre = (DISC[0] + math.sin(a) * radius, DISC[1] + math.cos(a) * radius, DISC[2])
        shard = m.bone(f"shard_{index + 1}", "sun_disc", centre)
        m.box(shard, centre, (size, size * 1.4, 3.5), "sun", (0, 0, turn), tag="shard")

    # The upper arms fight, the lower pair guards the heart.
    arm(m, "arm", 1, SHOULDER, UPPER, FORE, 12, 9, ("stone", "scorch"), "hand_r")
    arm(m, "arm", -1, SHOULDER, UPPER, FORE, 12, 9, ("char_stone", "scorch"), "hand_l")
    arm(m, "arm2", 1, SHOULDER2, UPPER2, FORE2, 10, 8, ("scorch", "stone"), "hand2_r")
    arm(m, "arm2", -1, SHOULDER2, UPPER2, FORE2, 10, 8, ("scorch", "stone"), "hand2_l")

    # The sand fist: a seething ball above the open right hand.
    tip = (SHOULDER[0], SHOULDER[1] - UPPER - FORE, SHOULDER[2])
    # In the hand's own frame "down the arm" is up in the world.
    orb = (tip[0], tip[1] - 22, tip[2])
    m.bone("sand_orb", "hand_r", orb)
    m.box("sand_orb", orb, (17, 17, 17), "sand_ball", tag="ball")
    m.box("sand_orb", orb, (15, 15, 15), "sand_ball", (40, 35, 20), tag="ball")
    m.box("sand_orb", orb, (14, 14, 14), "sand_ball", (-25, 50, 45), tag="ball")
    for i in range(7):
        a, b = i * 2.39996, (i - 3) / 3.5
        offset = (math.cos(a) * 14, b * 13, math.sin(a) * 14)
        m.box("sand_orb", (orb[0] + offset[0], orb[1] + offset[1], orb[2] + offset[2]), (4, 4, 4), "sand_ball",
              (i * 30, i * 47, 0), tag="grain")

    # The glaive: 13 blocks of shaft and a blade of sunstone; counter-turned so it stands upright at rest.
    grip = (-SHOULDER[0], SHOULDER[1] - UPPER - FORE - 4, SHOULDER[2])
    glaive = m.bone("glaive", "hand_l", grip)
    m.by_name[glaive]["rot"] = euler(m.world_rot("hand_l").T)
    gx, gy, gz = grip
    nodes = m.nodes()
    height = float(nodes["glaive"].to_world(np.array([grip], float))[0][1])
    base = gy - height + 1  # the butt just touches the floor
    m.cube(glaive, (gx - 2, base, gz - 2), (gx + 2, base + 172, gz + 2), "wood", tag="shaft")
    for y in (base, base + 60, base + 118, base + 166):
        m.box(glaive, (gx, y + 3, gz), (6, 6, 6), "sun_dim" if y == base + 166 else "scorch", tag="ferrule")
    for dy, x0, x1 in ((170, -4, 6), (176, -8, 7), (182, -9, 7), (188, -8, 6), (194, -6, 5), (200, -3, 4), (205, 0, 3)):
        m.cube(glaive, (gx + x0, base + dy, gz - 1), (gx + x1, base + dy + 6, gz + 1), "blade", tag="blade")
    m.cube(glaive, (gx + 6, base + 178, gz - 0.6), (gx + 10, base + 184, gz + 0.6), "blade", tag="hook")

    # The mantle: five lengths of red cloth that fall apart into swirling sand.
    for i, (x, width, length, fan) in enumerate(((-36, 20, 96, -9), (-19, 21, 110, -4), (0, 22, 102, 0),
                                                 (19, 21, 112, 4), (36, 20, 94, 9))):
        name = m.bone(f"mantle_{i + 1}", "torso", (x, 134, 15), (-9 - (i % 2) * 3, 0, fan))
        m.cube(name, (x - width / 2, 134 - length * 0.55, 15), (x + width / 2, 135, 17), "mantle", tag="m_top")
        low = m.bone(f"mantle_{i + 1}_low", name, (x, 134 - length * 0.55, 16), (-6, 0, fan * 0.4))
        m.cube(low, (x - width / 2 - 1, 134 - length, 15.1), (x + width / 2 + 1, 134 - length * 0.55, 16.9),
               "mantle_low", tag="m_low")
    for side in (1, -1):
        m.cube("torso", (41 * side - 4, 94, 4), (41 * side + 4, 128, 14), "mantle", tag="m_side")

    # The storm at its feet: loose clods circling.
    m.bone("sand_swirl", "root", (0, 0, 0))
    m.bone("sand_swirl_high", "root", (0, 0, 0))
    for i in range(34):
        a = i * 2.39996
        r = 22 + hash3(i, 1, 0, 9) * 24
        size = 2.5 + hash3(i, 2, 0, 9) * 5
        high = i >= 22
        y = (20 + hash3(i, 3, 0, 9) * 34) if high else (1 + hash3(i, 3, 0, 9) * 15)
        m.box("sand_swirl_high" if high else "sand_swirl", (math.cos(a) * r, y, math.sin(a) * r), (size, size, size),
              "sand_ball", (i * 23, i * 41, i * 11), tag="clod")
    return m


def ring_segment(m, bone, angle, radius, width, depth, thick, mat, tag):
    centre = (DISC[0], DISC[1] + radius, DISC[2])
    m.box(bone, centre, (width, depth, thick), mat, (0, 0, -angle), origin=DISC, tag=tag)


# --- painting --------------------------------------------------------------------------------------------------------

# The white cracks, as polylines in the rest pose's world: from the left eye over shoulder and chest. Each carries the
# first phase it shows in (1..3).
CRACKS = [
    (1, [(-5, 160, -13), (-6, 168, -13), (-3, 176, -10)]),
    (1, [(-6, 157, -13), (-9, 150, -12), (-8, 143, -13), (-14, 136, -16), (-13, 127, -17), (-20, 120, -17),
         (-19, 112, -15)]),
    (1, [(-14, 136, -16), (-24, 138, -14), (-31, 142, -11), (-40, 138, -12), (-46, 132, -10)]),
    (2, [(-20, 120, -17), (-30, 116, -16), (-34, 104, -12), (-40, 98, -8)]),
    (2, [(-19, 112, -15), (-12, 103, -13), (-16, 92, -14), (-9, 80, -16), (-12, 66, -16), (-8, 52, -16)]),
    (2, [(-46, 132, -10), (-52, 116, -8), (-60, 106, -10), (-60, 96, -22)]),
    (2, [(-3, 176, -10), (3, 171, -12), (5, 162, -13)]),
    (3, [(5, 156, -13), (10, 147, -12), (12, 136, -16), (22, 128, -17), (18, 117, -17), (26, 104, -13),
         (14, 92, -14), (18, 74, -12)]),
    (3, [(22, 128, -17), (36, 137, -13), (46, 134, -8)]),
    (3, [(-18, 74, -12), (-14, 56, -10), (-15, 34, -8), (-12, 16, -8)]),
    (3, [(14, 56, -10), (16, 36, -8), (13, 22, -8)]),
]


def crack_distance(world, phase):
    best = np.full(len(world), 1e9)
    for first, points in CRACKS:
        if first > phase:
            continue
        for a, b in zip(points, points[1:]):
            a, b = np.array(a, float), np.array(b, float)
            ab = b - a
            t = np.clip((world - a) @ ab / (ab @ ab), 0, 1)
            near = a + t[:, None] * ab
            d = world - near
            # Depth counts less: the cracks wrap onto plates that stand proud or sit back.
            d[:, 2] *= 0.45
            best = np.minimum(best, np.linalg.norm(d, axis=1))
    jag = (value_noise(world, (0.33, 0.33, 0.33), 77) - 0.5) * 3.2
    return best + jag


def pick(palette, tone):
    return palette[np.clip(tone, 0, len(palette) - 1).astype(int)].copy()


def masonry(world, normal, palette, seed, light):
    """Weathered sandstone: beds of stone a few units high with darker joints, pits and worn edges."""
    n = len(world)
    bed = np.floor((world[:, 1] + (value_noise(world, (0.09, 0.02, 0.09), seed) - 0.5) * 4) / 6.0).astype(int)
    tone = light + hash3(bed, np.zeros(n, int), np.zeros(n, int), seed + 1) * 1.1
    tone += (fbm(world, (0.13, 0.13, 0.13), seed + 3) - 0.5) * 2.4 + np.clip(normal[:, 1], -1, 1) * 0.7
    tone -= np.clip((70 - world[:, 1]) / 90.0, 0, 1) * 0.6
    color = pick(palette, np.round(tone))
    joint = np.mod(world[:, 1] + (value_noise(world, (0.09, 0.02, 0.09), seed) - 0.5) * 4, 6.0) < 1.0
    joint &= value_noise(world, (0.2, 0.2, 0.2), seed + 5) > 0.45
    color[joint] = palette[0]
    color[value_noise(world, (0.8, 0.8, 0.8), seed + 7) > 0.9] = palette[0]
    color[value_noise(world, (0.8, 0.8, 0.8), seed + 9) > 0.93] = palette[-1]
    return color


def strata(world, normal, seed):
    n = len(world)
    band = np.floor((world[:, 1] + (value_noise(world, (0.12, 0.05, 0.12), seed) - 0.5) * 3) / 3.0).astype(int)
    order = np.array([1, 2, 4, 3, 0, 5, 2, 1, 3, 4, 0, 2])
    idx = order[np.mod(band, len(order))]
    color = CANYON[idx].copy()
    shade = np.where(value_noise(world, (0.5, 0.5, 0.5), seed + 3) > 0.72, 0.78, 1.0)
    shade *= 1.0 + np.clip(normal[:, 1], -1, 1) * 0.12
    return np.clip(color * shade[:, None], 0, 255)


def paint(cube, face, world, normal, uv, size, seed):
    """-> colour (n, 3), alpha (n), glow (n) for one face. uv in texels, size (w, h) of the face in texels."""
    n = len(world)
    mat, tag = cube["mat"], cube["tag"]
    color = np.zeros((n, 3))
    alpha = np.full(n, 255)
    glow = np.zeros(n, dtype=bool)
    w, h = size
    edge = (uv[:, 0] < 1) | (uv[:, 0] >= w - 1) | (uv[:, 1] < 1) | (uv[:, 1] >= h - 1)
    top = uv[:, 1] < 1
    centre = np.array([(w - 1) / 2.0, (h - 1) / 2.0])
    diamond = np.abs(uv[:, 0] - centre[0]) / max(w / 2.0, 1) + np.abs(uv[:, 1] - centre[1]) / max(h / 2.0, 1)

    if mat in ("stone", "helm", "char_stone"):
        color = masonry(world, normal, STONE, 11, 1.2 if mat != "helm" else 1.6)
        if mat == "char_stone":
            charred = fbm(world, (0.09, 0.09, 0.09), 19) > 0.46
            color[charred] = color[charred] * 0.38 + CHAR[1] * 0.4
        color[top & (w > 3)] = STONE[4]
        color[(uv[:, 1] >= h - 1) & (h > 3)] = STONE[0]
        if mat == "helm":
            color[(np.abs(world[:, 0]) < 1.2) & (normal[:, 2] < -0.5) & (world[:, 1] > 160)] = SUN[2]
    elif mat == "scorch":
        color = masonry(world, normal, SCORCH, 23, 1.1)
        color[top & (w > 3)] = SCORCH[4]
        color[(uv[:, 1] >= h - 1) & (h > 3)] = SCORCH[0]
        if tag in ("bracer", "band", "pec"):
            trim = ((uv[:, 1] == 1) | (uv[:, 1] == h - 2)) & (h > 5)
            color[trim] = STONE[3]
    elif mat == "canyon":
        color = strata(world, normal, 31)
    elif mat in ("sun", "sun_dim", "blade"):
        heat = fbm(world, (0.16, 0.16, 0.16), 41) * 4.6 - 0.2
        if mat == "blade":
            heat += (uv[:, 0] < 2) * 1.6
        if mat == "sun_dim":
            heat -= 1.2
        color = pick(SUN, np.round(heat))
        color[value_noise(world, (0.6, 0.6, 0.6), 43) > 0.86] = SUN[4] if mat != "sun_dim" else SUN[2]
        glow[:] = True
        pits = value_noise(world, (0.35, 0.35, 0.35), 47) > (0.8 if mat != "sun_dim" else 0.66)
        color[pits] = SCORCH[1]
        glow[pits] = False
    elif mat in ("dew", "rune", "rune_lit", "eye_dew"):
        if mat == "dew":
            facet = np.floor((world[:, 0] + world[:, 1]) / 4) + np.floor((world[:, 0] - world[:, 1]) / 5)
            color = pick(DEW, 2 + np.mod(facet, 3) - (value_noise(world, (0.4, 0.4, 0.4), 51) > 0.7))
            color[edge] = DEW[4]
            glow[:] = True
        elif mat == "eye_dew":
            color[:] = DEW[4]
            color[edge] = DEW[2]
            glow[:] = True
        else:
            lit = mat == "rune_lit"
            color[:] = CHAR[1]
            alpha[:] = 255
            glyph = rune_glyph(int(tag[-1]), uv, w, h)
            color[glyph] = DEW[4] if lit else DEW[1]
            glow |= glyph & lit
            if lit:
                alpha[~glyph] = 0
    elif mat == "eye_white":
        color[:] = WHITE
        glow[:] = True
    elif mat == "visor":
        color[:] = CHAR[0]
    elif mat == "socket":
        color = masonry(world, normal, SCORCH, 53, 0.2)
        color[diamond < 0.75] = CHAR[0]
    elif mat == "wood":
        grain = fbm(world * np.array([1.0, 0.12, 1.0]), (0.8, 0.8, 0.8), 57)
        color = pick(WOOD, np.round(grain * 4 - 0.5))
        wrap = np.mod(world[:, 1], 26) < 4
        color[wrap] = SCORCH[1]
    elif mat in ("cloth_red", "mantle", "mantle_low"):
        fold = np.sin(world[:, 0] * 0.52 + value_noise(world, (0.05, 0.05, 0.05), 61) * 5)
        tone = 2.0 + fold * 1.3 + (fbm(world, (0.2, 0.05, 0.2), 63) - 0.5) * 1.6
        color = pick(CLOTH if mat != "cloth_red" else SCORCH, np.round(tone - (0 if mat != "cloth_red" else 0.6)))
        if mat == "cloth_red":
            color[(uv[:, 0] == 1) | (uv[:, 0] == w - 2)] = STONE[3]
        else:
            # The lower the cloth, the more of it is already storm.
            ragged = (value_noise(world, (0.22, 0.09, 0.22), 65) - 0.5) * 0.55
            gone = np.clip((84 - world[:, 1]) / 52.0, 0, 1) + ragged
            sandy = gone > 0.22
            grain = pick(SAND, np.round(value_noise(world, (0.55, 0.55, 0.55), 67) * 5.4 - 0.9))
            speck = sandy & (value_noise(world, (0.7, 0.7, 0.7), 69) < gone + 0.12)
            color[speck] = grain[speck]
            holes = (gone > 0.45) & (value_noise(world, (0.38, 0.38, 0.38), 71) < gone - 0.15)
            alpha[holes] = 0
            if mat == "mantle_low":
                alpha[(uv[:, 1] >= h - 3) & (hash3(uv[:, 0].astype(int), uv[:, 1].astype(int), 0, seed) > 0.45)] = 0
            worn = (value_noise(world, (0.25, 0.25, 0.25), 73) > 0.83) & (world[:, 1] < 110)
            alpha[worn & ~speck] = 0
    elif mat == "sand_ball":
        swirl = np.sin((world[:, 0] + world[:, 2]) * 0.45 + world[:, 1] * 0.8) * 0.9
        tone = 2.2 + swirl + (value_noise(world, (0.6, 0.6, 0.6), 79) - 0.5) * 2.8
        color = pick(SAND, np.round(tone))
        if tag == "ball":
            alpha[(value_noise(world, (0.45, 0.45, 0.45), 81) > 0.74) & edge] = 0
    return color, alpha, glow


def rune_glyph(index, uv, w, h):
    glyphs = (("..#..", ".###.", "#.#.#", "..#..", "..#.."), ("#...#", ".#.#.", "..#..", ".#.#.", "#...#"),
              ("#####", "..#..", ".#.#.", "..#..", "#####"), ("..#..", ".#.#.", "#.#.#", ".#.#.", "..#.."))
    rows = glyphs[index]
    x = np.clip((uv[:, 0] * 5 / w).astype(int), 0, 4)
    y = np.clip((uv[:, 1] * 5 / h).astype(int), 0, 4)
    return np.array([rows[b][a] == "#" for a, b in zip(x, y)], dtype=bool)


def corrupt(cube, world, color, glow, alpha, phase):
    """The cracks of a phase on one face's pixels: white and glowing, with charred stone around them."""
    if cube["mat"] not in ("stone", "scorch", "helm", "char_stone", "cloth_red", "canyon", "socket"):
        return
    d = crack_distance(world, phase)
    halo = (d < 3.4) & (value_noise(world, (0.45, 0.45, 0.45), 83) > 0.3)
    color[halo] = color[halo] * 0.3 + CHAR[1] * 0.55
    line = d < 1.05
    color[line] = WHITE
    glow[line] = True


# --- atlas and files -------------------------------------------------------------------------------------------------

def collect_faces(model):
    nodes = model.nodes()
    faces = []
    for bone in model.bones:
        for index, cube in enumerate(bone["cubes"]):
            node = Node(bone["name"], cube["origin"], cube["rot"], nodes[bone["name"]])
            for face in FACES:
                corner, uax, vax, nrm = face_frame(face, cube["from"], cube["to"])
                w, h = np.linalg.norm(uax), np.linalg.norm(vax)
                faces.append({"bone": bone["name"], "cube": cube, "index": index, "face": face, "node": node,
                              "corner": np.array(corner, float), "u": np.array(uax, float), "v": np.array(vax, float),
                              "normal": np.array(nrm, float), "w": w, "h": h,
                              "sw": max(1, int(math.ceil(w - 1e-6))), "sh": max(1, int(math.ceil(h - 1e-6)))})
    return faces


def pack(faces):
    order = sorted(range(len(faces)), key=lambda i: (-faces[i]["sh"], -faces[i]["sw"]))
    shelves = []  # [y, height, used width]
    y = 0
    for i in order:
        f = faces[i]
        for shelf in shelves:
            if shelf[1] >= f["sh"] and shelf[2] + f["sw"] <= ATLAS_W:
                break
        else:
            shelf = [y, f["sh"], 0]
            shelves.append(shelf)
            y += f["sh"]
        f["sx"], f["sy"] = shelf[2], shelf[0]
        shelf[2] += f["sw"]
    return int(math.ceil(y / 16.0) * 16)


def paint_atlas(faces, atlas_h, phase):
    base = np.zeros((atlas_h, ATLAS_W, 4), dtype=np.uint8)
    glowmap = np.zeros_like(base)
    for number, fc in enumerate(faces):
        sw, sh = fc["sw"], fc["sh"]
        jj, ii = np.meshgrid(np.arange(sh), np.arange(sw), indexing="ij")
        uu = ((ii + 0.5) / sw).reshape(-1, 1)
        vv = ((jj + 0.5) / sh).reshape(-1, 1)
        world = fc["node"].to_world(fc["corner"] + uu * fc["u"] + vv * fc["v"])
        normal = np.repeat(fc["node"].dir_to_world(fc["normal"][None, :]), len(world), axis=0)
        uv = np.stack([ii.reshape(-1), jj.reshape(-1)], axis=1).astype(np.float64)
        cube = fc["cube"]
        color, alpha, glow = paint(cube, fc["face"], world, normal, uv, (sw, sh), number)
        if phase > 0:
            corrupt(cube, world, color, glow, alpha, phase)
        if phase == 3 and cube["mat"] == "eye_dew":
            color[:] = WHITE
        if phase == 0:
            color, glow = statue(cube, world, normal, color, glow)
        ys, xs = jj.reshape(-1) + fc["sy"], ii.reshape(-1) + fc["sx"]
        base[ys, xs, :3] = np.clip(color, 0, 255).astype(np.uint8)
        base[ys, xs, 3] = alpha
        lit = glow & (alpha > 0)
        glowmap[ys[lit], xs[lit], :3] = base[ys[lit], xs[lit], :3]
        glowmap[ys[lit], xs[lit], 3] = 255
    return base, glowmap


def statue(cube, world, normal, color, glow):
    """Asleep: everything dulled to old stone, a crust of sand on what faces up and drifts at the feet. Only the runes a
    sealstone has lit still glow."""
    if cube["mat"] == "rune_lit":
        return color, glow
    grey = color @ np.array([0.3, 0.55, 0.15])
    color = color * 0.3 + grey[:, None] * np.array([0.82, 0.70, 0.52]) * 0.7
    drift = fbm(world, (0.14, 0.14, 0.14), 91)
    crust = (normal[:, 1] > 0.5) | (drift + np.clip((40 - world[:, 1]) / 70.0, 0, 0.4)
                                    + np.clip(normal[:, 1], -0.5, 0.5) * 0.15 > 0.62)
    grain = pick(SAND, np.round(1.3 + (value_noise(world, (0.7, 0.7, 0.7), 93) - 0.5) * 3.4))
    color[crust] = grain[crust] * 0.92
    return color, np.zeros_like(glow)


def rounded(values):
    return [round(float(v), 4) + 0.0 for v in values]


def uv_of(fc):
    return [fc["sx"], fc["sy"], fc["sx"] + fc["w"], fc["sy"] + fc["h"]]


def write_geo(model, faces, atlas_h):
    by_cube = {}
    for fc in faces:
        by_cube.setdefault((fc["bone"], fc["index"]), {})[fc["face"]] = uv_of(fc)
    bones = []
    for bone in model.bones:
        o = bone["pivot"]
        out = {"name": bone["name"]}
        if bone["parent"]:
            out["parent"] = bone["parent"]
        out["pivot"] = rounded([-o[0], o[1], o[2]])
        r = bone["rot"]
        if any(abs(v) > 1e-6 for v in r):
            out["rotation"] = rounded([-r[0], -r[1], r[2]])
        cubes = []
        for index, cube in enumerate(bone["cubes"]):
            f, t = cube["from"], cube["to"]
            entry = {"origin": rounded([-t[0], f[1], f[2]]), "size": rounded([t[i] - f[i] for i in range(3)])}
            r = cube["rot"]
            if any(abs(v) > 1e-6 for v in r):
                eo = cube["origin"]
                entry["pivot"] = rounded([-eo[0], eo[1], eo[2]])
                entry["rotation"] = rounded([-r[0], -r[1], r[2]])
            uv = {}
            for face in FACES:
                u0, v0, u1, v1 = by_cube[(bone["name"], index)][face]
                if face in ("up", "down"):
                    uv[face] = {"uv": rounded([u1, v1]), "uv_size": rounded([u0 - u1, v0 - v1])}
                else:
                    uv[face] = {"uv": rounded([u0, v0]), "uv_size": rounded([u1 - u0, v1 - v0])}
            entry["uv"] = uv
            cubes.append(entry)
        if cubes:
            out["cubes"] = cubes
        bones.append(out)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.sun_warden", "texture_width": ATLAS_W, "texture_height": atlas_h,
                        "visible_bounds_width": 16, "visible_bounds_height": 16, "visible_bounds_offset": [0, 7, 0]},
        "bones": bones}]}
    os.makedirs(os.path.dirname(OUT_GEO), exist_ok=True)
    with open(OUT_GEO, "w", encoding="utf-8", newline="\n") as f:
        json.dump(geo, f, separators=(",", ":"))
        f.write("\n")


def write_bbmodel(model, faces, atlas_h, texture):
    def uid(*parts):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, "sun_warden/" + "/".join(map(str, parts))))

    elements, groups, nodes = [], {}, {}
    by_cube = {}
    for fc in faces:
        by_cube.setdefault((fc["bone"], fc["index"]), {})[fc["face"]] = uv_of(fc)
    outliner = []
    for bone in model.bones:
        node = {"name": bone["name"], "uuid": uid(bone["name"]), "origin": rounded(bone["pivot"]),
                "rotation": rounded(bone["rot"]), "isOpen": False, "children": []}
        nodes[bone["name"]] = node
        (nodes[bone["parent"]]["children"] if bone["parent"] else outliner).append(node)
        for index, cube in enumerate(bone["cubes"]):
            element = {"name": cube["tag"] or cube["mat"], "uuid": uid(bone["name"], index), "type": "cube",
                       "from": rounded(cube["from"]), "to": rounded(cube["to"]), "origin": rounded(cube["origin"]),
                       "rotation": rounded(cube["rot"]),
                       "faces": {face: {"uv": rounded(by_cube[(bone["name"], index)][face]), "texture": 0}
                                 for face in FACES}}
            elements.append(element)
            node["children"].append(element["uuid"])
    buffer = io.BytesIO()
    Image.fromarray(texture, "RGBA").save(buffer, "PNG", optimize=True)
    data = "data:image/png;base64," + base64.b64encode(buffer.getvalue()).decode("ascii")
    out = {"meta": {"format_version": "4.5", "model_format": "bedrock", "box_uv": False}, "name": "sun_warden",
           "model_identifier": "sun_warden", "resolution": {"width": ATLAS_W, "height": atlas_h}, "elements": elements,
           "outliner": outliner,
           "textures": [{"name": "sun_warden.png", "uuid": uid("texture"), "width": ATLAS_W, "height": atlas_h,
                         "uv_width": ATLAS_W, "uv_height": atlas_h, "source": data}]}
    os.makedirs(os.path.dirname(OUT_BB), exist_ok=True)
    with open(OUT_BB, "w", encoding="utf-8", newline="\n") as f:
        json.dump(out, f, separators=(",", ":"))
        f.write("\n")


# --- preview ---------------------------------------------------------------------------------------------------------

def render(model, faces, texture, glowmap, yaw, pitch=0.0, posed=None, hidden=("rune_lit",), scale=3.0):
    """A small orthographic z-buffer render of the model, front at yaw 0."""
    width, height = int(180 * scale), int(224 * scale)
    image = np.zeros((height, width, 3)) + np.array([28.0, 26.0, 32.0])
    depth = np.full((height, width), 1e9)
    nodes = model.nodes(posed)
    view = rotation((pitch, 0, 0)) @ rotation((0, yaw, 0))
    for fc in faces:
        if fc["bone"].startswith(hidden):
            continue
        cube = fc["cube"]
        node = Node(fc["bone"], cube["origin"], cube["rot"], nodes[fc["bone"]])
        corners = np.array([fc["corner"], fc["corner"] + fc["u"], fc["corner"] + fc["v"]])
        p = node.to_world(corners) @ view.T
        origin, du, dv = p[0], p[1] - p[0], p[2] - p[0]
        steps_u = int(np.linalg.norm(du) * scale * 1.6) + 2
        steps_v = int(np.linalg.norm(dv) * scale * 1.6) + 2
        uu, vv = np.meshgrid((np.arange(steps_u) + 0.5) / steps_u, (np.arange(steps_v) + 0.5) / steps_v)
        uu, vv = uu.reshape(-1), vv.reshape(-1)
        pts = origin + uu[:, None] * du + vv[:, None] * dv
        # The camera stands at -z and looks toward +z; its right is -x.
        sx = (width / 2 - pts[:, 0] * scale).astype(int)
        sy = (height - 8 - pts[:, 1] * scale).astype(int)
        tu = np.clip((fc["sx"] + uu * fc["sw"]).astype(int), 0, texture.shape[1] - 1)
        tv = np.clip((fc["sy"] + vv * fc["sh"]).astype(int), 0, texture.shape[0] - 1)
        texel = texture[tv, tu]
        keep = (texel[:, 3] > 0) & (sx >= 0) & (sx < width) & (sy >= 0) & (sy < height)
        normal = node.dir_to_world(fc["normal"][None, :])[0] @ view.T
        light = 0.62 + 0.26 * max(0.0, -normal[2]) + 0.18 * max(0.0, normal[1])
        colour = texel[:, :3] * light
        emissive = glowmap[tv, tu, 3] > 0
        colour[emissive] = texel[emissive, :3]
        z = pts[:, 2]
        order = np.argsort(-z[keep])
        xs, ys, zs, cs = sx[keep][order], sy[keep][order], z[keep][order], colour[keep][order]
        closer = zs < depth[ys, xs]
        depth[ys[closer], xs[closer]] = zs[closer]
        image[ys[closer], xs[closer]] = cs[closer]
    return Image.fromarray(np.clip(image, 0, 255).astype(np.uint8))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview")
    args = parser.parse_args()
    model = build()
    faces = collect_faces(model)
    atlas_h = pack(faces)
    os.makedirs(OUT_TEX, exist_ok=True)
    textures = {}
    for phase, suffix in ((1, ""), (2, "_p2"), (3, "_p3"), (0, "_statue")):
        base, glow = paint_atlas(faces, atlas_h, phase)
        textures[phase] = (base, glow)
        Image.fromarray(base, "RGBA").save(os.path.join(OUT_TEX, f"sun_warden{suffix}.png"), optimize=True)
        Image.fromarray(glow, "RGBA").save(os.path.join(OUT_TEX, f"sun_warden{suffix}_glowmask.png"), optimize=True)
    write_geo(model, faces, atlas_h)
    write_bbmodel(model, faces, atlas_h, textures[1][0])
    cubes = sum(len(b["cubes"]) for b in model.bones)
    print(f"atlas {ATLAS_W}x{atlas_h}, {len(model.bones)} bones, {cubes} cubes")
    if args.preview:
        os.makedirs(args.preview, exist_ok=True)
        views = [render(model, faces, *textures[1], yaw=0), render(model, faces, *textures[1], yaw=35),
                 render(model, faces, *textures[1], yaw=90), render(model, faces, *textures[0], yaw=0),
                 render(model, faces, *textures[3], yaw=0)]
        sheet = Image.new("RGB", (sum(v.width for v in views), views[0].height))
        x = 0
        for v in views:
            sheet.paste(v, (x, 0))
            x += v.width
        sheet.save(os.path.join(args.preview, "model.png"))
        print(os.path.join(args.preview, "model.png"))


if __name__ == "__main__":
    sys.exit(main())
