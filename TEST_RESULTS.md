# Validation on physical hardware

These observations apply to the [tested Snow2 build](DEVICE_PROFILE.md), a Huawei YAL-L21 running Android 10 and a Galaxy S25 Ultra running Android 17. Tests took place in December 2026. Private captures, GPS data and identifiers are excluded.

## Version 1.6.0

* Switching tabs used to cancel a transfer even after approval. With the published 1.6.0 APKs on the Galaxy and Snow2, ADB taps switched from Trips to Music after the goggles showed 35%. Progress reached 45% while Music was open and continued after returning to Trips. Both devices confirmed the save. History contained one copy before and after the repeat transfer. This test covered a temporary tab switch after confirmation. It did not cover process termination.
* The Galaxy paired with the physical Snow2 and opened a real recording. Updating the signed phone APK preserved the recording. Switching between elevation and speed and dragging across the profile changed the displayed sample. The offline English and Czech guides opened. The updated English guide described the new map key.
* The phone received Previous, Next and Play / pause in silent mode. Closing and reopening Music on Snow2 interrupted the link. The Galaxy reconnected automatically and received Next again. The test used ADB key events on the actual goggles. It did not play audio.
* The red dashboard theme reached the phone over the music link. The ADB bridge delivered 124 frames in 62.2 seconds in one session. Back, Left and OK on the Galaxy changed the physical display. Leaving HUD ended the stream and removed the forwarding rule. The observed frame rate is suitable for setup and inspection.
* Kronplatz showed blue, red and outlined black trails with dashed lifts on both devices. Checked 1× and 2× in the light HUD theme and panning in the dark theme. The phone showed additional labels after zooming. These checks cover selected views, not every ski area or field conditions.
* Rebuilding the phone map from the same input files produced the same SHA-256. The atlas has 4,440 areas, 102,013 piste entries and 26,057 lift entries. A line can appear in more than one area. The new data is only in the phone APK.

## Version 1.5.0

* The physical HUD reported USB power and charging at 89%. The lightning bolt appeared on speed, map and stopwatch. The reported level later reached 92%. Unplugging and the full-charge transition remain untested.
* ADB direction keys opened the saved map and menu on the correct sides. Zoom, panning, Back, the Link shortcut and the stopwatch worked. Down preserved a running timer. After leaving and returning to it, pause held the reading and Down reset it. New controls still need a glove test.
* The update action marked ten matching messages read. The unrelated unread group stayed at one, all message IDs remained and a second invocation left the flags unchanged. A full restart with version 1.1 remains untested.
* Bluetooth pairing switched the Huawei from Pair Snow2 to Receive trip. The first test exposed a lost receipt. After changing socket shutdown, both devices confirmed two consecutive transfers of the same recording. Silent mode reported all three media commands. Removed the test app, private data and test pairing. The phone's original Bluetooth, network, volume and accessibility settings matched before and after.
* The four installed APKs matched their local SHA-256 digests. The QR image decoded to the direct GitHub phone download. Host checks covered stopwatch start, pause, resume, reset, hour rollover and the transfer and GPX tests below.

## Earlier device checks

| Test | Result | Boundary |
| --- | --- | --- |
| Backup | 1,081 main files, 91 readable archives and nine additional files passed verification. | File copies only. No raw image or recovery boot. |
| Original startup | Power up, ADB, remote, dashboard and offline Update later path worked. | Tested before the optional reminder handler. |
| Update later | Android presented both choices. Just once returned to the HUD. Always routed repeated requests to the helper. Uninstall restored the original prompt. Reinstall and reselection worked. | The same intent was exercised without reboot. Cold boot with the helper remains open. |
| Apps grid | Closing and reopening the grid showed both Airwave icons. Launching Link and Local, returning to the map and going back to speed worked. | New installs can be missing from an already open grid. |
| Speed and compass | The wearer observed working GPS and speed and smooth needle movement. A corrected magnetic heading was close to Recon at one orientation. | No independent speed or heading calibration. A fresh outdoor test on 1.4 remains open. |
| Maps | Five areas rendered. Select zoomed. All four directions moved the visible area at 2×, 4× and 8×. Back restored the overview. | Direction tests used injected key events. A wearer confirmed readable 2× on an earlier build. |
| Bluetooth GPX | Matched system pairing codes, confirmed the intended device and transferred a real finished DAY file. The phone saved and reopened the trip after process restart. The Android file picker wrote a GPX identical to the separate USB conversion by SHA-256. | Real transfer. No cloud import or GPS coordinates published. |
| Cancel | Cancelled before confirming a second send. Previously stored data remained available. | Back closed the waiting HUD session. |
| Music | The companion showed Next, Previous and Play / pause over Bluetooth in silent mode. Disconnect worked. | ADB simulated glove keys. No Spotify playback test. |
| Cleanup | The test phone lost the trial app, exported GPX and temporary bond. The prior HUD bond remained. The original remote input was present. | No pairing credentials retained in this project. |
| Package verification | All four installed APKs were read back and matched the release files. The checked installer previewed a missing app, installed the reminder helper and recognized an identical package. | On these targets only. |

## Measurements

Short USB samples with the same speed screen, no GPS fix and unchanged settings measured 0.37% aggregate CPU and 20,918 kB proportional memory on 1.4. Two 1.5 samples measured 0.91% and 1.04%, with 17,649 and 21,596 kB respectively. Each sample lasted about 12.6 seconds. Compass activity varied. These observations do not establish an energy saving or a runtime estimate.

With USB connected, the same speed screen, no GPS fix and matching display options, Airwave Local 1.3 and 1.4 each used about 0.79% aggregate CPU over approximately 12 seconds. Proportional memory was 18,820 kB and 18,017 kB respectively. One short sample per version cannot demonstrate a lasting improvement or predict battery life. The two optional HUD apps do not start a boot service.

## Host checks

* Python tests exercise DAY parsing, missing measurements, time gaps, coordinates, repeated exports, both map filters, snapshot integrity, frame validation and the remote key allowlist.
* Java checks exercise framing, digest mismatch, truncation, impossible dates, midnight rollover and GPX fields using synthetic input. All three available recordings produced byte-identical Python and Java GPX documents. All three passed local GPX 1.1 schema validation.
* Android signing checks and a clean source build are separate from physical device checks. See [build commands](BUILD.md).

[What still needs testing](TODO.md)
