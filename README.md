<h1 align="center">PillMate</h1>

<p align="center">English · <a href="README-ES.md">Español</a></p>

<p align="center">
  <img src="design/social-preview.png" width="100%" alt="PillMate: medication tracking at your pace. Offline, no accounts, open source.">
</p>

> Log each dose **when you need it** and discover your own patterns, without a fixed schedule.
>
> **No required alarms · No accounts · No internet access.**

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 or later">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2">
  <img src="https://img.shields.io/badge/internet-no%20permission-0F9D8A" alt="No internet permission">
  <img src="https://img.shields.io/badge/license-GPL--3.0--or--later-blue" alt="GPL-3.0-or-later license">
  <a href="https://github.com/D4vRAM369/PillMate/releases"><img src="https://img.shields.io/github/downloads/D4vRAM369/PillMate/total?label=GitHub%20Downloads&logo=github&logoColor=white&labelColor=000000&color=ffffff" alt="GitHub Downloads"></a>
</p>

<p align="center">
  <a href="https://f-droid.org/packages/com.d4vram.pillmate/"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" height="80" alt="Get it on F-Droid"></a>
</p>

## Demo

<p align="center">
  <img src="docs/media/pillmate-demo-en.gif" width="800" alt="PillMate demo: quick logging, 24-hour clock, weekly history, and advanced statistics">
</p>

<p align="center"><a href="docs/media/pillmate-demo-en.mp4">Open the MP4 video</a></p>

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01-home.png" width="23%" alt="Home screen with quick access and the daily clock">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02-historial-dia.png" width="23%" alt="History for one day: each dose is a dot on the 24-hour clock">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03-historial-semana.png" width="23%" alt="History for the last 7 days: bars by hour">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04-estadisticas.png" width="23%" alt="Statistics with the 24-hour rhythm and calculated insights">
</p>

<p align="center">
  <img src="docs/media/pillmate-estadisticas-avanzadas-en.png" width="800" alt="Advanced statistics: period summary, daily amounts and dose counts with sample data; screenshots in Spanish">
</p>

<p align="center"><sub>Screenshots use sample data.</sub></p>

---

**Contents:** [What it is](#what-it-is) · [Features](#features) · [Privacy](#privacy) · [What it is not](#what-it-is-not) · [Install](#install) · [Build](#build) · [How it works](#how-it-works) · [Contribute](#contribute) · [Support](#support) · [License](#license)

## What it is

PillMate is an Android app for **on-demand medication logging**: medication you take when you need it, not on a fixed schedule. Log each dose with one tap, then see your own pattern: when you take it, how much, and how far apart.

It is not an alarm-based pill reminder. Reminders are available, but optional.

Three principles guide the app:

1. **It works offline.** It does not just avoid the internet; it has no permission to use it.
2. **Logging takes one tap.** If logging is slower than skipping it, people will skip it.
3. **It describes, it does not judge.** It shows what you logged. It does not score adherence, set goals, or give advice.

> Version: 2.1.1, available in the [Releases](https://github.com/D4vRAM369/PillMate/releases/latest) section. It will reach [F-Droid](https://f-droid.org/packages/com.d4vram.pillmate/) in a few days (2.1.0 there until then). If something goes wrong, open an Issue.
>
> What changed in each version: [Changelog](CHANGELOG.md).

> [!NOTE]
> **Why isn't PillMate available on Google Play?**
>
> It was not and will not be accepted on Google Play due to restrictions and the mandatory DUNS requirement (i.e., organization and company code). Despite appealing their decision and explaining that it was open-source—with no Internet connection, no trackers, no ads, and no data collection of any kind, they’re very strict when it comes to health tracking apps… Obviously, I’m not going to set up an organization or company just to distribute an open-source app that brings me zero financial benefit; that’s completely absurd.

## Features

### Log doses

- **One tap.** Four quick actions on the home screen. Long-press to change the amount or time. If you make a mistake, undo it, in both designs.
- **Without opening the app.** Use a home-screen widget or a persistent notification to log a dose.
- **A widget that fits your setup.** Resize it to 2×2, a row, or a column. Choose from three shapes, three densities, and eight colors.
- **Any amount.** Type it, or use − and +. They step by 0.25 for half and quarter doses, or by 1 if you uncheck **Count decimals** (saved per medication).
- **Notes.** Add a text note to a dose or record an encrypted voice note.
- **Optional stock.** Turn it on in Settings to count the units you have left. Each dose subtracts from it, and you get a notice when it runs low.
- **Optional reminders,** with several times per medication if you need them.
- **Archive.** Medications you rarely use leave Home, the widget and reminders without losing their history. Bring them back from the archive icon in *Meds*.

### See your pattern

- **24-hour clock.** Each dose appears as a dot in its medication's color. A day shows the exact time; a week or month groups doses by hour. Tap a dot or bar to see what was logged.
- **Your pattern in numbers.** See your most active hour, usual interval between doses, most logged medication, and day with the most doses. These insights use arithmetic, not AI.
- **Medication statistics.** See daily amounts (mg, ml, drops) and dose counts, with strengths of the same medication grouped together.
- **History.** Browse by day, week, or month, and search notes.

### Your data

- Create a restorable **ZIP backup** (it includes stock), or export to **CSV** or **PDF**.
- Optionally lock the app with biometrics.

### More

- **Interactive introduction:** short, tappable pages the first time you open the app. You can replay them from Settings.
- **Sample data to explore.** New installs start with example medications and doses, so the charts are not empty. Remove them with one tap, or skip them in the introduction.
- **Two designs:** *Rhythm* and *Classic*, with light, dark, and Material You themes.

## Privacy

PillMate **has no internet permission**. It cannot send your data anywhere. An automated test checks that the final app package does not include internet access ([`PrivacyContractTest`](app/src/test/java/com/d4vram/pillmate2/ai/PrivacyContractTest.kt)).

- No accounts, analytics, ads, or third-party services.
- Data stays on your device. It leaves only when you choose to export it.

Permissions and why the app uses them:

| Permission | Purpose |
|---|---|
| Notifications, exact alarms, startup | Optional reminders and the quick-dose notification |
| Microphone | Voice notes |
| Camera and photos | Medication photos |
| Biometrics | App lock |

## What it is not

PillMate describes what you log; it **does not give medical advice**. It does not calculate maximum doses, check interactions, or score your adherence. It is not a medical device. Decisions about your medication remain between you and your prescriber.

## Install

**With F-Droid (recommended):** install it from [F-Droid](https://f-droid.org/packages/com.d4vram.pillmate/). The F-Droid app tells you when there is a new version.

**Or the APK:**

1. Download the latest APK from [Releases](https://github.com/D4vRAM369/PillMate/releases/latest).
2. Open it on your phone. Android will ask you to allow installs from that source, such as your browser or file manager.
3. Open PillMate. The introduction covers the basics in about a minute.

Requires Android 8.0 or later.

**Updates.** PillMate has no internet access, so it cannot notify you about new versions itself. F-Droid does; for the APK, check [Releases](https://github.com/D4vRAM369/PillMate/releases) or use [Obtainium](https://github.com/ImranR98/Obtainium) to watch this repository. F-Droid builds the app from this source and ships the same signed APK as Releases, so you can update from either one. Updating preserves your data.

**Before updating or changing phones**, create a backup from Settings → Data.

## Build

You need Android Studio (or the Android SDK) and JDK 17 or later.

```bash
git clone https://github.com/D4vRAM369/PillMate.git
cd PillMate
./gradlew :app:assembleDebug        # build
./gradlew :app:testDebugUnitTest    # run unit tests
```

To install a separate development build alongside your regular app, use the `-Pdev` variant:

```bash
./gradlew :app:assembleDebug -Pdev
adb install --user 0 -r app/build/outputs/apk/debug/app-debug.apk
```

The development build uses the application ID `dev.d4vram.pillmate2` and has its own database.

To build a signed release, add a local, untracked `keystore.properties` file in the project root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.

## How it works

Kotlin · Jetpack Compose and Material 3 · Room · DataStore · Glance (widget) · Navigation Compose. Minimum Android version: API 26 (Android 8.0); compiled against Android 15 (API 35).

The app has one module and follows MVVM: Compose screens, `ViewModel`s with `StateFlow`, a repository, and Room underneath.

```
app/src/main/java/com/d4vram/pillmate2/
├── data/            Room (entities, DAOs, migrations), repository, backup and export
├── model/           Models used by the interface
├── ai/              SmartInsightEngine: arithmetic-based patterns, despite the name
├── notifications/   Reminders and the quick-dose notification
├── widget/          Home-screen widget (Glance)
└── ui/
    ├── screens/     Home, medications, history, statistics, notes, settings
    ├── timeline/    24-hour clock
    ├── onboarding/  Introduction
    └── theme/       Themes, designs, and preferences
```

The Room schema is exported to [`app/schemas/`](app/schemas) so migrations can be checked.

## Contribute

Bug reports and ideas are welcome. Before suggesting a feature, keep the three principles above in mind—and one more: the app does not use AI.

For code changes, run `./gradlew :app:testDebugUnitTest`. Do not include real medication data in examples, screenshots, or tests.

## Support

PillMate is free and will stay free, with no ads or in-app purchases. If you find it useful and would like to buy me a coffee:

<a href="https://www.buymeacoffee.com/D4vRAM369"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&logoColor=black" alt="Buy Me a Coffee"></a>

## License

Copyright © 2025–2026 D4vRAM369

PillMate is free software: you may redistribute and modify it under the terms of the [GNU General Public License, version 3](LICENSE), or any later version. It is distributed in the hope that it will be useful, but **without any warranty**.

In short: you can use it, study it, change it, and share it. If you distribute a modified version, it must remain free under this same license.
