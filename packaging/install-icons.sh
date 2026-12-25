#!/bin/sh
# Installeer iconen: --user (standaard, naar ~/.local/share) of
# --system (naar /usr/share, alleen met sudo door de gebruiker zelf).
set -e
HERE=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
ICONS="$HERE/assets/icons"
MODE="${1:---user}"
case "$MODE" in
  --user)   PREFIX="$HOME/.local/share"; SUDO="" ;;
  --system) PREFIX="/usr/share";          SUDO="sudo" ;;
  *) echo "gebruik: install-icons.sh [--user|--system]"; exit 2 ;;
esac
for s in 16 22 24 32 48 64 128 256; do
  src="$ICONS/${s}x${s}/apps/thorcleanup.png"
  [ -f "$src" ] || continue
  $SUDO mkdir -p "$PREFIX/icons/hicolor/${s}x${s}/apps"
  $SUDO cp "$src" "$PREFIX/icons/hicolor/${s}x${s}/apps/thorcleanup.png"
done
$SUDO mkdir -p "$PREFIX/icons/hicolor/scalable/apps"
$SUDO cp "$ICONS/thorcleanup.svg" "$PREFIX/icons/hicolor/scalable/apps/thorcleanup.svg"
echo "Iconen geïnstalleerd onder $PREFIX/icons/hicolor"
if command -v gtk-update-icon-cache >/dev/null 2>&1; then
  $SUDO gtk-update-icon-cache -f -t "$PREFIX/icons/hicolor" || true
else
  echo "(gtk-update-icon-cache niet gevonden — overgeslagen, geen fout)"
fi
