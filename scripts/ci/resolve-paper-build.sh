#!/usr/bin/env bash
set -euo pipefail

REQUESTED_VERSION="${1:-latest}"
USER_AGENT="${PAPER_USER_AGENT:-ZaminShop-CI/1.0 (https://github.com/ZaminMC/ZaminShop)}"
API_BASE="${PAPER_API_BASE:-https://fill.papermc.io/v3/projects/paper}"

project_json="$(curl -fsSL -H "User-Agent: ${USER_AGENT}" "${API_BASE}")"

resolve_latest_stable_version() {
  python3 - "$1" "$2" "$3" <<'PY'
import json
import re
import subprocess
import sys

payload = json.loads(sys.argv[1])
api_base = sys.argv[2]
user_agent = sys.argv[3]
versions = []
for group in payload.get("versions", {}).values():
    for version in group:
        if re.fullmatch(r"\d+(?:\.\d+)*", version):
            versions.append(version)

def sort_key(value: str):
    return tuple(int(part) for part in value.split("."))

for version in sorted(versions, key=sort_key, reverse=True):
    result = subprocess.run(
        [
            "curl",
            "-fsSL",
            "-H",
            "User-Agent: {}".format(user_agent),
            "{}/versions/{}/builds".format(api_base, version),
        ],
        check=True,
        capture_output=True,
        text=True,
    )
    builds = json.loads(result.stdout)
    if any(build.get("channel") == "STABLE" for build in builds):
        print(version)
        break
else:
    raise SystemExit("No Paper version with a stable build was found")
PY
}

resolve_java_version() {
  python3 - "$1" <<'PY'
import sys

parts = [int(part) for part in sys.argv[1].split(".")]

if parts[0] >= 26:
    print("25")
elif parts[0] == 1 and parts[1] <= 11:
    print("8")
elif parts[0] == 1 and parts[1] <= 16 and (len(parts) < 3 or parts[2] <= 4):
    print("11")
elif parts[0] == 1 and parts[1] == 16 and len(parts) >= 3 and parts[2] == 5:
    print("16")
elif parts[0] == 1 and 17 <= parts[1] <= 19:
    print("17")
elif parts[0] == 1 and 20 <= parts[1] <= 21:
    print("21")
else:
    raise SystemExit("Unsupported Paper version for runtime mapping: {}".format(sys.argv[1]))
PY
}

if [[ "${REQUESTED_VERSION}" == "latest" ]]; then
  PAPER_VERSION="$(resolve_latest_stable_version "${project_json}" "${API_BASE}" "${USER_AGENT}")"
else
  PAPER_VERSION="${REQUESTED_VERSION}"
fi

builds_json="$(curl -fsSL -H "User-Agent: ${USER_AGENT}" "${API_BASE}/versions/${PAPER_VERSION}/builds")"
build_info="$(python3 - "${builds_json}" <<'PY'
import json
import sys

builds = json.loads(sys.argv[1])
stable = next((build for build in builds if build.get("channel") == "STABLE"), None)
if stable is None:
    raise SystemExit("No stable Paper build found")

download = stable["downloads"]["server:default"]
print("paper_build={}".format(stable["id"]))
print("paper_download_url={}".format(download["url"]))
print("paper_download_name={}".format(download["name"]))
print("paper_sha256={}".format(download["checksums"]["sha256"]))
PY
)"

PAPER_JAVA_VERSION="$(resolve_java_version "${PAPER_VERSION}")"

printf 'paper_version=%s\n' "${PAPER_VERSION}"
printf 'paper_java_version=%s\n' "${PAPER_JAVA_VERSION}"
printf '%s\n' "${build_info}"
