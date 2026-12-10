"""Fluid and cave contact round a dungeon's underground (D3). Offline, on the saved regions plus the export of
`/ca dungeon export <kind>` (DungeonExport: every element's shape in world coordinates, the shell rule, the openings
to the temple, the guard boxes and the chunks to scan).

    python dungeonscan.py <world> <export.json> [--list 10] [--json out.json] [--strict]

Counts, blocks grouped 6-connected (the list shows the lowest block of each group):
  fluid   water, lava, toxic sludge or a waterlogged block inside an underground element (fault)
  cave    air with something above it, or fluid, outside every element and opening, but within the shell of
          underground air: along one of the six axes at most `thickness` blocks (`deep_thickness` for a block below
          local y `deep_shell_below_local_y`, as D1's ShellPass) from a block of air inside an underground element
          (fault: a cave, lake or spring reaches the dungeon; the shell has a hole)
  open    air there with nothing above it up to the build limit (info: D1 writes no shell above the natural ground,
          so the land surface meets a stair mouth)
  lava    lava under the dungeon: within the guard boxes with margin, below the lowest underground element (info)
  missing chunks of the area that were never saved or are not full (fault: the scan did not see them)
Surface elements meet the land by design: their air is planned, but no shell is asked round it.
Exit code 1 with --strict when fluid, cave or missing is not 0.
"""
import argparse
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import areas  # noqa: E402
import region  # noqa: E402
from lavascan import N6, groups, shifted  # noqa: E402

AIR = ("minecraft:air", "minecraft:cave_air", "minecraft:void_air")
WATERY = ("minecraft:water", "minecraft:bubble_column", "minecraft:kelp", "minecraft:kelp_plant", "minecraft:seagrass",
          "minecraft:tall_seagrass")
LAVA = ("minecraft:lava",)
SLUDGE = ("corruptedadventure:toxic_pool",)
# (dx, dz) per direction name; clockwise seen from above: north, east, south, west.
STEP = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
CLOCKWISE = {"north": "east", "east": "south", "south": "west", "west": "north"}


class Grid:
    """Boolean masks [y][z][x] over the export's chunks and the y range of its guard boxes."""

    def __init__(self, export):
        cx0, cz0, cx1, cz1 = export["area_chunks"]
        boxes = export["guard_margin"]
        self.cx0, self.cz0, self.cx1, self.cz1 = cx0, cz0, cx1, cz1
        self.x0, self.z0 = cx0 * 16, cz0 * 16
        self.y0 = max(-64, min(b[1] for b in boxes))
        self.y1 = min(319, max(b[4] for b in boxes))
        self.shape = (self.y1 - self.y0 + 1, (cz1 - cz0 + 1) * 16, (cx1 - cx0 + 1) * 16)

    def mask(self):
        return np.zeros(self.shape, bool)

    def fill_box(self, m, b):
        """Set the inclusive world box [x0, y0, z0, x1, y1, z1], clipped to the grid."""
        ys = slice(max(0, b[1] - self.y0), max(0, min(self.shape[0], b[4] - self.y0 + 1)))
        zs = slice(max(0, b[2] - self.z0), max(0, min(self.shape[1], b[5] - self.z0 + 1)))
        xs = slice(max(0, b[0] - self.x0), max(0, min(self.shape[2], b[3] - self.x0 + 1)))
        m[ys, zs, xs] = True

    def set(self, m, x, y, z):
        p = (y - self.y0, z - self.z0, x - self.x0)
        if all(0 <= p[i] < self.shape[i] for i in range(3)):
            m[p] = True

    def world(self, p):
        y, z, x = p
        return x + self.x0, y + self.y0, z + self.z0


def fill_shape(grid, m, shape):
    """Rasterize a world shape of the export (box, cylinder, prism, union) as the Java Shape.contains does."""
    if "box" in shape:
        grid.fill_box(m, shape["box"])
    elif "cylinder" in shape:
        c = shape["cylinder"]
        r = c["radius"]
        xs = np.arange(grid.shape[2]) + grid.x0 - c["centre_x"]
        zs = np.arange(grid.shape[1]) + grid.z0 - c["centre_z"]
        disc = (zs[:, None] ** 2 + xs[None, :] ** 2) <= r * r
        lo, hi = max(0, c["min_y"] - grid.y0), min(grid.shape[0], c["max_y"] - grid.y0 + 1)
        if lo < hi:
            m[lo:hi] |= disc[None, :, :]
    elif "prism" in shape:
        p = shape["prism"]
        sx, sy, sz = p["start"]
        ax, az = STEP[p["along"]]
        rx, rz = STEP[CLOCKWISE[p["along"]]]
        left = (p["width"] - 1) // 2
        for i in range(p["length"]):
            # Shape.Prism.base: the rise spread over length - 1 steps (floorDiv), the first and last section exact.
            base = sy if p["length"] == 1 else sy + (i * p["rise"]) // (p["length"] - 1)
            for a in range(-left, p["width"] - left):
                x, z = sx + i * ax + a * rx, sz + i * az + a * rz
                grid.fill_box(m, [x, base, z, x, base + p["height"] - 1, z])
    elif "union" in shape:
        for part in shape["union"]:
            fill_shape(grid, m, part)
    else:
        raise SystemExit("unknown shape %r" % shape)


def load(world, grid):
    """air, fluid, lava and sky (nothing but air above, to the build limit) masks, and the chunks that are missing or
    not full."""
    d = areas.dim("ow")
    air, fluid, lava, sky = grid.mask(), grid.mask(), grid.mask(), grid.mask()
    missing = []
    lo, hi = grid.y0 - d.min_y, grid.y1 - d.min_y + 1
    for cx in range(grid.cx0, grid.cx1 + 1):
        for cz in range(grid.cz0, grid.cz1 + 1):
            c = region.chunk_nbt(world, cx, cz)
            if not region.is_full(c):
                missing.append((cx, cz))
                continue
            names, ids = region.chunk_blocks(world, cx, cz, d, chunk=c, waterlogged=True)
            is_air = np.array([n in AIR for n in names])
            is_lava = np.array([n in LAVA for n in names])
            is_fluid = np.array([n in WATERY or n in LAVA or n in SLUDGE or n.endswith("[waterlogged]") for n in names])
            sl = (slice(None), slice((cz - grid.cz0) * 16, (cz - grid.cz0) * 16 + 16),
                  slice((cx - grid.cx0) * 16, (cx - grid.cx0) * 16 + 16))
            block = ids[lo:hi]
            air[sl] = is_air[block]
            fluid[sl] = is_fluid[block]
            lava[sl] = is_lava[block]
            filled = ~is_air[ids]
            top = np.where(filled.any(axis=0), filled.shape[0] - 1 - filled[::-1].argmax(axis=0), -1)
            sky[sl] = np.arange(lo, hi)[:, None, None] > top[None]
    region.clear_cache()
    return air, fluid, lava, sky, missing


def scan(world, export):
    grid = Grid(export)
    inside, under, openings, margin = grid.mask(), grid.mask(), grid.mask(), grid.mask()
    for e in export["elements"]:
        m = grid.mask()
        fill_shape(grid, m, e["shape"])
        inside |= m
        if not e["surface"]:
            under |= m
    for o in export["openings"]:
        grid.fill_box(openings, o["box"])
    for b in export["guard_margin"]:
        grid.fill_box(margin, b)
    air, fluid, lava, sky, missing = load(world, grid)

    shell = export["shell"]
    origin_y = export["origin"][1]
    deep_rows = (np.arange(grid.shape[0]) + grid.y0 - origin_y) < shell["deep_shell_below_local_y"]
    planned_air = air & under
    # Within reach of planned air along an axis; the thickness goes by the shell block's own height, as in ShellPass.
    near = {}
    for thickness in {shell["thickness"], shell["deep_thickness"]}:
        m = grid.mask()
        for dy, dz, dx in N6:
            for k in range(1, thickness + 1):
                m |= shifted(planned_air, k * dy, k * dz, k * dx)
        near[thickness] = m
    reach = np.where(deep_rows[:, None, None], near[shell["deep_thickness"]], near[shell["thickness"]])
    under_rows = np.nonzero(under.any(axis=(1, 2)))[0]
    below = np.zeros(grid.shape[0], bool)
    if len(under_rows):
        below[:under_rows[0]] = True
    found = {
        "fluid": fluid & under,
        "cave": reach & ~inside & ~openings & ((air & ~sky) | fluid),
        "open": reach & ~inside & ~openings & air & sky,
        "lava": lava & margin & below[:, None, None],
    }
    return grid, found, missing


def selftest():
    """Synthetic masks: a hall and a falling tunnel of air, caves just inside and just outside the shell, the temple
    behind an opening, a puddle in the hall and lava under it."""
    global load
    export = {"kind": "selftest", "origin": [0, 70, 0], "facing": "south",
              "shell": {"thickness": 2, "deep_thickness": 3, "deep_shell_below_local_y": -6},
              "elements": [{"id": "hall", "surface": False, "shape": {"box": [0, 50, 0, 9, 56, 9]}},
                           {"id": "tunnel", "surface": False, "shape": {"prism": {
                               "start": [20, 60, 3], "along": "west", "length": 6, "width": 3, "height": 2, "rise": -3}}},
                           {"id": "entry", "surface": True, "shape": {"box": [4, 57, 4, 5, 70, 5]}}],
              "openings": [{"name": "gate", "box": [-6, 50, 3, -1, 56, 6]}],
              "guard": [[-3, 47, -3, 12, 59, 12]], "guard_margin": [[-19, 39, -19, 28, 67, 28]],
              "area_chunks": [-2, -2, 1, 1]}
    grid = Grid(export)
    air, fluid, lava, sky = grid.mask(), grid.mask(), grid.mask(), grid.mask()
    hall = grid.mask()
    fill_shape(grid, hall, export["elements"][0]["shape"])
    air |= hall
    tunnel = grid.mask()
    fill_shape(grid, tunnel, export["elements"][1]["shape"])
    assert tunnel.sum() == 6 * 3 * 2, tunnel.sum()
    assert {grid.world(p)[1] for p in zip(*np.nonzero(tunnel))} == {57, 58, 59, 60, 61}
    # Every section's bottom as Shape.Prism.base: 60 + floorDiv(i * -3, 5), section i at x = 20 - i.
    bottoms = [min(y for x, y, z in (grid.world(p) for p in zip(*np.nonzero(tunnel))) if x == 20 - i) for i in range(6)]
    assert bottoms == [60, 59, 58, 58, 57, 57], bottoms
    for x, y, z in ((12, 52, 4), (12, 53, 4)):  # 3 from the wall at x 9, below local -9: inside the deep shell
        grid.set(air, x, y, z)
    air |= tunnel
    grid.set(air, 20, 64, 3)                      # 3 above tunnel air (local -9), itself at -6: the thin shell
    grid.set(air, 19, 63, 3)                      # 3 above tunnel air at local -10, itself at -7: the deep shell
    grid.set(air, 19, 62, 4)                      # 2 above it: a hole
    grid.set(air, 15, 60, 2)                      # 2 above the tunnel's low end, open to the sky: the stair mouth
    sky[60 - grid.y0:, 2 - grid.z0, 15 - grid.x0] = True
    grid.set(air, 14, 52, 6)                      # 5 out: beyond any shell
    grid.set(air, -2, 52, 4)                      # behind the gate: the temple, not a cave
    grid.set(air, 5, 58, 5)                       # the entry's own air
    grid.set(fluid, 3, 50, 3)                     # a puddle in the hall
    grid.set(lava, 5, 40, 5)                      # under the dungeon
    load = lambda world, g: (air, fluid, lava, sky, [])  # noqa: E731
    _, found, _ = scan(None, export)
    got = {k: sorted(grid.world(p) for p in zip(*np.nonzero(m))) for k, m in found.items()}
    assert got["cave"] == [(12, 52, 4), (12, 53, 4), (19, 62, 4), (19, 63, 3)], got["cave"]
    assert got["open"] == [(15, 60, 2)], got["open"]
    assert got["fluid"] == [(3, 50, 3)], got["fluid"]
    assert got["lava"] == [(5, 40, 5)], got["lava"]
    print("selftest ok")


def main():
    if sys.argv[1:] == ["--selftest"]:
        selftest()
        return
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("world")
    ap.add_argument("export")
    ap.add_argument("--list", type=int, default=10, help="groups listed per count")
    ap.add_argument("--json")
    ap.add_argument("--strict", action="store_true")
    args = ap.parse_args()
    with open(args.export, encoding="utf-8") as f:
        export = json.load(f)
    if not export.get("guard"):
        raise SystemExit("%s: no underground elements" % args.export)
    grid, found, missing = scan(args.world, export)
    report = {"kind": export["kind"], "origin": export["origin"], "facing": export["facing"],
              "elements": len(export["elements"]), "underground": len(export["guard"]),
              "chunks": (grid.cx1 - grid.cx0 + 1) * (grid.cz1 - grid.cz0 + 1), "missing": len(missing),
              "missing_chunks": missing[:args.list]}
    print("dungeon %s origin %s facing %s: %d elements (%d underground), %d chunks, y %d..%d"
          % (export["kind"], export["origin"], export["facing"], report["elements"], report["underground"],
             report["chunks"], grid.y0, grid.y1))
    for name, m in found.items():
        points = list(zip(*np.nonzero(m)))
        gs = sorted((min(g) for g in groups(points)), key=lambda p: (p[0], p[1], p[2])) if points else []
        report[name] = len(points)
        report[name + "_groups"] = len(gs)
        report[name + "_list"] = [grid.world(p) for p in gs[:args.list]]
        print("  %-5s %6d blocks in %d groups%s" % (name, len(points), len(gs), " (info)" if name in ("lava", "open") else ""))
        for x, y, z in report[name + "_list"]:
            print("        %d %d %d" % (x, y, z))
    print("  missing %d chunks%s" % (len(missing), (": " + " ".join("%d,%d" % c for c in missing[:args.list])) if missing else ""))
    if args.json:
        with open(args.json, "w", encoding="utf-8") as f:
            json.dump(report, f, indent=1, default=int)
    faults = report["fluid"] + report["cave"] + report["missing"]
    print("faults %d" % faults)
    sys.exit(1 if args.strict and faults else 0)


if __name__ == "__main__":
    main()
