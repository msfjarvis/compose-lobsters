#! /usr/bin/env nix-shell
#! nix-shell -i bash -p oxipng python3
# shellcheck shell=bash

set -euo pipefail

# Pass an APK with application ID dev.msfjarvis.claw.android (not a debug or
# internal variant). Robomori, Maestro and adb must also be available on PATH.
if [[ $# -ne 1 || ! -f "${1:-}" ]]; then
  echo "Usage: $0 /path/to/claw.apk" >&2
  exit 1
fi
APK="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
FASTLANE_DIR="${SCRIPT_DIR}/../fastlane/metadata/android/en-US/images"
# nix-shell's private TMPDIR is removed on exit, including failure artifacts.
WORK_DIR="$(TMPDIR=/tmp mktemp -d)"
EMULATOR=""
SERIAL=""
SUCCESS=false

cleanup() {
  if [[ -n "${SERIAL}" ]]; then
    adb -s "${SERIAL}" shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null 2>&1 || true
  fi
  if [[ -n "${EMULATOR}" ]]; then
    robomori emulator stop "${EMULATOR}" || true
    robomori emulator delete "${EMULATOR}" || true
  fi
  if [[ "${SUCCESS}" == true ]]; then
    rm -rf "${WORK_DIR}"
  else
    echo "Screenshot capture failed; debug artifacts retained at ${WORK_DIR}" >&2
  fi
}
trap cleanup EXIT

capture_device() {
  local profile="$1" directory="$2" foldable="$3"
  local result theme counter flow_dir screenshot source
  local screenshots=(HottestPosts CommentsPage SavedPosts SearchPage SettingsPage TagFiltering)

  # Give each invocation its own emulator; never reuse or modify the user's devices.
  local name
  name="claw-screenshots-$(basename "${WORK_DIR}")-${directory}"
  robomori emulator create "${profile}" --name "${name}"
  EMULATOR="${name}"
  result="$(robomori emulator start "${EMULATOR}" --json)"
  SERIAL="$(printf '%s' "${result}" | python3 -c 'import json, sys; print(json.load(sys.stdin)["serial"])')"
  if [[ "${foldable}" == yes ]]; then
    robomori emulator unfold "${EMULATOR}"
  fi
  robomori app install "${APK}" --grant --device "${SERIAL}"
  robomori device controls animations off --device "${SERIAL}"
  mkdir -p "${WORK_DIR}/${directory}"

  adb -s "${SERIAL}" shell settings put global sysui_demo_allowed 1
  adb -s "${SERIAL}" shell am broadcast -a com.android.systemui.demo -e command enter
  adb -s "${SERIAL}" shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
  adb -s "${SERIAL}" shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1200

  counter=1
  for theme in off on; do
    robomori device controls dark-mode "${theme}" --device "${SERIAL}"
    robomori app launch dev.msfjarvis.claw.android --clear-data --quiet --device "${SERIAL}"
    flow_dir="${WORK_DIR}/${directory}-${theme}"
    mkdir -p "${flow_dir}"
    # Robomori holds Android UI automation for 30 seconds after its last action.
    sleep 35
    maestro test --udid "${SERIAL}" -e "SCREENSHOT_PROFILE=${directory}" --test-output-dir "${flow_dir}" "${SCRIPT_DIR}/../maestro/feature_graphic.yml"
    for screenshot in "${screenshots[@]}"; do
      source="$(find "${flow_dir}" -type f -path "*/takeScreenshot/${screenshot}.png")"
      if [[ ! -f "${source}" ]]; then
        echo "Expected exactly one ${screenshot}.png in ${flow_dir}" >&2
        return 1
      fi
      cp "${source}" "${WORK_DIR}/${directory}/$(printf '%02d' "${counter}").png"
      counter=$((counter + 1))
    done
  done
  oxipng -o 4 --strip safe --alpha -p -t 3 -r "${WORK_DIR}/${directory}/"

  adb -s "${SERIAL}" shell am broadcast -a com.android.systemui.demo -e command exit
  SERIAL=""
  robomori emulator stop "${EMULATOR}"
  robomori emulator delete "${EMULATOR}"
  EMULATOR=""
}

capture_device pixel-10 phoneScreenshots no
# The unfolded 8-inch Pixel foldable is the available small-tablet profile.
capture_device pixel-10-pro-fold sevenInchScreenshots yes
capture_device pixel-tablet tenInchScreenshots no

# Publish only once every capture succeeds, replacing obsolete numbered images.
for directory in phoneScreenshots sevenInchScreenshots tenInchScreenshots; do
  mkdir -p "${FASTLANE_DIR}/${directory}"
  rm -f "${FASTLANE_DIR}/${directory}"/*.png
  cp "${WORK_DIR}/${directory}/"*.png "${FASTLANE_DIR}/${directory}/"
done
SUCCESS=true
