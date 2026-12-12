# Airwave Link

Use this separate app for transfers and music. Airwave Local remains a two-screen speed and map display. Both can stay installed.

## Pair once

1. [Install the two Link apps](../INSTALL.md#optional-bluetooth-transfer). Enable Bluetooth on the phone.
2. On the goggles, open **Apps → Airwave Link → Pair phone**. Approve two minutes of visibility.
3. On the phone, open **Airwave Link → Bluetooth**. Select the matching Snow2. Compare the Bluetooth pairing codes and confirm on both devices only if they match. Decline contact and message sharing.
4. Return to the companion. On Android 12 or later grant Nearby devices when prompted. The app lists already paired devices whose Bluetooth names start with **Snow2**. A renamed device may be missing.

## Transfer a finished day

1. Finish recording in the original Recon interface. Choose **Airwave Link → Send trip**. Use Up or Down to select a UTC day and press Select.
2. Within two minutes tap **Receive trip** on the phone and select your Snow2. Match the four digits shown on both screens. Press Select on the goggles to send only that day. Back on the HUD cancels the link. If you cancel on the phone, press Back on the HUD before retrying.
3. Keep the screens open until the goggles show **Trip saved**. The phone stores the recording privately, then draws a north-up route. The ring marks the start and the square marks the end. There are no online tiles.
4. Tap **Save GPX**. Choose a local folder such as Downloads. Open **Saved trips** to revisit the recording. The history list uses UTC and the detail screen uses the phone’s time zone. Uninstalling deletes private recordings. Exported documents remain where you saved them.

The phone checks the file size, SHA-256 digest, format, dates and coordinates before saving. An identical transfer reuses the saved copy. Incomplete files, incompatible layouts and files above 2 MiB are rejected. If transfer fails, keep the original and use [USB export](../INSTALL.md#export-by-usb). A late connection loss can prevent the receipt from reaching the goggles. Check Saved trips first.

Approximate distance sums straight steps between consecutive observations at most two seconds apart. GPS drift can add distance while stopped. Elapsed time includes stops. Long gaps start new GPX segments. Speed is the recorded value. A day can contain lifts and travel as well as downhill runs. No run count is inferred.

## Music

Open **Airwave Link → Music** on the goggles and **Music → Choose paired HUD** on the phone. Start with **Silent test** enabled. Verify the commands on the phone. Disconnect, turn off Silent test, select Music on the HUD again and reconnect to control a player. Start Spotify or another player on the phone at low volume.

| Remote | Phone command |
| --- | --- |
| Select | Play or pause |
| Up | Next |
| Down | Previous |
| Back | Close the HUD link |

The phone sends media keys to the current player. The player decides whether to honor them. The phone can keep the music link open through a foreground service. Use **Disconnect** when finished. There is no audio streaming to the goggles. Spotify playback, incoming calls, notification mirroring and the original Engage protocol have not been verified. No message, contact or notification access is requested.

Use one mode at a time. If the partner is missing, verify Bluetooth, the selected day or Music screen, phone permissions and the paired device name. Never remove the original glove remote. [Recovery](../RECOVERY.md)
