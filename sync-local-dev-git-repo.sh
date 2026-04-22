#!/usr/bin/env bash
set -euo pipefail

echo "=== Syncing local development git repo with remote ==="

# 1. Fetch all remote changes and prune deleted remote branches
git fetch --prune origin

# 2. Switch to main and hard-reset to origin/main
git checkout main
git reset --hard origin/main

# 3. Delete all local branches except main
echo ""
echo "=== Pruning local branches (keeping only main) ==="
git branch | grep -v '^\* main$' | xargs -r git branch -D

echo ""
echo "=== Done. Local repo is in sync with origin/main ==="
git status
