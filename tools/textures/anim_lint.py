"""Lint for the GeckoLib animation JSON Blockbench exports for the seal wardens (MOTION MB-8, MOTION-blockbench.md).

    python tools/textures/anim_lint.py                       (the four wardens, from the repository root)
    python tools/textures/anim_lint.py path/to/x.animation.json [--jar geckolib.jar] [--no-specs]
    python tools/textures/anim_lint.py --easings             (jar names next to the Blockbench MCP list)

The .bbmodel in art/blockbench/ is the source of the warden clips; this lint reads the exported JSON, the file the game
loads, so the clips stay tied to the server ticks. Errors (exit code 1):
  * an `easing` or `lerp_mode` that is no key of GeckoLib's EasingType (read from the pinned jar when it is found,
    else the 4.9.3 list below). GeckoLib turns an unknown name - "bezier" included - silently into linear;
  * an easing GeckoLib never reads: it takes `easing`/`easingArgs` only from the {"vector": ...} form (a linear key in
    Blockbench). In a {"pre"/"post"} key the `lerp_mode` is the easing and `easing` is dropped;
  * bounce or elastic, or a Back easing stronger than easingArgs 0.6 (art direction MB-8; the default argument is 1);
  * an attack clip without exactly one `contact` token; a contact off the WardenAttackSpec's activeStart; a clip length
    off the spec's length (specs are read from the warden sources and AnimationContactTest; without specs a fixed
    list of attack clips is used);
  * a timeline value that is a JSON list (GeckoLib makes "[a;, b;]" of it; WardenInstruction copes since MB-S
    3360f2ba, the convention stays one line), or a malformed `shake`/`dust` token;
  * a keyed bone that the geo model of the same name does not have (GeckoLib skips it without a word).
Warnings do not fail: unknown tokens (the client ignores them), keys or markers off the 20 Hz tick grid, Euler steps of
more than 90 degrees between two keys, a contact in a clip that is no attack.
"""

import argparse
import ast
import json
import re
import struct
import sys
import zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
ASSETS = REPO / 'src/main/resources/assets/corruptedadventure'
ANIM_DIR = ASSETS / 'animations/entity'
GEO_DIR = ASSETS / 'geo/entity'
WARDEN_JAVA = REPO / 'src/main/java/nl/timtoys/corruptedadventure/entity/warden'
# M1-M4 list the specs of each warden here too (WARDENS, one `new WardenClips(file, prefix, specs, controllers)` each).
CONTACT_TEST = REPO / 'src/test/java/nl/timtoys/corruptedadventure/entity/warden/motion/AnimationContactTest.java'
ANIMATION_SUFFIX = '.animation.json'
TICKS_PER_SECOND = 20
EASING_CLASS = 'software/bernie/geckolib/animation/EasingType.class'

# EasingType.EASING_TYPES of GeckoLib 4.9.3 (javap on the jar, 2026-12-09). Used only when the jar is not found.
EASING_TYPES_4_9_3 = frozenset({
    'linear', 'none', 'step', 'catmullrom',
    'easeinsine', 'easeoutsine', 'easeinoutsine', 'easeinquad', 'easeoutquad', 'easeinoutquad',
    'easeincubic', 'easeoutcubic', 'easeinoutcubic', 'easeinquart', 'easeoutquart', 'easeinoutquart',
    'easeinquint', 'easeoutquint', 'easeinoutquint', 'easeinexpo', 'easeoutexpo', 'easeinoutexpo',
    'easeincirc', 'easeoutcirc', 'easeinoutcirc', 'easeinback', 'easeoutback', 'easeinoutback',
    'easeinelastic', 'easeoutelastic', 'easeinoutelastic', 'easeinbounce', 'easeoutbounce', 'easeinoutbounce',
})
# What the Blockbench MCP plugin 1.10.1 offers (geckolib_list_easings): the jar names without none and catmullrom.
MCP_EASINGS = frozenset(EASING_TYPES_4_9_3 - {'none', 'catmullrom'})
BACK_MAX_ARG = 0.6
BACK_DEFAULT_ARG = 1.0
SHAKE_MAX_DEGREES = 2.5
EULER_STEP_WARN = 90.0

# Animation file stem -> (package under entity/warden, attack clips used while the code has no WardenAttackSpec).
# The fallback lists are the triggered attacks with a damage tick as of 7eed1763 (VeilAction, SunAttack,
# AshswornAttack, UnboundAttacks).
WARDENS = {
    'the_veil_warden': ('veil', ('sweep', 'thrust', 'flash', 'strike', 'slam')),
    'sun_warden': ('sun', ('sweep', 'throw', 'spikes', 'storm_call')),
    'ashsworn': ('ashsworn', ('sweep', 'slam', 'grab')),
    'unbound_warden': ('unbound', ('sweep', 'chain_throw', 'mantle_sweep', 'plate_throw', 'slam')),
}

CONTACT, SHAKE, DUST = 'contact', 'shake', 'dust'


# ------------------------------------------------------------------------------------------------ GeckoLib semantics

def timestamp(key):
    return float(key)


def is_time(key):
    try:
        timestamp(key)
        return True
    except ValueError:
        return False


def channel_keys(channel):
    """The keys of one bone channel as GeckoLib 4.9.3 bakes them (BakedAnimationsAdapter): (time, vector, easing,
    easing_args). A pre/post key becomes two keys (pre at t - 0.001), a lerp_mode becomes the easing, a bare value or
    list is one key at 0."""
    if channel is None:
        return []
    if not isinstance(channel, dict):
        return [(0.0, vector3(channel), None, None)]
    if 'vector' in channel:
        return [(0.0, vector3(channel['vector']), channel.get('easing'), channel.get('easingArgs'))]
    keys = []
    for key, value in channel.items():
        if not is_time(key):
            continue                    # reported by lint_channel; GeckoLib itself refuses the file
        time = timestamp(key)
        if isinstance(value, dict) and 'vector' not in value:
            if 'pre' in value:
                keys.append((time if time == 0 else time - 0.001, vector3(value['pre']), None, None))
            if 'post' in value:
                keys.append((time, vector3(value['post']), value.get('lerp_mode'), None))
        elif isinstance(value, dict):
            keys.append((time, vector3(value['vector']), value.get('easing'), value.get('easingArgs')))
        else:
            keys.append((time, vector3(value), None, None))
    keys.sort(key=lambda k: k[0])
    return keys


def vector3(value):
    if isinstance(value, dict) and 'vector' in value:
        value = value['vector']
    if isinstance(value, list):
        return list(value) if len(value) == 3 else [value[0]] * 3
    return [value] * 3


def loop_type(value):
    if value is True or value == 'true' or value == 'loop':
        return 'loop'
    if value == 'hold_on_last_frame':
        return 'hold_on_last_frame'
    return 'play_once'


def clip_length(clip):
    """animation_length, or what GeckoLib computes when it is missing: the last key of any bone channel."""
    if 'animation_length' in clip:
        return float(clip['animation_length'])
    last = 0.0
    for channels in clip.get('bones', {}).values():
        for channel in channels.values():
            for key in channel_keys(channel):
                last = max(last, key[0])
    return last


def parse_tokens(instructions):
    """The tokens of one timeline keyframe, as WardenInstruction.parseAll reads them: [(name, [args])]."""
    tokens = []
    for token in re.split(r'[;\n]', instructions):
        token = token.strip()
        if not token:
            continue
        parts = token.split(':')
        tokens.append((parts[0].strip().lower(), [part.strip() for part in parts[1:]]))
    return tokens


# ------------------------------------------------------------------------------------------------ easing names

def class_strings(data):
    """The CONSTANT_String values of a class file."""
    if data[:4] != b'\xca\xfe\xba\xbe':
        raise ValueError('not a class file')
    count = struct.unpack('>H', data[8:10])[0]
    i, index, utf8, strings = 10, 1, {}, []
    while index < count:
        tag = data[i]
        if tag == 1:
            length = struct.unpack('>H', data[i + 1:i + 3])[0]
            utf8[index] = data[i + 3:i + 3 + length].decode('utf-8', 'replace')
            i += 3 + length
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            i += 5
        elif tag in (5, 6):
            i += 9
            index += 1
        elif tag in (7, 16, 19, 20):
            i += 3
        elif tag == 8:
            strings.append(struct.unpack('>H', data[i + 1:i + 3])[0])
            i += 3
        elif tag == 15:
            i += 4
        else:
            raise ValueError('unknown constant pool tag %d' % tag)
        index += 1
    return [utf8[s] for s in strings]


def geckolib_version():
    properties = REPO / 'gradle.properties'
    if properties.exists():
        match = re.search(r'^geckolib_version=(\S+)', properties.read_text(encoding='utf-8'), re.M)
        if match:
            return match.group(1)
    return None


def find_jar():
    version = geckolib_version()
    if not version:
        return None
    cache = Path.home() / '.gradle/caches/modules-2/files-2.1/software.bernie.geckolib'
    jars = sorted(cache.glob('geckolib-neoforge-*/%s/*/geckolib-neoforge-*-%s.jar' % (version, version)))
    return jars[0] if jars else None


def jar_easings(jar):
    with zipfile.ZipFile(jar) as archive:
        names = {s for s in class_strings(archive.read(EASING_CLASS)) if re.fullmatch(r'[a-z]+', s)}
    if 'linear' not in names:
        raise ValueError('no easing names in ' + str(jar))
    return frozenset(names)


def easing_names(jar_arg):
    jar = Path(jar_arg) if jar_arg else find_jar()
    if jar and jar.exists():
        return jar_easings(jar), str(jar)
    return EASING_TYPES_4_9_3, 'built-in 4.9.3 list (jar not found)'


# ------------------------------------------------------------------------------------------------ specs from Java

SPEC_CALL = re.compile(r'(WardenAttackSpec\s*\.\s*of|new\s+WardenAttackSpec)\s*\(')
CLIPS_CALL = re.compile(r'new\s+WardenClips\s*\(')
CONSTANT = re.compile(r'static\s+final\s+(?:int|String)\s+([A-Z][A-Z0-9_]*)\s*=\s*([^;]+);')


def call_arguments(text, start):
    """The top-level arguments of the call whose '(' is at text[start - 1], and the index just past its ')'."""
    depth, current, args, i, quote = 1, [], [], start, None
    while i < len(text) and depth:
        c = text[i]
        if quote:
            current.append(c)
            if c == '\\':
                current.append(text[i + 1])
                i += 1
            elif c == quote:
                quote = None
        elif c in '"\'':
            quote = c
            current.append(c)
        elif c in '([{':
            depth += 1
            current.append(c)
        elif c in ')]}':
            depth -= 1
            if depth:
                current.append(c)
        elif c == ',' and depth == 1:
            args.append(''.join(current).strip())
            current = []
        else:
            current.append(c)
        i += 1
    args.append(''.join(current).strip())
    return args, i


class Constants:
    """`static final int|String NAME = ...;` of all warden sources, by NAME and by Class.NAME."""

    def __init__(self, files):
        self.raw = {}
        for path in files:
            text = path.read_text(encoding='utf-8')
            for match in CONSTANT.finditer(text):
                self.raw.setdefault(match.group(1), match.group(2).strip())
                self.raw['%s.%s' % (path.stem, match.group(1))] = match.group(2).strip()

    def value(self, expression, depth=0):
        expression = expression.strip()
        if depth > 8:
            raise ValueError('constant chain too deep: ' + expression)
        if expression.startswith('"') and expression.endswith('"'):
            return ast.literal_eval(expression)
        if expression in self.raw:
            return self.value(self.raw[expression], depth + 1)
        return self.arithmetic(ast.parse(expression, mode='eval').body, depth)

    def arithmetic(self, node, depth):
        if isinstance(node, ast.Constant) and isinstance(node.value, (int, float)):
            return node.value
        if isinstance(node, ast.UnaryOp) and isinstance(node.op, ast.USub):
            return -self.arithmetic(node.operand, depth)
        if isinstance(node, ast.BinOp):
            left, right = self.arithmetic(node.left, depth), self.arithmetic(node.right, depth)
            operations = {ast.Add: lambda: left + right, ast.Sub: lambda: left - right,
                          ast.Mult: lambda: left * right, ast.Div: lambda: int(left / right)}
            if type(node.op) in operations:
                return operations[type(node.op)]()
        if isinstance(node, (ast.Name, ast.Attribute)):
            name = ast.unparse(node)
            if name not in self.raw:
                raise ValueError('unknown constant ' + name)
            return self.value(name, depth + 1)
        raise ValueError('cannot resolve ' + ast.unparse(node))


def read_specs(root=WARDEN_JAVA, contact_test=CONTACT_TEST):
    """{animation stem: {trigger: (length, activeStart, where)}} for every WardenAttackSpec in the warden sources and in
    the WardenClips entries of AnimationContactTest, plus notes: specs whose numbers it could not resolve (those still
    mark their clip as an attack, value None) and a clip whose specs disagree (the first one read is checked)."""
    files = sorted(root.rglob('*.java')) if root.exists() else []
    tests = [contact_test] if contact_test.exists() else []
    constants = Constants(files + tests)
    by_package = {package: stem for stem, (package, _) in WARDENS.items()}
    specs, notes = {}, []
    for path in files:
        parts = path.relative_to(root).parts
        stem = by_package.get(parts[0] if len(parts) > 1 else '')
        if stem is not None:
            text = path.read_text(encoding='utf-8')
            read_spec_calls(text, 0, len(text), path, stem, constants, specs, notes)
    for path in tests:
        text = path.read_text(encoding='utf-8')
        for match in CLIPS_CALL.finditer(text):
            args, end = call_arguments(text, match.end())
            try:
                file = constants.value(args[0])
            except (ValueError, SyntaxError, IndexError) as error:
                notes.append('could not read the WardenClips at %s (file: %s)' % (where_in(path, text, match), error))
                continue
            stem = file[:-len(ANIMATION_SUFFIX)] if file.endswith(ANIMATION_SUFFIX) else file
            if stem not in WARDENS:
                notes.append('the WardenClips at %s names "%s", no warden of this lint'
                             % (where_in(path, text, match), file))
                continue
            read_spec_calls(text, match.end(), end, path, stem, constants, specs, notes)
    return specs, notes


def where_in(path, text, match):
    line = text.count('\n', 0, match.start()) + 1
    return '%s:%d' % (path.relative_to(REPO).as_posix() if path.is_relative_to(REPO) else path, line)


def read_spec_calls(text, start, end, path, stem, constants, specs, notes):
    """Adds the WardenAttackSpec calls in text[start:end] to specs[stem]."""
    for match in SPEC_CALL.finditer(text, start, end):
        where = where_in(path, text, match)
        args, _ = call_arguments(text, match.end())
        active_index = 2 if match.group(1).endswith('of') else 3
        try:
            clip = constants.value(args[0])
        except (ValueError, SyntaxError, IndexError) as error:
            notes.append('could not read the WardenAttackSpec at %s (clip: %s)' % (where, error))
            continue
        try:
            spec = (int(constants.value(args[1])), int(constants.value(args[active_index])), where)
        except (ValueError, SyntaxError, IndexError) as error:
            spec = None
            notes.append('could not read the WardenAttackSpec at %s (%s; "%s" is checked as an attack, without ticks)'
                         % (where, error, clip))
        warden_specs = specs.setdefault(stem, {})
        if clip not in warden_specs:
            warden_specs[clip] = spec
        elif spec and warden_specs[clip] and spec[:2] != warden_specs[clip][:2]:
            notes.append('the WardenAttackSpec at %s (length %d, activeStart %d) differs from the one at %s; the lint '
                         'checks the first' % (where, spec[0], spec[1], warden_specs[clip][2]))
        elif warden_specs[clip] is None:
            warden_specs[clip] = spec


# ------------------------------------------------------------------------------------------------ lint

class Report:
    def __init__(self):
        self.errors = 0
        self.warnings = 0
        self.lines = []

    def error(self, clip, message):
        self.errors += 1
        self.lines.append('  ERROR %s: %s' % (clip, message))

    def warn(self, clip, message):
        self.warnings += 1
        self.lines.append('  WARN  %s: %s' % (clip, message))


def short(name):
    return name.rsplit('.', 1)[-1]


def find_clip(animations, trigger):
    for name in animations:
        if name == trigger or name.endswith('.' + trigger):
            return name
    return None


def geo_bones(stem):
    path = GEO_DIR / (stem + '.geo.json')
    if not path.exists():
        return None
    geometry = json.loads(path.read_text(encoding='utf-8'))['minecraft:geometry'][0]
    return {bone['name'] for bone in geometry.get('bones', [])}


def off_tick(seconds):
    ticks = seconds * TICKS_PER_SECOND
    return abs(ticks - round(ticks)) > 0.01


def lint_easing(report, clip, where, value, easings):
    """One raw keyframe value (dict form)."""
    vector_form = 'vector' in value
    if vector_form:
        name = value.get('easing')
        if value.get('lerp_mode') not in (None, 'linear'):
            report.error(clip, '%s: lerp_mode "%s" next to "vector" is ignored; GeckoLib uses the easing (%s)'
                         % (where, value['lerp_mode'], name or 'linear'))
    else:
        name = value.get('lerp_mode')
        if 'easing' in value or 'easingArgs' in value:
            report.error(clip, '%s: easing "%s" on a pre/post key is ignored by GeckoLib (only lerp_mode counts); '
                               'make the key linear in Blockbench' % (where, value.get('easing')))
    if name is None:
        if 'easingArgs' in value:
            report.warn(clip, '%s: easingArgs without an easing' % where)
        return
    lower = str(name).lower()
    if lower == 'bezier':
        report.error(clip, '%s: "bezier" is no GeckoLib easing (it plays linear); use an EasingType name' % where)
        return
    if lower not in easings:
        report.error(clip, '%s: easing "%s" is unknown to GeckoLib and plays linear' % (where, name))
        return
    if 'bounce' in lower or 'elastic' in lower:
        report.error(clip, '%s: %s is not allowed (MB-8: heavy, never bouncy)' % (where, name))
    if 'back' in lower:
        args = value.get('easingArgs')
        strength = float(args[0]) if isinstance(args, list) and args else BACK_DEFAULT_ARG
        if strength > BACK_MAX_ARG:
            report.error(clip, '%s: %s with easingArgs %.2f; at most %.1f (MB-8)%s'
                         % (where, name, strength, BACK_MAX_ARG, ' - the default is 1' if not args else ''))


def lint_channel(report, clip, bone, channel_name, channel, easings):
    if not isinstance(channel, dict) or 'vector' in channel:
        return
    bad = [key for key in channel if not is_time(key)]
    if bad:
        report.error(clip, '%s.%s: keys %s are no times (GeckoLib fails to load the file)' % (bone, channel_name, bad))
        return
    previous = None
    for key in sorted(channel, key=timestamp):
        time = timestamp(key)
        where = '%s.%s @%s' % (bone, channel_name, key)
        if off_tick(time):
            report.warn(clip, '%s: key off the tick grid (%.2f ticks)' % (where, time * TICKS_PER_SECOND))
        if isinstance(channel[key], dict):
            lint_easing(report, clip, where, channel[key], easings)
    modes = {str(easing or 'linear').lower() == 'catmullrom' for _, _, easing, _ in channel_keys(channel)[1:]}
    if len(modes) > 1:
        report.warn(clip, '%s.%s mixes catmullrom and linear keys; GeckoLib eases a segment by its end key, '
                          'Blockbench may preview it differently' % (bone, channel_name))
    if channel_name != 'rotation':
        return
    for time, vector, _, _ in channel_keys(channel):
        if previous is not None and all(isinstance(v, (int, float)) for v in previous[1] + vector):
            step = max(abs(a - b) for a, b in zip(previous[1], vector))
            if step > EULER_STEP_WARN:
                report.warn(clip, '%s.rotation %.3f->%.3f s: Euler step of %.0f degrees (GeckoLib interpolates '
                                  'per axis)' % (bone, previous[0], time, step))
        previous = (time, vector)


def lint_timeline(report, clip, timeline, length, is_attack, spec):
    contacts = []
    for key, value in (timeline or {}).items():
        if not is_time(key):
            report.error(clip, 'timeline key "%s" is no time' % key)
            continue
        time = timestamp(key)
        if isinstance(value, list):
            report.error(clip, 'timeline @%s is a list; GeckoLib reads it as "%s" - write one line, tokens separated '
                               'by ";"' % (key, '[' + ', '.join(map(str, value)) + ']'))
            continue
        if not isinstance(value, str):
            report.error(clip, 'timeline @%s is no string' % key)
            continue
        for name, args in parse_tokens(value):
            if name == CONTACT:
                contacts.append(time)
            elif name == SHAKE:
                try:
                    degrees, radius = float(args[0]), float(args[1])
                    if not 0 < degrees <= SHAKE_MAX_DEGREES or radius <= 0:
                        raise ValueError
                except (ValueError, IndexError):
                    report.error(clip, 'timeline @%s: "shake" needs shake:<degrees 0..%.1f>:<radius > 0>, got %s'
                                 % (key, SHAKE_MAX_DEGREES, ':'.join([name] + args)))
            elif name == DUST:
                if len(args) != 1 or not args[0].isdigit() or int(args[0]) < 1:
                    report.error(clip, 'timeline @%s: "dust" needs dust:<count >= 1>, got %s'
                                 % (key, ':'.join([name] + args)))
            else:
                report.warn(clip, 'timeline @%s: unknown token "%s" (the client ignores it)' % (key, name))
        if off_tick(time):
            report.warn(clip, 'timeline @%s is off the tick grid' % key)
        if time > length + 1e-6:
            report.error(clip, 'timeline @%s lies after the clip end (%.2f s)' % (key, length))
    if is_attack:
        if len(contacts) != 1:
            report.error(clip, 'attack clip has %d contact tokens; it needs exactly one (on activeStart)'
                         % len(contacts))
        elif spec is not None:
            tick = contacts[0] * TICKS_PER_SECOND
            if abs(tick - spec[1]) > 0.5:
                report.error(clip, 'contact on tick %.1f, but the WardenAttackSpec (%s) has activeStart %d'
                             % (tick, spec[2], spec[1]))
    elif contacts:
        report.warn(clip, '%d contact token(s) in a clip that is no attack' % len(contacts))


def lint_file(path, easings, specs, use_specs):
    stem = path.name.split('.')[0]
    report = Report()
    data = json.loads(path.read_text(encoding='utf-8'))
    animations = data.get('animations', {})
    bones = geo_bones(stem)
    attack_source, attacks = 'none (not a warden file)', {}
    if stem in WARDENS:
        warden_specs = specs.get(stem, {}) if use_specs else {}
        if warden_specs:
            attack_source = 'WardenAttackSpec in the code'
            attacks = {trigger: spec for trigger, spec in warden_specs.items()}
        else:
            attack_source = 'fallback list (no WardenAttackSpec in the code yet)'
            attacks = {trigger: None for trigger in WARDENS[stem][1]}
    attack_clips = {}
    for trigger, spec in attacks.items():
        name = find_clip(animations, trigger)
        if name is None:
            report.error(trigger, 'attack clip is missing from the file')
        else:
            attack_clips[name] = spec
    for name, clip in animations.items():
        label = short(name)
        length = clip_length(clip)
        if 'animation_length' in clip and off_tick(length):
            report.warn(label, 'animation_length %.3f s is no whole number of ticks' % length)
        spec = attack_clips.get(name)
        if spec is not None and abs(length * TICKS_PER_SECOND - spec[0]) > 0.5:
            report.error(label, 'length %.1f ticks, but the WardenAttackSpec (%s) has %d'
                         % (length * TICKS_PER_SECOND, spec[2], spec[0]))
        for bone, channels in clip.get('bones', {}).items():
            if bones is not None and bone not in bones:
                report.error(label, 'bone "%s" is not in %s.geo.json' % (bone, stem))
            for channel_name, channel in channels.items():
                lint_channel(report, label, bone, channel_name, channel, easings)
        lint_timeline(report, label, clip.get('timeline'), length, name in attack_clips, spec)
    header = '%s  (%d clips; attack clips from: %s)' % (path.relative_to(REPO).as_posix()
                                                         if path.is_relative_to(REPO) else path,
                                                         len(animations), attack_source)
    return header, report


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n\n')[0])
    parser.add_argument('files', nargs='*', type=Path, help='animation JSON files (default: the four wardens)')
    parser.add_argument('--jar', help='GeckoLib jar to read EasingType from (default: the pinned version in the '
                                      'Gradle cache)')
    parser.add_argument('--no-specs', action='store_true', help='ignore WardenAttackSpec in the code and the test')
    parser.add_argument('--java', type=Path, default=WARDEN_JAVA, help='package root of the wardens, for the specs')
    parser.add_argument('--easings', action='store_true', help='print the easing names of the jar and the MCP list')
    options = parser.parse_args()
    easings, source = easing_names(options.jar)
    if options.easings:
        print('jar (%s): %d names' % (source, len(easings)))
        print('  ' + ' '.join(sorted(easings)))
        print('only in the jar: %s' % (' '.join(sorted(easings - MCP_EASINGS)) or '-'))
        print('only in the MCP list: %s' % (' '.join(sorted(MCP_EASINGS - easings)) or '-'))
        return 0
    files = options.files or [ANIM_DIR / (stem + '.animation.json') for stem in WARDENS]
    specs, notes = ({}, []) if options.no_specs else read_specs(options.java.resolve())
    print('easing names: %d from %s' % (len(easings), source))
    for note in notes:
        print('note: ' + note)
    errors = warnings = 0
    for path in files:
        header, report = lint_file(path.resolve(), easings, specs, not options.no_specs)
        print(header)
        print('\n'.join(report.lines) if report.lines else '  ok')
        errors += report.errors
        warnings += report.warnings
    print('%d error(s), %d warning(s) in %d file(s)' % (errors, warnings, len(files)))
    return 1 if errors else 0


if __name__ == '__main__':
    sys.exit(main())
