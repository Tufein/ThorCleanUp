# ThorCleanUp voor Android

Kotlin + Jetpack Compose (Material3), single-activity, package
`com.thorcleanup.app`, minSdk 31, compile/targetSdk 35. Geen INTERNET-permissie,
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
app/src/test/.../rules/    ClassifierTest + SettingsThresholdTest (JUnit4)
tools/gen_legacy_icons.py  pure-Python rasterizer voor legacy launcher-PNGs
```

## Handtekening / distributie

`assembleRelease` is in dit project bewust met de debug-signing geconfigureerd
(`signingConfigs.debugSigning` verwijst naar `~/.android/debug.keystore`),
zodat de APK direct installeerbaar is. Voor distributie buiten deze machine
hoort er een eigen release-keystore gebruikt te worden; sleutels horen nooit
in de workspace of in git.
