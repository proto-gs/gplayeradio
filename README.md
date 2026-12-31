# gplayeraudio

A minimalist, highly customizable local audio player for Android built with **Kotlin**, **Jetpack Compose**, and **AndroidX Media3 (ExoPlayer)**.

* [**gplayeraudio** on RuStore](https://www.rustore.ru/catalog/app/sound.gplayeraudio)
* [**gplayeraudio** on RuMarket](https://ruplay.market/apps/sound.gplayeraudio.ru) (appId - sound.gplayeraudio.ru)
* [**gplayeraudio** on APKPure](https://apkpure.com/ru/gplayeraudio-%E2%80%93-offline-music-and-mp3-player/sound.gplayeraudio)
* [**gplayeraudio** on GitHub -> Releases](https://github.com/proto-gs/gplayeradio/releases/tag/v2.6)

## Features

- **Monochrome & Adaptive Design:** Clean, high-contrast Light, Dark, and System themes built with Material 3.
- **Deep UI Customization:**
  - Multiple album art shapes (Rounded, Circle, Squircle, etc.) with optional vinyl-style rotation during playback.
  - Customizable progress slider styles (Wavy animated wave, Classic, Minimal).
  - Configurable floating bottom navigation bar and mini-player (scaling, marquee text, skip buttons, progress bar, and auto-hide on scroll).
- **Smart Media Library:**
  - Automatically scans local music tracks while filtering out voice messages and short system sounds.
  - Switch between List and Grid views, search in real time, and sort by date added, title, artist, or duration.
  - Automatic library refresh when new audio files are added to the device.
- **Full Playback Control:**
  - Background playback with system media notification integration and automatic pause when headphones are disconnected.
  - Gesture support for swiping tracks, expanding/dismissing the mini-player, and adjusting playback speed (`0.75x` – `2.0x`), shuffle, and repeat modes.
  - Responsive layout tailored for both phones and tablets/landscape mode.
- **Bilingual Interface:** Built-in support for English and Russian languages.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3
- **Media Engine:** AndroidX Media3 (`ExoPlayer`, `MediaSessionService`)
- **Architecture:** MVVM (`ViewModel`, `StateFlow`, Kotlin Coroutines)

## Building from Source

To build and run this project, you will need **Android Studio** (or any compatible Kotlin/Gradle environment) and [Git](https://git-scm.com/).

1. Clone the repository:
   ```bash
   https://github.com/proto-gs/gplayeradio
   ```
2. Open **Android Studio** and select **File -> Open** (or **Get from VCS** on the welcome screen) and choose the cloned project folder.
3. Wait for Gradle sync to complete, then build and run the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.




