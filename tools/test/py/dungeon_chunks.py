"""Generation time per chunk of the seal dungeons (D2), from the debug lines of the temple and dungeon pieces:

    <kind> temple, chunk [x, z]: N us
    <kind> dungeon, chunk [x, z]: N us

    python dungeon_chunks.py <log> [<log> ...]          (run/logs/debug.log, or a server log with debug lines)

Per kind a row for the dungeon piece, the temple piece and both together per chunk: chunks, total, mean, p50, p99 and
max in ms (nearest rank). Budget (30-engine-voorstel.md section 5): dungeon median <= 5 ms and max <= 20 ms per chunk;
temple + dungeon mean <= 10 ms and max <= 50 ms. A row over budget is marked and the exit code is 1.
A chunk logged more than once (two worlds in one log) counts once per occurrence; the n-th temple time of a chunk
pairs with its n-th dungeon time.
"""
import argparse
import math
import re
import sys
from collections import defaultdict

LINE = re.compile(r"(\S+) (temple|dungeon), chunk \[(-?\d+), (-?\d+)\]: (\d+) us")
DUNGEON_MEDIAN_MS = 5.0
DUNGEON_MAX_MS = 20.0
BOTH_MEAN_MS = 10.0
BOTH_MAX_MS = 50.0


def parse(lines):
    """{(kind, piece): {(x, z): [us, ...]}} in log order."""
    times = defaultdict(lambda: defaultdict(list))
    for line in lines:
        m = LINE.search(line)
        if m:
            kind, piece, x, z, us = m.groups()
            times[(kind, piece)][(int(x), int(z))].append(int(us))
    return times


def percentile(values, p):
    """Nearest rank: the smallest value with at least p percent of the values at or below it."""
    ordered = sorted(values)
    rank = max(1, math.ceil(p / 100.0 * len(ordered)))
    return ordered[rank - 1]


def stats(values_us):
    ms = [v / 1000.0 for v in values_us]
    return {"chunks": len(ms), "total": sum(ms), "mean": sum(ms) / len(ms), "p50": percentile(ms, 50),
            "p99": percentile(ms, 99), "max": max(ms)}


def flatten(per_chunk):
    return [us for chunk in sorted(per_chunk) for us in per_chunk[chunk]]


def combined(temple, dungeon):
    """Temple + dungeon per chunk occurrence (a chunk with only one of them counts that one)."""
    out = []
    for chunk in sorted(set(temple) | set(dungeon)):
        t, d = temple.get(chunk, []), dungeon.get(chunk, [])
        for i in range(max(len(t), len(d))):
            out.append((t[i] if i < len(t) else 0) + (d[i] if i < len(d) else 0))
    return out


def over(row, piece):
    if piece == "dungeon":
        return [what for what, bad in (("p50 > %g ms" % DUNGEON_MEDIAN_MS, row["p50"] > DUNGEON_MEDIAN_MS),
                                        ("max > %g ms" % DUNGEON_MAX_MS, row["max"] > DUNGEON_MAX_MS)) if bad]
    if piece == "temple+dungeon":
        return [what for what, bad in (("mean > %g ms" % BOTH_MEAN_MS, row["mean"] > BOTH_MEAN_MS),
                                        ("max > %g ms" % BOTH_MAX_MS, row["max"] > BOTH_MAX_MS)) if bad]
    return []


def table(times):
    """Rows (kind, piece, stats, warnings), kinds sorted, pieces dungeon, temple, temple+dungeon."""
    rows = []
    for kind in sorted({k for k, _ in times}):
        temple, dungeon = times.get((kind, "temple"), {}), times.get((kind, "dungeon"), {})
        for piece, values in (("dungeon", flatten(dungeon)), ("temple", flatten(temple)),
                              ("temple+dungeon", combined(temple, dungeon) if dungeon else [])):
            if values:
                row = stats(values)
                rows.append((kind, piece, row, over(row, piece)))
    return rows


def render(rows):
    out = ["| kind | piece | chunks | total ms | mean | p50 | p99 | max | budget |",
           "|---|---|---:|---:|---:|---:|---:|---:|---|"]
    for kind, piece, r, warnings in rows:
        out.append("| %s | %s | %d | %.1f | %.2f | %.2f | %.2f | %.2f | %s |" % (
            kind, piece, r["chunks"], r["total"], r["mean"], r["p50"], r["p99"], r["max"],
            "OVER: " + ", ".join(warnings) if warnings else ("ok" if piece != "temple" else "-")))
    return "\n".join(out)


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("logs", nargs="+")
    a = p.parse_args()
    lines = []
    for path in a.logs:
        with open(path, encoding="utf-8", errors="replace") as fh:
            lines.extend(fh)
    rows = table(parse(lines))
    if not rows:
        print("no temple/dungeon chunk lines in %s (debug logging on? run/logs/debug.log)" % ", ".join(a.logs))
        return 2
    print(render(rows))
    return 1 if any(w for _, _, _, w in rows) else 0


if __name__ == "__main__":
    sys.exit(main())
