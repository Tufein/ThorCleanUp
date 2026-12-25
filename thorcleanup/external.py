"""Externe tool-caches: in v1 alleen RAPPORT + eigenaar-commando's als REVIEW.

ThorCleanUp voert deze commando's NOOIT zelf uit en heeft geen root nodig.
De gebruiker blijft eigenaar van zijn pip/npm/uv/go-cache en van journal/apt.
"""
import os
import shutil
from pathlib import Path


def _dir_size(path):
    total = 0
    try:
        for dirpath, _dirs, files in os.walk(path, followlinks=False):
            for name in files:
                try:
                    total += os.lstat(Path(dirpath) / name).st_size
                except OSError:
                    pass
    except OSError:
        pass
    return total


def detect(ctx):
    """Retourneert suggesties: dicts met id/label/command/tool_geinstalleerd/cache_pad/cache_grootte/note."""
    home = ctx.home
    suggestions = []

    def _under_home(p):
        try:
            Path(p).resolve(strict=False).relative_to(Path(home).resolve(strict=False))
            return True
        except (ValueError, OSError):
            return False

    def add(cid, label, command, cache_path, note="", measure=False):
        tool_cmd = command.split()[0]
        # Grootte NOOIT meten voor systeemlocaties (/tmp, /var/...): dat zou
        # echte systeemscans zijn. Alleen eigenaar-caches onder home tellen.
        size = 0
        if measure and cache_path and _under_home(cache_path) and Path(cache_path).is_dir():
            size = _dir_size(cache_path)
        suggestions.append({
            "id": cid,
            "label": label,
            "command": command,
            "tool_installed": shutil.which(tool_cmd) is not None,
            "cache_path": str(cache_path) if cache_path else "",
            "cache_size": size,
            "note": note or f"Voer zelf uit: {command}",
        })

    pip_cache = os.environ.get("PIP_CACHE_DIR") or str(ctx.cache / "pip")
    add("pip", "pip-cache", "pip cache purge", pip_cache,
        "pip-cache (PIP_CACHE_DIR of ~/.cache/pip); alleen via pip zelf leegmaken", measure=True)
    npm_cache = (os.environ.get("npm_config_cache")
                 or str(home / ".npm"))
    add("npm", "npm-cache", "npm cache clean --force", npm_cache,
        "npm-cache (npm_config_cache of ~/.npm)", measure=True)
    add("pnpm", "pnpm-store", "pnpm store prune", os.environ.get("PNPM_HOME") or str(ctx.data / "pnpm"),
        "pnpm store (PNPM_HOME of ~/.local/share/pnpm)", measure=True)
    uv_cache = os.environ.get("UV_CACHE_DIR") or str(ctx.cache / "uv")
    add("uv", "uv-cache", "uv cache clean", uv_cache,
        "uv-cache (UV_CACHE_DIR of ~/.cache/uv)", measure=True)
    go_cache = os.environ.get("GOCACHE") or str(ctx.cache / "go-build")
    add("go", "go-buildcache", "go clean -cache", go_cache,
        "Go buildcache (GOCACHE of ~/.cache/go-build)", measure=True)
    cargo_home = os.environ.get("CARGO_HOME") or str(home / ".cargo")
    add("cargo", "cargo-broncode", "cargo-cache-voert-niets-zelf-uit", cargo_home,
        "Cargo: ThorCleanUp verwijdert alleen registry/cache+src als SAFE; "
        "overig via je eigen cargo-tooling. NOOIT ~/.cargo/bin.")
    # Systeem-suggesties: alleen tonen, nooit uitvoeren, geen root vanuit ThorCleanUp.
    add("journal", "systemd-journal", "journalctl --vacuum-time=14d", "/var/log/journal",
        "Journal alleen via journalctl --vacuum-time=14d verdunnen (eigenaar: systemd/journald)")
    add("apt", "APT-cache", "apt clean && apt autoclean", "/var/cache/apt/archives",
        "APT-cache: apt clean/autoclean met sudo, door jezelf")
    add("tmpfiles", "tmp-bestanden (systemd-tmpfiles)", "systemd-tmpfiles --clean /tmp", "/tmp",
        "/tmp en /var/tmp worden door ThorCleanUp NOOIT zelf gescand of verwijderd; "
        "alleen systemd-tmpfiles --clean (zie systemd.io/TEMPORARY_DIRECTORIES)")
    return suggestions
