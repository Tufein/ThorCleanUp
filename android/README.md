# ThorCleanUp voor Android

Kotlin + Jetpack Compose (Material3), single-activity, package
`com.thorcleanup.app`, minSdk 31, compile/targetSdk 35. INTERNET alleen voor OTA-updates vanaf GitHub (geen analytics),
geen root/Shizuku/Accessibility, geen `QUERY_ALL_PACKAGES` of
`REQUEST_DELETE_PACKAGES`.

De kant-en-klare APK staat in de workspace-root: `../ThorCleanUp.apk`
(release-build, gesigneerd met de **debug-sleutel** — zie hieronder).

## Installeren (sideload)

1. Kopieer `ThorCleanUp.apk` naar je telefoon.
2. Sta "apps van onbekende bron" toe voor de app waarmee je het bestand opent
   (Bestanden/Chrome), of installeer via adb: `adb install ThorCleanUp.apk`.
3. Open ThorCleanUp en doorloop eventueel de voorbeeldmodus (3 stappen).

**Updates:** een latere versie moet met dezelfde handtekening zijn gesigneerd
om als update te kunnen installeren. Deze APK gebruikt de Android
*debug*-sleutel uit `~/.android/debug.keystore` (door Gradle aangemaakt, niet
meegeleverd). Bouw je zelf met dezelfde machine/sleutel, dan klopt de
handtekening; wissel je van sleutel, verwijder dan eerst de oude app.

## AYN Thor (v1.4.0)

Material 3 **landscape-first**, ontworpen voor de dual-screen AYN Thor maar
volledig toestelonafhankelijk: de layout stuurt uitsluitend op de *gemeten*
windowbreedte in dp (Compact <600, Medium 600–<840, Expanded ≥840), nooit op
een toestelmodel. Het bovenscherm (~833dp breed) krijgt een navigatierail en
waar zinvol twee panelen naast elkaar; het onderscherm (~538dp) de compacte
enkelkolom-layout met onderbalk. Gebruik beide schermen apart: verplaats de
app in Thor's **Screen Launch**-instellingen naar het scherm van je keuze —
de app overleeft verplaatsen en roteren (tab, selectie en filters blijven
behouden). De exacte schermafmetingen verschillen per firmware; verifieer ze
zelf met `adb shell wm size` / `wm density`.

**Gamepad/D-pad:** A (zuidelijke knop) = bevestigen/activeren, B = terug,
L1/R1 = vorige/volgende tab, linker stick = D-pad, rechterstick verticaal =
scroll/focus omhoog-omlaag. X/Y zijn contextacties per scherm (bijv. op
Resultaten: X = veilige selecteren, Y = sortering wisselen; op Opslag:
primaire/secundaire actie van de geselecteerde slice). Wie de knopstijl in
de Thor-instellingen op Nintendo zet, ziet de labels wisselen — de
zuidelijke knop blijft bevestigen. Bij aanwezige TalkBack (touch-exploration)
neemt het systeem de bediening over en blijft gamepad-capture uit.

**Roadmap (niet in v1.4.0):** een echte companion-weergave op het tweede
scherm (aparte activity via `launchDisplayId`) staat gepland als latere
spike; dat vereist toesteltesting en staat daarom bewust buiten deze release.

## Wat de app wél kan

- MediaStore scannen (afbeeldingen/video/audio/Downloads) met de
  SAFE/REVIEW/NEVER-regels; duplicaten via volledige SHA-256 (oudste kopie
  blijft behouden-voorgesteld).
- Items — na jouw bevestiging én het verplichte Android-systeemscherm —
  naar de systeemprullenbak verplaatsen (`MediaStore.createTrashRequest`),
  en vanuit het eigen actielog herstellen.
- Eigen cache van ThorCleanUp direct legen (eigen sandbox) en, alleen met
  "Alle bestanden"-toegang, `DCIM/.thumbnails` en `Pictures/.thumbnails`
  direct verwijderen (opnieuw aan te maken; geen prullenbak).
- Zelfgekozen mappen (SAF) doorzoeken als rapportage.
- Voorbeeldweergavemodus met nepgegevens: raakt niets op de telefoon aan.
- Cachegroottes van andere apps *tonen* (met opslaggebruik-toegang) met een
  knop naar de systeeminstellingen van die app.

## Eerlijke beperkingen (wat de app níét kan)

- ThorCleanUp ziet alleen de mediabibliotheek en de mappen die jij kiest. De caches en privébestanden van andere apps kan geen enkele gewone app lezen of wissen — Android blokkeert dat bewust.
- Deze cache kan ThorCleanUp niet zelf legen. Wis hem via Instellingen → Apps → [app] → Opslag → Cache wissen.
- Ook met 'Alle bestanden' blijven de privébestanden en caches van andere apps onzichtbaar. ThorCleanUp scant ze nooit.
- Verplaatst naar de prullenbak is niet gewist. Items blijven ±30 dagen herstelbaar; daarna wist Android ze automatisch.
- Alleen items die ThorCleanUp zelf verplaatste, zie je hier. Items in de prullenbak van de app Bestanden herstel je daar.
- Niet alles kon worden gelezen. Resultaten kunnen onvolledig zijn.
- SAF-items (zelfgekozen mappen) zijn in v1 **alleen rapportage**: er is geen
  prullenbak-API voor SAF en `DocumentFile.delete()` is permanent, dus die
  aanroep wordt bewust nooit gedaan.
- Geen leegmaken-knop voor de prullenbak: Android wist na ±30 dagen zelf, of
  jij leegt via de app Bestanden.
- `Android/data`, `Android/obb`, databases, sleutels en browserprivé zijn
  NOOIT: geteld als overgeslagen, nooit selecteerbaar (denylist wint altijd,
  ook in de actielaag).


## Talen / Languages / Sprachen

- **Nederlands:** volledig Nederlands via Instellingen → Taal of de
  systeemtaal; alle teksten, redenen, datums en leeftijden gelokaliseerd.
- **English:** fully English via Settings → Language or the system
  language; all texts, reasons, dates and ages localized.
- **Deutsch:** vollständig Deutsch über Einstellungen → Sprache oder die
  Systemsprache; alle Texte, Gründe, Daten und Alter lokalisiert.
  (EN = default `values/`, plus `values-nl/` en `values-de/`; 363 sleutels per taal, sleutelsets identiek.)

## v1.2.0 changelog

- Nieuwe prachtige UI: gradient-hero met opslagring op het Overzicht,
  vectoriconen i.p.v. emoji, ScreenHeader overal, wrap-proof rijen.
- Volledige i18n NL/EN/DE (zie hierboven).
- OTA-updates vanuit Instellingen → Updates (zie hieronder).
- Fix: "Alle bestanden" was niet te kiezen omdat de declaratie
  `MANAGE_EXTERNAL_STORAGE` in het manifest ontbrak. Nu gedeclareerd;
  de knop gebruikt een intent-keten (app-pagina → algemene pagina →
  app-details, nooit crash) en de onboarding-kaart heeft een hulpkaart
  "Lukt het niet?" met twee routes. Een sideload-APK mag dit declareren
  (Play-review geldt hier niet). Ook mét deze toegang blijven
  `Android/data`, `Android/obb` en privébestanden/caches van andere apps
  onzichtbaar — Android blokkeert dat bewust.

## v1.3.0 changelog

- Nieuw design v2: hero met dubbele ring (gebruik + winbaar), AMOLED-thema,
  tabnavigatie (Overzicht/Resultaten/Opslag/Meer) met scanstatusbalk,
  categorie-tinten per familie, illustraties voor lege staten en onboarding.
- Opslag-analyzer (tab Opslag): media-totalen per collectie, top-10 mappen
  (eerste 2 padcomponenten; tik opent Resultaten met pad als zoekfilter) en
  top-10 apps met totaal/cache en badge "niet gebruikt >30d" (ongeveer),
  alleen met opslaggebruik-toegang; zonder toegang geen fake cijfers.
- Perceptuele duplicaten via dHash (REVIEW-only, instelling standaard aan;
  cap 2000 nieuwste afbeeldingen) naast exacte SHA-256-duplicaten over alle
  media (onafhankelijk van classifier-candidates).
- Nieuwe categorieën: screenshots (Pictures/Screenshots, >28 d), grote
  video's (≥500 MB, >30 d; ≥1 GiB-video's alleen hier) en oude downloads
  (>90 d) — allemaal REVIEW.
- Gepland opschonen: wekelijkse WorkManager-taak (7 d, flex 12 u,
  batterij/dormant-constraints) die uitsluitend de eigen cache leegt en een
  melding stuurt; nooit MediaStore-deletes.
- Statische app-shortcuts (Scan/Prullenbak/Opslaganalyse) en widget-
  PREVIEWkaart in Meer (geen echte widget in v1.3).
- Nieuw app-icoon v2 (gradient-achtergrond, bliksem + hamerkop).

## OTA-updates

- Internet (`INTERNET`) wordt **alleen** gebruikt voor de updatecheck en
  APK-download vanaf GitHub Releases van `Tufein/ThorCleanUp`. Er wordt
  niets anders verstuurd; geen analytics/tracking.
- Check: `GET https://api.github.com/repos/Tufein/ThorCleanUp/releases/latest`
  (User-Agent `ThorCleanUp-Android`), parse `tag_name`/`body`/`assets`
  (asset `ThorCleanUp.apk`, optioneel `digest`/`size`). Automatisch max.
  1× per 24 uur bij app-start; handmatig in Instellingen → Updates.
- Download naar `cacheDir/updates/`, daarna verificatie vóór install:
  pakketnaam via `getPackageArchiveInfo` == eigen applicationId, nieuwere
  versie (pure `vergelijkVersies`-logica, unit-getest) en — indien de API
  een SHA-256-digest geeft — digest-match. Anders wordt het bestand niet
  aangeboden.
- Installatie: primair PackageInstaller Session API (FULL_INSTALL, commit
  met PendingIntent naar `InstallResultReceiver`); fallback
  `ACTION_VIEW` via FileProvider (`<applicationId>.fileprovider`, alleen
  `cache-path updates/`). Zonder installatietoestemming wijst de knop
  "Toestaan via Instellingen" naar `ACTION_MANAGE_UNKNOWN_APP_SOURCES`.
- Updates overschrijven alleen bij dezelfde handtekening: deze APK's zijn
  debug-gesigneerd (`~/.android/debug.keystore`); update dus vanaf dezelfde
  sleutel of verwijder eerst de oude app. Handmatig sideloaden blijft werken.

## Bouwen

Toolchain (user-space, geen sudo):

- JDK 21 (Temurin) in `~/tools/jdk21`
- Android cmdline-tools in `~/android-sdk/cmdline-tools/latest`
- SDK-pakketten: `platform-tools`, `platforms;android-35`, `build-tools;35.0.0`
- Gradle 8.13 (gecached in `~/.gradle/wrapper/dists/...`, wrapper gegenereerd)

```sh
cd android/
source ./env.sh          # JAVA_HOME, ANDROID_HOME, GRADLE_BIN
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleRelease   # debug-signing op release (installeerbaar + gekrompen)
# APK: app/build/outputs/apk/release/app-release.apk
```

`local.properties` (met `sdk.dir`) staat in `.gitignore` en hoort niet in git.
In Android Studio: open de map `android/`; de meegeleverde wrapper (8.13) en
de `env.sh`-paden wijzen naar dezelfde toolchain.

Versies: AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.10.01, Gradle 8.13.

## Structuur

```
app/src/main/java/com/thorcleanup/app/
  MainActivity.kt          single-activity, state-driven navigatie, scan/trash-launchers
  Model.kt                 Finding, categorieën, NL-formatters
  rules/Classifier.kt      pure SAFE/REVIEW/NEVER-regels + duplicatenlogica (unit-testbaar)
  scanner/Scanner.kt       MediaStore/SAF/File-scan (coroutine, stopbaar)
  trash/TrashActions.kt    directe delete (eigen domein) + MediaStore-trash + her-validatie
  data/Prefs.kt            SharedPreferences: instellingen, SAF-lijst, actielog
  data/FakeData.kt         nepgegevens voor de voorbeeldmodus
  ui/Theme.kt              Material3-tokens licht/donker
  ui/ScreensA.kt           onboarding, dashboard, resultaten, detail
  ui/ScreensB.kt           bevestiging, resultaat, prullenbak, instellingen
  ui/ScreensC.kt           Meer-hub + opslag-analyzer
  scanner/PerceptualHash.kt pure dHash-logica (REVIEW-only)
  analyzer/                opslag-aggregatie (puur) + MediaStore/UsageStats-loader
  schedule/                ScheduleCalc (puur) + CleanupWorker (alleen eigen cache)
app/src/test/.../rules/    ClassifierTest + SettingsThresholdTest (JUnit4)
tools/gen_legacy_icons.py  pure-Python rasterizer voor legacy launcher-PNGs
```

## Handtekening / distributie

`assembleRelease` is in dit project bewust met de debug-signing geconfigureerd
(`signingConfigs.debugSigning` verwijst naar `~/.android/debug.keystore`),
zodat de APK direct installeerbaar is. Voor distributie buiten deze machine
hoort er een eigen release-keystore gebruikt te worden; sleutels horen nooit
in de workspace of in git.
