"""Preview renders of The Unbound Warden (no Blockbench needed): front, side and back, awake or asleep, in any pose.

    python tools/textures/unbound_warden_preview.py [out.png] [animation] [seconds]

Rasterises the textured cubes of unbound_warden_model.py: base with alpha cut-out, the glow mask unlit, the translucent
mantle over it. The statue texture is used for the animation "dormant". Development tool only.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import unbound_warden_model as u  # noqa: E402
import lost_keeper_model as m  # noqa: E402

W, H = 620, 760
ANIM_FILE = os.path.join(u.ASSETS, "animations/entity/unbound_warden.animation.json")
SCALE = None


def sample(channel, t):
    ts = sorted(channel, key=float)
    values = [channel[k] for k in ts]
    ts = [float(k) for k in ts]
    if t <= ts[0]:
        return np.array(values[0], float)
    for i in range(1, len(ts)):
        if t <= ts[i]:
            f = (t - ts[i - 1]) / max(ts[i] - ts[i - 1], 1e-9)
            return np.array(values[i - 1], float) * (1 - f) + np.array(values[i], float) * f
    return np.array(values[-1], float)


def posed(b, anim, t):
    bones = {}
    if anim:
        with open(ANIM_FILE, encoding="utf-8") as f:
            bones = json.load(f)["animations"]["animation.unbound_warden." + anim]["bones"]
    fns = {}

    def transform(g):
        if g.name in fns:
            return fns[g.name]
        ch = bones.get(g.name, {})
        r = sample(ch["rotation"], t) if "rotation" in ch else np.zeros(3)
        p = sample(ch["position"], t) if "position" in ch else np.zeros(3)
        s = sample(ch["scale"], t) if "scale" in ch else np.ones(3)
        # The file's x and y rotations and x positions are mirrored on load (Bedrock).
        rot = m.rotation(np.array(g.rotation) + np.array([-r[0], -r[1], r[2]]))
        shift = np.array([-p[0], p[1], p[2]])
        origin = np.array(g.origin)
        parent = transform(g.parent) if g.parent else (lambda q: q)
        fns[g.name] = lambda q: parent(((q - origin) * s) @ rot.T + origin + shift)
        return fns[g.name]

    for g in b.groups:
        transform(g)
    return fns


def render(b, by_el, textures, fns, yaw, pitch, hidden, translucent=True):
    base, mantle, glow = textures
    th, tw = base.shape[:2]
    color = np.zeros((H, W, 3))
    color[:] = (30, 29, 36)
    depth = np.full((H, W), -1e9)
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    view = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    light = np.array([0.4, 0.8, -0.45])
    light /= np.linalg.norm(light)
    scale = H / 215.0
    tris = []
    for g in b.groups:
        if g.name in hidden:
            continue
        fn = fns[g.name]
        for el in g.elements:
            e_rot = m.rotation(el["rotation"])
            eo = np.array(el["origin"])
            for fc in by_el[el["uuid"]]:
                is_mantle = el["info"]["mat"] == "mantle"
                if is_mantle and fc["face"] not in (("east", "west") if el["info"]["sheet"] == "fin" else ("north", "south")):
                    continue
                c, a, v = fc["corner"], fc["u"], fc["v"]
                quad = np.array([c, c + a, c + a + v, c + v])
                world = fn((quad - eo) @ e_rot.T + eo)
                uv = np.array([[0, 0], [1, 0], [1, 1], [0, 1]], float)
                atlas = np.stack([fc["sx"] + uv[:, 0] * fc["w"], fc["sy"] + uv[:, 1] * fc["h"]], axis=1)
                for idx in ((0, 1, 2), (0, 2, 3)):
                    tris.append((world[list(idx)], atlas[list(idx)], is_mantle))

    def raster(tri, atlas, blend):
        q = tri @ view.T
        pr = np.stack([W / 2 - q[:, 0] * scale, H - 30 - q[:, 1] * scale, -q[:, 2]], axis=1)
        nrm = np.cross(tri[1] - tri[0], tri[2] - tri[0])
        if np.linalg.norm(nrm) < 1e-9:
            return
        shade = 0.55 + 0.45 * abs(float(nrm / np.linalg.norm(nrm) @ light))
        x0, x1 = int(max(0, np.floor(pr[:, 0].min()))), int(min(W - 1, np.ceil(pr[:, 0].max())))
        y0, y1 = int(max(0, np.floor(pr[:, 1].min()))), int(min(H - 1, np.ceil(pr[:, 1].max())))
        if x1 < x0 or y1 < y0:
            return
        xs, ys = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
        (ax, ay, az), (bx, by, bz), (cx, cy_, cz) = pr
        den = (by - cy_) * (ax - cx) + (cx - bx) * (ay - cy_)
        if abs(den) < 1e-9:
            return
        w0 = ((by - cy_) * (xs - cx) + (cx - bx) * (ys - cy_)) / den
        w1 = ((cy_ - ay) * (xs - cx) + (ax - cx) * (ys - cy_)) / den
        w2 = 1 - w0 - w1
        inside = (w0 >= -1e-4) & (w1 >= -1e-4) & (w2 >= -1e-4)
        z = w0 * az + w1 * bz + w2 * cz
        iu = np.clip((w0 * atlas[0, 0] + w1 * atlas[1, 0] + w2 * atlas[2, 0]).astype(int), 0, tw - 1)
        iv = np.clip((w0 * atlas[0, 1] + w1 * atlas[1, 1] + w2 * atlas[2, 1]).astype(int), 0, th - 1)
        py, px = ys.astype(int), xs.astype(int)
        tex = (mantle if blend else base)[iv, iu]
        ok = inside & (tex[..., 3] > 0) & (z > depth[py, px])
        lit = tex[..., :3] * shade
        if glow is not None:
            g = glow[iv, iu]
            lit = np.where((g[..., 3] > 0)[..., None], g[..., :3], lit)
        if blend:
            a = tex[..., 3:4] / 255.0
            lit = color[py, px] * (1 - a) + lit * a
        color[py[ok], px[ok]] = lit[ok]
        if not blend:
            depth[py[ok], px[ok]] = z[ok]

    for tri, atlas, is_mantle in tris:
        if not is_mantle or not translucent:
            raster(tri, atlas, False)
    if translucent:
        sheets = [t for t in tris if t[2]]
        sheets.sort(key=lambda t: -float((t[0].mean(axis=0) @ view.T)[2]))
        for tri, atlas, _ in sheets:
            raster(tri, atlas, True)
    return np.clip(color, 0, 255).astype(np.uint8)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(m.ROOT, "build/test/shots/w4-report/model.png")
    anim = sys.argv[2] if len(sys.argv) > 2 else None
    t = float(sys.argv[3]) if len(sys.argv) > 3 else 0.0
    b = u.build()
    faces, _ = u.make_faces(b)
    by_el = {}
    for fc in faces:
        by_el.setdefault(fc["element"]["uuid"], []).append(fc)

    def load(path):
        return np.array(Image.open(path).convert("RGBA")).astype(np.float64)

    asleep = anim == "dormant"
    if asleep:
        textures = (load(u.OUT_STONE), None, None)
    else:
        textures = (load(u.OUT_TEX), load(u.OUT_MANTLE), load(u.OUT_GLOW))
    hidden = {"eyes_deep", "orbit", "plate_1", "plate_2", "plate_3", "plate_4", "plate_5", "plate_6"} if asleep else set()
    fns = posed(b, anim, t)
    views = [render(b, by_el, textures, fns, yaw, 6, hidden, translucent=not asleep) for yaw in (0, 38, 90, 180)]
    img = np.concatenate(views, axis=1)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    Image.fromarray(img).save(out)
    print(out)


if __name__ == "__main__":
    main()
