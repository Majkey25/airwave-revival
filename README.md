# Airwave Revival

[![Download](https://img.shields.io/github/v/release/Majkey25/airwave-revival?label=download&color=76bf39)](https://github.com/Majkey25/airwave-revival/releases/latest)
[![Checks](https://github.com/Majkey25/airwave-revival/actions/workflows/checks.yml/badge.svg)](https://github.com/Majkey25/airwave-revival/actions/workflows/checks.yml)
[![Code license](https://img.shields.io/badge/code-MIT-292e29)](LICENSE)
[![Map license](https://img.shields.io/badge/maps-ODbL%201.0-45612e)](maps/LICENSE.md)

**Use Oakley Airwave 1.5 goggles offline.** Read speed and magnetic heading, browse five ski areas with the glove remote and take a recorded trip home as GPX. Airwave Link on Android plots the trip over an offline atlas of 4,440 ski areas. The original Recon dashboard stays available. No account, root, firmware flash or running server required.

[**Download Android app**](https://github.com/Majkey25/airwave-revival/releases/latest/download/phone.apk) · [Scan QR code](docs/LINK.md) · [**Download complete ZIP**](https://github.com/Majkey25/airwave-revival/releases/latest/download/airwave-revival.zip) · [Install on Snow2](INSTALL.md) · [Remote controls](docs/SKIING.md) · [Undo changes](RECOVERY.md)

| Airwave Local · waiting for a fix | Kronplatz · 2× |
| :---: | :---: |
| ![Speed dial without a current fix and a magnetic compass](docs/speed.png) | ![Offline ski trails and lifts at Kronplatz](docs/map.png) |

Actual 428 × 240 HUD captures. Map © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), [OpenSkiMap.org](https://openskimap.org/) and [other contributors](maps/LICENSE.md). The dashes mean there is no fresh speed sample.

## Start with one app

1. Check for **Recon Snow2, Recon 3.0 build 6766, Android 4.1.1**. This is the only tested combination. Other firmware, Recon Jet, MOD and Flight are unverified.
2. Extract **airwave-revival.zip** from [Releases](https://github.com/Majkey25/airwave-revival/releases/latest). GitHub’s automatic source archives do not include APKs.
3. [Back up the device and install Airwave Local](INSTALL.md). Open **Apps → Airwave Local**. From speed, press **Left** for the map, **Right** for the menu or **OK** for the stopwatch. Right then OK lists resorts. Back from speed returns to Recon.

| Download | Install on | What it does |
| --- | --- | --- |
| [hud.apk](https://github.com/Majkey25/airwave-revival/releases/latest/download/hud.apk) | Snow2 | Airwave Local. Speed, compass, charging indicator, five interactive maps and stopwatch. |
| [link.apk](https://github.com/Majkey25/airwave-revival/releases/latest/download/link.apk) | Snow2 | Optional Airwave Link. Choose a finished trip or use media controls. |
| [phone.apk](https://github.com/Majkey25/airwave-revival/releases/latest/download/phone.apk) | Android 8 or later | Offline ski maps, trip profiles, GPX, music controls and an optional second screen via a computer. |
| [offline.apk](https://github.com/Majkey25/airwave-revival/releases/latest/download/offline.apk) | Snow2 | Optional **Update later** handler. Also marks matching English reminders as read. No permissions. |

The companion is optional. [USB export](INSTALL.md#export-by-usb) works without installing an app on either device. The original recorder owns runs, jumps and statistics. The reminder helper leaves the initial safety screen and startup services in place.

## On the phone

Tap **?** on any tab for [English guides](docs/PHONE.md). Choose **Česky** for [Czech guides](docs/PHONE_CS.md). Both work offline. Install the matching dashboard and Link apps on the goggles to sync their theme.

* **Trips** | [Receive a finished recording](docs/LINK.md#transfer-a-finished-day). Drag along the elevation or speed chart to locate a sample. Choose **Maps** to search by resort or country code. **Fit** restores the whole track.
* **Music** | Test **« Previous**, **OK** and **Next »** silently. The phone controls its active player.
* **HUD** | [View and control the Snow2 display](docs/LINK.md#second-screen) with both devices connected to a trusted computer through ADB.

## Did the phone save my trip?

If Link shows **No receipt**, look in **Saved trips** on the phone first. The connection can drop after the phone has received the recording but before the goggles see the reply.

```mermaid
sequenceDiagram
    participant Link as Snow2 Link
    participant Phone as Phone
    Link->>Phone: Length, hash and trip bytes
    Phone->>Phone: Validate transfer and save trip
    Phone-->>Link: SAVED receipt
    Link->>Link: Show Trip saved
```

[TripTransfer](apps/shared/TripTransfer.java) defines the wire format. [Link](apps/link/Link.java) waits for the receipt. Open the saved trip on the phone to export GPX. The receipt only covers the transfer to the phone.

## Resort maps

Solid blue runs are beginner or easy, red intermediate and black with white edges advanced or expert. Gray means another or missing grade. Dashed amber lines mark lifts. Local signs can differ. The phone atlas covers named downhill areas across 70 country codes. The goggles carry only the five maps below.

| Area | Country | Piste segments | Lift lines |
| --- | --- | ---: | ---: |
| Schladming | Austria | 230 | 50 |
| Jasná | Slovakia | 184 | 26 |
| Klínovec | Czechia | 45 | 16 |
| Kronplatz | Italy | 131 | 27 |
| Špindlerův Mlýn | Czechia | 46 | 14 |

Coverage is partial. Check signs and closures at the resort. Stop before using menus or inspecting a map. These snapshots have no live status or routing. [Add an area or refresh data](BUILD.md#resort-maps).

## Tested scope

A physical Snow2 paired with a Galaxy S25 Ultra. A recording opened on the phone and silent music controls reconnected after an interruption. The phone also drove the Snow2 map through ADB. Earlier Huawei checks matched a phone GPX against a USB conversion byte for byte. Spotify playback, cold boot with the new reminder helper and all-day battery life remain unverified.

[Hardware profile](DEVICE_PROFILE.md) · [Test evidence](TEST_RESULTS.md) · [Known limits](TODO.md) · [Research](RESEARCH.md) · [Build guide](BUILD.md) · [Change log](CHANGELOG.md)

## Privacy and licensing

Keep trip files, logs, backups and signing keys private. None of the four apps requests Internet access. A document provider you choose on Android may sync exported files. Choose local storage to keep them offline. [Report a problem safely](CONTRIBUTING.md).

Original software and documentation are [MIT licensed](LICENSE). The [map databases](maps/LICENSE.md) are ODbL 1.0. No vendor firmware, keys, SDK binaries or original applications are distributed. This independent project has no affiliation with Oakley, Recon Instruments or Intel.
