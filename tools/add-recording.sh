#!/usr/bin/env bash
# Makes a small test recording from any audio file; see CONTRIBUTING.md.
#   nix-shell -p ffmpeg --run "tools/add-recording.sh input.m4a acoustic-guitar-steel-strings"
set -euo pipefail

if [ $# -ne 2 ]; then
    echo "usage: $0 <audio file> <name, such as acoustic-guitar-steel-strings>" >&2
    exit 1
fi
input=$1
output=$(dirname "$0")/../app/src/test/resources/recordings/$2.mp3
if [ -e "$output" ]; then
    echo "$output exists already" >&2
    exit 1
fi

wav=$(mktemp --suffix=.wav)
trap 'rm -f "$wav"' EXIT
ffmpeg -v error -y -i "$input" -map 0:a:0 -ac 1 -ar 48000 -c:a pcm_f32le "$wav"

# Encode near full scale, or a quiet recording would lose its detail. The test undoes the gain.
peak=$(ffmpeg -hide_banner -i "$wav" -af volumedetect -f null - 2>&1 | sed -n 's/.*max_volume: \(.*\) dB/\1/p')
gain=$(awk -v peak="$peak" 'BEGIN { g = -1 - peak; i = int(g); print (i > g ? i - 1 : i) }')

# Without the Xing header and ID3 tags, times are the same in the tests as in any player.
ffmpeg -v error -i "$wav" -af "volume=${gain}dB" -c:a libmp3lame -b:a 32k -cutoff 7000 \
    -map_metadata -1 -id3v2_version 0 -write_xing 0 -fflags +bitexact "$output"

echo "$output: $(stat -c %s "$output") bytes"
echo "gain = $gain"
