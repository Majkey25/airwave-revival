# Change log

## [1.6.2](https://github.com/Majkey25/airwave-revival/releases/tag/v1.6.2) | 28 December 2026

* **Desktop GPX export** | Long trips convert faster and use less memory. The GPX format and Android apps are unchanged.

## [1.6.1](https://github.com/Majkey25/airwave-revival/releases/tag/v1.6.1) | 27 December 2026

* **Desktop GPX export** | If a write fails, the exporter removes its incomplete file so you can free space and retry. Existing exports and the Android apps are unchanged.

## [1.6.0](https://github.com/Majkey25/airwave-revival/releases/tag/v1.6.0) | 12 December 2026

* **Airwave Local 1.6** | Solid blue, red and outlined black pistes, dashed amber lifts and a simpler zoom readout. The separate Link apps can read the dashboard theme.
* **Airwave Link 1.2 for Snow2** | Left selects the previous track and Right selects the next. Music accepts reconnections from the same paired phone after a drop. Both apps show transfer progress and reset their timeout as data moves.
* **Airwave Link 1.3 for Android** | Search 4,440 ski areas offline. Inspect a recorded trip with elevation and speed profiles. Tap **?** for the [English](docs/PHONE.md) or [Czech](docs/PHONE_CS.md) guide. English is the default.
* **Second screen** | Use [HUD with a trusted computer](docs/LINK.md#second-screen) to see the real Snow2 display and operate the remote keys over ADB. The phone needs the matching release APK.
* **Update later 1.1** | Unchanged.

## [1.5.0](https://github.com/Majkey25/airwave-revival/releases/tag/v1.5.0) | 12 December 2026

* **Airwave Local 1.5** | Left opens the map, Right opens the menu and OK opens the stopwatch. A lightning bolt shows charging. The menu opens Airwave Link when installed.
* **Airwave Link 1.1 for Snow2 and 1.2 for Android** | Guided pairing, automatic selection of a single paired Snow2 and a more reliable transfer receipt. [Download the phone APK](https://github.com/Majkey25/airwave-revival/releases/latest/download/phone.apk) or [scan the QR code](docs/LINK.md).
* **Update later 1.1** | Marks only matching English activation reminders as read when it handles the update action. The original history and startup services remain available.

## [1.4.0](https://github.com/Majkey25/airwave-revival/releases/tag/v1.4.0) | 12 December 2026

First public bundle. The bundle version follows the dashboard. Each Android package has its own version.

* **Airwave Local 1.4** | Two views, magnetic compass, customizable speed display, theme and motion controls, five offline resort maps and remote panning.
* **Airwave Link 1.0 for Snow2** | Separate stock Apps entry for a selected DAY transfer, phone pairing and music. The speed display remains independent.
* **Airwave Link 1.1 for phones** | Local trip library, route preview, GPX document export and a silent media control test.
* **Update later 1.0** | Optional Android handler for the activation reminder on the tested firmware.
* **Desktop tools** | Serial-specific backup, dry-run installer with readback, double-read USB export and local map generators.

[Package checksums](SHA256SUMS) · [Tested hardware](DEVICE_PROFILE.md) · [Verification limits](TEST_RESULTS.md)
