#!/usr/bin/env bash
# One-time local dev setup for SitApp.
# Run from repo root: bash scripts/setup-dev.sh

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

log() { echo "==> $*"; }
warn() { echo "WARNING: $*" >&2; }
die() { echo "ERROR: $*" >&2; exit 1; }

port_in_use() {
  ss -tln 2>/dev/null | grep -q ":${1} "
}

db_ready() {
  PGPASSWORD=sitapp psql -h localhost -U sitapp -d sitapp -c 'SELECT 1' >/dev/null 2>&1
}

mailhog_ready() {
  port_in_use 1025 && port_in_use 8025
}

docker_cmd() {
  if docker info >/dev/null 2>&1; then
    echo "docker"
    return 0
  fi
  if sudo -n docker info >/dev/null 2>&1; then
    echo "sudo docker"
    return 0
  fi
  return 1
}

run_docker_compose() {
  local cmd
  cmd="$(docker_cmd)" || return 1
  # shellcheck disable=SC2086
  $cmd compose -f "$ROOT/docker-compose.yml" "$@"
}

ensure_java() {
  if command -v javac >/dev/null 2>&1; then
    return 0
  fi

  local jdk_dir
  jdk_dir="$(ls -d "$HOME/.local"/jdk-* 2>/dev/null | head -1 || true)"
  if [ -n "$jdk_dir" ] && [ -x "$jdk_dir/bin/javac" ]; then
    export JAVA_HOME="$jdk_dir"
    export PATH="$JAVA_HOME/bin:$PATH"
    log "Using portable JDK at $JAVA_HOME"
    return 0
  fi

  log "JDK not found. Installing openjdk-21-jdk (sudo required)..."
  sudo apt-get update -qq
  sudo apt-get install -y openjdk-21-jdk
}

ensure_node() {
  if command -v npm >/dev/null 2>&1; then
    return 0
  fi

  local node_dir
  node_dir="$(ls -d "$HOME/.local"/node-v18.* 2>/dev/null | head -1 || true)"
  if [ -n "$node_dir" ] && [ -x "$node_dir/bin/npm" ]; then
    export PATH="$node_dir/bin:$PATH"
    log "Using portable Node at $node_dir"
    return 0
  fi

  log "npm not found. Installing npm (sudo required)..."
  sudo apt-get update -qq
  sudo apt-get install -y npm
}

setup_postgres() {
  if db_ready; then
    log "PostgreSQL baza 'sitapp' je spremna"
    return 0
  fi

  if port_in_use 5432; then
    log "Port 5432 je zauzet (sistemski PostgreSQL). Kreiram sitapp korisnika i bazu..."
    if ! sudo -u postgres psql -v ON_ERROR_STOP=1 <<'SQL'
DO $$
BEGIN
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'sitapp') THEN
    CREATE ROLE sitapp LOGIN PASSWORD 'sitapp';
  END IF;
END
$$;
SELECT 'CREATE DATABASE sitapp OWNER sitapp'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'sitapp')\gexec
GRANT ALL PRIVILEGES ON DATABASE sitapp TO sitapp;
SQL
    then
      die "Ne mogu da kreiram bazu. Pokreni ručno:

  sudo -u postgres psql -v ON_ERROR_STOP=1 <<'SQL'
  CREATE ROLE sitapp LOGIN PASSWORD 'sitapp';
  CREATE DATABASE sitapp OWNER sitapp;
  SQL"
    fi

    if db_ready; then
      log "PostgreSQL baza 'sitapp' je spremna"
      return 0
    fi
    die "Baza je kreirana, ali konekcija i dalje ne radi. Proveri pg_hba.conf."
  fi

  if run_docker_compose up -d postgres; then
    log "Čekam PostgreSQL (Docker)..."
    local i
    for i in $(seq 1 30); do
      if db_ready; then
        log "PostgreSQL (Docker) je spreman"
        return 0
      fi
      sleep 1
    done
    die "PostgreSQL kontejner nije spreman na vreme. Proveri: docker compose logs postgres"
  fi

  die "PostgreSQL nije dostupan. Instaliraj PostgreSQL ili pokreni Docker."
}

setup_mailhog() {
  if mailhog_ready; then
    log "MailHog je spreman (portovi 1025 i 8025)"
    return 0
  fi

  if port_in_use 1025 && ! port_in_use 8025; then
    warn "Port 1025 je zauzet, ali MailHog UI (8025) nije dostupan."
  fi

  if run_docker_compose up -d mailhog; then
    log "MailHog pokrenut preko Docker-a"
    return 0
  fi

  if ! groups "$USER" | grep -q '\bdocker\b'; then
    warn "Docker nije dostupan. Email je isključen u dev profilu (backend loguje umesto slanja)."
    warn "Za pravi MailHog: sudo usermod -aG docker $USER, odjavi se, pa: docker compose up -d mailhog"
  else
    warn "MailHog nije pokrenut. Email je isključen u dev profilu (backend loguje umesto slanja)."
    warn "Za MailHog: docker compose up -d mailhog"
  fi
}

log "SitApp dev setup"

ensure_java
ensure_node

log "Baza podataka"
setup_postgres

log "Email (MailHog)"
setup_mailhog

log "Frontend zavisnosti"
cd "$ROOT/frontend"
npm install

echo
log "Setup završen."
echo
echo "Pokreni backend (terminal 1):"
echo "  bash scripts/start-backend.sh"
echo
echo "Pokreni frontend (terminal 2):"
echo "  bash scripts/start-frontend.sh"
echo
echo "URL-ovi:"
echo "  Aplikacija: http://localhost:4200"
echo "  API:        http://localhost:8080/api/health"
echo "  MailHog:    http://localhost:8025"
echo "  Admin:      admin / admin123"
