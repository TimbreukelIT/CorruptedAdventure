"""Compares two exports of one model the way GeckoLib reads them (MOTION-blockbench.md, roundtrip and review).

    python tools/blockbench/roundtrip_check.py OLD.animation.json NEW.animation.json [--geo OLD.geo.json NEW.geo.json]

Animations: clips, lengths, loop types, keyed bones, and every baked key (time, value, easing) per bone channel, plus
the timeline, sound and particle keyframes. Formatting, key order, a missing `loop: false` and pre/post versus plain
keys that bake to the same thing do not count. Geo: bones (parent, pivot, rotation) and their cubes (origin, size,
pivot, rotation, inflate, mirror, UV). Prints the differences per clip or bone; exit code 1 when there are any.
"""

import argparse
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True  # no __pycache__ in tools/textures
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'textures'))
from anim_lint import channel_keys, clip_length, loop_type  # noqa: E402

TIME_TOLERANCE = 1e-4
VALUE_TOLERANCE = 1e-3
MAX_LINES_PER_ITEM = 6


def close(a, b, tolerance=VALUE_TOLERANCE):
    if isinstance(a, (int, float)) and isinstance(b, (int, float)):
        return abs(a - b) <= tolerance
    if isinstance(a, str) and isinstance(b, str):
        return a.strip() == b.strip()
    if isinstance(a, (list, tuple)) and isinstance(b, (list, tuple)):
        return len(a) == len(b) and all(close(x, y, tolerance) for x, y in zip(a, b))
    if isinstance(a, dict) and isinstance(b, dict):
        return a.keys() == b.keys() and all(close(a[k], b[k], tolerance) for k in a)
    return a == b


def easing_name(easing):
    return (easing or 'linear').lower().replace('none', 'linear')


def baked(channel):
    keys = [(time, vector, easing_name(easing), args or None) for time, vector, easing, args in channel_keys(channel)]
    # Blockbench writes a "pre" equal to "post" on the first catmullrom key of a channel that starts after 0. GeckoLib
    # bakes it into an extra key 0.001 s earlier with the same value: the channel holds that value until then either
    # way, so the extra key is inert.
    if len(keys) > 1 and abs(keys[1][0] - keys[0][0] - 0.001) < 1e-6 and close(keys[0][1], keys[1][1]):
        keys = keys[1:]
    return keys


def compare_keys(old, new):
    if len(old) != len(new):
        return '%d keys -> %d keys' % (len(old), len(new))
    for (t0, v0, e0, a0), (t1, v1, e1, a1) in zip(old, new):
        if not close(t0, t1, TIME_TOLERANCE):
            return 'key at %.3f s -> %.3f s' % (t0, t1)
        if not close(v0, v1):
            return 'value at %.3f s: %s -> %s' % (t0, v0, v1)
        if e0 != e1 or not close(a0, a1):
            return 'easing at %.3f s: %s%s -> %s%s' % (t0, e0, a0 or '', e1, a1 or '')
    return None


def events(clip, field):
    """time -> value of timeline / sound_effects / particle_effects, with times as floats."""
    return {round(float(time), 4): value for time, value in (clip.get(field) or {}).items()}


def diff_clip(old, new):
    lines = []
    if not close(clip_length(old), clip_length(new), TIME_TOLERANCE):
        lines.append('length %.3f -> %.3f s' % (clip_length(old), clip_length(new)))
    if loop_type(old.get('loop')) != loop_type(new.get('loop')):
        lines.append('loop %s -> %s' % (loop_type(old.get('loop')), loop_type(new.get('loop'))))
    old_bones, new_bones = old.get('bones', {}), new.get('bones', {})
    for bone in sorted(old_bones.keys() - new_bones.keys()):
        lines.append('bone %s no longer keyed' % bone)
    for bone in sorted(new_bones.keys() - old_bones.keys()):
        lines.append('bone %s newly keyed' % bone)
    for bone in sorted(old_bones.keys() & new_bones.keys()):
        for channel in ('rotation', 'position', 'scale'):
            difference = compare_keys(baked(old_bones[bone].get(channel)), baked(new_bones[bone].get(channel)))
            if difference:
                lines.append('%s.%s: %s' % (bone, channel, difference))
    for field in ('timeline', 'sound_effects', 'particle_effects'):
        if not close(events(old, field), events(new, field)):
            lines.append('%s: %s -> %s' % (field, events(old, field), events(new, field)))
    return lines


def diff_animations(old_path, new_path):
    old = json.loads(Path(old_path).read_text(encoding='utf-8')).get('animations', {})
    new = json.loads(Path(new_path).read_text(encoding='utf-8')).get('animations', {})
    report = []
    for name in sorted(old.keys() - new.keys()):
        report.append((name, ['clip missing in the new file']))
    for name in sorted(new.keys() - old.keys()):
        report.append((name, ['clip only in the new file']))
    same = 0
    for name in old:
        if name in new:
            lines = diff_clip(old[name], new[name])
            if lines:
                report.append((name, lines))
            else:
                same += 1
    return same, len(old.keys() | new.keys()), report


def bones_of(path):
    geometry = json.loads(Path(path).read_text(encoding='utf-8'))['minecraft:geometry'][0]
    return geometry.get('description', {}), {bone['name']: bone for bone in geometry.get('bones', [])}


def cube_key(cube):
    return {
        'origin': cube.get('origin'), 'size': cube.get('size'), 'pivot': cube.get('pivot'),
        'rotation': cube.get('rotation', [0, 0, 0]), 'inflate': cube.get('inflate', 0),
        'mirror': bool(cube.get('mirror', False)), 'uv': cube.get('uv'),
    }


def normalize_uv(uv):
    """Faces without a uv_size, or with size 0, draw nothing; Blockbench drops them on export."""
    if not isinstance(uv, dict):
        return uv
    kept = {}
    for face, value in uv.items():
        size = value.get('uv_size', [0, 0])
        if size[0] or size[1]:
            kept[face] = {'uv': value.get('uv'), 'uv_size': size, 'uv_rotation': value.get('uv_rotation', 0)}
    return kept


def diff_geo(old_path, new_path):
    old_description, old = bones_of(old_path)
    new_description, new = bones_of(new_path)
    report = []
    for field in ('identifier', 'texture_width', 'texture_height'):
        if old_description.get(field) != new_description.get(field):
            report.append(('description', ['%s %s -> %s' % (field, old_description.get(field),
                                                            new_description.get(field))]))
    for name in sorted(old.keys() - new.keys()):
        report.append((name, ['bone missing in the new file']))
    for name in sorted(new.keys() - old.keys()):
        report.append((name, ['bone only in the new file']))
    same = 0
    for name in old:
        if name not in new:
            continue
        a, b, lines = old[name], new[name], []
        if a.get('parent') != b.get('parent'):
            lines.append('parent %s -> %s' % (a.get('parent'), b.get('parent')))
        for field, default in (('pivot', [0, 0, 0]), ('rotation', [0, 0, 0])):
            if not close(a.get(field, default), b.get(field, default)):
                lines.append('%s %s -> %s' % (field, a.get(field), b.get(field)))
        old_cubes = sorted((cube_key(c) for c in a.get('cubes', [])), key=json.dumps)
        new_cubes = sorted((cube_key(c) for c in b.get('cubes', [])), key=json.dumps)
        for cube in old_cubes + new_cubes:
            cube['uv'] = normalize_uv(cube['uv'])
        if len(old_cubes) != len(new_cubes):
            lines.append('%d cubes -> %d cubes' % (len(old_cubes), len(new_cubes)))
        else:
            unmatched = list(new_cubes)
            for cube in old_cubes:
                match = next((c for c in unmatched if close(cube, c)), None)
                if match is None:
                    lines.append('cube differs: %s' % json.dumps(cube)[:160])
                else:
                    unmatched.remove(match)
        if lines:
            report.append((name, lines))
        else:
            same += 1
    return same, len(old.keys() | new.keys()), report


def print_report(title, same, total, report):
    print('%s: %d of %d identical' % (title, same, total))
    for name, lines in report:
        print('  %s' % name)
        for line in lines[:MAX_LINES_PER_ITEM]:
            print('    %s' % line)
        if len(lines) > MAX_LINES_PER_ITEM:
            print('    ... %d more' % (len(lines) - MAX_LINES_PER_ITEM))


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n\n')[0])
    parser.add_argument('old_animation')
    parser.add_argument('new_animation')
    parser.add_argument('--geo', nargs=2, metavar=('OLD', 'NEW'))
    options = parser.parse_args()
    same, total, report = diff_animations(options.old_animation, options.new_animation)
    print_report('clips', same, total, report)
    differences = len(report)
    if options.geo:
        same, total, report = diff_geo(*options.geo)
        print_report('bones', same, total, report)
        differences += len(report)
    return 1 if differences else 0


if __name__ == '__main__':
    sys.exit(main())
