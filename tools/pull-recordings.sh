#!/usr/bin/env bash
# Copies the recordings of the debug app to recordings/, which git ignores; see CONTRIBUTING.md.
#   nix develop -c tools/pull-recordings.sh
set -euo pipefail

app=io.github.liperium.opentuner.debug
folder=$(dirname "$0")/../recordings
mkdir -p "$folder"

names=$(adb shell "run-as $app ls files/recordings")
for name in ${names//$'\r'/}; do
    [ -e "$folder/$name" ] && continue
    adb exec-out "run-as $app cat files/recordings/$name" > "$folder/$name.part"
    mv "$folder/$name.part" "$folder/$name"
    echo "recordings/$name"
done
