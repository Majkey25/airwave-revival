# Install on a Recon Snow2

Start with the speed and map app. The other three downloads are optional. The programs use the normal Android app installer. There is no bootloader, firmware, recovery or factory reset step.

## Prepare

* Confirm the goggles already reach the original dashboard. Read the initial warning while stationary. If prompted, use **Update later**. Charge first and use a reliable USB data cable.
* On Windows, extract [airwave-revival.zip](https://github.com/Majkey25/airwave-revival/releases/latest/download/airwave-revival.zip) into a private folder. Use the actual release ZIP. The source archives do not include signed apps.
* Use [Google Platform Tools](https://developer.android.com/tools/releases/platform-tools) with `adb` on PATH. The checked installer and backup tools use [Python 3.11 or newer](https://www.python.org/downloads/). No pip packages are needed. Open PowerShell in the extracted folder.
* Verify the ZIP digest against the release. In the extracted folder compare `Get-FileHash apps/*.apk` with [SHA256SUMS](SHA256SUMS). A checksum helps detect damage. Download only from the project release you trust.

Run these commands one at a time. Replace **HUD_SERIAL** everywhere with the serial from the Snow2 row, even if you have one device. An older build may show no model in the first command. Read the properties for the selected serial before continuing.

```powershell
adb devices -l
adb -s HUD_SERIAL shell getprop ro.product.model
adb -s HUD_SERIAL shell getprop ro.product.manufacturer
adb -s HUD_SERIAL shell getprop ro.build.version.sdk
adb -s HUD_SERIAL shell dumpsys package com.reconinstruments.dashsettings | Select-String version
```

Expect **Snow2**, **Recon_Instruments**, **16**, version **3.0**, code **6766**. Stop on a mismatch. A charging LED alone does not establish a data connection. If ADB cannot see the running HUD, check the cable, USB debugging and driver. This guide assumes working ADB. Keep the legacy HUD offline.

## Back up first

Finish recording. The following reads can include personal data and pairing information. Use a private, local folder outside cloud sync. Read [backup scope and recovery](RECOVERY.md) before installation.

```powershell
python -B tools/capture.py --serial HUD_SERIAL
python -B tools/capture.py --verify backups/SNAPSHOT
python -B tools/extras.py --serial HUD_SERIAL SNAPSHOT
python -B tools/capture.py --verify backups/SNAPSHOT-extra
```

Replace **SNAPSHOT** with the UTC folder name printed by the first command. Check for errors in the output and private pull log. Stop on failed verification. These copies cannot restore a damaged bootloader.

## Install the dashboard

```powershell
python -B tools/install.py --serial HUD_SERIAL hud
python -B tools/install.py --serial HUD_SERIAL hud --apply
```

The first command only previews. The second installs exactly one app after checking the device build and APK digest, then pulls back the installed APK to compare it. An identical install is left alone. If a different version exists, review it first. To replace it, add `--update` to both commands. The installer saves the previous APK before trying an in-place update. Never uninstall to bypass a signature mismatch.

Reopen **Apps → Airwave Local**. It can take a second visit for the icon to appear. Test Left for the map, Select to zoom and Back twice. From speed, try Right for the menu and OK for the stopwatch. Back from speed returns to Recon. Try the glove remote before disconnecting. [Everyday guide](docs/SKIING.md)

## Optional Bluetooth transfer

Repeat the preview and install with **link** in place of **hud**. On your Android 8 or newer phone, [download phone.apk](https://github.com/Majkey25/airwave-revival/releases/latest/download/phone.apk) and open the download. The [pairing and GPX guide](docs/LINK.md) includes a QR code. No USB debugging is needed on the phone.

## Optional Update later

Only use this on the tested build if the original dashboard works. The first time the helper handles the reminder, it also marks matching English **Update and activate your HUD** messages as read, even with **Just once**. For a record of prior read flags, save the following output privately before enabling it.

```powershell
adb -s HUD_SERIAL shell content query --uri content://com.reconinstruments.messagecenter/Messages --projection _id:CategoryID:Processed:Text:Timestamp
```

Repeat the installer commands with **offline**. This app has no launcher icon. To choose the handler while the original dashboard is open, run

```powershell
adb -s HUD_SERIAL shell am start -a RECON_UPDATE_AND_ACTIVATE
```

In Android’s chooser select **Update later** and **Just once**. Confirm that you return to your screen. Run the command again and select **Update later → Always** to remember it. Choose by label. The original handler may appear as **Demo Videos**. On a PC with this exact device you can use the remote’s arrows and Select to move focus.

This handles only the update action and marks matching messages read when invoked. It leaves history, activation, firmware and the first safety screen intact. That screen starts original services. Skip this option if the chooser differs or if you need the original action. [Remove the helper](RECOVERY.md).

## Export by USB

No companion or HUD app is required. Stop recording before both reads. Run

```powershell
python -B tools/trips.py --serial HUD_SERIAL
```

The exporter saves two copies of TripData under `activities/raw`. It checks that both match and writes GPX 1.1 to `activities/gpx`. Days with no observations are skipped. Existing exports with different bytes are protected. Date markers use UTC. Check each date before importing older data. You can also use `python -B tools/trips.py --folder PATH_TO_TRIPDATA` on an existing copy. Nothing is uploaded.
