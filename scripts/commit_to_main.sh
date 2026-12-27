#!/usr/bin/env bash
# Used by CI: regenerates README.md on the newest main and pushes the result.
# Usage: commit_to_main.sh "message" [arguments for update_readme.py]
# If $SHOTS is set, that folder replaces screenshots/ first, and $STORE docs/play/screenshots/.
# Pushes made with the workflow token don't start another build.
set -euo pipefail
message=$1
shift
git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
for attempt in 1 2 3 4 5; do
  git fetch -q origin main
  git checkout -q -f -B main origin/main
  if [[ -n "${SHOTS:-}" ]]; then
    rm -rf screenshots
    cp -r "$SHOTS" screenshots
  fi
  if [[ -n "${STORE:-}" ]]; then
    rm -rf docs/play/screenshots
    cp -r "$STORE" docs/play/screenshots
  fi
  python3 scripts/update_readme.py "$@"
  git add README.md
  if [[ -n "${SHOTS:-}" ]]; then git add screenshots; fi
  if [[ -n "${STORE:-}" ]]; then git add docs/play/screenshots; fi
  if git diff --cached --quiet; then
    echo "Nothing changed"
    exit 0
  fi
  git commit -qm "$message"
  git push -q origin main && exit 0
  echo "main moved, trying again ($attempt)"
  sleep $((attempt * 3))
done
exit 1
