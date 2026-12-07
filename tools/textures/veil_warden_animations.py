"""The Veil Warden's animations (GeckoLib / Bedrock animation format 1.8.0).

    python tools/textures/veil_warden_animations.py        (from the repository root)

Writes src/main/resources/assets/corruptedadventure/animations/entity/the_veil_warden.animation.json. Names and lengths
match entity/warden/veil/VeilAnimations and the default timings of the config: the sweep strikes at 1.2 s, the staff
thrust at 1.0 s, the lantern flash goes off at 1.5 s, the strike out of the mist lands at 1.2 s, awakening lasts 4.0 s
and the phase change 3.0 s.

Bedrock conventions: x and y rotations are negated on load, so a negative x swings a hanging limb forward and up, and
tips a head back; z is not negated: a positive z raises the right arm (+x) sideways, a negative z the left one.
Keyframes are linear. Check with tools/textures/veil_warden_preview.py <out> <animation> <seconds>.
"""
import json
import math
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "src/main/resources/assets/corruptedadventure/animations/entity/the_veil_warden.animation.json")

SLIPS = ["slip_front_right", "slip_front_left", "slip_side_right", "slip_side_left", "slip_back_right",
         "slip_back_left", "slip_back_mid_right", "slip_back_mid_left"]


def keys(*pairs):
    return {str(round(float(t), 3)): [round(float(c), 3) for c in v] for t, v in pairs}


def ch(rotation=None, position=None, scale=None):
    out = {}
    if rotation:
        out["rotation"] = keys(*rotation)
    if position:
        out["position"] = keys(*position)
    if scale:
        out["scale"] = keys(*scale)
    return out


def wave(length, steps, fn):
    return [(length * i / steps, fn(i / steps)) for i in range(steps + 1)]


def outward(name):
    """The direction (x, z) a strip lifts away from the body: -1/1 per axis."""
    side = -1 if "left" in name else 1
    front = -1 if "front" in name else (1 if "back" in name else 0)
    return side, front


def mantle(length, amount, lift=0.0, waves=1):
    """The strips ripple: each segment lags behind the one above; lift pushes them all outwards."""
    out = {}
    for index, name in enumerate(SLIPS):
        side, front = outward(name)
        for depth, part in enumerate("abc"):
            size = amount * (0.5 + 0.5 * depth)

            def at(t, index=index, depth=depth, size=size, side=side, front=front):
                a = 2 * math.pi * (t * waves + index * 0.13 - depth * 0.18)
                flare = lift * (0.45 + 0.3 * depth)
                return (-front * flare + size * math.sin(a), 0, side * flare + size * 0.5 * math.cos(a))

            out[f"{name}_{part}"] = ch(rotation=wave(length, 8, at))
    return out


def mantle_burst(times_lifts):
    """The strips fly open and settle along the given (time, degrees) keys."""
    out = {}
    for name in SLIPS:
        side, front = outward(name)
        for depth, part in enumerate("abc"):
            scale = 0.45 + 0.3 * depth
            out[f"{name}_{part}"] = ch(rotation=[(t, (-front * v * scale, 0, side * v * scale)) for t, v in times_lifts])
    return out


def halo(length, turns):
    spin = [(length * i / 4, (0, 0, 360.0 * turns * i / 4)) for i in range(5)]
    bob = [(0, (0, 0, 0)), (length / 2, (0, 1.5, 0)), (length, (0, 0, 0))]
    return {"halo": ch(rotation=spin), "halo_shards": ch(position=bob)}


def merge(*parts):
    out = {}
    for part in parts:
        for bone, channels in part.items():
            out.setdefault(bone, {}).update(channels)
    return out


def anim(length, bones, loop=False, hold=False):
    out = {"animation_length": length, "bones": bones}
    if loop:
        out["loop"] = True
    elif hold:
        out["loop"] = "hold_on_last_frame"
    return out


def statue():
    """Asleep as a statue: head bowed, nothing moves."""
    return anim(1.0, {"head": ch(rotation=[(0, (14, 0, 0))]), "lantern": ch(rotation=[(0, (0, 0, 0))])}, loop=True)


def idle():
    length = 6.0
    return anim(length, merge(mantle(length, 3.0), halo(length, 0.25), {
        "torso": ch(position=[(0, (0, 0, 0)), (3.0, (0, 1.0, 0)), (6.0, (0, 0, 0))]),
        "head": ch(rotation=[(0, (4, 0, 0)), (3.0, (1, 3, 0)), (6.0, (4, 0, 0))]),
        "lantern": ch(rotation=[(0, (0, 0, 4)), (1.5, (3, 0, 0)), (3.0, (0, 0, -4)), (4.5, (-3, 0, 0)), (6.0, (0, 0, 4))]),
    }), loop=True)


def walk():
    length = 2.4
    return anim(length, merge(mantle(length, 6.0, lift=7.0), halo(length, 0.1), {
        "leg_right": ch(rotation=[(0, (-18, 0, 0)), (1.2, (18, 0, 0)), (2.4, (-18, 0, 0))]),
        "leg_left": ch(rotation=[(0, (18, 0, 0)), (1.2, (-18, 0, 0)), (2.4, (18, 0, 0))]),
        "body": ch(position=[(0, (0, 0, 0)), (0.6, (0, 1.8, 0)), (1.2, (0, 0, 0)), (1.8, (0, 1.8, 0)), (2.4, (0, 0, 0))]),
        "torso": ch(rotation=[(0, (6, 3, 0)), (1.2, (6, -3, 0)), (2.4, (6, 3, 0))]),
        "lantern": ch(rotation=[(0, (10, 0, 0)), (1.2, (-10, 0, 0)), (2.4, (10, 0, 0))]),
        "arm_left": ch(rotation=[(0, (6, 0, 0)), (1.2, (-6, 0, 0)), (2.4, (6, 0, 0))]),
    }), loop=True)


def sweep():
    """The wide sword sweep: drawn far back to its left (long, readable), then through the whole front at 1.2 s."""
    return anim(2.2, merge(mantle_burst([(0, 0), (0.9, 6), (1.35, 26), (2.2, 0)]), {
        "torso": ch(rotation=[(0, (0, 0, 0)), (0.5, (0, -35, 0)), (1.05, (0, -58, 0)), (1.2, (6, -20, 0)),
                              (1.4, (8, 52, 0)), (1.65, (8, 58, 0)), (2.2, (0, 0, 0))]),
        "arm_left": ch(rotation=[(0, (0, 0, 0)), (0.5, (-10, 0, -60)), (1.05, (6, 0, -88)), (1.2, (-72, 0, -50)),
                                 (1.4, (-84, 0, 12)), (1.65, (-72, 0, 20)), (2.2, (0, 0, 0))]),
        "forearm_left": ch(rotation=[(0, (0, 0, 0)), (1.05, (16, 0, 0)), (1.4, (18, 0, 0)), (2.2, (0, 0, 0))]),
        "sword": ch(rotation=[(0, (0, 0, 0)), (1.05, (0, 0, -8)), (1.2, (-6, 0, -10)), (1.4, (-8, 0, 6)),
                              (2.2, (0, 0, 0))]),
        "arm_right": ch(rotation=[(0, (0, 0, 0)), (1.05, (10, 0, 10)), (1.4, (-6, 0, 16)), (2.2, (0, 0, 0))]),
        "body": ch(position=[(0, (0, 0, 0)), (1.05, (0, -3, 0)), (1.4, (0, -5, 0)), (2.2, (0, 0, 0))]),
    }))


def thrust():
    """The staff thrust: pulled back and level, held, then driven forward at 1.0 s."""
    return anim(1.8, merge(mantle_burst([(0, 0), (1.15, 14), (1.8, 0)]), {
        "torso": ch(rotation=[(0, (0, 0, 0)), (0.8, (-8, 30, 0)), (1.0, (16, -18, 0)), (1.35, (16, -18, 0)), (1.8, (0, 0, 0))]),
        "arm_right": ch(rotation=[(0, (0, 0, 0)), (0.8, (28, 0, 8)), (1.0, (-82, 0, -8)), (1.35, (-82, 0, -8)), (1.8, (0, 0, 0))]),
        "forearm_right": ch(rotation=[(0, (0, 0, 0)), (0.8, (-40, 0, 0)), (1.0, (18, 0, 0)), (1.35, (18, 0, 0)), (1.8, (0, 0, 0))]),
        "staff": ch(rotation=[(0, (0, 0, 0)), (0.8, (78, 0, 0)), (1.0, (140, 0, 0)), (1.35, (140, 0, 0)), (1.8, (0, 0, 0))]),
        "lantern": ch(rotation=[(0, (0, 0, 0)), (0.8, (-70, 0, 0)), (1.0, (-140, 0, 0)), (1.35, (-140, 0, 0)), (1.8, (0, 0, 0))]),
    }))


def flash():
    """The lantern flash: the lantern is lifted high and swells (1.5 s), then bursts."""
    return anim(2.4, merge(mantle_burst([(0, 0), (1.4, 4), (1.6, 34), (2.4, 0)]), {
        "arm_right": ch(rotation=[(0, (0, 0, 0)), (0.7, (-105, 0, 14)), (1.5, (-125, 0, 18)), (1.65, (-132, 0, 22)),
                                  (2.0, (-100, 0, 14)), (2.4, (0, 0, 0))]),
        "staff": ch(rotation=[(0, (0, 0, 0)), (0.7, (100, 0, -12)), (1.5, (120, 0, -16)), (2.0, (100, 0, -12)), (2.4, (0, 0, 0))]),
        "lantern": ch(rotation=[(0, (0, 0, 0)), (0.7, (-95, 0, 0)), (1.5, (-115, 0, 0)), (2.0, (-95, 0, 0)), (2.4, (0, 0, 0))],
                      scale=[(0, (1, 1, 1)), (0.9, (1.15, 1.15, 1.15)), (1.45, (1.5, 1.5, 1.5)), (1.6, (1.85, 1.85, 1.85)),
                             (2.0, (1.1, 1.1, 1.1)), (2.4, (1, 1, 1))]),
        "head": ch(rotation=[(0, (0, 0, 0)), (1.2, (-14, 0, 0)), (1.6, (12, 0, 0)), (2.4, (0, 0, 0))]),
    }))


def dissolve():
    """Into the mist: it folds in on itself while the renderer fades it."""
    return anim(1.0, merge(mantle_burst([(0, 0), (1.0, 38)]), {
        "body": ch(position=[(0, (0, 0, 0)), (1.0, (0, -10, 0))]),
        "torso": ch(rotation=[(0, (0, 0, 0)), (1.0, (18, 0, 0))]),
        "head": ch(rotation=[(0, (0, 0, 0)), (1.0, (24, 0, 0))]),
    }), hold=True)


def strike():
    """Out of the mist: it rises with the sword already raised, the lantern flares, the blade comes down at 1.2 s."""
    return anim(2.0, merge(mantle_burst([(0, 40), (0.5, 8), (1.2, 4), (1.35, 28), (2.0, 0)]), {
        "arm_left": ch(rotation=[(0, (-100, 0, -10)), (0.5, (-155, 0, -14)), (1.05, (-170, 0, -16)), (1.2, (-62, 0, -4)),
                                 (1.5, (-48, 0, 0)), (2.0, (0, 0, 0))]),
        "sword": ch(rotation=[(0, (0, 0, 0)), (0.5, (-20, 0, 0)), (1.05, (-30, 0, 0)), (1.2, (-6, 0, 0)),
                              (1.5, (-4, 0, 0)), (2.0, (0, 0, 0))]),
        "torso": ch(rotation=[(0, (14, 0, 0)), (1.05, (-14, 0, 0)), (1.2, (28, 0, 0)), (1.5, (24, 0, 0)), (2.0, (0, 0, 0))]),
        "body": ch(position=[(0, (0, -10, 0)), (0.5, (0, 0, 0)), (1.2, (0, -8, 0)), (2.0, (0, 0, 0))]),
        "lantern": ch(scale=[(0, (1, 1, 1)), (0.35, (1.7, 1.7, 1.7)), (1.1, (1.5, 1.5, 1.5)), (1.5, (1, 1, 1))]),
    }))


def slam():
    """Phase 3: the sword two-handed over its head, down at 1.2 s, and it stays bent over it, core low, until 3.4 s."""
    def held(a, b, value):
        return [(a, value), (b, value)]

    down = 55
    return anim(4.0, merge(mantle_burst([(0, 0), (1.1, 6), (1.35, 34), (2.0, 8), (3.4, 8), (4.0, 0)]), {
        "arm_left": ch(rotation=[(0, (0, 0, 0)), (0.6, (-140, 0, -8)), (1.05, (-172, 0, -6))]
                       + held(1.2, 3.4, (-88, 0, 8)) + [(4.0, (0, 0, 0))]),
        "arm_right": ch(rotation=[(0, (0, 0, 0)), (0.6, (-130, 0, -20)), (1.05, (-160, 0, -26))]
                        + held(1.2, 3.4, (-80, 0, -22)) + [(4.0, (0, 0, 0))]),
        "sword": ch(rotation=[(0, (0, 0, 0)), (1.05, (-24, 0, 0))] + held(1.2, 3.4, (10, 0, 0)) + [(4.0, (0, 0, 0))]),
        "torso": ch(rotation=[(0, (0, 0, 0)), (1.05, (-18, 0, 0))] + held(1.2, 3.4, (down, 0, 0)) + [(4.0, (0, 0, 0))]),
        "head": ch(rotation=[(0, (0, 0, 0)), (1.05, (-12, 0, 0))] + held(1.2, 3.4, (-24, 0, 0)) + [(4.0, (0, 0, 0))]),
        "body": ch(position=[(0, (0, 0, 0)), (1.05, (0, 3, 0))] + held(1.25, 3.4, (0, -30, 0)) + [(4.0, (0, 0, 0))]),
        "leg_right": ch(rotation=[(0, (0, 0, 0))] + held(1.25, 3.4, (-70, 0, 0)) + [(4.0, (0, 0, 0))],
                        position=[(0, (0, 0, 0))] + held(1.25, 3.4, (0, -22, 0)) + [(4.0, (0, 0, 0))]),
        "leg_left": ch(rotation=[(0, (0, 0, 0))] + held(1.25, 3.4, (58, 0, 0)) + [(4.0, (0, 0, 0))],
                       position=[(0, (0, 0, 0))] + held(1.25, 3.4, (0, -28, 0)) + [(4.0, (0, 0, 0))]),
    }))


def phase_shift():
    """The change of phase: it rears back, the veil is torn open, the halo whirls."""
    return anim(3.0, merge(mantle_burst([(0, 0), (0.8, 10), (1.2, 55), (1.6, 40), (2.0, 52), (3.0, 0)]), {
        "torso": ch(rotation=[(0, (0, 0, 0)), (0.8, (16, 0, 0)), (1.2, (-24, 0, 0)), (2.2, (-20, 0, 0)), (3.0, (0, 0, 0))]),
        "head": ch(rotation=[(0, (0, 0, 0)), (0.8, (20, 0, 0)), (1.2, (-34, 0, 0)), (2.2, (-28, 0, 0)), (3.0, (0, 0, 0))]),
        "arm_right": ch(rotation=[(0, (0, 0, 0)), (1.2, (-20, 0, 55)), (2.2, (-18, 0, 48)), (3.0, (0, 0, 0))]),
        "arm_left": ch(rotation=[(0, (0, 0, 0)), (1.2, (-20, 0, -55)), (2.2, (-18, 0, -48)), (3.0, (0, 0, 0))]),
        "body": ch(position=[(0, (0, 0, 0)), (0.8, (0, -6, 0)), (1.2, (0, 4, 0)), (3.0, (0, 0, 0))]),
        "halo": ch(rotation=[(0, (0, 0, 0)), (3.0, (0, 0, 720))], scale=[(0, (1, 1, 1)), (1.2, (1.35, 1.35, 1.35)), (3.0, (1, 1, 1))]),
    }))


def awaken():
    """Waking: the head lifts out of the bow, the veil blows open, the lantern is raised."""
    return anim(4.0, merge(mantle_burst([(0, 0), (1.6, 0), (2.4, 48), (3.0, 20), (4.0, 0)]), {
        "head": ch(rotation=[(0, (14, 0, 0)), (1.2, (14, 0, 0)), (1.35, (6, 6, 0)), (1.5, (8, -5, 0)), (2.4, (-24, 0, 0)),
                             (3.2, (-18, 0, 0)), (4.0, (4, 0, 0))]),
        "torso": ch(rotation=[(0, (0, 0, 0)), (1.35, (0, 3, 0)), (1.5, (0, -3, 0)), (1.65, (0, 2, 0)), (2.4, (-12, 0, 0)),
                              (4.0, (0, 0, 0))]),
        "arm_right": ch(rotation=[(0, (0, 0, 0)), (2.0, (0, 0, 0)), (2.8, (-55, 0, 20)), (3.4, (-50, 0, 16)), (4.0, (0, 0, 0))]),
        "staff": ch(rotation=[(0, (0, 0, 0)), (2.0, (0, 0, 0)), (2.8, (52, 0, -14)), (3.4, (46, 0, -12)), (4.0, (0, 0, 0))]),
        "lantern": ch(rotation=[(0, (0, 0, 0)), (2.8, (-6, 0, 12)), (3.4, (4, 0, -8)), (4.0, (0, 0, 0))]),
        "halo": ch(rotation=[(0, (0, 0, 0)), (2.0, (0, 0, 0)), (4.0, (0, 0, 180))]),
        "halo_shards": ch(position=[(0, (0, -8, 0)), (2.0, (0, -8, 0)), (3.0, (0, 2, 0)), (4.0, (0, 0, 0))]),
    }))


def slump():
    """Beaten: down on one knee over the sword, and still."""
    return anim(3.0, merge(mantle_burst([(0, 0), (0.5, 30), (1.6, 6), (3.0, 3)]), {
        "body": ch(position=[(0, (0, 0, 0)), (0.6, (0, -4, 0)), (1.6, (0, -24, 0)), (3.0, (0, -24, 0))]),
        "leg_right": ch(rotation=[(0, (0, 0, 0)), (1.6, (-72, 0, 0))], position=[(0, (0, 0, 0)), (1.6, (0, -18, 0))]),
        "leg_left": ch(rotation=[(0, (0, 0, 0)), (1.6, (62, 0, 0))], position=[(0, (0, 0, 0)), (1.6, (0, -22, 0))]),
        "torso": ch(rotation=[(0, (0, 0, 0)), (0.6, (-18, 0, 0)), (1.6, (22, 0, 0)), (3.0, (26, 0, 0))]),
        "head": ch(rotation=[(0, (0, 0, 0)), (0.6, (-30, 0, 0)), (1.6, (26, 0, 0)), (3.0, (34, 0, 0))]),
        "arm_left": ch(rotation=[(0, (0, 0, 0)), (1.6, (-42, 0, 6)), (3.0, (-44, 0, 6))]),
        "sword": ch(rotation=[(0, (0, 0, 0)), (1.6, (20, 0, 0))]),
        "arm_right": ch(rotation=[(0, (0, 0, 0)), (1.6, (14, 0, 30)), (3.0, (16, 0, 34))]),
        "halo": ch(position=[(0, (0, 0, 0)), (1.0, (0, 0, 0)), (3.0, (0, -26, 6))]),
    }), hold=True)


def main():
    animations = {"statue": statue(), "idle": idle(), "walk": walk(), "sweep": sweep(), "thrust": thrust(),
                  "flash": flash(), "dissolve": dissolve(), "strike": strike(), "phase_shift": phase_shift(),
                  "awaken": awaken(), "slump": slump(), "slam": slam()}
    out = {"format_version": "1.8.0",
           "animations": {f"animation.the_veil_warden.{name}": value for name, value in animations.items()}}
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(out, f, indent="\t")
        f.write("\n")
    print(f"{len(animations)} animations")


if __name__ == "__main__":
    main()
