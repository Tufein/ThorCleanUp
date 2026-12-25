"""Regeldefinities als data + XDG-resolver.

--root overschrijft de home-basis (voor tests/demo): home, cache, data,
config, Downloads, Trash, quarantaine en logs worden dan relatief aan
die map bepaald en raken het echte systeem nooit.
"""
import os
from dataclasses import dataclass
from pathlib import Path

from thorcleanup.models import RiskLevel, Rule

# --- SAFE: automatisch na preview/bevestiging, naar prullenbak.
# --- REVIEW: alleen na handmatige selectie / --include-review.
# --- NEVER: harde denylist (zie safety.py), nooit selecteerbaar.

RULES = [
    Rule("thumbnails", "Thumbnails (cache/thumbnails)", RiskLevel.SAFE, 30,
         note="Freedesktop Thumbnail Standard; altijd opnieuw genereerbaar",
         patterns=("thumbnails/**",)),
    Rule("browser_cache", "Browser-cache (alleen cache-submappen)", RiskLevel.SAFE, 7,
         note="Alleen cache2/Cache/Code Cache/GPUCache; nooit profiel, cookies of history",
         patterns=("mozilla/firefox/*/cache2", "google-chrome/*/Cache",
                   "chromium/*/Cache")),
    Rule("junk_cross_os", "Cross-OS rommel (.DS_Store/Thumbs.db)", RiskLevel.SAFE, 0,
         note="Onzinbestanden van macOS/Windows; worden opnieuw aangemaakt",
         patterns=("**/.DS_Store", "**/Thumbs.db")),
    Rule("rotated_logs_home", "Geroteerde logs in home (*.log.1/*.log.gz/...)", RiskLevel.SAFE, 30,
         note="Lopende *.log wordt NOOIT aangeraakt",
         patterns=("*.log.1", "*.log.gz", "*.log.<datum>")),
    Rule("cargo_registry", "Cargo registry cache/src", RiskLevel.SAFE, 30,
         note="NOOIT ~/.cargo/bin, config.toml of credentials.toml",
         patterns=(".cargo/registry/cache", ".cargo/registry/src")),
    Rule("download_partials", "Onvolledige downloads (*.crdownload/*.part/*.download)",
         RiskLevel.SAFE, 7,
         note="Alleen als niet open; bij twijfel REVIEW",
         patterns=("*.crdownload", "*.part", "*.download")),
    # REVIEW
    Rule("cache_unknown", "Overige cache per app (~/.cache/*)", RiskLevel.REVIEW, 30,
         note="App kan nog lopen; alleen na selectie"),
    Rule("broken_symlinks", "Kapotte symlinks", RiskLevel.REVIEW, 0,
         note="Bewust dangling bestaat; nooit bulk-auto. Alleen de link zelf naar trash"),
    Rule("empty_dirs", "Lege mappen", RiskLevel.REVIEW, 30,
         note="Nooit de root zelf, nooit systeem"),
    Rule("junk_editor", "Editor-rommel (*.tmp/*.bak/*~/*.swp/...)", RiskLevel.REVIEW, 7,
         note="Kan de laatste goede kopie zijn!"),
    Rule("desktop_ini", "desktop.ini (Windows mapweergave)", RiskLevel.REVIEW, 7,
         note="Bevat mapweergave-instellingen"),
    Rule("duplicates", "Duplicaten (zelfde SHA-256)", RiskLevel.REVIEW, 7,
         note="Hash-bewijs; oudste originele kopie behouden, gebruiker selecteert"),
    Rule("large_old", "Grote oude bestanden (>1 GiB, >90 dagen)", RiskLevel.REVIEW, 90,
         min_size_bytes=1024 ** 3, note="Groot != rommel; alleen tonen"),
    Rule("dev_artifacts", "Dev-artefacten (node_modules/.venv/__pycache__/dist/target/.next)",
         RiskLevel.REVIEW, 7, note="Alleen als map; naar quarantaine aanbevolen"),
    Rule("downloads_installers", "Installers in Downloads (*.iso/*.img/*.deb/...)", RiskLevel.REVIEW, 90,
         note="Alleen in ~/Downloads"),
    Rule("orphaned_appdata", "Wees-appdata (~/.config/<app>, ~/.local/share/<app>)", RiskLevel.REVIEW, 90,
         note="Alleen als app aantoonbaar niet geïnstalleerd is én >90 dagen; conservatief"),
    Rule("core_dumps_home", "Core dumps in home (~/core, core.<pid>)", RiskLevel.REVIEW, 7),
    Rule("trash_contents", "Inhoud van eigen prullenbak", RiskLevel.REVIEW, 0,
         note="Alleen tonen; leegmaken is een aparte expliciete actie"),
    Rule("external_suggestions", "Externe tools/commando's (pip/npm/uv/go/apt/journal/tmpfiles)",
         RiskLevel.REVIEW, 0,
         note="Alleen tonen, NOOIT zelf uitvoeren"),
    Rule("stale_locks", "Verouderde locks (*.lock/*.pid)", RiskLevel.REVIEW, 1,
         note="Alleen als PID aantoonbaar dood; NOOIT apt/dpkg-locks"),
    # NEVER = pseudocategorie voor de rapportage (zie safety.DENYLIST).
    Rule("never", "NOOIT (denylist: systeem/geheimen/te jong/buiten root)", RiskLevel.NEVER, 0,
         note="Harde denylist; wint altijd en is nooit selecteerbaar"),
]

RULE_BY_ID = {r.id: r for r in RULES}


@dataclass
class HomeContext:
    home: Path
    cache: Path
    data: Path
    config: Path
    downloads: Path
    trash: Path
    quarantine: Path
    logs: Path
    root_override: bool = False

    @property
    def root(self):
        return self.home


def resolve_context(root=None):
    """HomeContext op basis van --root (demo/test) of echte XDG-locaties."""
    if root:
        home = Path(root).expanduser().resolve(strict=False)
        cache = home / ".cache"
        data = home / ".local" / "share"
        config = home / ".config"
        downloads = home / "Downloads"
        return HomeContext(
            home=home, cache=cache, data=data, config=config,
            downloads=downloads,
            trash=data / "Trash",
            quarantine=data / "thorcleanup" / "quarantine",
            logs=home / ".thorcleanup-logs",
            root_override=True,
        )
    home = Path.home()
    xdg_cache = os.environ.get("XDG_CACHE_HOME")
    xdg_data = os.environ.get("XDG_DATA_HOME")
    xdg_config = os.environ.get("XDG_CONFIG_HOME")
    cache = Path(xdg_cache).expanduser() if xdg_cache else home / ".cache"
    data = Path(xdg_data).expanduser() if xdg_data else home / ".local" / "share"
    config = Path(xdg_config).expanduser() if xdg_config else home / ".config"
    return HomeContext(
        home=home, cache=cache, data=data, config=config,
        downloads=home / "Downloads",
        trash=data / "Trash",
        quarantine=data / "thorcleanup" / "quarantine",
        logs=data / "thorcleanup" / "logs",
        root_override=False,
    )
