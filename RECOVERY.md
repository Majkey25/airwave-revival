# Recovery and rollback

**These tools make file backups. They cannot restore a failed bootloader or reconstruct the complete firmware.** The tested stock firmware has no proven downgrade or unbrick path. Never flash the local factory package. It includes a wipe command.

## What to preserve

Keep the original `backups`, `activities`, `diagnostics` and any private signing identity away from Git, public issue reports and cloud sync. Use the [backup commands](INSTALL.md#back-up-first) before installing apps. The main snapshot includes readable shared storage, resort maps, recordings, installed APKs, system files, libraries, framework and factory files. The supplement recovers files that collide by case on Windows plus readable device state. Diagnostics record properties, partition information, settings and logs.

Verification recomputes SHA-256, checks listed archives and rejects extra files or mismatches. It cannot prove the device exposed every file. Unreadable private databases, permissions, symlink semantics and raw partitions are outside the backup. ADB shell access on the tested unit did not grant root. Do not copy identity, pairing, activation or system files between devices.

## Remove only what you installed

Stop recording. Check `adb devices -l` and each target model. Run only the matching line, replacing the serial placeholder. Uninstall removes the selected app's data. Save trips as GPX first.

| To undo | Command |
| --- | --- |
| Update later preference and helper | `adb -s HUD_SERIAL uninstall com.majkeylab.airwaveoffline` |
| Airwave Link on Snow2 | `adb -s HUD_SERIAL uninstall com.majkeylab.airwavelink` |
| Airwave Local and its embedded maps | `adb -s HUD_SERIAL uninstall com.majkeylab.airwave` |
| Airwave Link on Android | `adb -s PHONE_SERIAL uninstall com.majkeylab.airwavephone` |

After removing the helper, run `adb -s HUD_SERIAL shell am start -a RECON_UPDATE_AND_ACTIVATE` to check the original prompt. Choose **Update later** there. On a paired phone, disconnect Music and forget only the test Snow2 under Bluetooth. On the HUD remove only the corresponding phone if desired. Leave the Bluetooth remote alone. Check Apps, settings, recording and GPS outdoors.

For an app update, the checked installer keeps the previously installed APK in `backups`. Compare its hash with the filename. If version and signature permit, use `adb -s HUD_SERIAL install -r PATH_TO_SAVED_APK`. Do not force a downgrade or clear data if Android refuses. A previous APK is not a backup of private app data. A local build uses your own signing identity and cannot update a release signed with another key.

Uninstalling Update later stops future handling. It leaves existing read flags as they are. To restore an unread reminder, compare your private pre-install query with a new one. Check the same device, row ID, category, timestamp and exact reminder text. Only if the row changed from 0 to 1, substitute that verified numeric ID for ROW_ID in the following commands. Verify that only this row returned to 0. Skip this if you have no prior record.

```powershell
adb -s HUD_SERIAL shell content update --uri content://com.reconinstruments.messagecenter/Messages --bind Processed:i:0 --where _id=ROW_ID
adb -s HUD_SERIAL shell content query --uri content://com.reconinstruments.messagecenter/Messages --projection _id:CategoryID:Processed:Text:Timestamp --where _id=ROW_ID
```

## Missing shared file

First verify the backup and confirm the exact original path and absence of the file. Keep the recorder stopped. Never overwrite a working copy. A single missing shared file can be staged under an unused name in the original directory, pulled back into a new local file and compared with `Get-FileHash`. Rename the staged file only after matching the original hash and rechecking that the final name is still absent. This contingency has not been tested on live originals.

If ADB disappears, check normal power, cable and Windows enumeration. Do not reset or flash the goggles. These apps never replace the launcher, remote service, USB mode or recorder.
