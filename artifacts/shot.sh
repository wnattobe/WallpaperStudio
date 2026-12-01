#!/usr/bin/env bash
# Captures the S20 FE screen to artifacts/<name>.png and a viewable artifacts/<name>_small.png
set -u
SER="RF8T31E6J1J"
name="${1:?usage: shot.sh name}"
cd "$(dirname "$0")/.." || exit 1
adb -s "$SER" exec-out screencap -p > "artifacts/${name}.png"
ffmpeg -loglevel error -y -i "artifacts/${name}.png" -vf scale=620:-1 "artifacts/${name}_small.png"
echo "artifacts/${name}.png"
