#!/usr/bin/env bash
# One-time local dev setup for SitApp.
# Run from repo root: bash scripts/setup-dev.sh

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

echo "==> SitApp dev setup"

need_sudo=false

if ! command -v javac >/dev/null 2>&1; then
  echo "JDK not found (javac missing). Will install openjdk-21-jdk."
  need_sudo=true
fi

if ! command -v npm >/dev/null 2>&1; then
  echo "npm not found. Will install npm."
  need_sudo=true
fi

if ! docker compose ps >/dev/null 2>&1; then
  echo "Docker is not usable for current user (permission denied or not running)."
  echo "Will try local PostgreSQL instead of Docker."
  need_sudo=true
fi

if [ "$need_sudo" = true ]; then
  echo
  echo "Some steps need sudo. You may be prompted for your password."
  sudo apt-get update -qq
  if ! command -v javac >/dev/null 2>&1; then
    sudo apt-get install -y openjdk-21-jdk
  fi
  if ! command -v npm >/dev/null 2>&1; then
    sudo apt-get install -y npm
  fi
  if ! groups "$USER" | grep -q '\bdocker\b'; then
    echo "Adding $USER to docker group (log out/in afterward to use docker without sudo)."
    sudo usermod -aG docker "$USER" || true
  fi
fi

echo "==> Database"
if docker compose ps >/dev/null 2>&1; then
  echo "Starting PostgreSQL + MailHog via Docker..."
  docker compose up -d
  echo "Waiting for PostgreSQL..."
  until docker compose exec -T postgres pg_isready -U sitapp -d sitapp >/dev/null 2>&1; do
    sleep 1
  done
else
  echo "Using system PostgreSQL on localhost:5432"
  if ! PGPASSWORD=sitapp psql -h localhost -U sitapp -d sitapp -c 'SELECT 1' >/dev/null 2>&1; then
    echo "Creating sitapp role and database..."
    sudo -u postgres psql -v ON_ERROR_STOP=1 <<'SQL'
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
  fi
  echo "Note: MailHog is not running. Start Docker and run: docker compose up -d mailhog"
  echo "      Or install mail locally. Emails are only needed for registration approval flow."
fi

echo "==> Frontend dependencies"
cd "$ROOT/frontend"
if command -v npm >/dev/null 2>&1; then
  npm install
else
  NODE_DIR="$(ls -d "$HOME/.local"/node-v18.* 2>/dev/null | head -1 || true)"
  if [ -n "$NODE_DIR" ]; then
    export PATH="$NODE_DIR/bin:$PATH"
    npm install
  else
    echo "npm still unavailable. Install Node 18+ with npm and run: cd frontend && npm install"
    exit 1
  fi
fi

echo
echo "Setup complete."
echo
echo "Start backend (terminal 1):"
echo "  cd backend && ./mvnw spring-boot:run"
echo
echo "Start frontend (terminal 2):"
echo "  cd frontend && npm start"
echo
echo "URLs:"
echo "  App:     http://localhost:4200"
echo "  API:     http://localhost:8080/api/health"
echo "  MailHog: http://localhost:8025"
echo "  Admin:   admin / admin123"
