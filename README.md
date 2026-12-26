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


## Talen / Languages / Sprachen

- **Nederlands:** ThorCleanUp is volledig in het Nederlands beschikbaar:
  alle schermen, redenen, datums en leeftijden volgen de taalkeuze in
  Instellingen → Taal (of de systeemtaal). De denylist wint altijd en
  verplaatsen naar de prullenbak (±30 dagen herstelbaar) gebeurt alleen
  na jouw bevestiging.
- **English:** ThorCleanUp is fully available in English: every screen,
  reason, date and age follows the language choice in Settings →
  Language (or the system language). The denylist always wins and moving
  to trash (±30 days restorable) only happens after your confirmation.
- **Deutsch:** ThorCleanUp ist vollständig auf Deutsch verfügbar: Jede
  Anzeige, jeder Grund, jedes Datum und jedes Alter folgt der
  Sprachauswahl in Einstellungen → Sprache (oder der Systemsprache). Die
  Denylist gewinnt immer, und das Verschieben in den Papierkorb (±30 Tage
  wiederherstellbar) geschieht nur nach Ihrer Bestätigung.

## Android v1.2.0 — wat is nieuw / what's new / was ist neu

- Prachtige nieuwe UI (gradient-hero, opslagring, vectoriconen) / Beautiful
  new UI / Neue, schöne Oberfläche.
- Drie talen: Nederlands, English, Deutsch (Instellingen → Taal) / Three
  languages / Drei Sprachen.
- OTA-updates: de app controleert GitHub Releases (Tufein/ThorCleanUp) op
  een nieuwe versie, downloadt en verifieert de APK (pakket + versie +
  optioneel SHA-256) en installeert via PackageInstaller. Internet wordt
  alleen hiervoor gebruikt; geen analytics/tracking. / OTA updates check
  GitHub Releases, download and verify the APK and install via
  PackageInstaller. Internet is only used for this; no analytics. /
  OTA-Updates prüfen GitHub Releases, laden die APK herunter und
  verifizieren sie und installieren über PackageInstaller. Internet wird
  nur hierfür verwendet; keine Analyse.
- Bugfix "Alle bestanden": de declaratie MANAGE_EXTERNAL_STORAGE ontbrak,
  waardoor de schakelaar in Android-instellingen onzichtbaar was. Nu
  gedeclareerd, met een robuuste intent-keten en hulpkaart in de app.
  Ook mét deze toegang blijven Android/data en privébestanden van andere
  apps onzichtbaar (Android blokkeert dat bewust). / Bugfix "All files":
  the MANAGE_EXTERNAL_STORAGE declaration was missing, making the toggle
  invisible in Android settings. Now declared, with a robust intent chain
  and help card. Even with this access, Android/data and other apps'
  private files stay invisible. / Bugfix „Alle Dateien“: Die Deklaration
  MANAGE_EXTERNAL_STORAGE fehlte, sodass der Schalter in den
  Android-Einstellungen unsichtbar war. Jetzt deklariert, mit robuster
  Intent-Kette und Hilfskarte. Auch mit diesem Zugriff bleiben
  Android/data und private Dateien anderer Apps unsichtbar.

### Alle bestanden / All files — waarom de schakelaar soms ontbreekt

Zonder `<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE">`
in het manifest verschijnt "Alle bestanden" nergens in de
instellingenlijst van de app — dat was de v1.0.0-bug. Een sideload-APK mag
deze permissie gewoon declareren (alleen de Play Store zou er review voor
eisen; dat speelt hier niet). Routes om hem aan te zetten: (A) de knop in
de app opent direct de instellingenpagina van ThorCleanUp; (B) handmatig:
Instellingen → Apps → ThorCleanUp → Alle bestanden / Bijzondere
app-toegang > Alle bestanden → aanzetten (naam verschilt per toestel).

### OTA-updates (Android)

Instellingen → Updates toont de huidige versie en de laatste controle.
Automatisch wordt hoogstens één keer per 24 uur gecontroleerd; handmatig
controleren kan altijd. Bij een nieuwe versie: Downloaden (met
voortgangsbalk), daarna Installeren. Android vraagt onderweg toestemming
(`REQUEST_INSTALL_PACKAGES`); de app vraagt die via een knop naar
Instellingen. Om een oude versie te overschrijven moet de nieuwe APK met
dezelfde handtekening zijn gesigneerd (deze APK's zijn met de
debug-sleutel gesigneerd — bouw/update dus vanaf dezelfde machine/sleutel,
anders eerst de oude app verwijderen). Geen nieuwe versie? Handmatig
sideloaden van ThorCleanUp.apk vanaf GitHub Releases blijft altijd werken.

## Android v1.3.0 — wat is nieuw / what's new / was ist neu

- **Nieuw design v2 / New design v2 / Neues Design v2:** hero met dubbele
  ring, AMOLED-thema (puur zwart), traversale navigatie met tabbalk
  (Overzicht/Resultaten/Opslag/Meer), categorie-tinten en illustraties.
  / AMOLED theme (pure black), tab navigation, category tints. /
  AMOLED-Design (reines Schwarz), Tab-Navigation, Kategorie-Farben.
- **Opslag-analyzer / Storage analyzer / Speicheranalyse:** media-totalen,
  grootste mappen en app-formaten; tik op een map opent de resultaten met
  dat pad als zoekfilter. / tap a folder to open it in Results. /
  Tippen Sie auf einen Ordner, um ihn in den Ergebnissen zu öffnen.
- **Lijkende foto's (dHash) / Look-alike photos / Ähnliche Fotos:** vindt
  foto's die erg op elkaar lijken (REVIEW, nooit automatisch); uit te
  zetten in Instellingen. / REVIEW only, never automatic. /
  Nur zur Prüfung, nie automatisch.
- **Exacte duplicaten vollediger / More complete exact duplicates /
  Vollständigere exakte Duplikate:** alle media worden gehasht, niet
  alleen eerdere kandidaten.
- **Nieuwe categorieën / New categories / Neue Kategorien:** screenshots,
  grote video's (≥500 MB, >30 d) en oude downloads (>90 d).
- **Gepland opschonen (eerlijk) / Scheduled cleanup (honest) /
  Geplantes Aufräumen (ehrlich):** wekelijks alleen de eigen cache legen
  plus een melding — nooit automatisch bestanden van anderen verplaatsen
  of wissen. / only own cache + notification, never others' files. /
  nur eigener Cache + Meldung, nie fremde Dateien.
- **App-shortcuts / App shortcuts / App-Verknüpfungen:** lang indrukken op
  het icoon: Scan starten, Prullenbak, Opslaganalyse.
- **Widget = preview:** de widgetkaart in Meer is een voorbeeld; de echte
  widget komt in een latere versie. / preview only. / nur Vorschau.

## Android v1.4.0 — AYN Thor / what's new / was ist neu

- **Landscape-first voor AYN Thor / for the AYN Thor:** Material 3-layout op
  gemeten windowbreedte: navigatierail + list-detail (Resultaten, Opslag)
  op brede schermen, compacte onderbalk op smalle schermen; beide schermen
  van de dual-screen handheld apart en verhuistolerant te gebruiken.
  / Rail + list-detail on wide windows, compact bar on narrow ones; both
  dual-screen displays usable separately and move-tolerant. /
  Navigation Rail + List-Detail auf breiten Fenstern, kompakte Leiste auf
  schmalen; beide Bildschirme getrennt und umzugstolerant nutzbar.
- **Gamepad-bediening / Gamepad controls / Gamepad-Steuerung:** A bevestigen,
  B terug, L1/R1 tabwissel, X/Y contextacties, stick = D-pad; focusringen en
  automatische startfocus. TalkBack neemt bij touch-exploration over.
  / A confirm, B back, L1/R1 switch tab, X/Y context actions, stick = D-pad. /
  A bestätigen, B zurück, L1/R1 Tabwechsel, X/Y Kontextaktionen, Stick = D-Pad.
- **Companion-scherm = roadmap:** een eigen tweede-schermweergave volgt als
  latere spike; v1.4.0 draait correct op elk scherm apart.
  / Companion display planned later; v1.4.0 runs correctly on each display. /
  Companion-Anzeige später geplant; v1.4.0 läuft korrekt auf jedem Display.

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
