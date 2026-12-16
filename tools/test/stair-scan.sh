#!/bin/bash
# The stair audit on a dungeon as it stands in a world, per seed in a fresh world:
#   stair-scan.sh <level> <kind> [--seeds s1,s2,...] [--keep]
#
#   stair-scan.sh stairscan the_veil_warden --seeds 20260930,20260936,20260941,7
#
# Per seed (default the stream's seed 20260930): a fresh run/<level>-<seed> with that seed (server.sh start --fresh,
# takes and frees one slot), then `/ca dungeon stairs <kind>`: every step of the plan against the blocks that stand there
# (the temple's masonry, the land, the furniture), written to <world>/ca_dungeon_stairs_<kind>.txt; the command loads and
# generates the chunks it reads. --keep leaves an existing run/<level>-<seed> as it is (the audit again on the same
# world, e.g. after a look in it).
# Output: build/test/stair-scan/<level>-<seed>.txt and <level>-summary.txt (one line per seed).
# Exit 1 when any seed has a finding or fails to run.
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
[ $# -ge 2 ] || { sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
level="$1"; kind="$2"; shift 2
seeds="$CA_SEED"; fresh=--fresh
while [ $# -gt 0 ]; do
    case "$1" in
        --seeds) seeds="$2"; shift 2 ;;
        --keep) fresh=""; shift ;;
        *) ca_die "unknown argument $1" ;;
    esac
done
# A running server of this stream is not ours to stop (the EXIT trap does).
[ -z "$(ca_server_pid)" ] || ca_die "a server of this stream is still running (pid $(ca_server_pid)); server.sh stop first"
out="$CA_OUT/stair-scan"; mkdir -p "$out"
trap 'bash "$CA_TOOLS/server.sh" stop >/dev/null 2>&1' EXIT
trap 'exit 130' INT TERM

summary="$out/$level-summary.txt"
: > "$summary"
rc=0
IFS=',' read -r -a list <<< "$seeds"
for seed in "${list[@]}"; do
    world_level="$level-$seed"
    echo "== seed $seed ($world_level)"
    CA_SEED="$seed" bash "$CA_TOOLS/server.sh" start "$world_level" $fresh || { echo "seed $seed: server did not start" >> "$summary"; rc=1; continue; }
    world="$(ca_state_get server WORLD)"
    audit_file="$world/ca_dungeon_stairs_$kind.txt"
    rm -f "$audit_file"
    $CA_PY "$CA_TOOLS/py/rcon.py" "ca dungeon stairs $kind"
    bash "$CA_TOOLS/server.sh" stop || rc=1
    if [ ! -f "$audit_file" ]; then
        echo "seed $seed: no audit" | tee -a "$summary"; rc=1; continue
    fi
    cp "$audit_file" "$out/$world_level.txt"
    head -1 "$audit_file" | sed "s/^# /seed $seed: /" >> "$summary"
    [ "$(wc -l < "$audit_file")" -le 1 ] || rc=1
done
echo "== summary ($summary)"
cat "$summary"
exit $rc
