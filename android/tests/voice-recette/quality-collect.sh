#!/usr/bin/env bash
set -euo pipefail
: "${1:?Source run ID}" "${2:?Dossier d’entrée}" "${3:?Artifact name(s)}"
run=$1; target=$2; shift 2
mkdir -p "$target"
# The analysis can start while the long progressive playback and other synthesis jobs are still running.
# Only read published artifacts on this repository, and keep downloads outside the timed synthesis.
for ((i=0;i<70;i++)); do
  available=$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$run/artifacts?per_page=100" --jq '.artifacts[]|select(.expired|not)|.name')
  missing=0
  for artifact; do
    if [[ ! -d "$target/$artifact" ]]; then
      if grep -Fxq "$artifact" <<< "$available"; then
        gh run download "$run" --name "$artifact" --dir "$target/$artifact"
      else
        missing=$((missing+1))
      fi
    fi
  done
  if ((missing==0)); then exit 0; fi
  if [[ $(gh run view "$run" --json status --jq .status) == completed ]]; then
    printf 'Artefact(s) absent(s) du run %s : %s\n' "$run" "$*"; exit 1
  fi
  sleep 18
done
printf 'Délai dépassé pour les artefacts du run %s.\n' "$run"; exit 1
