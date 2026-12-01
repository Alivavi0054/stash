# Stash — Personal Android Budgeting App

![stash](docs/banner.png)

Stash is a personal Android budgeting app for tracking spending between paydays and saving toward a laptop. It combines USD category budgets with an AZN savings goal and a manually configured exchange rate. It is designed around a personal money-from-home workflow, not bank-account syncing.

## What it does

- **Budget by payday:** configure a monthly payday, spending money and category limits. Home shows spending, remaining money, a daily allowance and pace indicators for the current period.
- **Record spending:** add and edit transactions manually. Optionally, grant notification access to log recognizable Google Wallet payment notifications. New merchants can be reviewed and assigned a category; remembered merchant rules help categorize later payments. The parser supports specific USD notification formats, so it may not recognize every payment. Check the review list and enter missing transactions manually.
- **Ask Stash:** check whether a purchase fits your budget, log a purchase, or request category and limit changes. Changes are presented for confirmation; supported changes can be undone. Typed commands use local rules, with optional on-device AI for additional phrasing and questions. Speech input uses the device's available speech recognition service.
- **Track a laptop goal:** record savings in AZN or USD, see progress and an estimated time to the goal, and optionally move leftover spending money into the jar at payday. The jar records amounts set aside; it does not transfer money.
- **Stay informed:** receive category threshold alerts, payday reminders, a weekly recap and configurable daily spending check-ins. Notification access, notification permission and background settings are controlled by Android and may affect delivery.
- **At a glance:** add a home-screen widget. On a compatible Nothing Phone (3), the Glyph Toy integration can display a money ring on the Glyph Matrix. Themes include system, light, black and Nothing styles.

Stash is a personal project. Calculations and suggestions are informational, not financial advice; verify important amounts and transactions yourself.

## Getting started

### Requirements

- Android Studio with JDK 17 and Android SDK Platform 37. The project uses the included Gradle 9.3.1 wrapper and Android Gradle Plugin 9.1.1.
- An Android device or emulator running API 35 or newer. Glyph functionality requires compatible Nothing hardware and software.
- A separately obtained Nothing Glyph Matrix SDK 2.0 AAR at `app/libs/glyph-matrix-sdk-2.0.aar`. The source uses its APIs at compile time, including on non-Nothing devices. The SDK is not included in this repository because its license restricts redistribution. Obtain it from [Nothing's official Glyph Matrix Developer Kit](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit), check its license and use a compatible 2.0 AAR. The SDK's license terms are reproduced in `app/libs/GLYPH_SDK_LICENSE.md`; commercial use requires Nothing's permission.

Open the project in Android Studio, let it configure the Android SDK and sync Gradle, then run the `app` configuration. Alternatively:

```sh
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

The install command requires a connected device or running emulator. The debug APK is written under `app/build/outputs/apk/debug/`.

On first launch, enter the monthly amounts, payday, category limits and laptop goal. Notification access is optional and is needed for Wallet auto-logging; allow notifications for alerts and reminders. The app can also request exemption from battery optimization for background operation.

### Optional on-device AI

The AI model is **not bundled or downloaded by the app**. Without it, rule-based commands, budget calculations and manual categorization still work, while model-dependent questions and suggestions are unavailable. The app expects a compatible LiteRT-LM model named `model.litertlm` in its private files directory.

For a debug installation, obtain a compatible model separately and install it with Android platform tools:

```sh
adb push /path/to/model.litertlm /data/local/tmp/model.litertlm
adb shell run-as dev.ali.stash cp /data/local/tmp/model.litertlm files/model.litertlm
adb shell rm /data/local/tmp/model.litertlm
```

`run-as` requires a debuggable build. Model compatibility, memory usage and performance depend on the model and device. The app tries GPU execution and falls back to CPU if initialization fails.

## Data and privacy

Transactions, categories, merchant rules, payday records and jar entries are stored in a local Room database; settings use DataStore. The app manifest does not declare internet access, and local AI inference runs on-device. However, speech recognition is provided by the device's speech service and may have its own data handling. Android backup and device transfer rules include the database and settings when backup is enabled; the model and Wallet debug log are excluded.

Notification access lets Android deliver notifications to Stash's listener, which filters for Wallet and Google Play services packages. The debug build also has a Wallet diagnostic log. Treat notification text, device backups and debug logs as sensitive. The app does not connect to a bank or automatically move funds.

## Project structure

| Path | Purpose |
| --- | --- |
| `app/src/main/kotlin/dev/ali/stash/ui/` | Compose screens, view models and theme |
| `app/src/main/kotlin/dev/ali/stash/data/` | Room entities, DAOs, repository and settings |
| `app/src/main/kotlin/dev/ali/stash/budget/`, `money/`, `jar/` | Budget, currency, period and savings calculations |
| `app/src/main/kotlin/dev/ali/stash/wallet/` | Notification parsing, deduplication and ingestion |
| `app/src/main/kotlin/dev/ali/stash/ai/` | Local assistant, command rules and output guards |
| `app/src/main/kotlin/dev/ali/stash/checkin/`, `notify/`, `work/` | Reminders, notifications and background work |
| `app/src/main/kotlin/dev/ali/stash/widget/`, `glyph/` | Home-screen widget and Nothing Glyph integration |
| `app/src/test/`, `app/src/androidTest/` | Local unit tests and device/instrumented tests |
| `app/schemas/` | Exported Room database schema |

## Tests

With the required Android SDK and Glyph AAR installed:

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

Instrumented tests require a connected compatible device or emulator. The on-device model benchmark skips when the model is absent. Real Wallet notification formats and hardware-specific Glyph behavior should also be checked on the intended device.

## Licensing

No license for the Stash source is specified in this repository. Third-party dependencies have their own terms; in particular, the Nothing SDK is separately licensed and is not redistributed here.

---

## License

This project is licensed under the [MIT License](LICENSE).
