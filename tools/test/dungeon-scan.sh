#!/bin/bash
# Fluid and cave contact round a dungeon's underground (D3), per seed in a fresh world:
#   dungeon-scan.sh <level> <kind> [--seeds s1,s2,...] [--dev-sample] [--settle S]
#
#   dungeon-scan.sh d3scan the_veil_warden --seeds 20260930,7,1234 --dev-sample
#
# Per seed (default the stream's seed 20260930): a fresh run/<level>-<seed> with that seed (server.sh start --fresh,
# takes and frees one slot), `/ca dungeon export <kind>` (the plan's underground in world coordinates:
# <world>/ca_dungeon_<kind>.json), the chunks of its guard boxes with their margin (gen.py; every tile stays forceloaded
# --settle S seconds longer, default 10, so water or lava that leaks in reaches the dungeon before the save), save-all,
# stop, then py/dungeonscan.py (fluid inside, cave contact in the shell; open sky at a stair mouth and lava under the
# dungeon as information).
# --dev-sample sets `devSample = "<kind>"` under [dungeons] in run/config/corruptedadventure-common.toml first (D1: the
# sample blueprint under that temple, for a boundary without a blueprint of its own) and puts the file back at the end.
# Output: build/test/d3-report/<level>-<seed>.txt (+ .json) and <level>-summary.txt (one line per seed: origin, counts).
# Exit 1 when any seed has a fault (fluid, cave or missing chunks) or fails to run.
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
[ $# -ge 2 ] || { sed -n '2,16p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
level="$1"; kind="$2"; shift 2
seeds="$CA_SEED"; dev=0; settle=10
while [ $# -gt 0 ]; do
    case "$1" in
        --seeds) seeds="$2"; shift 2 ;;
        --dev-sample) dev=1; shift ;;
        --settle) settle="$2"; shift 2 ;;
        *) ca_die "unknown argument $1" ;;
    esac
done
# A running server of this stream is not ours to stop (the EXIT trap does) nor to give a new devSample under its feet.
[ -z "$(ca_server_pid)" ] || ca_die "a server of this stream is still running (pid $(ca_server_pid)); server.sh stop first"
out="$CA_OUT/d3-report"; mkdir -p "$out"
config="$CA_WT/run/config/corruptedadventure-common.toml"
backup="$out/.common-config.bak"

restore_config() {
    if [ -f "$backup" ]; then mv -f "$backup" "$config"; elif [ $dev = 1 ]; then rm -f "$config"; fi
}
if [ $dev = 1 ]; then
    rm -f "$backup"
    [ -f "$config" ] && cp "$config" "$backup"
    mkdir -p "$(dirname "$config")"
    $CA_PY - "$config" "$kind" <<'EOF' || ca_die "could not set devSample in $config"
import os, re, sys
path, kind = sys.argv[1], sys.argv[2]
text = open(path, encoding="utf-8").read() if os.path.exists(path) else ""
line = '\tdevSample = "%s"' % kind
m = re.search(r"(?m)^\[dungeons\][^\n]*\n", text)
if m is None:
    text = text.rstrip("\n") + ("\n\n" if text else "") + "[dungeons]\n" + line + "\n"
else:
    end = re.search(r"(?m)^\[", text[m.end():])
    body = text[m.end():m.end() + end.start()] if end else text[m.end():]
    new = re.sub(r'(?m)^\s*devSample\s*=.*$', line, body) if re.search(r"(?m)^\s*devSample\s*=", body) else line + "\n" + body
    text = text[:m.end()] + new + text[m.end() + len(body):]
open(path, "w", encoding="utf-8", newline="\n").write(text)
EOF
fi
trap 'bash "$CA_TOOLS/server.sh" stop >/dev/null 2>&1; restore_config' EXIT
trap 'exit 130' INT TERM

summary="$out/$level-summary.txt"
: > "$summary"
rc=0
IFS=',' read -r -a list <<< "$seeds"
for seed in "${list[@]}"; do
    world_level="$level-$seed"
    echo "== seed $seed ($world_level)"
    CA_SEED="$seed" bash "$CA_TOOLS/server.sh" start "$world_level" --fresh || { echo "seed $seed: server did not start" >> "$summary"; rc=1; continue; }
    world="$(ca_state_get server WORLD)"
    export_file="$world/ca_dungeon_$kind.json"
    rm -f "$export_file"
    $CA_PY "$CA_TOOLS/py/rcon.py" "ca dungeon export $kind"
    if [ ! -f "$export_file" ]; then
        echo "seed $seed: no export (no dungeon plan for $kind?)" | tee -a "$summary"
        bash "$CA_TOOLS/server.sh" stop; rc=1; continue
    fi
    areas_file="$out/$world_level.area.txt"
    $CA_PY - "$(cygpath -m "$export_file")" > "$areas_file" <<'EOF'
import json, sys
a = json.load(open(sys.argv[1], encoding="utf-8"))["area_chunks"]
print("d3 %d %d %d %d ow" % tuple(a))
EOF
    if ! $CA_PY "$CA_TOOLS/py/gen.py" "$(cygpath -m "$areas_file")" --settle "$settle"; then
        echo "seed $seed: generation failed" | tee -a "$summary"
        bash "$CA_TOOLS/server.sh" stop; rc=1; continue
    fi
    $CA_PY "$CA_TOOLS/py/rcon.py" "save-all flush"
    bash "$CA_TOOLS/server.sh" stop || rc=1
    cp "$export_file" "$out/$world_level.export.json"
    $CA_PY "$CA_TOOLS/py/dungeonscan.py" "$(cygpath -m "$world")" "$(cygpath -m "$export_file")" --strict \
        --json "$(cygpath -m "$out/$world_level.json")" | tee "$out/$world_level.txt"
    [ "${PIPESTATUS[0]}" = 0 ] || rc=1
    $CA_PY - "$(cygpath -m "$out/$world_level.json")" "$seed" >> "$summary" <<'EOF'
import json, sys
r = json.load(open(sys.argv[1], encoding="utf-8"))
print("seed %s origin %s facing %s: fluid %d cave %d missing %d | open %d lava-under %d (info)"
      % (sys.argv[2], r["origin"], r["facing"], r["fluid"], r["cave"], r["missing"], r["open"], r["lava"]))
EOF
done
echo "== summary ($summary)"
cat "$summary"
exit $rc
