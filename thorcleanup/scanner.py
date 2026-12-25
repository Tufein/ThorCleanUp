"""Scanner: volgt NOOIT symlinks, denylist wint altijd, /tmp wordt nooit gescand.

scan(rules, ctx, progress_cb=None) -> ScanResult
Loopt de home-root met os.scandir (followlinks=False) + lstat.
Paden die NOOIT zijn, worden geteld als overgeslagen (NEVER-rij in rapport)
en zijn nooit selecteerbaar/verplaatsbaar.
"""
import fnmatch
import os
import re
import shutil
import time
from pathlib import Path

from thorcleanup import duplicates as dup_mod
from thorcleanup import external as external_mod
from thorcleanup import safety
from thorcleanup.models import Finding, RiskLevel, ScanResult
from thorcleanup.rules import RULE_BY_ID

DEV_ARTIFACTS = {"node_modules", ".venv", "__pycache__", "dist", "target", ".next"}
JUNK_EDITOR = ("*.tmp", "*.bak", "*~", "*.swp", "*.swo", "*.orig", "*.rej")
PARTIAL_SUFFIXES = (".crdownload", ".part", ".download")
INSTALLER_SUFFIXES = (".iso", ".img", ".dmg", ".deb", ".rpm", ".appimage")
ROTATED_LOG_RE = re.compile(r"\.log(\.\d+.*|\.gz|\.\d{4}.*)$")
EXEMPT_YOUNG = {"thumbnails", "junk_cross_os", "stale_locks", "broken_symlinks"}


def _age_days(mtime, now):
    return (now - mtime) / 86400.0


def _dir_size(path):
    total = 0
    stack = [path]
    while stack:
        cur = stack.pop()
        try:
            with os.scandir(cur) as it:
                for entry in it:
                    try:
                        if entry.is_dir(follow_symlinks=False):
                            stack.append(entry.path)
                        else:
                            total += entry.stat(follow_symlinks=False).st_size
                    except OSError:
                        continue
        except OSError:
            continue
    return total


def _is_empty_dir(path):
    try:
        with os.scandir(path) as it:
            return next(it, None) is None
    except OSError:
        return False


def _read_pid(path):
    try:
        text = Path(path).read_text(encoding="utf-8", errors="ignore")[:64].strip()
        return int(text.split()[0]) if text else None
    except (OSError, ValueError, IndexError):
        return None


class _Scanner:
    def __init__(self, ctx, progress_cb=None, overrides=None):
        self.ctx = ctx
        self.home = ctx.home
        self.progress_cb = progress_cb or (lambda *a: None)
        self.overrides = overrides or {}
        self.result = ScanResult(roots=[str(self.home)])
        self.result.scanned_at = time.time()
        self.now = self.result.scanned_at
        self._seen_files = []  # (path, size) voor duplicaten
        self._dev_artifact_dirs = []

    def _min_age(self, rule):
        if "min_age_days" in self.overrides and rule.id not in EXEMPT_YOUNG:
            return self.overrides["min_age_days"]
        return rule.min_age_days

    def _too_young(self, category, mtime):
        rule = RULE_BY_ID[category]
        if _age_days(mtime, self.now) < self._min_age(rule):
            return True
        if category not in EXEMPT_YOUNG and _age_days(mtime, self.now) < 7 and "min_age_days" not in self.overrides:
            return True
        return False

    def _skip(self, reason, size=0):
        self.result.skipped[reason] = self.result.skipped.get(reason, 0) + 1
        self.result.denied_count += 1
        self.result.denied_size += size or 0

    def _add(self, path, category, size, mtime, reason, risk=None):
        rule = RULE_BY_ID[category]
        self.result.findings.append(Finding(
            path=Path(path), category=category, label=rule.label,
            risk=risk or rule.risk, size=size, mtime=mtime, reason=reason))

    # ---- categorisatie van één bestand/symlink ----
    def classify_file(self, path, st, is_symlink):
        size = st.st_size
        mtime = st.st_mtime
        parts = safety.relative_parts(path, self.home)
        name = path.name
        low = name.lower()

        # 1) Gebroken symlink: alleen de link zelf, nooit het doel volgen.
        if is_symlink and safety.is_broken_symlink(path):
            self._add(path, "broken_symlinks", size, mtime,
                      "Kapotte symlink (doel bestaat niet); alleen link naar trash")
            return  # symlink niet voor duplicaten/meer
        if is_symlink:
            # Nooit volgen: een intacte symlink is geen opruimkandidaat.
            self._skip("intacte symlink (nooit gevolgd)", size)
            return

        # 2) Harde denylist WINT altijd (geheimen, DB's, systeem, /tmp...).
        in_cache = parts[:1] == (".cache",)
        in_cargo_registry = parts[:3] == (".cargo", "registry", "cache") or \
            parts[:3] == (".cargo", "registry", "src")
        in_config = parts[:1] == (".config",)
        in_local_share = parts[:2] == (".local", "share")
        if safety.is_hard_denied(path, root=self.home):
            self._skip(safety.deny_reason(path, root=self.home), size)
            return
        if in_config or in_local_share:
            # Alleen expliciete subregels (orphaned dirs, trash-inhoud) mogen hier;
            # gewone bestanden onder ~/.config|~/.local/share zijn NOOIT.
            self._skip(safety.deny_reason(path, root=self.home), size)
            return
        # Buiten toegestane root nooit.
        if not safety.under_allowed_root(path, [self.home]):
            self._skip("NOOIT: buiten toegestane root", size)
            return

        age = _age_days(mtime, self.now)

        # --- onderdelen die expliciet onder .cache horen ---
        if in_cache and len(parts) >= 2:
            sub = parts[1]
            if sub == "thumbnails":
                if not self._too_young("thumbnails", mtime):
                    self._add(path, "thumbnails", size, mtime,
                              "Thumbnail-cache >30 dagen; regenereerbaar")
                else:
                    self._skip("thumbnails te jong (<30 dagen)", size)
                return
            if self._is_browser_cache(parts):
                if not self._too_young("browser_cache", mtime):
                    self._add(path, "browser_cache", size, mtime,
                              "Browser-cache-submap >7 dagen (geen profiel/cookies/history)")
                else:
                    self._skip("browser_cache te jong (<7 dagen)", size)
                return
            # overige cache: REVIEW
            if not self._too_young("cache_unknown", mtime):
                self._add(path, "cache_unknown", size, mtime,
                          f"~/.cache/{sub} >30 dagen; app kan nog lopen")
            else:
                self._skip("cache_unknown te jong", size)
            return

        if in_cargo_registry:
            if not self._too_young("cargo_registry", mtime):
                self._add(path, "cargo_registry", size, mtime,
                          "~/.cargo/registry cache/src >30 dagen")
            else:
                self._skip("cargo_registry te jong", size)
            self._seen_files.append((path, size))
            return

        # --- junk_cross_os: geen leeftijd ---
        if name in (".DS_Store", "Thumbs.db"):
            self._add(path, "junk_cross_os", size, mtime,
                      "Cross-OS rommelbestand; wordt opnieuw aangemaakt")
            return

        # --- geroteerde logs (lopende *.log NOOIT) ---
        if ROTATED_LOG_RE.search(name) and not low.endswith(".log"):
            if not self._too_young("rotated_logs_home", mtime):
                self._add(path, "rotated_logs_home", size, mtime,
                          "Geroteerde log >30 dagen (lopende *.log blijft staan)")
                return
            self._skip("geroteerde log te jong", size)
            return

        # --- download partials ---
        if low.endswith(PARTIAL_SUFFIXES):
            if self._too_young("download_partials", mtime):
                self._skip("download-partial te jong (<7 dagen)", size)
                return
            if safety.looks_open(path):
                self._add(path, "download_partials", size, mtime,
                          "Lock ernaast gevonden: mogelijk nog open, daarom REVIEW",
                          risk=RiskLevel.REVIEW)
            else:
                self._add(path, "download_partials", size, mtime,
                          "Onvolledige download >7 dagen, geen lock ernaast")
            return

        # --- stale locks (nooit apt/dpkg) ---
        if low.endswith((".lock", ".pid")):
            if "dpkg" in path.parts or "apt" in path.parts:
                self._skip("NOOIT: apt/dpkg-lock", size)
                return
            if age < 1:
                self._skip("lock te jong (<1 dag)", size)
                return
            pid = _read_pid(path) if low.endswith(".pid") else None
            if low.endswith(".pid") and pid is not None:
                if safety.process_alive(pid):
                    reason = f"PID {pid} leeft nog (os.kill//proc) — niet aanbevolen"
                else:
                    reason = f"PID {pid} aantoonbaar dood (ProcessLookupError, geen /proc) — verouderd"
            else:
                reason = "Verouderde .lock >1 dag; controleer handmatig"
            self._add(path, "stale_locks", size, mtime, reason)
            return

        # --- editor-rommel ---
        if any(fnmatch.fnmatch(name, pat) for pat in JUNK_EDITOR):
            if self._too_young("junk_editor", mtime):
                self._skip("editor-rommel te jong (<7 dagen)", size)
            else:
                self._add(path, "junk_editor", size, mtime,
                          "Editor-backup >7 dagen; kan laatste goede kopie zijn!")
            return

        if low == "desktop.ini":
            if self._too_young("desktop_ini", mtime):
                self._skip("desktop.ini te jong (<7 dagen)", size)
            else:
                self._add(path, "desktop_ini", size, mtime,
                          "Windows mapweergave-instellingen (desktop.ini)")
            return

        # --- core dumps in home-root ---
        if (name == "core" or re.fullmatch(r"core\.\d+", name)) and len(parts) == 1:
            if not self._too_young("core_dumps_home", mtime):
                self._add(path, "core_dumps_home", size, mtime, "Core dump in home >7 dagen")
            else:
                self._skip("core dump te jong", size)
            return

        # --- installers in Downloads ---
        if parts[:1] == ("Downloads",) and low.endswith(INSTALLER_SUFFIXES):
            if not self._too_young("downloads_installers", mtime):
                self._add(path, "downloads_installers", size, mtime,
                          "Installer-image in ~/Downloads >90 dagen")
            else:
                self._skip("installer te jong (<90 dagen)", size)
            self._seen_files.append((path, size))
            return

        # --- minstens <7 dagen overal NOOIT (behalve exempt hierboven) ---
        if age < 7:
            self._skip("te jong (<7 dagen)", size)
            return

        # --- grote oude bestanden ---
        self._seen_files.append((path, size))
        min_size = self.overrides.get("min_size_bytes", RULE_BY_ID["large_old"].min_size_bytes)
        if size >= 1024 ** 3 and age > 90:
            self._add(path, "large_old", size, mtime,
                      "Groter dan 1 GiB én ouder dan 90 dagen; groot != rommel")
            return
        if "min_size_bytes" in self.overrides and size >= self.overrides["min_size_bytes"]:
            # Extra drempel via CLI/GUI: toon als REVIEW large_old-achtig.
            self._add(path, "large_old", size, mtime,
                      "Boven ingestelde minimale grootte")

    def _is_browser_cache(self, parts):
        # .cache/mozilla/firefox/*/cache2 ; google-chrome|chromium/*/Cache|Code Cache|GPUCache
        if len(parts) < 4 or parts[0] != ".cache":
            return False
        rest = parts[1:]
        if rest[0] == "mozilla" and len(rest) >= 4 and rest[1] == "firefox" and rest[3] == "cache2":
            return True
        if rest[0] in ("google-chrome", "chromium", "google-chrome-beta") and len(rest) >= 3 \
                and rest[2] in ("Cache", "Code Cache", "GPUCache"):
            return True
        return False

    def classify_dir(self, path, st):
        """Directories: alleen lege mappen, dev-artefacten, wees-appdata. Root zelf nooit."""
        parts = safety.relative_parts(path, self.home)
        if not parts:  # de root zelf
            return False
        name = path.name
        if name == ".git":
            # VCS-internals zijn nooit opruimkandidaten; niet afdalen
            # (voorkomt dat objecten e.d. als duplicaten e.d. worden gehashd).
            self._skip("NOOIT: .git-internals (VCS)", 0)
            return True
        mtime = st.st_mtime
        age = _age_days(mtime, self.now)

        # Wees-appdata: ~/.config/<app> of ~/.local/share/<app>, >90d, app niet gevonden.
        if len(parts) == 2 and parts[0] == ".config" or len(parts) == 3 and parts[:2] == (".local", "share"):
            app = parts[-1]
            if age > 90 and app not in ("thorcleanup", "Trash", "autostart") \
                    and shutil.which(app) is None:
                size = _dir_size(path)
                if not safety.is_hard_denied(path, root=self.home):
                    self._add(path, "orphaned_appdata", size, mtime,
                              f"Appmap '{app}' >90 dagen en geen binary gevonden via which()")
            return True  # --config/share boom niet verder als gewone bestanden scannen

        if parts == (".config",) or parts == (".local", "share"):
            # Exacte tussenniveaus: één niveau afdalen zodat <app>-kinderen
            # als wees-appdata beoordeeld kunnen worden; daaronder snoeien we.
            return False
        if parts[:2] == (".local", "share") or parts[:1] == (".config",):
            # Geen aparte bevinding hier; boom wordt beperkt doorgelopen
            # (trash-inhoud apart), gewone bestanden zijn NOOIT via classify_file.
            return True

        if name in DEV_ARTIFACTS:
            if age >= 7:
                self._add(path, "dev_artifacts", _dir_size(path), mtime,
                          f"Dev-artefactmap '{name}'; naar quarantaine aanbevolen")
            else:
                self._skip("dev-artefact te jong", 0)
            return True  # niet verder in deze boom zoeken (voorkomt dubbeltelling)

        # Lege mappen worden in walk() beoordeeld op het moment dat de map
        # toch al gescand wordt (scheelt een extra scandir per map).
        return False

    def walk(self):
        home = self.home
        stack = [home]
        # Trash-inhoud apart rapporteren (eigen Trash, REVIEW).
        self._scan_trash_contents()
        while stack:
            cur = stack.pop()
            self.progress_cb(str(cur))
            try:
                entries = list(os.scandir(cur))
            except (PermissionError, OSError) as exc:
                self.result.errors.append(f"Onleesbaar: {cur} ({exc.__class__.__name__})")
                self.result.skipped["onleesbaar"] = self.result.skipped.get("onleesbaar", 0) + 1
                continue
            if not entries and cur != home:
                # Lege map (nooit de root zelf): beoordelen met de listing die
                # we toch al hebben.
                try:
                    mtime = os.lstat(cur).st_mtime
                except OSError:
                    mtime = self.now
                if _age_days(mtime, self.now) > 30:
                    self._add(cur, "empty_dirs", 0, mtime, "Lege map >30 dagen")
                else:
                    self._skip("lege map te jong (<30 dagen)", 0)
            for entry in entries:
                p = Path(entry.path)
                try:
                    st = entry.stat(follow_symlinks=False)  # lstat: volgt NOOIT
                    is_link = entry.is_symlink()
                except (PermissionError, OSError) as exc:
                    self.result.errors.append(f"Onleesbaar: {p} ({exc.__class__.__name__})")
                    self.result.skipped["onleesbaar"] = self.result.skipped.get("onleesbaar", 0) + 1
                    continue
                # Nooit in symlink-mappen afdalen.
                try:
                    is_dir = entry.is_dir(follow_symlinks=False)
                except OSError:
                    is_dir = False
                if is_dir and not is_link:
                    prune = self.classify_dir(p, st)
                    if not prune:
                        stack.append(p)
                else:
                    self.classify_file(p, st, is_link)
        self._add_duplicates()
        self.result.external_suggestions = external_mod.detect(self.ctx)

    def _scan_trash_contents(self):
        files = self.ctx.trash / "files"
        if not files.is_dir():
            return
        stack = [files]
        while stack:
            cur = stack.pop()
            try:
                entries = list(os.scandir(cur))
            except OSError:
                continue
            for e in entries:
                p = Path(e.path)
                try:
                    if e.is_dir(follow_symlinks=False) and not e.is_symlink():
                        stack.append(p)
                    else:
                        st = e.stat(follow_symlinks=False)
                        self._add(p, "trash_contents", st.st_size, st.st_mtime,
                                  "Inhoud van eigen prullenbak; alleen tonen, "
                                  "leegmaken is aparte expliciete actie")
                except OSError:
                    continue

    def _add_duplicates(self):
        for group in dup_mod.find_duplicate_groups(self._seen_files):
            keeper = group["keeper"]
            for copy in group["copies"]:
                try:
                    mt = copy.lstat().st_mtime
                except OSError:
                    mt = self.now
                hard = f" (+{len(group['hardlinks'])} hardlink(s), niet verwijderbaar)" \
                    if group["hardlinks"] else ""
                self._add(copy, "duplicates", group["size"], mt,
                          f"Zelfde SHA-256 als oudste kopie {keeper} "
                          f"({group['sha256'][:12]}…); oudste behouden{hard}")


def scan(rules=None, ctx=None, progress_cb=None, overrides=None):
    """scan(rules, roots...) compat: rules mag RULES zijn of None; ctx is HomeContext.

    Voor flexibiliteit accepteert scan() ook scan(roots=[...])-stijl via ctx.
    """
    if ctx is None:
        from thorcleanup.rules import resolve_context
        ctx = resolve_context()
    s = _Scanner(ctx, progress_cb=progress_cb, overrides=overrides)
    s.walk()
    return s.result
