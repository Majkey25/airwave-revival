# Airwave Link

Tap **?** on any screen to read the [English instructions](PHONE.md) offline. Tap **Česky** for [Czech instructions](PHONE_CS.md). The app remembers your choice. English is the default regardless of phone language.

[**Download Airwave Link for Android 8 or later**](https://github.com/Majkey25/airwave-revival/releases/latest/download/phone.apk)

[![Scan with your phone to download phone.apk from GitHub](phone-qr.png)](https://github.com/Majkey25/airwave-revival/releases/latest/download/phone.apk)

Open the download on the phone and use the Android installer. Keep Android security checks on. If Android asks for permission to install from this source, grant it only to the browser you used and turn it back off afterward. On Snow2, install **link.apk** once via USB. The dashboard works without either Link app.

## Pair once

1. [Install Airwave Link on Snow2](../INSTALL.md#optional-bluetooth-transfer) and the companion above on the phone. Turn on Bluetooth.
2. From the speed screen, press **Right → Airwave Link → Pair phone** or open it from Recon **Apps**. Allow two minutes of visibility.
3. On the phone tap **Set up Bluetooth** and allow Nearby devices if asked, or tap **Pair Snow2**. In Android settings choose your Snow2 and compare codes before confirming on both devices. Decline contacts and messages.
4. Go back to the phone app. **Receive trip** replaces the pairing button. One paired Snow2 is selected automatically when you request a transfer or music connection. For multiple goggles, choose the right pair. Their Bluetooth names must start with **Snow2**.

## Transfer a finished day

1. Finish recording in the original Recon interface. Choose **Airwave Link → Send trip**. Use Up or Down to select a UTC day and press Select.
2. Within two minutes tap **Receive trip**. Compare the four digits on both screens. If they match, press OK on the goggles to send only that day. Back on the HUD cancels the link. If you cancel on the phone, press Back on the HUD before retrying.
3. Keep **Trips** open through code confirmation. After approval, both devices show transfer progress. Wait for **Trip saved**. Two minutes without progress ends a transfer. The phone stores the recording privately, then draws a north-up route. The ring marks the start and the square marks the end. There are no online tiles.
4. Tap **Save GPX**. Choose a local folder such as Downloads. Open **History** to revisit the recording. The history list uses UTC and the detail screen uses the phone’s time zone. Uninstalling deletes private recordings. Exported documents remain where you saved them.

The phone checks the file size, SHA-256 digest, format, dates and coordinates before saving. An identical transfer reuses the saved copy. Incomplete files, incompatible layouts and files above 2 MiB are rejected. If transfer fails, keep the original and use [USB export](../INSTALL.md#export-by-usb). A late connection loss can prevent the receipt from reaching the goggles. Check History first.

Approximate distance sums straight steps between consecutive observations at most two seconds apart. GPS drift can add distance while stopped. Elapsed time includes stops. Long gaps start new GPX segments. Speed is the recorded value. A day can contain lifts and travel as well as downhill runs. No run count is inferred.

## Music

Open **Airwave Link → Music** on the goggles and **Music → Connect** on the phone. Start with **Silent test** enabled. Verify the commands on the phone. Disconnect, turn off Silent test, select Music on the HUD again and reconnect to control a player. Start Spotify or another player on the phone at low volume.

| Remote | Phone command |
| --- | --- |
| Select | Play or pause |
| Left `<<` | Previous |
| Right `>>` | Next |
| Back | Close the HUD link |

The phone sends media keys to the current player. The player decides whether to honor them. The phone can keep the music link open through a foreground service. Use **Disconnect** when finished. There is no audio streaming to the goggles. Spotify playback, incoming calls, notification mirroring and the original Engage protocol have not been verified. No message, contact or notification access is requested.

Leave **Music** open on the goggles to allow reconnection. After a drop the phone tries up to five times and the goggles wait up to 45 seconds for the same phone. The phone picks up your dashboard theme when Music connects or a transfer completes.

## Second screen

Connect the goggles by USB and the phone by USB or authorized wireless debugging to the same trusted computer. Open **HUD** in Airwave Link. Use the complete release ZIP, Android Platform Tools and Python 3.11 or newer. Match the identifiers from the first command and substitute them for the placeholders below.

```powershell
adb devices -l
python -B tools/mirror.py --hud HUD_SERIAL --phone PHONE_SERIAL
python -B tools/mirror.py --hud HUD_SERIAL --phone PHONE_SERIAL --apply
```

The preview validates the Snow2 build and phone APK. The last command streams the real screen and enables arrows, Back, OK and the two app shortcuts. Commands affect the current goggles screen, including stock menus. Use this while stopped. Leave **HUD** or press Ctrl+C to stop. The session expires after 15 minutes by default. No Bluetooth screen streaming or remote shell is exposed in the app.

Use one mode at a time. If the partner is missing, verify Bluetooth, the selected day or Music screen, phone permissions and the paired device name. Never remove the original glove remote. [Recovery](../RECOVERY.md)
