"""Preview renders of The Veil Warden (no Blockbench needed): front, quarter and side, optionally in an animation pose.

    python tools/textures/veil_warden_preview.py [out.png] [animation] [seconds] [statue|phase3]

Default output: build/test/shots/w1-report/preview.png. Development tool only; the game does not use it.
"""
import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import lost_keeper_model as k  # noqa: E402
import lost_keeper_preview as p  # noqa: E402
import veil_warden_model as m  # noqa: E402

ANIM = os.path.join(m.ASSETS, "animations/entity/the_veil_warden.animation.json")


def offsets(name, t):
    if not name or name == "-":
        return {}
    with open(ANIM, encoding="utf-8") as f:
        anim = json.load(f)["animations"]["animation.the_veil_warden." + name]
    out = {}
    for bone, ch in anim["bones"].items():
        rot = p.sample(ch["rotation"], t) if "rotation" in ch else np.zeros(3)
        pos = p.sample(ch["position"], t) if "position" in ch else np.zeros(3)
        scale = p.sample(ch["scale"], t) if "scale" in ch else np.ones(3)
        out[bone] = (np.array([-rot[0], -rot[1], rot[2]]), np.array([-pos[0], pos[1], pos[2]]), scale)
    return out


def posed(b, anim, t):
    extra = offsets(anim, t)
    fns = {}

    def make(g):
        if g.name not in fns:
            rot_off, pos_off, scale = extra.get(g.name, (np.zeros(3), np.zeros(3), np.ones(3)))
            rot = k.rotation(np.array(g.rotation) + rot_off)
            origin = np.array(g.origin)
            parent = make(g.parent) if g.parent else (lambda q: q)
            fns[g.name] = lambda q, rot=rot, origin=origin, pos=pos_off, s=scale, parent=parent: parent(
                ((q - origin) * s) @ rot.T + origin + pos)
        return fns[g.name]

    for g in b.groups:
        make(g)
    return fns


def main():
    args = sys.argv[1:]
    out = args[0] if args else os.path.join(m.ROOT, "build/test/shots/w1-report/preview.png")
    anim = args[1] if len(args) > 1 else None
    t = float(args[2]) if len(args) > 2 else 0.0
    mode = args[3] if len(args) > 3 else ""
    b = m.build()
    faces = m.faces_of(b, k.nodes_of(b))
    k.ATLAS_W = m.ATLAS_W
    atlas_h = k.pack(faces)
    by_el = {}
    for fc in faces:
        by_el.setdefault(fc["element"]["uuid"], []).append(fc)
        if fc["element"]["info"]["mat"] == "veil":
            fc["element"]["info"]["mat_real"] = "veil"

    def load(suffix):
        return np.array(Image.open(f"{m.TEX}{suffix}.png").convert("RGBA")).astype(np.float64)

    base, veil, glow = load(""), load("_veil")[:atlas_h], load("_glowmask")
    hidden = []
    if mode == "statue":
        base, veil, glow = load("_statue"), np.zeros_like(base), np.zeros_like(base)
        statue = True
    else:
        statue = False
    if mode == "phase3":
        cracks = load("_cracks3")
        mask = cracks[..., 3] > 0
        base[mask] = cracks[mask]
        glow[mask] = cracks[mask]
        hidden = ["seal_plate", "staff", "lantern"]
    for g in b.groups:
        for el in g.elements:
            if el["info"]["mat"] == "veil" and not statue:
                el["info"]["mat"] = "membrane"
    fns = posed(b, anim, t)
    p.W, p.H = 800, 900
    views = [p.render(b, by_el, (base, veil, glow), fns, yaw, 4, hidden) for yaw in (180, 145, 90)]
    os.makedirs(os.path.dirname(out), exist_ok=True)
    Image.fromarray(np.concatenate(views, axis=1)).save(out)
    print(out)


if __name__ == "__main__":
    main()
