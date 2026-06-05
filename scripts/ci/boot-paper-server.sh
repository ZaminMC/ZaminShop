#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <paper-version|latest> <plugin-jar>" >&2
  exit 1
fi

REQUESTED_VERSION="$1"
PLUGIN_JAR="$2"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TEMP_ROOT="${RUNNER_TEMP:-${TMPDIR:-/tmp}}"
WORK_ROOT="${WORK_ROOT:-${TEMP_ROOT}/zaminshop-paper-ci}"
LOG_ROOT="${LOG_ROOT:-${WORK_ROOT}/logs}"
BOOT_TIMEOUT_SECONDS="${BOOT_TIMEOUT_SECONDS:-240}"
USER_AGENT="${PAPER_USER_AGENT:-ZaminShop-CI/1.0 (https://github.com/ZaminMC/ZaminShop)}"

if [[ ! -f "${PLUGIN_JAR}" ]]; then
  echo "Plugin jar not found: ${PLUGIN_JAR}" >&2
  exit 1
fi

declare -A PAPER_INFO
while IFS='=' read -r key value; do
  PAPER_INFO["${key}"]="${value}"
# Use an explicit bash invocation so CI does not depend on executable bits being preserved by git on Windows.
done < <(bash "${SCRIPT_DIR}/resolve-paper-build.sh" "${REQUESTED_VERSION}")

SERVER_VERSION="${PAPER_INFO[paper_version]}"
SERVER_LABEL="paper-${SERVER_VERSION}"
SERVER_DIR="${WORK_ROOT}/${SERVER_LABEL}"
SERVER_JAR="${SERVER_DIR}/server.jar"
PLUGIN_DESTINATION="${SERVER_DIR}/plugins/$(basename "${PLUGIN_JAR}")"
LOG_FILE="${LOG_ROOT}/${SERVER_LABEL}.log"

rm -rf "${SERVER_DIR}"
mkdir -p "${SERVER_DIR}/plugins" "${LOG_ROOT}"
printf 'eula=true\n' > "${SERVER_DIR}/eula.txt"
cp "${PLUGIN_JAR}" "${PLUGIN_DESTINATION}"
curl -fsSL -H "User-Agent: ${USER_AGENT}" "${PAPER_INFO[paper_download_url]}" -o "${SERVER_JAR}"

JAVA_CMD="${JAVA_HOME}/bin/java"
if [[ ! -x "${JAVA_CMD}" ]]; then
  echo "JAVA_HOME is not configured for this job: ${JAVA_HOME:-<unset>}" >&2
  exit 1
fi

(
  cd "${SERVER_DIR}"
  # Older Paper/Spigot jars such as 1.8.8 reject `--nogui`, while `nogui` works across the supported range.
  "${JAVA_CMD}" -Xms512M -Xmx1024M -Dcom.mojang.eula.agree=true -jar "${SERVER_JAR}" nogui
) > "${LOG_FILE}" 2>&1 &
SERVER_PID=$!

cleanup() {
  if kill -0 "${SERVER_PID}" >/dev/null 2>&1; then
    kill "${SERVER_PID}" >/dev/null 2>&1 || true
    wait "${SERVER_PID}" >/dev/null 2>&1 || true
  fi
}
trap cleanup EXIT

deadline=$((SECONDS + BOOT_TIMEOUT_SECONDS))
enable_seen=0
ready_seen=0

while (( SECONDS < deadline )); do
  if grep -Eq '\[ZaminShop\].*ZaminShop v.* enabled' "${LOG_FILE}" 2>/dev/null; then
    enable_seen=1
  fi

  if grep -Eq '\[ZaminShop\].*Status: Ready' "${LOG_FILE}" 2>/dev/null; then
    ready_seen=1
  fi

  if grep -Eq 'NoClassDefFoundError|NoSuchMethodError|UnsupportedClassVersionError|UnsupportedMinecraftVersionException|Error occurred while enabling ZaminShop|Status: Unavailable|Disabling ZaminShop' "${LOG_FILE}" 2>/dev/null; then
    echo "Compatibility failure detected while booting ${SERVER_LABEL}. See ${LOG_FILE}" >&2
    exit 1
  fi

  if (( enable_seen == 1 && ready_seen == 1 )); then
    echo "ZaminShop enabled successfully on ${SERVER_LABEL}."
    exit 0
  fi

  if ! kill -0 "${SERVER_PID}" >/dev/null 2>&1; then
    wait "${SERVER_PID}" || true
    break
  fi

  sleep 2
done

if (( enable_seen == 0 || ready_seen == 0 )); then
  echo "ZaminShop did not fully enable on ${SERVER_LABEL}. See ${LOG_FILE}" >&2
  exit 1
fi
