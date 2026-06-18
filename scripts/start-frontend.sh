#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if ! command -v npm >/dev/null 2>&1; then
  NODE_DIR="$(ls -d "$HOME/.local"/node-v18.* 2>/dev/null | head -1 || true)"
  if [ -n "$NODE_DIR" ]; then
    export PATH="$NODE_DIR/bin:$PATH"
  fi
fi

if ! command -v npm >/dev/null 2>&1; then
  echo "ERROR: npm nije pronađen. Pokreni: bash scripts/setup-dev.sh" >&2
  exit 1
fi

if ss -tln 2>/dev/null | grep -q ':4200 '; then
  echo "ERROR: Port 4200 je već zauzet. Zaustavi postojeći frontend proces:" >&2
  echo "  fuser -k 4200/tcp" >&2
  exit 1
fi

cd "$ROOT/frontend"
if [ ! -d node_modules ]; then
  echo "Instaliram frontend zavisnosti..."
  npm install
fi

npm start
