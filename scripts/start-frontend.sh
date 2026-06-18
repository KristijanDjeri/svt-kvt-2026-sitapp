#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if ! command -v npm >/dev/null 2>&1; then
  NODE_DIR="$(ls -d "$HOME/.local"/node-v18.* 2>/dev/null | head -1 || true)"
  if [ -n "$NODE_DIR" ]; then
    export PATH="$NODE_DIR/bin:$PATH"
  fi
fi

cd "$ROOT/frontend"
npm start
