#!/bin/sh
# Gebruikersinstallatie (NOOIT systeem-installatie forceren):
#  - iconen + .desktop naar ~/.local/share/...
#  - launcher ~/.local/bin/thorcleanup (Exec oplosbaar, verwijst naar repo)
#  - gtk-update-icon-cache/update-desktop-database/desktop-file-validate
#    alleen indien beschikbaar (geen crash als afwezig).
set -e
HERE=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)

mkdir -p "$HOME/.local/share/applications" "$HOME/.local/bin"
"$HERE/packaging/install-icons.sh" --user
cp "$HERE/packaging/thorcleanup.desktop" "$HOME/.local/share/applications/thorcleanup.desktop"

cat > "$HOME/.local/bin/thorcleanup" <<EOF
#!/bin/sh
# ThorCleanUp launcher (gegenereerd door install-user.sh)
PYTHONPATH="$HERE\${PYTHONPATH:+:\$PYTHONPATH}"
export PYTHONPATH
exec python3 -m thorcleanup "\$@"
EOF
chmod +x "$HOME/.local/bin/thorcleanup"
echo "Launcher: $HOME/.local/bin/thorcleanup (zorg dat ~/.local/bin in PATH staat)"

if command -v desktop-file-validate >/dev/null 2>&1; then
  desktop-file-validate "$HOME/.local/share/applications/thorcleanup.desktop" || true
else
  echo "(desktop-file-validate niet gevonden — overgeslagen, geen fout)"
fi
if command -v update-desktop-database >/dev/null 2>&1; then
  update-desktop-database "$HOME/.local/share/applications" || true
else
  echo "(update-desktop-database niet gevonden — overgeslagen, geen fout)"
fi
echo "Klaar. Start met: thorcleanup   (GUI)   of   python3 -m thorcleanup scan"
