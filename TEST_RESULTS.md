# Validation on physical hardware

The following observations apply to the [tested Snow2 build](DEVICE_PROFILE.md) and a Huawei YAL-L21 running Android 10. Tests took place in December 2026. Private captures, GPS data and identifiers are excluded.

## Device checks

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

With USB connected, the same speed screen, no GPS fix and matching display options, Airwave Local 1.3 and 1.4 each used about 0.79% aggregate CPU over approximately 12 seconds. Proportional memory was 18,820 kB and 18,017 kB respectively. One short sample per version cannot demonstrate a lasting improvement or predict battery life. The two optional HUD apps do not start a boot service.

## Host checks

* Python tests exercise DAY parsing, missing measurements, time gaps, coordinates, repeated exports, map filtering and snapshot integrity.
* Java checks exercise framing, digest mismatch, truncation, impossible dates, midnight rollover and GPX fields using synthetic input. All three available recordings produced byte-identical Python and Java GPX documents. All three passed local GPX 1.1 schema validation.
* Android signing checks and a clean source build are separate from physical device checks. See [build commands](BUILD.md).

[What still needs testing](TODO.md)
