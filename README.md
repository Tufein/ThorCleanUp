# ThorCleanUp

**ThorCleanUp verwijdert nooit direct iets (`rm` bestaat in dit programma niet).**
Dry-run is standaard. Alles wat wordt opgeruimd gaat naar de
freedesktop-prullenbak of naar quarantaine en is volledig te herstellen.
De denylist wint altijd van elke regel, en symlinks worden nooit gevolgd.

> "ThorCleanUp nooit direct rm-en. Dry-run is standaard. Alles gaat naar
> freedesktop-prullenbak of quarantaine en is te herstellen. Denylist wint
> altijd. Symlinks worden nooit gevolgd."

## Snelstart

Geen pip-afhankelijkheden (stdlib-only runtime, Python ≥ 3.9).

```sh
# CLI (werkt altijd, ook zonder Tkinter/display)
python3 -m thorcleanup scan
python3 -m thorcleanup clean --category thumbnails          # dry-run preview, niets beweegt
python3 -m thorcleanup clean --yes --category thumbnails     # nu echt naar prullenbak
python3 -m thorcleanup trash-list
python3 -m thorcleanup restore --last 1                      # herstellen
python3 -m thorcleanup report                                # tabel + externe suggesties

# Demo zonder het echte systeem aan te raken (--root scopet home/cache/trash/log):
python3 -m thorcleanup scan --root /pad/naar/demo-home
```

GUI (Tkinter): `python3 -m thorcleanup` zonder argumenten.
Ontbreekt Tkinter (`python3-tk`), dan volgt een nette melding zonder
traceback: *"Tkinter niet geïnstalleerd — installeer python3-tk of gebruik
CLI: python3 -m thorcleanup scan"*.

Gebruikersinstallatie (iconen + `.desktop` + launcher in `~/.local/bin`):

```sh
./packaging/install-user.sh
# daarna: thorcleanup            (GUI, mits ~/.local/bin in PATH)
```

## SAFE / REVIEW / NEVER in het kort

- **SAFE** (automatisch na preview/bevestiging, naar trash): thumbnails
  (`~/.cache/thumbnails`, >30 d, regenereerbaar), alleen bekende
  browser-cache-submappen (>7 d — nooit profiel/cookies/history),
  `.DS_Store`/`Thumbs.db`, geroteerde logs in home (`*.log.1` enz., >30 d;
  lopende `*.log` nooit), `~/.cargo/registry/{cache,src}` (>30 d; nooit
  `~/.cargo/bin`/`credentials.toml`), onvolledige downloads (>7 d, alleen
  als niet open).
- **REVIEW** (alleen na handmatige selectie of `--include-review`):
  overige `~/.cache/*` (>30 d), kapotte symlinks (alleen de link zelf),
  lege mappen (>30 d), editor-rommel (`*.tmp/*.bak/*~/*.swp/...`, >7 d —
  kan je laatste goede kopie zijn!), `desktop.ini`, duplicaten met
  SHA-256-bewijs (oudste kopie behouden; hardlinks tellen niet),
  grote oude bestanden (>1 GiB en >90 d), dev-artefacten
  (`node_modules`, `.venv`, `__pycache__`, `dist`, `target`, `.next` —
  naar quarantaine aanbevolen), installer-images in `~/Downloads` (>90 d),
  wees-appdata (app aantoonbaar niet geïnstalleerd én >90 d), core dumps,
  verouderde locks (alleen als PID aantoonbaar dood; nooit apt/dpkg),
  inhoud van je eigen prullenbak (alleen tonen) en externe suggesties.
- **NEVER** (harde denylist, wordt geteld als overgeslagen en is nooit
  selecteerbaar): `/etc /usr /bin /sbin /lib /lib64 /boot /proc /sys /dev
  /run /root`, `/var/lib/**`, `/var/spool`, `/var/log/journal`,
  `/var/cache/apt/lists`, `~/.ssh`, `~/.gnupg` en sleutelbestanden,
  `~/.config` en `~/.local/share` als geheel (alleen expliciete subregels
  mogen, denylist wint), browserprofiel-history/cookies/login-data,
  databases (`*.db/*.sqlite*/-wal/-shm`), alles buiten toegestane roots,
  bestanden <7 dagen oud (behalve de expliciete thumbnails/junk-regels),
  en **`/tmp` + `/var/tmp`: in v1 nooit gescand of zelf verwijderd** —
  alleen de suggestie `systemd-tmpfiles --clean` wordt getoond.
- **Externe tools** (pip/npm/pnpm/uv/go caches, journal, apt, tmpfiles):
  v1 toont alleen rapport + het exacte eigenaar-commando
  (`pip cache purge`, `npm cache clean --force`, `uv cache clean`,
  `go clean -cache`, `journalctl --vacuum-time=14d`, `apt clean`,
  `systemd-tmpfiles --clean`) en **voert ze nooit zelf uit**. Geen root.

## Herstellen

```sh
python3 -m thorcleanup trash-list                  # naam, origineel pad, datum, grootte
python3 -m thorcleanup restore --last 1            # laatste N items
python3 -m thorcleanup restore --entry <naam>      # één item
python3 -m thorcleanup restore --all
```

Herstellen overschrijft nooit: bestaat het doel al, dan wordt het item
overgeslagen met een melding (het blijft veilig in de prullenbak staan).
Quarantaine (`~/.local/share/thorcleanup/quarantine/<tijd>/` met
`manifest.jsonl`) is analoog herstelbaar. Acties worden gelogd als JSONL in
`~/.local/share/thorcleanup/logs/thorcleanup.jsonl` (bij `--root`:
`<root>/.thorcleanup-logs/thorcleanup.jsonl`).

## Android (APK)

Er is ook een Android-versie (Kotlin + Jetpack Compose, Material3,
package `com.thorcleanup.app`, minSdk 31):

- **APK:** `ThorCleanUp.apk` in de workspace-root (release-build met
  debug-handtekening, direct te sideloaden) — of download hem van de
  GitHub Releases van dit project.
- **Broncode en uitleg:** zie [`android/README.md`](android/README.md)
  (installatie, wat de app wél/niet kan, bouwcommando's).
- Zelfde principes als de Linux-versie: dry-run standaard, denylist wint
  altijd, NOOIT-items nooit selecteerbaar, en verplaatsen gaat verplicht
  via de Android-systeemprullenbak (±30 dagen herstelbaar).
- ThorCleanUp ziet alleen de mediabibliotheek en de mappen die jij kiest. De caches en privébestanden van andere apps kan geen enkele gewone app lezen of wissen — Android blokkeert dat bewust.

## Tests

```sh
python3 -m unittest discover -s tests -v
```

Alle tests draaien in `TemporaryDirectory` met een nep-home en raken het
echte systeem nooit.

## Bronnen (beknopt)

- systemd tijdelijke mappen / tmpfiles: <https://systemd.io/TEMPORARY_DIRECTORIES/>
- Freedesktop Trash-spec en Thumbnail Standard (trash.info-indeling,
  `~/.cache/thumbnails`): <https://specifications.freedesktop.org/trash-spec/latest/>
  en <https://specifications.freedesktop.org/thumbnail-spec/latest/>
- pip cache (`pip cache purge`), npm cache (`npm cache clean --force`),
  Go buildcache (`go clean -cache`), uv cache (`uv cache clean`):
  docs van de respectievelijke tools.

## Status / eerlijke kanttekeningen

- GUI vereist Tkinter (`python3-tk`) én een display; zonder display werkt
  de CLI volledig. De GUI-code is hier niet visueel getest (geen
  tkinter/display in de bouwomgeving), wel syntax-gecontroleerd.
- "Systeem"-thema in de GUI is licht-terugval en als zodanig gelabeld.
- Pakket-eigendom (`dpkg -S`/`rpm -qf`) wordt conservatief benaderd via de
  denylist; er wordt nooit als root gewerkt.
