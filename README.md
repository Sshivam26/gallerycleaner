# Swish

**Clean your gallery with a swipe.** Swish is an Android app that shows your photos one at a time as a card stack: swipe left to delete, right to keep, up to move. It is built with Jetpack Compose and Material 3 Expressive, on a true-black (AMOLED) canvas that picks up your phone's system accent colour.

<p align="center">
  <img src="docs/screenshots/home.png" width="240" alt="Home">
  &nbsp;
  <img src="docs/screenshots/swipe.png" width="240" alt="Swiping through photos">
  &nbsp;
  <img src="docs/screenshots/library.png" width="240" alt="Library of months">
</p>

<sub>Screenshots use the built-in demo photos.</sub>

## Features

- **Swipe to sort.** Left = delete, right = keep, up = move (picker coming). A drag past a threshold or a quick fling commits; otherwise the card springs back. Haptics at the threshold and on commit.
- **Safe by design.** Swiping never deletes anything. Photos collect in a **review pile**, and only when you confirm does Swish send the whole batch to the system trash (Android 11+, one dialog, recoverable for about 30 days).
- **Undo.** The last card flies back in from the side it left.
- **Pick up where you left off.** Decisions are remembered, so you can clean a bit at a time.
- **Sort and scope.** Go through everything, or a single month or album. Order by newest, oldest, largest or random.
- **Library.** Months and albums as a checklist of tiles with progress bars.
- **RAW previews.** DNG and other RAW files show their embedded preview image.
- **Material You.** Colours come from your wallpaper / system accent. Pure black surfaces, Outfit and Figtree typography, expressive motion.
- **Demo mode.** Try the whole flow with generated artwork, no permissions needed.
- **Private.** No accounts, no network access, no analytics. Everything happens on the device.

## Install

Download the latest APK from the [Releases page](../../releases/latest) and open it on your phone (you may need to allow installs from your browser or file manager).

Requires Android 8.0 (API 26) or newer. Moving to the trash needs Android 11 or newer.

## Build from source

You need JDK 17 and the Android SDK (platform 35). Gradle 8.9 and Kotlin 2.0 do not run on JDK 21+ here, so point `JAVA_HOME` at a JDK 17.

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
.\gradlew.bat :app:assembleDebug
```

On macOS / Linux use `./gradlew :app:assembleDebug`. The APK lands in `app/build/outputs/apk/debug/`. Create a `local.properties` with `sdk.dir=...` if Gradle can't find your SDK (Android Studio does this for you).

### Signed release build

Copy your signing details into a git-ignored `keystore.properties` in the project root:

```properties
storeFile=/path/to/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Then run `./gradlew :app:assembleRelease`. Without that file the release build is produced unsigned.

## Tech

| | |
|---|---|
| Language / UI | Kotlin 2.0, Jetpack Compose, Material 3 (1.5 alpha, for the Expressive components) |
| Architecture | Single-activity, one `AndroidViewModel` exposing `StateFlow` |
| Images | Coil 2, with a `ContentResolver.loadThumbnail` fallback for RAW |
| Photos | MediaStore queries, `createTrashRequest` for deletion |
| Persistence | SharedPreferences for now (Room is planned) |
| Min / target SDK | 26 / 35 |

Code layout: `data/` (MediaStore, persistence), `model/` (plain data types), `ui/` (screens, swipe stack, components), `ui/theme/` (colours, type, shapes).

## Roadmap

Move-to-folder picker, videos, duplicate and similar-photo detection, screenshot and blurry-photo finders, Room persistence. See [PLAN.md](PLAN.md) for the longer plan.

## Contributing

Issues and pull requests are welcome. Please keep the design minimal, with no gamification, and keep deletion behind the review step.

## License

[MIT](LICENSE)

Swish is an independent project and is not affiliated with any other gallery-cleaning app.
