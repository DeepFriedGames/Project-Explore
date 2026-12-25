#!/usr/bin/env bash
# soak.sh [--ref BRANCH] [--count N] [--seed FIRST]   Checks N generated planets, then stops the game.
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"; G="$HERE/../../run-game/scripts/game.sh"
REF=() COUNT=200 SEED=1000
while [ $# -gt 0 ]; do case $1 in --ref) REF=(--ref "$2"); shift 2;; --count) COUNT=$2; shift 2;; --seed) SEED=$2; shift 2;; *) sed -n 2p "$0"; exit 2;; esac; done
N="soak-$$"; trap '"$G" stop --name "$N" >/dev/null; rm -rf "${PLAY_ROOT:-${TMPDIR:-/tmp}/project-explore-play}/${N:?}"' EXIT
"$G" build --name "$N" --extra "$HERE" ${REF[@]+"${REF[@]}"}
"$G" start --name "$N" --fresh >/dev/null
"$G" send --name "$N" --timeout $((60 + COUNT)) "run Soak $COUNT $SEED"
