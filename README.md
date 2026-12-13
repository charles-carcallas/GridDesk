# GridDesk

![GridDesk beta](https://img.shields.io/badge/GridDesk-0.0.1--beta-1E8A4C)
![Android 10 or newer](https://img.shields.io/badge/Android-10%2B-15803d)
![Kotlin and Jetpack Compose](https://img.shields.io/badge/UI-Kotlin%20%2B%20Jetpack%20Compose-6941c6)
![Rust engine](https://img.shields.io/badge/engine-Rust-b45309)
[![MIT OR Apache-2.0](https://img.shields.io/badge/license-MIT%20OR%20Apache--2.0-475569)](#credits--license)

**GridDesk is an offline spreadsheet app built for Android tablets.** On a large screen, you can edit a formula above the grid, compare values across frozen columns and check totals in the status bar without leaving the worksheet.

![GridDesk tablet editor showing the Home ribbon, formula bar, formatted Household Budget sheet, chart, scrollbars and status bar](docs/images/tablet-editor-light.png)

GridDesk is the spreadsheet app in Desk Suite. Its Kotlin and Jetpack Compose interface adapts to landscape and portrait layouts. The Rust engine opens workbooks and calculates formulas on your device. No account is required.

## Tablet views

| Tablet Home & Pinned Folders | Dark Sheet & Live Selection Stats |
| :---: | :---: |
| ![GridDesk tablet Home screen with navigation rail, quick actions, folder pinning and recent workbooks](docs/images/tablet-home.png) | ![GridDesk tablet editor in Dark Sheet mode showing range selection stats in the status bar, preserved conditional formatting colors and chart contrast](docs/images/tablet-editor-dark.png) |

| Formulas, Sparklines & Charts |
| :---: |
| ![GridDesk Quarterly Sales Dashboard showing the Formulas ribbon, filtered table, data bars, sparklines, bar chart and pie chart](docs/images/tablet-formulas.png) |

## Working on a tablet

- **Find a workbook.** The landscape Home screen puts the Start and Settings navigation rail alongside search, quick actions and Browse Folders. Pin a folder through Android’s Storage Access Framework (SAF), browse its subfolders or star a recent workbook to add it to Favorites.
- **Keep tools within reach.** The collapsible ribbon has seven tabs — Home, Insert, Draw, Formulas, Data, Review and View. Use Tell Me to find a command, or collapse the ribbon to show more rows.
- **Edit formulas above the grid.** The name box shows the active cell or range. Use the function picker and live suggestions to build a formula, then confirm or cancel the edit.
- **Check a range at a glance.** Select several cells to see Count in the status bar. Numeric selections also show Sum, Average, Min and Max. Worksheet tabs, the current sheet number and zoom controls stay within reach.
- **Navigate large sheets.** Freeze rows or columns and drag either scrollbar to see a row or column badge. Pinch to zoom from 10% to 400%, or tap Reset for 100%. With a keyboard, use the arrow keys, Tab, Enter, Page Up, Page Down, Ctrl+Home and Ctrl+End.
- **Choose a sheet background.** In View, switch between Dark Sheet and Light Sheet independently of the app theme. Dark Sheet preserves explicit cell fills and adjusts text contrast on screen. It leaves workbook formatting, printing and PDF output unchanged.

At widths below 600 dp, GridDesk switches to a compact phone palette. The View tab also includes the sheet background toggle.

## Working with data

Start with a blank workbook or try the **Household Budget** template to explore formulas and a chart. You can sort and filter tables, apply number formats, insert charts and pictures, draw on a sheet and review comments. Share a workbook as `.xlsx`, export the active sheet as a PDF or print through Android.

### File compatibility

| Format | What GridDesk supports |
| --- | --- |
| `.xlsx` | Open, edit and save. GridDesk can update the original when Android grants write access. Use Save As to make a copy. |
| `.csv`, `.tsv` | Import delimited text into cells. Save edits and formatting in a new `.xlsx` workbook. |
| `.ods` | Import data only. Formulas become their last saved results and no longer recalculate. Formatting, charts and images are omitted. |
| `.xls` | Import Excel 97–2003 (BIFF8) data and supported formulas. Formatting, charts and macros are omitted. Encrypted and older pre-BIFF8 files are unsupported. |

GridDesk saves imported workbooks as `.xlsx` copies. Keep the source file and check complex formulas and formatting after conversion.

## Build an Android APK

GridDesk requires Android 10 (API 29) or newer and targets API 36. The release application ID is `com.desksuite.griddesk`. Debug builds use `com.desksuite.griddesk.debug`.

Install JDK 17 or newer, Android SDK Platform 37, Android NDK `29.0.14206865` and [rustup](https://rustup.rs/). Set `ANDROID_HOME` to your Android SDK directory. The [Rust toolchain file](rust-toolchain.toml) pins Rust 1.99.0 and the Android targets.

From the repository root, install the pinned tools, run the Android unit tests and build for a 64-bit ARM tablet.

```sh
rustup toolchain install
cargo install cargo-ndk --version 4.1.2 --locked
cd apps/gridcraft-android/android
./gradlew testDebugUnitTest
./gradlew assembleRelease -Pgridcraft.abis=arm64-v8a
```

On Windows PowerShell, use these two commands for the Gradle steps.

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleRelease "-Pgridcraft.abis=arm64-v8a"
```

Gradle builds the Rust engine with cargo-ndk, generates the Kotlin bindings with UniFFI and bundles open fonts. The first build needs internet access for dependencies and fonts. The Android project retains the upstream directory and Gradle property names.

The release APK is written to `apps/gridcraft-android/android/app/build/outputs/apk/release/app-release.apk`. Without a configured release keystore, Gradle signs local release builds with the debug key for device testing. Use a private release key for distribution.

For a debug APK with both ARM64 and x86-64 emulator support, run `./gradlew assembleDebug` or `.\gradlew.bat assembleDebug` in the Android project directory.

## Credits & License

GridDesk is a fork of [GridCraft for Android](https://github.com/bearcraft-studios/gridcraft-android) by the ArtCraft Team and GridCraft contributors. Its Rust spreadsheet engine comes from [GridCraft](https://github.com/storytold/gridcraft) by storytold and the GridCraft contributors.

GridDesk and its upstream code are dual-licensed under **MIT OR Apache-2.0**. You may choose the [MIT License](LICENSE-MIT) or the [Apache License 2.0](LICENSE-APACHE). See [NOTICE](NOTICE) and [ATTRIBUTION.md](ATTRIBUTION.md) for upstream credits and the separate licenses covering third-party materials.

GridDesk is not affiliated with or endorsed by Microsoft. Microsoft Excel is a trademark of Microsoft Corporation.
