"""The Sun Warden's animations (GeckoLib / Bedrock animation format 1.8.0).

    python tools/textures/sun_warden_animations.py [--preview DIR]     (from the repository root)

Writes src/main/resources/assets/corruptedadventure/animations/entity/sun_warden.animation.json. Names, lengths and hit
moments match entity/warden/sun/SunWardenTimings: the sweep lands at 1.2 s, the sand fist leaves the hand at 1.0 s, the
glaive butt strikes at 1.0 s, waking lasts 3.0 s, the phase roar 2.0 s, death 3.0 s.

Arm poses are written as world directions (as if the torso stood straight): this script turns them into the Euler
offsets from the model's rest pose that GeckoLib adds. Controllers: "ambient" (disc, shards, mantle, storm at the feet)
runs beside the body animation, and "guard" holds the lower arms open when the seal heart lies bare, so no other
animation touches arm2_*.
"""
import argparse
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sun_warden_model as swm  # noqa: E402
from hollow_model import rotation  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure/animations/entity/sun_warden.animation.json")

MODEL = swm.build()
REST = swm.ARM_REST
UP = (0.0, 1.0, 0.0)


def wrap(v):
    return (v + 180.0) % 360.0 - 180.0


def offset(bone, target):
    """Bedrock rotation keyframe that turns {bone} from its rest rotation to {target} (Blockbench Euler)."""
    rest = MODEL.by_name[bone]["rot"]
    d = [wrap(target[i] - rest[i]) for i in range(3)]
    return [round(-d[0], 2) + 0.0, round(-d[1], 2) + 0.0, round(d[2], 2) + 0.0]


def arm(name, upper, fore):
    """name: arm or arm2, suffix included (arm_r). -> {bone: rotation offset} for the segment pair."""
    kind, side = name.split("_")
    a, f = f"{kind}_{side}", f"fore{kind}_{side}"
    torso = np.eye(3)
    a_target = swm.euler(swm.aim(torso.T @ np.array(upper, float)))
    a_world = torso @ rotation(a_target)
    f_target = swm.euler(swm.aim(a_world.T @ np.array(fore, float)))
    return {a: offset(a, a_target), f: offset(f, f_target)}


def glaive(upper, fore, shaft=UP, twist=0.0):
    """The left arm with the glaive's shaft pointing along {shaft} (twist turns the blade around the shaft)."""
    out = arm("arm_l", upper, fore)
    a_world = rotation(posed_rot("arm_l", out["arm_l"]))
    f_world = a_world @ rotation(posed_rot("forearm_l", out["forearm_l"]))
    want = swm.aim(shaft, UP) @ rotation((0, twist, 0))
    out["glaive"] = offset("glaive", swm.euler(f_world.T @ want))
    return out


def posed_rot(bone, anim):
    rest = MODEL.by_name[bone]["rot"]
    return [rest[0] - anim[0], rest[1] - anim[1], rest[2] + anim[2]]


GLAIVE_REST = glaive(REST["arm_l"], REST["forearm_l"])
RIGHT_REST = arm("arm_r", REST["arm_r"], REST["forearm_r"])


def keys(pairs, smooth=True):
    out = {}
    for t, v in pairs:
        value = [round(float(c), 3) + 0.0 for c in v]
        out[str(round(float(t), 3))] = {"post": value, "lerp_mode": "catmullrom"} if smooth else value
    return out


def timeline(length, loop, frames, smooth=True, extra=None):
    """frames: [(time, {bone: rotation | {"r": .., "p": .., "s": ..}})]; a bone keeps its channel keys per frame."""
    bones = {}
    for t, pose in frames:
        for bone, value in pose.items():
            channels = value if isinstance(value, dict) else {"r": value}
            for key, v in channels.items():
                bones.setdefault(bone, {}).setdefault({"r": "rotation", "p": "position", "s": "scale"}[key], []).append((t, v))
    out = {bone: {channel: keys(pairs, smooth) for channel, pairs in channels.items()} for bone, channels in bones.items()}
    if extra:
        out.update(extra)
    anim = {"animation_length": round(length, 3), "bones": out}
    if loop is True:
        anim["loop"] = True
    elif loop:
        anim["loop"] = loop
    return anim


def neutral(*bones):
    out = {}
    for bone in bones:
        out[bone] = [0, 0, 0]
    return out


def at_rest():
    return {**GLAIVE_REST, **RIGHT_REST, **neutral("torso", "head"), "body": {"r": [0, 0, 0], "p": [0, 0, 0]}}


def wave(length, steps, fn):
    return keys([(length * i / steps, fn(i / steps)) for i in range(steps + 1)])


def tau(p):
    return math.sin(p * 2 * math.pi)


def ambient():
    length = 24.0
    bones = {"sun_disc": {"rotation": keys([(0, (0, 0, 0)), (length, (0, 0, 360))], False)},
             "sand_swirl": {"rotation": keys([(0, (0, 0, 0)), (length, (0, 360 * 4, 0))], False)},
             "sand_swirl_high": {"rotation": keys([(0, (0, 0, 0)), (length, (0, -360 * 3, 0))], False),
                                 "position": wave(length, 48, lambda p: (0, 3 * tau(p * 6), 0))},
             "sand_orb": {"rotation": keys([(0, (0, 0, 0)), (length, (360 * 3, 360 * 5, 0))], False)}}
    for i in range(3):
        bones[f"shard_{i + 1}"] = {"position": wave(length, 48, lambda p, i=i: (0, 2.4 * tau(p * 6 + i / 3), 0)),
                                   "rotation": wave(length, 48, lambda p, i=i: (0, 25 * tau(p * 3 + i / 4), 8 * tau(p * 6)))}
    for i in range(5):
        bones[f"mantle_{i + 1}"] = {"rotation": wave(length, 48, lambda p, i=i: (4 + 4 * tau(p * 8 + i * 0.23), 0,
                                                                                 1.5 * tau(p * 5 + i * 0.4)))}
        bones[f"mantle_{i + 1}_low"] = {"rotation": wave(length, 48, lambda p, i=i: (7 + 7 * tau(p * 8 + i * 0.23 - 0.2), 0,
                                                                                     0))}
    return {"loop": True, "animation_length": length, "bones": bones}


def idle():
    frames = []
    for i, s in enumerate((0.0, 1.0, 0.0, -1.0, 0.0)):
        frames.append((i * 1.0, {"torso": [1.2 * s, 0, 0], "head": [-1.6 * s, 4 * (s if i < 2 else -s) * 0.5, 0],
                                 "body": {"p": [0, 0.8 * s, 0]}}))
    return timeline(4.0, True, frames)


def walk():
    frames = []
    for i in range(5):
        p = i / 4.0
        s, c = math.sin(p * 2 * math.pi), math.cos(p * 2 * math.pi)
        frames.append((p * 2.4, {"leg_r": [-24 * s, 0, 0], "leg_l": [24 * s, 0, 0],
                                 "shin_r": [18 * max(0.0, c), 0, 0], "shin_l": [18 * max(0.0, -c), 0, 0],
                                 "body": {"p": [0, 2.5 * abs(c) - 1.5, 0], "r": [3, 0, 2.5 * s]},
                                 "torso": [2, 6 * s, 0], "head": [0, -4 * s, 0],
                                 "loin_mid": [-12 * abs(s), 0, 0], "loin_r": [-18 * max(0.0, -s), 0, 0],
                                 "loin_l": [-18 * max(0.0, s), 0, 0]}))
    return timeline(2.4, True, frames)


def wake():
    slump = {**at_rest(), "torso": [0, 0, 0], "head": [22, 0, 0]}
    shudder = {"body": {"r": [0, 0, 2.5], "p": [0, 0, 0]}}
    back = {"body": {"r": [0, 0, -2.5], "p": [0, 0, 0]}}
    flare = {"torso": [-12, 0, 0], "head": [-24, 0, 0], **arm("arm_r", (0.55, 0.75, -0.2), (0.25, 0.96, -0.1)),
             **glaive((-0.75, 0.45, -0.2), (-0.2, 0.9, -0.4), (-0.15, 1.0, 0.0)), "body": {"r": [0, 0, 0], "p": [0, 2, 0]}}
    return timeline(3.0, "hold_on_last_frame", [
        (0.0, slump), (0.3, {**shudder, "head": [24, 0, 0]}), (0.5, back), (0.7, shudder), (0.9, {**back, "head": [18, 0, 0]}),
        (1.2, {**at_rest(), "head": [8, 0, 0]}), (1.9, flare), (2.3, flare), (3.0, at_rest())])


def sweep():
    cocked = {**glaive((-0.9, -0.1, 0.45), (-0.7, -0.15, 0.7), (-0.85, 0.25, 0.45), 90), "torso": [4, 38, 0],
              "head": [0, -28, 0], "body": {"r": [0, 8, 0], "p": [0, -4, 0]},
              **arm("arm_r", (0.7, -0.3, -0.6), (0.1, 0.5, -0.86))}
    through = {**glaive((-0.5, -0.45, -0.75), (0.1, -0.35, -0.93), (-0.15, 0.12, -0.98), 90), "torso": [14, -6, 0],
               "head": [-6, 4, 0], "body": {"r": [0, -2, 0], "p": [0, -8, -4]}}
    done = {**glaive((0.15, -0.5, -0.85), (0.75, -0.2, -0.63), (0.92, 0.15, -0.36), 90), "torso": [10, -42, 0],
            "head": [0, 30, 0], "body": {"r": [0, -10, 0], "p": [0, -6, -3]}}
    return timeline(2.2, False, [(0.0, at_rest()), (0.7, cocked), (1.05, cocked), (1.2, through), (1.4, done),
                                 (1.6, done), (2.2, at_rest())])


def throw():
    drawn = {**arm("arm_r", (0.6, 0.45, 0.66), (0.05, 0.85, 0.52)), "torso": [-10, -26, 0], "head": [0, 20, 0],
             "sand_orb": {"s": [1.5, 1.5, 1.5]}}
    loosed = {**arm("arm_r", (0.35, 0.05, -0.93), (-0.05, -0.2, -0.98)), "torso": [18, 20, 0], "head": [-8, -12, 0],
              "sand_orb": {"s": [0, 0, 0]}}
    return timeline(2.0, False, [(0.0, {**at_rest(), "sand_orb": {"s": [1, 1, 1]}}), (0.7, drawn), (0.88, drawn),
                                 (1.0, loosed), (1.35, loosed), (1.4, {"sand_orb": {"s": [0, 0, 0]}}),
                                 (2.0, {**at_rest(), "sand_orb": {"s": [1, 1, 1]}})])


def spikes():
    raised = {**glaive((-0.55, 0.62, -0.55), (0.1, 0.7, -0.7), UP), "torso": [-12, 0, 0], "head": [-8, 0, 0],
              "body": {"r": [0, 0, 0], "p": [0, 2, 0]}, **arm("arm_r", (0.75, 0.2, -0.62), (0.1, 0.9, -0.4))}
    struck = {**glaive((-0.45, -0.65, -0.62), (0.05, -0.62, -0.78), UP), "torso": [20, 0, 0], "head": [-14, 0, 0],
              "body": {"r": [0, 0, 0], "p": [0, -9, 0]}, **arm("arm_r", (0.8, -0.35, -0.5), (0.2, -0.3, -0.93))}
    return timeline(2.0, False, [(0.0, at_rest()), (0.65, raised), (0.88, raised), (1.0, struck), (1.5, struck),
                                 (2.0, at_rest())])


def storm_call():
    called = {**glaive((-0.8, 0.55, -0.2), (-0.15, 0.98, -0.1), (-0.12, 1.0, 0.0)),
              **arm("arm_r", (0.8, 0.55, -0.2), (0.15, 0.98, -0.1)), "torso": [-10, 0, 0], "head": [-20, 0, 0],
              "body": {"r": [0, 0, 0], "p": [0, 4, 0]}, "sand_orb": {"s": [1.8, 1.8, 1.8]}}
    swell = {**called, "torso": [-14, 0, 0], "sand_orb": {"s": [2.3, 2.3, 2.3]}}
    return timeline(3.0, False, [(0.0, {**at_rest(), "sand_orb": {"s": [1, 1, 1]}}), (0.8, called), (1.5, swell),
                                 (2.2, called), (3.0, {**at_rest(), "sand_orb": {"s": [1, 1, 1]}})])


def kneel(sway=0.0):
    return {"body": {"r": [10, 0, sway], "p": [0, -22, 0]}, "leg_r": [-58, 0, 0], "shin_r": [66, 0, 0],
            "leg_l": [12, 0, 0], "shin_l": [62, 0, 0], "torso": [16, 0, sway], "head": [28, sway * 3, 0],
            **glaive((-0.6, -0.55, -0.58), (0.0, -0.55, -0.83), (0.0, 1.0, -0.25)),
            **arm("arm_r", (0.55, -0.82, -0.15), (0.1, -0.95, -0.3)), "sand_orb": {"s": [0.2, 0.2, 0.2]}}


def stunned():
    return timeline(2.0, True, [(0.0, kneel(-2)), (0.5, kneel(0)), (1.0, kneel(2)), (1.5, kneel(0)), (2.0, kneel(-2))])


def roar():
    open_arms = {**glaive((-0.96, 0.1, -0.25), (-0.6, 0.35, -0.72), (-0.35, 1.0, 0.0)),
                 **arm("arm_r", (0.96, 0.1, -0.25), (0.6, 0.7, -0.38)), "torso": [-16, 0, 0], "head": [-30, 0, 0],
                 "body": {"r": [0, 0, 0], "p": [0, -5, 0]}}
    shake = {"head": [-30, 8, 0], "torso": [-17, 0, 2]}
    unshake = {"head": [-30, -8, 0], "torso": [-17, 0, -2]}
    return timeline(2.0, False, [(0.0, at_rest()), (0.5, open_arms), (0.7, shake), (0.9, unshake), (1.1, shake),
                                 (1.3, unshake), (1.5, open_arms), (2.0, at_rest())])


def death():
    fallen = {**kneel(0), "body": {"r": [34, 0, 8], "p": [0, -38, -6]}, "torso": [30, 0, 6], "head": [44, 18, 12]}
    sunk = {**fallen, "body": {"r": [46, 0, 10], "p": [0, -66, -8]}, "sand_orb": {"s": [0, 0, 0]}}
    return timeline(3.0, "hold_on_last_frame", [(0.0, at_rest()), (0.35, {"torso": [-18, 0, 0], "head": [-34, 0, 0]}),
                                                (1.1, kneel(0)), (2.0, fallen), (3.0, sunk)])


def guard_open():
    """The lower arms fall away from the heart."""
    pose = {**arm("arm2_r", (0.72, -0.66, -0.2), (0.5, -0.45, -0.74)),
            **arm("arm2_l", (-0.72, -0.66, -0.2), (-0.5, -0.45, -0.74)),
            "heart": {"s": [1.25, 1.25, 1.25]}}
    swell = {"heart": {"s": [1.45, 1.45, 1.45]}}
    return timeline(1.2, True, [(0.0, pose), (0.6, {**pose, **swell}), (1.2, pose)])


def animations():
    return {"ambient": ambient(), "statue": {"loop": True, "animation_length": 1.0, "bones": {}}, "idle": idle(),
            "walk": walk(), "wake": wake(), "sweep": sweep(), "throw": throw(), "spikes": spikes(),
            "storm_call": storm_call(), "stunned": stunned(), "roar": roar(), "death": death(),
            "heart_open": guard_open()}


def pose_at(anim, t):
    """For the preview: the bone rotations and positions of an animation at time t (linear between keys)."""
    posed = {}
    for bone, channels in anim["bones"].items():
        values = {}
        for channel, frames in channels.items():
            times = sorted(frames, key=float)
            data = [frames[k]["post"] if isinstance(frames[k], dict) else frames[k] for k in times]
            values[channel] = [float(np.interp(t, [float(k) for k in times], [d[i] for d in data])) for i in range(3)]
        rest = MODEL.by_name[bone]["rot"]
        r = values.get("rotation", [0, 0, 0])
        p = values.get("position", [0, 0, 0])
        posed[bone] = ([rest[0] - r[0], rest[1] - r[1], rest[2] + r[2]], (-p[0], p[1], p[2]))
    return posed


def preview(directory):
    from PIL import Image

    faces = swm.collect_faces(MODEL)
    atlas_h = swm.pack(faces)
    texture, glow = swm.paint_atlas(faces, atlas_h, 1)
    anims = animations()
    shots = [("sweep", 0.9), ("sweep", 1.2), ("sweep", 1.4), ("throw", 0.8), ("throw", 1.0), ("spikes", 0.8),
             ("spikes", 1.0), ("storm_call", 1.5), ("stunned", 0.5), ("roar", 0.6), ("death", 3.0), ("heart_open", 0.0)]
    os.makedirs(directory, exist_ok=True)
    views = [swm.render(MODEL, faces, texture, glow, yaw=30, posed=pose_at(anims[name], t), scale=1.6) for name, t in shots]
    cols = 6
    sheet = Image.new("RGB", (views[0].width * cols, views[0].height * ((len(views) + cols - 1) // cols)))
    for i, v in enumerate(views):
        sheet.paste(v, ((i % cols) * v.width, (i // cols) * v.height))
    path = os.path.join(directory, "animations.png")
    sheet.save(path)
    print(path)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview")
    args = parser.parse_args()
    out = {"format_version": "1.8.0", "animations": animations()}
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(out, f, separators=(",", ":"))
        f.write("\n")
    if args.preview:
        preview(args.preview)


if __name__ == "__main__":
    sys.exit(main())
