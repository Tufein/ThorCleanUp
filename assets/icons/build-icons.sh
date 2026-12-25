#!/bin/sh
# Genereer PNGs (16..256) uit SVG. Voorkeur: rsvg-convert, dan inkscape,
# dan cairosvg (alleen dev-tool, GEEN runtime-dep), dan pure-Python fallback.
set -e
HERE=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
SIZES="16 22 24 32 48 64 128 256"
mkdir -p "$HERE/scalable/apps"
cp "$HERE/thorcleanup.svg" "$HERE/scalable/apps/thorcleanup.svg"

if command -v rsvg-convert >/dev/null 2>&1; then
  echo "rsvg-convert"
  for s in $SIZES; do
    mkdir -p "$HERE/${s}x${s}/apps"
    rsvg-convert -w "$s" -h "$s" "$HERE/thorcleanup.svg" -o "$HERE/${s}x${s}/apps/thorcleanup.png"
  done
elif command -v inkscape >/dev/null 2>&1; then
  echo "inkscape"
  for s in $SIZES; do
    mkdir -p "$HERE/${s}x${s}/apps"
    inkscape "$HERE/thorcleanup.svg" --export-type=png --export-filename="$HERE/${s}x${s}/apps/thorcleanup.png" -w "$s" -h "$s"
  done
elif python3 -c "import cairosvg" >/dev/null 2>&1; then
  echo "cairosvg"
  for s in $SIZES; do
    mkdir -p "$HERE/${s}x${s}/apps"
    python3 -c "import cairosvg,sys; cairosvg.svg2png(url=sys.argv[1], write_to=sys.argv[2], output_width=int(sys.argv[3]), output_height=int(sys.argv[3]))" \
      "$HERE/thorcleanup.svg" "$HERE/${s}x${s}/apps/thorcleanup.png" "$s"
  done
else
  echo "geen rsvg-convert/inkscape/cairosvg — pure-Python fallback (build-icons.py)"
  python3 "$HERE/build-icons.py"
fi
