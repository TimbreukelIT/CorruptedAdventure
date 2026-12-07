"""The Ashsworn's animations (GeckoLib / Bedrock animation format 1.8.0).

    python tools/textures/ashsworn_animations.py [--preview DIR]      (from the repository root)

Writes src/main/resources/assets/corruptedadventure/animations/entity/ashsworn.animation.json. Names and lengths match
entity/warden/ashsworn/AshswornAnimations and the server's timings (AshswornTimings): the sweep cuts from 1.3 s (tick
26), the slam lands at 1.5 s (tick 30), the grab pulls at 1.2 s (tick 24), the plant stabs the floor at 1.5 s (tick 30).

Bedrock signs: a positive x rotation tips the top of a bone forward and swings a hanging part backward; a positive y on
his right side (+x in the model) moves it back. In the rest pose the sword stands planted; the blade's angle from
straight down towards the front is minus the sum of the x rotations of arm, forearm, hand and sword.
"""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OUT = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure/animations/entity/ashsworn.animation.json")

STRIPS = range(1, 7)


def keys(*pairs):
    return {str(round(float(t), 3)): [round(float(c), 3) for c in v] for t, v in pairs}


def smooth(*pairs):
    return {str(round(float(t), 3)): {"post": [round(float(c), 3) for c in v], "lerp_mode": "catmullrom"}
            for t, v in pairs}


def rot(*pairs):
    return {"rotation": keys(*pairs)}


def wave(length, steps, fn):
    return {"rotation": smooth(*[(length * i / steps, fn(i / steps)) for i in range(steps + 1)])}


def x(*pairs):
    """Rotation keys about x only."""
    return rot(*[(t, (v, 0, 0)) for t, v in pairs])


def animation(length, bones, loop=False, hold=False):
    out = {"animation_length": length, "bones": bones}
    if loop:
        out["loop"] = True
    elif hold:
        out["loop"] = "hold_on_last_frame"
    return out


def sin(p, phase=0.0):
    return math.sin((p + phase) * 2 * math.pi)


# The pose he stands in once awake: the blade held a little forward of upright, clear of the floor.
CARRY_ARM, CARRY_SWORD = -14, -8


def sleep():
    """The statue: head bowed over the planted sword."""
    return animation(1.0, {
        "head": x((0, 16), (1, 16)),
        "torso": x((0, 4), (1, 4)),
    }, loop=True)


def awaken():
    """The crust bursts: a shudder, the head lifts, the fist closes round the sword and draws it out of the floor."""
    shake = [(t / 10.0, (0, 0, (3 if t % 2 else -3) * max(0.0, 1 - t / 14.0))) for t in range(0, 15)]
    return animation(4.0, {
        "root": {"position": keys((0, (0, 0, 0)), (4, (0, 0, 0)))},
        "waist": rot(*shake, (4.0, (0, 0, 0))),
        "torso": x((0, 4), (1.4, 10), (2.2, -12), (2.8, -12), (4.0, 0)),
        "head": x((0, 16), (1.2, 16), (1.9, -20), (2.8, -20), (4.0, 0)),
        "arm_right": x((0, 0), (2.4, 0), (3.2, -40), (4.0, CARRY_ARM)),
        "sword": x((0, 0), (2.4, 0), (3.2, -26), (4.0, CARRY_SWORD)),
        "arm_left": rot((0, (0, 0, 0)), (1.6, (0, 0, 0)), (2.2, (-20, 0, -28)), (2.8, (-20, 0, -28)), (4.0, (0, 0, 0))),
    }, hold=True)


def idle():
    length = 4.0
    return animation(length, {
        "torso": wave(length, 4, lambda p: (1.6 * sin(p), 0, 0)),
        "head": wave(length, 8, lambda p: (-2 * sin(p, 0.1), 9 * sin(p), 0)),
        "arm_right": wave(length, 4, lambda p: (CARRY_ARM + 2 * sin(p, 0.25), 0, 0)),
        "sword": x((0, CARRY_SWORD), (length, CARRY_SWORD)),
        "arm_left": wave(length, 4, lambda p: (2 * sin(p, 0.4), 0, -3 - 2 * sin(p))),
        "chain": wave(length, 4, lambda p: (3 * sin(p), 0, 2 * sin(p, 0.25))),
        "jug": wave(length, 4, lambda p: (4 * sin(p, 0.2), 0, 0)),
    }, loop=True)


def walk():
    length = 2.4
    bones = {
        "root": {"position": smooth(*[(length * i / 8, (0, 2.5 * abs(sin(i / 8)), 0)) for i in range(9)])},
        "torso": wave(length, 8, lambda p: (6, 5 * sin(p), 1.5 * sin(p))),
        "head": wave(length, 8, lambda p: (-6, -5 * sin(p), 0)),
        "arm_right": wave(length, 8, lambda p: (-26 + 5 * sin(p), 0, 4)),
        "sword": x((0, -16), (length, -16)),
        "arm_left": wave(length, 8, lambda p: (22 * sin(p), 0, -5)),
        "tasset_front": wave(length, 8, lambda p: (-14 * abs(sin(p)), 0, 0)),
        "tasset_back": wave(length, 8, lambda p: (12 * abs(sin(p)), 0, 0)),
        "chain": wave(length, 8, lambda p: (10 * sin(p, 0.15), 0, 5 * sin(p))),
        "jug": wave(length, 8, lambda p: (12 * sin(p, 0.3), 0, 0)),
    }
    for side, offset in (("right", 0.0), ("left", 0.5)):
        bones[f"leg_{side}"] = wave(length, 8, lambda p, o=offset: (26 * sin(p, o), 0, 0))
        bones[f"shin_{side}"] = wave(length, 8, lambda p, o=offset: (22 * max(0.0, -sin(p, o + 0.25)), 0, 0))
    return animation(length, bones, loop=True)


def sweep():
    """The sword drawn far back to his right (1.2 s of warning), then one flat cut across the whole front."""
    return animation(2.4, {
        "torso": rot((0, (0, 0, 0)), (0.9, (6, 62, 0)), (1.2, (6, 68, 0)), (1.6, (12, -62, 0)), (1.9, (10, -66, 0)),
                     (2.4, (0, 0, 0))),
        "head": rot((0, (0, 0, 0)), (0.9, (0, -40, 0)), (1.2, (0, -42, 0)), (1.6, (4, 36, 0)), (2.4, (0, 0, 0))),
        "arm_right": rot((0, (CARRY_ARM, 0, 0)), (0.9, (-30, 18, 24)), (1.2, (-30, 20, 26)), (1.6, (-26, -10, 12)),
                         (2.4, (CARRY_ARM, 0, 0))),
        "forearm_right": x((0, 0), (0.9, 26), (1.2, 26), (1.6, 18), (2.4, 0)),
        "sword": x((0, CARRY_SWORD), (0.9, -88), (1.2, -90), (1.6, -86), (1.9, -80), (2.4, CARRY_SWORD)),
        "arm_left": rot((0, (0, 0, 0)), (1.2, (-42, 0, -24)), (1.6, (20, 0, -10)), (2.4, (0, 0, 0))),
        "leg_right": x((0, 0), (1.2, 16), (1.7, -12), (2.4, 0)),
        "leg_left": x((0, 0), (1.2, -14), (1.7, 14), (2.4, 0)),
    })


def slam():
    """Both fists raise the sword high over the crown (1.4 s), then drive it into the floor; he stays bowed over it."""
    return animation(3.0, {
        "torso": x((0, 0), (1.1, -18), (1.4, -22), (1.55, 30), (2.4, 28), (3.0, 0)),
        "head": x((0, 0), (1.1, -14), (1.4, -16), (1.55, 14), (2.4, 12), (3.0, 0)),
        "arm_right": x((0, CARRY_ARM), (1.1, -122), (1.4, -130), (1.55, -40), (2.4, -38), (3.0, CARRY_ARM)),
        "forearm_right": x((0, 0), (1.1, -20), (1.4, -24), (1.55, 6), (2.4, 6), (3.0, 0)),
        "sword": x((0, CARRY_SWORD), (1.1, -50), (1.4, -58), (1.55, 8), (2.4, 8), (3.0, CARRY_SWORD)),
        "arm_left": rot((0, (0, 0, 0)), (1.1, (-138, 0, 20)), (1.4, (-146, 0, 22)), (1.55, (-62, 0, 24)),
                        (2.4, (-60, 0, 24)), (3.0, (0, 0, 0))),
        "forearm_left": x((0, 0), (1.1, -30), (1.55, -10), (3.0, 0)),
        "waist": {"position": keys((0, (0, 0, 0)), (1.4, (0, 2, 0)), (1.55, (0, -9, 0)), (2.4, (0, -9, 0)),
                                   (3.0, (0, 0, 0)))},
        "leg_right": x((0, 0), (1.4, 0), (1.55, -20), (2.4, -20), (3.0, 0)),
        "shin_right": x((0, 0), (1.4, 0), (1.55, 30), (2.4, 30), (3.0, 0)),
        "leg_left": x((0, 0), (1.4, 0), (1.55, 14), (2.4, 14), (3.0, 0)),
        "shin_left": x((0, 0), (1.4, 0), (1.55, 14), (2.4, 14), (3.0, 0)),
    })


def grab():
    """The ash grip: the open left hand reaches for its prey (1.0 s), then hauls it in."""
    return animation(2.0, {
        "torso": rot((0, (0, 0, 0)), (0.9, (12, 26, 0)), (1.2, (14, 28, 0)), (1.5, (-10, -18, 0)), (2.0, (0, 0, 0))),
        "arm_left": rot((0, (0, 0, 0)), (0.9, (-92, 0, 6)), (1.2, (-94, 0, 6)), (1.5, (-30, 0, -22)), (2.0, (0, 0, 0))),
        "forearm_left": x((0, 0), (0.9, 6), (1.2, 6), (1.5, -78), (2.0, 0)),
        "hand_left": x((0, 0), (0.9, -22), (1.2, -22), (1.5, 24), (2.0, 0)),
        "head": x((0, 0), (0.9, 8), (1.5, -6), (2.0, 0)),
        "arm_right": x((0, CARRY_ARM), (2.0, CARRY_ARM)),
        "sword": x((0, CARRY_SWORD), (2.0, CARRY_SWORD)),
    })


def plant():
    """Phase 2: the sword high, then driven deep into the dais; the floor answers."""
    return animation(3.0, {
        "torso": x((0, 0), (1.2, -16), (1.5, 24), (2.4, 22), (3.0, 0)),
        "head": x((0, 0), (1.2, -22), (1.5, 18), (2.4, 14), (3.0, 0)),
        "arm_right": x((0, CARRY_ARM), (1.2, -126), (1.5, -4), (2.4, -4), (3.0, CARRY_ARM)),
        "forearm_right": x((0, 0), (1.2, -18), (1.5, 34), (2.4, 34), (3.0, 0)),
        "sword": x((0, CARRY_SWORD), (1.2, 140), (1.4, 120), (1.5, -30), (2.4, -30), (3.0, CARRY_SWORD)),
        "arm_left": rot((0, (0, 0, 0)), (1.2, (-110, 0, 18)), (1.5, (-40, 0, 28)), (2.4, (-40, 0, 28)),
                        (3.0, (0, 0, 0))),
        "waist": {"position": keys((0, (0, 0, 0)), (1.2, (0, 3, 0)), (1.5, (0, -16, 0)), (2.4, (0, -16, 0)),
                                   (3.0, (0, 0, 0)))},
        "leg_right": x((0, 0), (1.2, 0), (1.5, -34), (2.4, -34), (3.0, 0)),
        "shin_right": x((0, 0), (1.2, 0), (1.5, 50), (2.4, 50), (3.0, 0)),
        "leg_left": x((0, 0), (1.2, 0), (1.5, 20), (2.4, 20), (3.0, 0)),
        "shin_left": x((0, 0), (1.2, 0), (1.5, 30), (2.4, 30), (3.0, 0)),
    })


def roar():
    """Phase 3: the armour tears open; head back, arms wide, the whole king shudders."""
    shake = [(0.8 + t * 0.1, (-14, 0, (3 if t % 2 else -3))) for t in range(0, 15)]
    return animation(3.0, {
        "torso": rot((0, (0, 0, 0)), *shake, (3.0, (0, 0, 0))),
        "head": x((0, 0), (0.8, -32), (2.2, -32), (3.0, 0)),
        "arm_left": rot((0, (0, 0, 0)), (0.8, (-24, 0, -58)), (2.2, (-24, 0, -58)), (3.0, (0, 0, 0))),
        "arm_right": rot((0, (CARRY_ARM, 0, 0)), (0.8, (-34, 0, 52)), (2.2, (-34, 0, 52)), (3.0, (CARRY_ARM, 0, 0))),
        "sword": x((0, CARRY_SWORD), (3.0, CARRY_SWORD)),
        "forearm_left": x((0, 0), (0.8, -30), (2.2, -30), (3.0, 0)),
    })


def death():
    """He sinks to one knee, plants the sword where it once stood and bows over it."""
    return animation(5.0, {
        "waist": {"position": keys((0, (0, 0, 0)), (1.4, (0, -4, 0)), (2.4, (0, -32, 0)), (5.0, (0, -34, 0)))},
        "torso": rot((0, (0, 0, 0)), (0.5, (-18, 0, 4)), (1.2, (-16, 0, -4)), (2.6, (22, 0, 0)), (5.0, (30, 0, 0))),
        "head": x((0, 0), (0.5, -30), (1.4, -24), (3.0, 24), (5.0, 32)),
        "arm_right": x((0, CARRY_ARM), (1.4, -40), (2.6, 2), (5.0, 4)),
        "forearm_right": x((0, 0), (2.6, 18), (5.0, 20)),
        "sword": x((0, CARRY_SWORD), (1.4, -10), (2.6, -22), (5.0, -24)),
        "arm_left": rot((0, (0, 0, 0)), (0.5, (-20, 0, -40)), (2.6, (-18, 0, -8)), (5.0, (-14, 0, -6))),
        "leg_right": x((0, 0), (1.4, -10), (2.4, -76), (5.0, -78)),
        "shin_right": x((0, 0), (1.4, 18), (2.4, 92), (5.0, 94)),
        "leg_left": x((0, 0), (1.4, 8), (2.4, 12), (5.0, 12)),
        "shin_left": x((0, 0), (1.4, 14), (2.4, 78), (5.0, 80)),
    }, hold=True)


def cloak(length, base, amplitude, speed=1):
    bones = {}
    for i in STRIPS:
        bones[f"cloak_{i}"] = wave(length, 8, lambda p, i=i: (
            base + amplitude * sin(p * speed, i * 0.17), 0, 0.4 * amplitude * sin(p * speed, i * 0.31)))
        bones[f"cloak_{i}_tail"] = wave(length, 8, lambda p, i=i: (
            base * 0.7 + amplitude * 1.5 * sin(p * speed, i * 0.17 - 0.2), 0, 0))
    return animation(length, bones, loop=True)


def cloak_rise():
    """Awakening: the mantle of ash lifts off the floor and billows."""
    bones = {}
    for i in STRIPS:
        t = 1.8 + (i % 3) * 0.15
        bones[f"cloak_{i}"] = x((0, 0), (t, 0), (t + 0.8, 48), (4.0, 6))
        bones[f"cloak_{i}_tail"] = x((0, 0), (t + 0.2, 0), (t + 1.0, 34), (4.0, 5))
    return animation(4.0, bones, hold=True)


def hatch():
    """The seal opens: the two doors slide apart and the heart swells."""
    return animation(0.5, {
        "seal_door_right": {"position": keys((0, (0, 0, 0)), (0.15, (0, 0, -3)), (0.5, (-10, 0, -3)))},
        "seal_door_left": {"position": keys((0, (0, 0, 0)), (0.15, (0, 0, -3)), (0.5, (10, 0, -3)))},
        "seal_heart": {"scale": keys((0, (1, 1, 1)), (0.35, (1.35, 1.35, 1.5)), (0.5, (1.15, 1.15, 1.3)))},
    }, hold=True)


def animations():
    return {f"animation.ashsworn.{name}": anim for name, anim in {
        "sleep": sleep(), "awaken": awaken(), "idle": idle(), "walk": walk(), "sweep": sweep(), "slam": slam(),
        "grab": grab(), "plant": plant(), "roar": roar(), "death": death(),
        "cloak": cloak(4.0, 6, 5), "cloak_wild": cloak(2.0, 18, 10), "cloak_rise": cloak_rise(),
        "hatch_open": hatch(),
    }.items()}


def sample(channel, t):
    points = sorted((float(k), v["post"] if isinstance(v, dict) else v) for k, v in channel.items())
    if t <= points[0][0]:
        return points[0][1]
    for (t0, a), (t1, b) in zip(points, points[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0)
            return [p + (q - p) * f for p, q in zip(a, b)]
    return points[-1][1]


def preview(directory):
    from PIL import Image, ImageDraw
    import ashsworn_model as model_script
    model = model_script.build()
    faces, sheets, atlas_h = model_script.paint_all(model)
    layers = [(sheets[""], False), (sheets["_glowmask"], True)]
    poses = [("sweep", 1.2), ("sweep", 1.45), ("slam", 1.4), ("slam", 1.8), ("grab", 1.0), ("plant", 2.0),
             ("walk", 0.6), ("death", 5.0), ("roar", 1.5), ("idle", 0.0)]
    shots = []
    for name, t in poses:
        bones = animations()[f"animation.ashsworn.{name}"]["bones"]
        pose = {bone: {k: sample(v, t) for k, v in ch.items()} for bone, ch in bones.items()}
        for yaw in (30, 90):
            shot = model_script.render(model, faces, layers, atlas_h, yaw, pose, scale=1.5, size=(260, 240))
            ImageDraw.Draw(shot).text((4, 4), f"{name} {t}", fill=(255, 255, 255))
            shots.append(shot)
    sheet = Image.new("RGB", (shots[0].width * 4, shots[0].height * 5))
    for i, shot in enumerate(shots):
        sheet.paste(shot, ((i % 4) * shot.width, (i // 4) * shot.height))
    os.makedirs(directory, exist_ok=True)
    sheet.save(os.path.join(directory, "poses.png"))


def main():
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump({"format_version": "1.8.0", "animations": animations()}, f, indent="\t")
        f.write("\n")
    print(f"{len(animations())} animations -> {os.path.relpath(OUT, ROOT)}")
    if "--preview" in sys.argv:
        sys.path.insert(0, HERE)
        preview(sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
