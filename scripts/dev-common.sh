# Shared helpers for SitApp dev scripts. Source from other scripts:
#   ROOT=...; # shellcheck source=dev-common.sh
#   source "$(dirname "${BASH_SOURCE[0]}")/dev-common.sh"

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

db_ready_host() {
  command -v psql >/dev/null 2>&1 \
    && PGPASSWORD=sitapp psql -h localhost -U sitapp -d sitapp -c 'SELECT 1' >/dev/null 2>&1
}

db_ready_docker() {
  local cmd
  cmd="$(docker_cmd)" || return 1
  # shellcheck disable=SC2086
  $cmd compose -f "$ROOT/docker-compose.yml" exec -T postgres \
    pg_isready -U sitapp -d sitapp >/dev/null 2>&1
}

db_ready() {
  db_ready_host || db_ready_docker
}
