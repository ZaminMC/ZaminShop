#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-smoke}"

while IFS='=' read -r key value; do
  case "$key" in
    paper_version) latest_version="$value" ;;
    paper_java_version) latest_java="$value" ;;
  esac
done < <(bash scripts/ci/resolve-paper-build.sh latest)

case "${MODE}" in
  smoke)
    python3 - "${latest_version}" "${latest_java}" <<'PY'
import json
import sys

latest_version = sys.argv[1]
latest_java = sys.argv[2]
matrix = {
    "include": [
        {"label": "paper-1.8.8", "server_version": "1.8.8", "java": "8"},
        {"label": "paper-latest", "server_version": latest_version, "java": latest_java},
    ]
}
print(json.dumps(matrix))
PY
    ;;
  full)
    python3 - "${latest_version}" "${latest_java}" <<'PY'
import json
import sys

latest_version = sys.argv[1]
latest_java = sys.argv[2]
matrix = {
    "include": [
        {"label": "paper-1.8.8", "server_version": "1.8.8", "java": "8"},
        {"label": "paper-1.12.2", "server_version": "1.12.2", "java": "11"},
        {"label": "paper-1.16.5", "server_version": "1.16.5", "java": "16"},
        {"label": "paper-1.20.4", "server_version": "1.20.4", "java": "21"},
        {"label": "paper-latest", "server_version": latest_version, "java": latest_java},
    ]
}
print(json.dumps(matrix))
PY
    ;;
  *)
    printf 'Unknown matrix mode: %s\n' "${MODE}" >&2
    exit 1
    ;;
esac
