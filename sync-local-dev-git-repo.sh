#!/usr/bin/env bash
set -euo pipefail

echo "=== Syncing local development git repo with remote ==="

# 1. Fetch all remote changes and prune deleted remote branches
git fetch --prune origin

# 2. Switch to main and hard-reset to origin/main
git checkout main
git reset --hard origin/main

# 3. Delete local branches already merged/deleted on remote
echo ""
echo "=== Pruning stale local branches ==="
git branch -vv \
  | grep ': gone]' \
  | awk '{print $1}' \
  | xargs -r git branch -d 2>/dev/null \
  || true

echo ""
echo "=== Done. Local repo is in sync with origin/main ==="
git status
