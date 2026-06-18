#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

SITAPP_PNP_FILE=""
SITAPP_PNP_BACKUP=""

restore_home_yarn_pnp() {
  if [ -n "$SITAPP_PNP_FILE" ] && [ -f "$SITAPP_PNP_BACKUP" ]; then
    mv "$SITAPP_PNP_BACKUP" "$SITAPP_PNP_FILE"
  fi
}

isolate_from_home_yarn_pnp() {
  local pnp_file="$HOME/.pnp.cjs"
  if [ ! -f "$pnp_file" ]; then
    return 0
  fi

  # Accidental `yarn` in $HOME makes esbuild use PnP for all nested npm projects.
  SITAPP_PNP_FILE="$pnp_file"
  SITAPP_PNP_BACKUP="$(mktemp)"
  mv "$pnp_file" "$SITAPP_PNP_BACKUP"
  trap restore_home_yarn_pnp EXIT INT TERM
}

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

isolate_from_home_yarn_pnp
npm start
