#!/usr/bin/env bash
# Exercises the Provider Manager against the real APIs on the S20 FE.
#
# Keys are read from ~/.gradle/gradle.properties and pushed to the device in a
# temporary file, so no secret ever appears in an adb command line or in this
# script's output. Only the verification outcome is printed.
set -u
# Git Bash on Windows rewrites /data/... arguments into Windows paths; the device
# paths below must reach adb unchanged.
export MSYS_NO_PATHCONV=1
export MSYS2_ARG_CONV_EXCL='*'
SER="RF8T31E6J1J"
PROPS="${HOME}/.gradle/gradle.properties"
PKG="com.wallpaperstudio.app"
RECEIVER="$PKG/.QaTestReceiver"

read_prop() {
  grep -E "^$1=" "$PROPS" 2>/dev/null | head -1 | cut -d= -f2- | tr -d '\r\n'
}

save_file() {
  local provider="$1" name="$2"
  local key tmp remote
  key="$(read_prop "$name")"
  if [ -z "$key" ]; then
    echo "$provider: MISSING $name"
    return 1
  fi
  tmp="$(mktemp)"
  printf '%s' "$key" > "$tmp"
  # Streamed into the app's private dir through run-as: the value never shows up
  # as an argument, so adbd cannot echo it into logcat.
  adb -s "$SER" shell "run-as $PKG sh -c 'cat > files/pending_key'" < "$tmp" >/dev/null 2>&1
  rm -f "$tmp"
  remote="/data/user/0/$PKG/files/pending_key"
  adb -s "$SER" shell am broadcast -n "$RECEIVER" -a "$PKG.QA_PROVIDER_SAVE_FILE" \
    --es provider "$provider" --es path "$remote" >/dev/null 2>&1
  echo "$provider: key pushed (${#key} chars) and verified below"
}

broadcast() {
  adb -s "$SER" shell am broadcast -n "$RECEIVER" -a "$PKG.QA_PROVIDER_$1" \
    ${2:+--es provider "$2"} >/dev/null 2>&1
}

case "${1:-save}" in
  save)
    adb -s "$SER" logcat -c
    save_file smithsonian SMITHSONIAN_API_KEY
    save_file europeana EUROPEANA_API_KEY
    save_file harvard HARVARD_API_KEY
    ;;
  invalid)
    adb -s "$SER" logcat -c
    printf '%s' "definitely-not-a-valid-api-key-0000" |
      adb -s "$SER" shell "run-as $PKG sh -c 'cat > files/pending_key'" >/dev/null 2>&1
    adb -s "$SER" shell am broadcast -n "$RECEIVER" -a "$PKG.QA_PROVIDER_SAVE_FILE" \
      --es provider "$2" --es path "/data/user/0/$PKG/files/pending_key" >/dev/null 2>&1
    echo "sent an invalid key to $2"
    ;;
  delete)
    adb -s "$SER" logcat -c
    broadcast DELETE "$2"
    echo "deleted $2"
    ;;
  test)
    adb -s "$SER" logcat -c
    broadcast TEST "$2"
    echo "tested $2"
    ;;
  dump)
    adb -s "$SER" logcat -c
    broadcast DUMP
    echo "dumped"
    ;;
esac

sleep 20
adb -s "$SER" logcat -d | grep -E "WallpaperStudioQA.*provider_(save|test|delete|state|sources)" | sed 's/.*WallpaperStudioQA: //'
