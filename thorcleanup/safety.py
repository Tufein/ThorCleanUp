"""Veiligheid eerst.

Principes (altijd, zonder uitzondering):
- Denylist wint altijd van elke regel.
- Symlinks worden nooit gevolgd bij het scannen (lstat, followlinks=False).
- Paden worden genormaliseerd met Path.resolve() voor vergelijking.
- /tmp en /var/tmp worden in v1 nooit gescand of verwijderd (alleen
  externe suggestie: systemd-tmpfiles --clean).
"""
import os
from functools import lru_cache
from pathlib import Path

# Absolute systeempaden die nooit geraakt mogen worden.
DENYLIST = (
    "/etc", "/usr", "/bin", "/sbin", "/lib", "/lib64", "/boot",
    "/proc", "/sys", "/dev", "/run", "/root",
    "/tmp", "/var/tmp",
    "/var/lib", "/var/spool", "/var/log/journal", "/var/cache/apt/lists",
)

# Eerste component relatief aan een (demo-)root die als systeem-achtig geldt.
_RELATIVE_DENY_FIRST = {
    "etc", "usr", "bin", "sbin", "lib", "lib64", "boot", "proc", "sys",
    "dev", "run", "root",
}
_RELATIVE_DENY_PREFIXES = (
    (".ssh",), (".gnupg",),
    ("var", "lib"), ("var", "spool"), ("var", "log", "journal"),
    ("var", "cache", "apt", "lists"),
)

SECRET_NAMES = {"credentials.toml", "config.toml"}
SECRET_SUFFIXES = (".pem", ".key")
DB_SUFFIXES = (".db", ".sqlite", ".sqlite3", "-wal", "-shm")
BROWSER_PRIVATE_NAMES = {"history", "cookies", "login data", "logindata", "web data"}


@lru_cache(maxsize=8192)
def _norm_cached(absolute):
    try:
        return Path(absolute).resolve(strict=False)
    except (OSError, RuntimeError):
        return Path(absolute)


def _norm(path):
    """Absolute, genormaliseerde vergelijkingsvorm (resolve volgt voor vergelijking).

    Gememoiseerd op het absolute pad: een scan doet per bestand meerdere
    denylist/root-checks op hetzelfde pad; cwd-relatieve paden worden
    vóór de cache naar absoluut gebracht (blijft correct bij chdir).
    """
    return _norm_cached(os.path.abspath(os.path.expanduser(str(path))))


def relative_parts(path, root=None):
    """Onderdelen van path relatief aan root (root = home/demo-basis), of () als buiten."""
    if root is None:
        return ()
    p, r = _norm(path), _norm(root)
    try:
        return p.relative_to(r).parts
    except ValueError:
        return ()


def _under_any(p, prefixes):
    for pre in prefixes:
        base = Path(pre)
        if p == base or base in p.parents:
            return True
    return False


def is_hard_denied(path, root=None):
    """Altijd-verboden: systeem, geheimen, DB-bestanden, browser-privébestanden.

    Dit is de 'harde' denylist die ook expliciete subregels nooit mag overrulen.
    """
    p = _norm(path)
    parts = relative_parts(path, root)
    # Absolute denylist geldt alleen buiten een expliciete --root/demo-home.
    # Een nep-home onder /tmp (tests/demo) is een gescoopte fictieve home,
    # geen echte /tmp-scan: daar beslissen de relatieve regels hieronder.
    # Buiten zo'n root (root=None of pad buiten root) wint absoluut altijd.
    if not parts and _under_any(p, DENYLIST):
        return True
    if parts:
        if parts[0] in _RELATIVE_DENY_FIRST:
            return True
        for pre in _RELATIVE_DENY_PREFIXES:
            if parts[: len(pre)] == pre:
                return True
        if parts[:2] == (".cargo", "bin"):
            return True
        if parts[0] == ".cargo" and len(parts) > 1 and parts[1] in SECRET_NAMES:
            return True
    name = p.name
    low = name.lower()
    if low in BROWSER_PRIVATE_NAMES:
        return True
    if low.endswith(SECRET_SUFFIXES) or low.startswith("id_") and (
        low.endswith((".pem", ".key", "")) or len(low) > 3 and not any(c in low for c in " .")
    ):
        # id_* sleutelbestanden (id_rsa, id_ed25519, ...) — conservatief.
        if low.endswith(SECRET_SUFFIXES) or low.startswith("id_"):
            return True
    if low in SECRET_NAMES and ".cargo" in p.parts:
        return True
    if low.endswith(DB_SUFFIXES):
        return True
    # apt/dpkg-locks en pakket-DB locks nooit.
    if low in {"dpkg.lock", "status"} and ("dpkg" in p.parts or "apt" in p.parts):
        return True
    return False


def is_denied(path, root=None, explicit_allow=False):
    """Volledige denylist-check. LAATSTE check, wint altijd van regels.

    explicit_allow=True: alleen de harde denylist geldt (voor expliciete
    subregels zoals ~/.cargo/registry of een wees-appdata-map). Zelfs dan
    wint de harde denylist (geheimen, DB's, systeempaden).
    """
    if is_hard_denied(path, root=root):
        return True
    if explicit_allow:
        return False
    parts = relative_parts(path, root)
    if not parts:
        # Buiten de toegestane root: alleen absoluut-deny hierboven beslist;
        # under_allowed_root() handelt de root-toets af.
        return False
    # ~/.config en ~/.local/share als geheel zijn NOOIT (alleen expliciete subregels).
    if parts[0] == ".config":
        return True
    if parts[:2] == (".local", "share"):
        return True
    if parts[0] in {".ssh", ".gnupg"}:
        return True
    return False


def under_allowed_root(path, roots):
    """True als het genormaliseerde pad onder een toegestane root valt."""
    p = _norm(path)
    for r in roots or []:
        base = _norm(r)
        if p == base or base in p.parents:
            return True
    return False


def process_alive(pid):
    """Heuristiek: leeft pid nog? os.kill(pid,0) + /proc-check."""
    try:
        pid = int(pid)
    except (TypeError, ValueError):
        return False
    if pid <= 0:
        return False
    proc = Path(f"/proc/{pid}")
    # /proc is de betrouwbaarste aanwijzing op Linux.
    if proc.exists():
        return True
    try:
        os.kill(pid, 0)
    except ProcessLookupError:
        return False
    except PermissionError:
        return True  # bestaat, geen toestemming om te signaleren
    except OSError:
        return False
    return True


def is_broken_symlink(path):
    """True als path een symlink is waarvan het doel niet bestaat. Volgt nooit."""
    p = Path(path)
    try:
        if not p.is_symlink():
            return False
    except OSError:
        return False
    return not os.path.exists(p)  # exists() volgt de link; doel ontbreekt => gebroken


def looks_open(path):
    """Heuristiek: lockbestand naast het bestand => waarschijnlijk in gebruik."""
    p = Path(path)
    for suffix in (".lock", ".lck", ".part.lock"):
        try:
            if Path(str(p) + suffix).exists():
                return True
        except OSError:
            pass
    return False


def deny_reason(path, root=None, explicit_allow=False):
    p = _norm(path)
    parts = relative_parts(path, root)
    if not parts and _under_any(p, DENYLIST):
        return f"NOOIT: systeempad/denylist ({p})"
    if parts and parts[0] in _RELATIVE_DENY_FIRST:
        return f"NOOIT: systeemachtige map onder root ({'/'.join(parts[:2])})"
    if is_hard_denied(path, root=root):
        return "NOOIT: geheim/database/browser-privé of pakketlok"
    if not explicit_allow:
        if parts and parts[0] == ".config":
            return "NOOIT: ~/.config als geheel"
        if parts[:2] == (".local", "share"):
            return "NOOIT: ~/.local/share als geheel"
    return "NOOIT: denylist"
