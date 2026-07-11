#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# shellcheck source=dev-common.sh
source "$(dirname "${BASH_SOURCE[0]}")/dev-common.sh"

if [ -z "${JAVA_HOME:-}" ] && ! command -v javac >/dev/null 2>&1; then
  JDK_DIR="$(ls -d "$HOME/.local"/jdk-* 2>/dev/null | head -1 || true)"
  if [ -n "$JDK_DIR" ]; then
    export JAVA_HOME="$JDK_DIR"
    export PATH="$JAVA_HOME/bin:$PATH"
  fi
fi

if ! command -v javac >/dev/null 2>&1; then
  echo "ERROR: JDK nije pronađen. Pokreni: bash scripts/setup-dev.sh" >&2
  exit 1
fi

if ! db_ready; then
  echo "ERROR: PostgreSQL baza 'sitapp' nije dostupna. Pokreni: bash scripts/setup-dev.sh" >&2
  exit 1
fi

if ss -tln 2>/dev/null | grep -q ':8080 '; then
  echo "ERROR: Port 8080 je već zauzet. Zaustavi postojeći backend proces:" >&2
  echo "  fuser -k 8080/tcp" >&2
  exit 1
fi

cd "$ROOT/backend"
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
