"""The Unbound Warden's animations (GeckoLib / Bedrock animation format 1.8.0).

    python tools/textures/unbound_warden_animations.py        (from the repository root)

Writes assets/corruptedadventure/animations/entity/unbound_warden.animation.json. Names and lengths match
entity/warden/unbound/UnboundAnimations and the server's timings ([wardens.unbound] defaults): the sword arc lands at
1.4 s (sweepHitTicks 28), the chain leaves his hand at 1.0 s (chainThrowTicks 20), the mantle's wave goes off at 1.5 s
(mantleWarnTicks 30), the plate leaves at 1.0 s (plateWindupTicks 20), the slam from the pit lands at 1.5 s
(slamHitTicks 30). The wake, the unbinding and the sinking follow the base's phase timings.

Conventions as in hollow_animations.py: a negative x rotation swings a limb forward (toward the face, -z); a positive x
rotation tips the top of a bone forward (and so moves what hangs below its pivot back). The chains hang from the root and
stay anchored; the six loose plates are circled by the client (UnboundWardenModel), not here.
"""
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure/animations/entity/unbound_warden.animation.json")


def keys(pairs):
    return {str(round(float(t), 3)): [round(float(c), 3) for c in v] for t, v in pairs}


def channel(rotation=None, position=None, scale=None):
    out = {}
    if rotation:
        out["rotation"] = keys(rotation)
    if position:
        out["position"] = keys(position)
    if scale:
        out["scale"] = keys(scale)
    return out


ZERO = (0, 0, 0)

# The sleeping statue: down on his right knee, head bowed, the sword in the stone. Per bone (rotation, position).
KNEEL = {
    "hips": (None, (0, -26, 0)),
    "leg_left": ((-84, 0, 0), None),
    "shin_left": ((84, 0, 0), None),
    "leg_right": ((6, 0, 0), None),
    "shin_right": ((84, 0, 0), None),
    "torso": ((8, 0, 0), None),
    "chest": ((5, 0, 0), None),
    "head": ((22, 0, 0), (0, -4, 0)),
    "arm_right": ((-13, 0, 0), None),
    "arm_left": ((-13, 0, 0), None),
    "mantle_1": ((-6, 0, 0), None),
    "mantle_2": ((11, 0, 0), None),
    "mantle_3": ((15, 0, 0), None),
    "chain_1": (None, (0, -26, 0)),
    "chain_2": (None, (0, -26, 0)),
    "chain_3": (None, (0, -26, 0)),
    "chain_4": (None, (0, -26, 0)),
}

# Hanging in the pit in phase 3: bent over the rim, arms on the platform, the helm broken open.
SUNK = {
    "torso": ((12, 0, 0), None),
    "chest": ((10, 0, 0), None),
    "head": ((-14, 0, 0), (0, 4, 0)),
    "helm_left": ((0, -58, 0), (3, 0, -1)),
    "helm_right": ((0, 58, 0), (-3, 0, -1)),
    "chest_plate_left": ((0, 0, 0), (7, 0, -3)),
    "chest_plate_right": ((0, 0, 0), (-7, 0, -3)),
    "arm_right": ((-46, 0, 22), (-9, 0, 0)),
    "arm_left": ((-50, 0, -24), (9, 0, 0)),
}


def posed(pose, length=1.0, loop=True):
    bones = {}
    for bone, (rotation, position) in pose.items():
        bones[bone] = channel(rotation=[(0, rotation)] if rotation else None, position=[(0, position)] if position else None)
    return {"loop": loop, "animation_length": length, "bones": bones}


def dormant():
    return posed(KNEEL)


def wake():
    length = 5.0
    bones = {}
    for bone, (rotation, position) in KNEEL.items():
        kwargs = {}
        if rotation:
            half = tuple(c * 0.55 for c in rotation)
            kwargs["rotation"] = [(0, rotation), (1.6, rotation), (3.0, half), (4.2, ZERO), (length, ZERO)]
        if position:
            half = tuple(c * 0.55 for c in position)
            kwargs["position"] = [(0, position), (1.6, position), (3.0, half), (4.2, ZERO), (length, ZERO)]
        bones[bone] = channel(**kwargs)
    # The chains pull taut before he moves: the shudder goes through the whole body.
    shudder = [(0, ZERO)]
    for k in range(10):
        t = 0.6 + k * 0.1
        shudder.append((t, ((0.8 if k % 2 else -0.8), 0, 0)))
    shudder += [(1.7, ZERO), (length, ZERO)]
    bones["root"] = channel(position=shudder)
    bones["head"] = channel(rotation=[(0, (22, 0, 0)), (2.0, (22, 0, 0)), (2.3, (-6, 0, 0)), (4.2, ZERO), (length, ZERO)],
                            position=[(0, (0, -4, 0)), (2.0, (0, -4, 0)), (2.6, (0, 4, 0)), (4.2, ZERO), (length, ZERO)])
    bones["eyes"] = channel(scale=[(0, (0, 0, 0)), (1.9, (0, 0, 0)), (2.0, (1.4, 1.4, 1)), (2.5, (1, 1, 1)), (length, (1, 1, 1))])
    return {"animation_length": length, "bones": bones}


def idle():
    length = 5.0
    return {"loop": True, "animation_length": length, "bones": {
        "torso": channel(rotation=[(0, ZERO), (2.5, (1.5, 0, 0)), (length, ZERO)]),
        # The helm floats on nothing; the loose plates of the left arm drift each in their own time.
        "head": channel(position=[(0, ZERO), (1.2, (0, 2, 0)), (3.7, (0, -1, 0)), (length, ZERO)],
                        rotation=[(0, ZERO), (2.0, (0, 5, 0)), (4.0, (0, -4, 0)), (length, ZERO)]),
        "arm_plate_1": channel(position=[(0, ZERO), (1.6, (-1.5, 1.5, 0)), (3.4, (0.5, -1, 0)), (length, ZERO)]),
        "arm_plate_2": channel(position=[(0, ZERO), (2.1, (0, -2, -1)), (length, ZERO)]),
        "arm_plate_3": channel(position=[(0, ZERO), (0.9, (0, 1.5, -1.5)), (3.0, (0, -1, 1)), (length, ZERO)]),
        "shoulder_left": channel(position=[(0, ZERO), (2.8, (-1.5, 1, 0)), (length, ZERO)]),
        "crown": channel(position=[(0, ZERO), (2.0, (0, 1.5, 0)), (length, ZERO)]),
        "mantle_1": channel(rotation=[(0, ZERO), (2.5, (3, 0, 0)), (length, ZERO)]),
        "mantle_2": channel(rotation=[(0, ZERO), (1.2, (4, 0, 1)), (3.4, (-1, 0, -1)), (length, ZERO)]),
        "mantle_3": channel(rotation=[(0, ZERO), (1.9, (5, 0, -1.5)), (4.0, (0, 0, 1)), (length, ZERO)]),
        "mantle_flap_left": channel(rotation=[(0, ZERO), (1.7, (0, -5, 2)), (length, ZERO)]),
        "mantle_flap_right": channel(rotation=[(0, ZERO), (3.1, (0, 5, -2)), (length, ZERO)]),
    }}


def sweep():
    # The sword arc: drawn far back over his right shoulder, then through the whole front.
    length = 2.4
    return {"animation_length": length, "bones": {
        "torso": channel(rotation=[(0, ZERO), (0.9, (-6, 46, 0)), (1.2, (-6, 50, 0)), (1.4, (14, -34, 0)), (1.8, (12, -40, 0)),
                                   (length, ZERO)]),
        "head": channel(rotation=[(0, ZERO), (0.9, (0, -30, 0)), (1.4, (0, 18, 0)), (length, ZERO)]),
        "arm_right": channel(rotation=[(0, ZERO), (0.9, (-92, 0, 34)), (1.2, (-100, 0, 38)), (1.4, (-62, 0, -24)),
                                       (1.8, (-44, 0, -34)), (length, ZERO)]),
        "arm_left": channel(rotation=[(0, ZERO), (0.9, (-70, 0, 20)), (1.4, (-54, 0, -26)), (1.8, (-34, 0, -30)), (length, ZERO)]),
        "mantle_2": channel(rotation=[(0, ZERO), (1.4, (14, 0, 6)), (length, ZERO)]),
    }}


def chain_throw():
    length = 2.4
    return {"animation_length": length, "bones": {
        "torso": channel(rotation=[(0, ZERO), (0.8, (-6, -30, 0)), (1.0, (8, 22, 0)), (1.7, (4, 14, 0)), (length, ZERO)]),
        "arm_left": channel(rotation=[(0, ZERO), (0.8, (30, 0, -42)), (1.0, (-86, -14, -6)), (1.6, (-70, -10, -4)), (length, ZERO)],
                            position=[(0, ZERO), (1.0, (0, 0, -6)), (length, ZERO)]),
        "arm_plate_3": channel(position=[(0, ZERO), (1.0, (0, -6, -10)), (1.6, (0, -3, -4)), (length, ZERO)]),
        "arm_right": channel(rotation=[(0, ZERO), (1.0, (10, 0, 10)), (length, ZERO)]),
    }}


def mantle_sweep():
    # Announced for 1.5 s: he gathers the mist (the mantle swells), then throws it out with a full turn of the shoulders.
    length = 3.0
    return {"animation_length": length, "bones": {
        "torso": channel(rotation=[(0, ZERO), (1.2, (-12, -52, 0)), (1.5, (10, 48, 0)), (2.1, (8, 40, 0)), (length, ZERO)]),
        "mantle_1": channel(rotation=[(0, ZERO), (1.2, (-14, 0, 0)), (1.5, (34, 0, 0)), (length, ZERO)],
                            scale=[(0, (1, 1, 1)), (1.2, (1.3, 1.06, 1.2)), (1.6, (1.55, 1, 1.6)), (length, (1, 1, 1))]),
        "mantle_2": channel(rotation=[(0, ZERO), (1.2, (-10, 0, 0)), (1.5, (24, 0, -10)), (length, ZERO)]),
        "mantle_3": channel(rotation=[(0, ZERO), (1.5, (30, 0, -12)), (length, ZERO)]),
        "mantle_flap_left": channel(rotation=[(0, ZERO), (1.2, (0, 24, 10)), (1.5, (0, -60, 24)), (length, ZERO)]),
        "mantle_flap_right": channel(rotation=[(0, ZERO), (1.2, (0, -24, -10)), (1.5, (0, 60, -24)), (length, ZERO)]),
        "arm_right": channel(rotation=[(0, ZERO), (1.2, (14, 0, 18)), (1.5, (-20, 0, 30)), (length, ZERO)]),
        "arm_left": channel(rotation=[(0, ZERO), (1.2, (10, 0, -26)), (1.5, (-34, 0, -52)), (length, ZERO)]),
    }}


def plate_throw():
    length = 2.0
    return {"animation_length": length, "bones": {
        "torso": channel(rotation=[(0, ZERO), (0.8, (-10, -18, 0)), (1.0, (10, 14, 0)), (length, ZERO)]),
        "arm_left": channel(rotation=[(0, ZERO), (0.8, (-150, 0, -30)), (1.05, (-62, 0, -8)), (length, ZERO)]),
        "head": channel(rotation=[(0, ZERO), (0.8, (-12, 0, 0)), (1.0, (8, 0, 0)), (length, ZERO)]),
    }}


def unbind():
    # The chains spring: he arches back and the plates fly off into their circle.
    length = 3.0
    shake = [(0, ZERO)] + [(0.2 + k * 0.1, ((1.4 if k % 2 else -1.4), 0, 0)) for k in range(12)] + [(1.5, ZERO), (length, ZERO)]
    burst = (1.35, 1.35, 1.35)
    return {"animation_length": length, "bones": {
        "root": channel(position=shake),
        "torso": channel(rotation=[(0, ZERO), (1.2, (12, 0, 0)), (1.6, (-22, 0, 0)), (2.4, (-18, 0, 0)), (length, ZERO)]),
        "head": channel(rotation=[(0, ZERO), (1.2, (16, 0, 0)), (1.6, (-34, 0, 0)), (2.4, (-28, 0, 0)), (length, ZERO)],
                        position=[(0, ZERO), (1.6, (0, 10, 0)), (length, ZERO)]),
        "arm_right": channel(rotation=[(0, ZERO), (1.6, (-14, 0, 52)), (2.4, (-12, 0, 46)), (length, ZERO)]),
        "arm_left": channel(rotation=[(0, ZERO), (1.6, (-14, 0, -62)), (2.4, (-12, 0, -52)), (length, ZERO)]),
        "chest_plate_left": channel(position=[(0, ZERO), (1.6, (8, 1, -4)), (length, ZERO)]),
        "chest_plate_right": channel(position=[(0, ZERO), (1.6, (-8, 1, -4)), (length, ZERO)]),
        "orbit": channel(scale=[(0, (0.7, 1, 0.7)), (1.5, (0.7, 1, 0.7)), (1.7, burst), (length, (1, 1, 1))]),
    }}


def sink():
    length = 3.0
    bones = {}
    for bone, (rotation, position) in SUNK.items():
        kwargs = {}
        if rotation:
            kwargs["rotation"] = [(0, ZERO), (1.4, ZERO), (2.4, rotation), (length, rotation)]
        if position:
            kwargs["position"] = [(0, ZERO), (1.4, ZERO), (2.4, position), (length, position)]
        bones[bone] = channel(**kwargs)
    bones["torso"] = channel(rotation=[(0, ZERO), (0.8, (-24, 0, 6)), (1.6, (26, 0, -5)), (2.4, SUNK["torso"][0]),
                                       (length, SUNK["torso"][0])])
    bones["head"] = channel(rotation=[(0, ZERO), (0.8, (-30, 0, 0)), (2.4, SUNK["head"][0]), (length, SUNK["head"][0])],
                            position=[(0, ZERO), (2.4, SUNK["head"][1]), (length, SUNK["head"][1])])
    return {"animation_length": length, "bones": bones}


def idle_sunk():
    length = 4.0
    anim = posed(SUNK, length)
    anim["bones"]["torso"] = channel(rotation=[(0, (12, 0, 0)), (2.0, (15, 0, 2)), (length, (12, 0, 0))])
    anim["bones"]["head"] = channel(rotation=[(0, (-14, 0, 0)), (1.3, (-10, 8, 0)), (2.8, (-17, -7, 0)), (length, (-14, 0, 0))],
                                    position=[(0, (0, 4, 0)), (2.0, (0, 6, 0)), (length, (0, 4, 0))])
    return anim


def slam():
    # From the pit: the sword high over his head, then down on the platform.
    length = 2.8
    anim = posed(SUNK, length, loop=False)
    bones = anim["bones"]
    rest = SUNK["torso"][0]
    bones["torso"] = channel(rotation=[(0, rest), (1.2, (-18, 0, 0)), (1.5, (30, 0, 0)), (2.0, (28, 0, 0)), (length, rest)])
    arm = SUNK["arm_right"][0]
    bones["arm_right"] = channel(rotation=[(0, arm), (1.2, (-172, 0, 4)), (1.5, (-46, 0, 2)), (2.1, (-44, 0, 2)), (length, arm)],
                                 position=[(0, SUNK["arm_right"][1]), (length, SUNK["arm_right"][1])])
    arm = SUNK["arm_left"][0]
    bones["arm_left"] = channel(rotation=[(0, arm), (1.2, (-150, 0, -6)), (1.5, (-50, 0, -4)), (2.1, (-48, 0, -4)), (length, arm)],
                                position=[(0, SUNK["arm_left"][1]), (length, SUNK["arm_left"][1])])
    return anim


def death():
    length = 5.0
    fall = [(0, ZERO), (1.0, ZERO)]
    bones = {
        "torso": channel(rotation=[(0, ZERO), (1.0, (-20, 0, 8)), (3.0, (24, 0, -10)), (length, (40, 0, -14))]),
        "head": channel(position=fall + [(2.0, (0, 12, -4)), (3.4, (6, -60, -34)), (length, (8, -150, -44))],
                        rotation=fall + [(3.4, (80, 20, 30)), (length, (170, 50, 70))]),
        "arm_left": channel(position=fall + [(2.6, (18, -8, 0)), (length, (34, -130, 6))],
                            rotation=fall + [(length, (-60, 0, -90))]),
        "arm_right": channel(position=fall + [(3.0, (-14, -12, -6)), (length, (-30, -140, -10))],
                             rotation=fall + [(length, (-80, 0, 70))]),
        "shoulder_left": channel(position=fall + [(2.0, (16, 6, 0)), (length, (30, -110, 0))]),
        "shoulder_right": channel(position=fall + [(2.4, (-16, 6, 0)), (length, (-30, -110, 0))]),
        "chest_plate_left": channel(position=fall + [(1.8, (10, 0, -10)), (length, (22, -90, -30))]),
        "chest_plate_right": channel(position=fall + [(2.2, (-10, 0, -10)), (length, (-22, -90, -30))]),
        "hips": channel(position=fall + [(3.0, (0, -14, 0)), (length, (0, -90, 0))]),
        "orbit": channel(scale=[(0, (1, 1, 1)), (1.0, (1, 1, 1)), (length, (2.2, 0.2, 2.2))],
                         position=[(0, ZERO), (1.0, ZERO), (length, (0, -90, 0))]),
    }
    return {"loop": "hold_on_last_frame", "animation_length": length, "bones": bones}


ANIMATIONS = {"dormant": dormant, "wake": wake, "idle": idle, "sweep": sweep, "chain_throw": chain_throw,
              "mantle_sweep": mantle_sweep, "plate_throw": plate_throw, "unbind": unbind, "sink": sink,
              "idle_sunk": idle_sunk, "slam": slam, "death": death}


def main():
    data = {"format_version": "1.8.0",
            "animations": {f"animation.unbound_warden.{name}": fn() for name, fn in ANIMATIONS.items()}}
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent="\t")
        f.write("\n")
    print(OUT)
    # The thrown plate tumbles end over end.
    spin = {"loop": True, "animation_length": 0.6,
            "bones": {"plate": channel(rotation=[(0, ZERO), (0.6, (360, 120, 0))])}}
    with open(OUT.replace("unbound_warden", "unbound_plate"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"format_version": "1.8.0", "animations": {"animation.unbound_plate.spin": spin}}, f, indent="\t")
        f.write("\n")


if __name__ == "__main__":
    main()
