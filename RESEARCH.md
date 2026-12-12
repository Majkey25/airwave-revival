# Research decisions | 11 and 12 December 2026 UTC

## Which version is safe to run?

The [Airwave 1.5 manual](https://www.oakley.com/_ui/downloads/electronics/airwave/manuals/airwave-1.5-manual-english.pdf) covers more than one release. See PDF pages 7, 11, 17, 19, 23 and 24 for startup, connected features, ReconOS 4.0, pre-4 video behavior through 3.2.1, updates and specifications. The [Garmin announcement](https://www.snowboarder.com/news/oakley-airwave-x-garmin-video-display-goggle) describes a later integration. It does not identify software on this unit.

| Version | Evidence and consequence |
| --- | --- |
| 2.0 | Owner report in [Intel firmware discussion](https://community.intel.com/t/recon-snow2-firmware-upgrade/43247). No validated downgrade. |
| 3.0, build 6766 | Local settings package and About code, 2013 Android build and matching original factory payload. Only verified local baseline. |
| 3.2.1 | Manual distinguishes video playback on this and earlier versions. No verified package or matching incremental upgrade route found. |
| 4.0 | Documented in the manual, including calibration behavior. Later connected features would still depend on clients and services. No evidence of a fix for this unit's power or GPS symptoms. |

Intel staff [confirmed the end of Snow2 support](https://community.intel.com/t/recon-engage-call-to-all-customers/98127) in June 2020. Oakley's workflow used a registered Uplink desktop session, Engage and an on-device update confirmation. The [Uplink discussion](https://community.intel.com/t/recon-instruments-uplink-snow-2/93194) and [legacy Engage listing](https://www.appbrain.com/app/recon-engage/com.reconinstruments.jetandroid) help identify software. Searches for archived installers, APKs and firmware yielded no authenticated, complete offline update chain for this board. No third-party executables were run. Release references do not establish the latest compatible release. The only local factory package carries wipe instructions. Preserve it as evidence. See [recovery](RECOVERY.md).

## Activation and local use

Inspection of the backed-up DEX showed that `LiveStatsActivity.onCreate` invokes `RECON_UPDATE_AND_ACTIVATE`. The confirmation activity offers Update Later and a separate instructions path. The prompt returned after powering up again. Update later still permitted offline access to the stock interface and Airwave Local. The existing intro video flag does not establish activation. Indefinite operation remains unproven. No identity file, authentication component, original launcher or vendor service was changed.

[Re-Com 3](https://recom3.com/) is a separate community service. The maintainer describes a Snow2/Airwave reminder utility in [issue 6](https://github.com/recom3/api-hud-goggle/issues/6) and distinguishes it from Jet. [Issue 22](https://github.com/recom3/api-hud-goggle/issues/22) discusses a Jet and a desktop workflow with account access. Neither proves compatibility with this exact build or availability of new firmware. No community executable, subscription, account registration or licensing change was used.

### Why the update screen comes back on 3.0

The 12 December boot log and the original APKs agree. After the separate safety warning, LiveStats starts a public Android action named `RECON_UPDATE_AND_ACTIVATE` on each creation. No activation preference, network check, data or extras were seen at this call site. The only original handler is `ActivateDeviceActivity` in IntroVideo. It chooses the Oakley or Recon instructions. Back opens a confirmation list. Update Later just closes that list. The existing `INTRO_VIDEO_PLAYED=1` setting governs a different step.

Disabling IntroVideo could leave the dashboard without a handler. The caller has no local exception handler. ReconTranscendService also posts a message using the same action when first started. Disabling that service risks trip recording. A user-selected default for the reminder action would apply to this message as well. It would leave the separate safety warning, default launcher and firmware update installer alone. It would not register an account, unlock connected services or authenticate an update.

The device's services.jar compares priority, preferred order and default category, then checks the saved choice. Its framework.jar includes the resolver's Always and Once options. Compare the [Android 4.1.1 package manager](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-4.1.1_r1/services/java/com/android/server/pm/PackageManagerService.java) and [resolver](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-4.1.1_r1/core/java/com/android/internal/app/ResolverActivity.java). These are the standard Android controls for choosing between installed handlers.

Update later registers only that one action. A startup trace showed the original helper receiving it after the recording service had posted the separate message. The stock viewer marks messages read through the message center’s Processed field. Version 1.1 uses that operation only on Snow2 (lean_jet, API 16), checking the provider owner, group, category and exact English message text. It never deletes a row. Other languages and messages posted later may still appear. The app does not run in the background. DashWarning also handles HOME and starts Bluetooth and the original services. Changing that path would risk the controls and recorder.

### Other findings

* The factory LiveStats code looks for custom layouts in `/mnt/storage/ReconApps/Dashboard/user_dashboard.xml`. That directory is absent. The actual XML is readable under `/sdcard/ReconApps/Dashboard` with two layouts. The log shows a file error and the factory pages still work. Editing the existing XML alone cannot fix that path. An optional layout in Airwave Local could use the recorded measurements without changing the mount table.
* The system screen timeout is 14,400,000 ms (four hours) and USB power also keeps the unit awake. This is a setting, not a measured runtime. If needed, use app-only brightness during stops and retain the original display-off option. Do not remove the vendor power lock or recording alarm on the basis of these USB readings.
* The bundled map centers on a current in-bounds fix when zoomed and preserves a manual pan offset. A useful extension would be an explicit recenter command that clears that offset without losing zoom. A suggested resort could appear when the fix falls inside only one bundled area. Keep manual selection available for planning.

## Why no server?

The [PHP repository](https://github.com/recom3/api-hud-goggle/tree/5b8303d) uses MySQLi and Composer with `rbdwllr/reallysimplejwt ^3.1`. Its index dispatches through [the router](https://github.com/recom3/api-hud-goggle/blob/5b8303d/router/router.php) to login, token, trip, package and user controllers. Some route names are literally `/meetripss` and `/userss`. Other files cover buddies, location, trip/GPX handling and package metadata. Presence of a model does not prove a reachable API. A separate api.php references a missing plural trips.class.php. The archive has a singular trip.class.php.

No complete database bootstrap, trusted firmware library, corresponding Uplink client or tested Snow2 authentication and transport contract was found. Making this a usable local deployment would require reconstructing those dependencies plus private database, signing secret and file storage. A server adds no benefit to the demonstrated USB and Bluetooth paths. No deployment, network listener on Windows, DNS change or TLS change.

## Maps

The [map project](https://github.com/recom3/recon_maps/tree/32333bb) and [wiki](https://github.com/recom3/recon_maps/wiki) distinguish encrypted shape data and newer OSM tiles. Their general Snow2 label conflicts with this actual installation. The files on this device correspond to the older format.

* `/sdcard/ReconApps/MapData/db_info.xml` declares database version 3. Both original MD5 metadata checks match. SQLite integrity passed. `resortinfo.db` contains 2,942 resort rows and 452 region entries.
* `mdmaps.zip` is 39,254,485 bytes with 3,930 members. 655 identifiers have lines, points and areas in paired SHP/DBF files. The payloads appear encoded as described in the project. This is not a directory of raster tiles. Five original MapData files are identical to the factory set.
* Matching country catalog entries to line identifiers gave Czech Republic 0 of 5, Slovakia 0 of 10, Austria 138 of 163 and Italy 141 of 167. These are identifier matches. They do not prove usable or current trails. Špindlerův Mlýn has catalog ID 1828 without matching line data.
* No tested writer, encryption and complete replacement transaction for the original reader was available. A separately packaged map avoids risking the complete stock set. The test area uses **© [OpenStreetMap contributors](https://www.openstreetmap.org/copyright)**, [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). [API policy](https://operations.osmfoundation.org/policies/api/) applies. One bounded vector extract was requested without activity or device coordinates. No tile scraping. See [map workflow](BUILD.md#resort-maps).

The additional four maps use local [OpenSkiData](https://openskidata.org/) GeoJSON exports. The [four connected mountains](https://www.hauser-kaibling.at/en/activities/skiing/ski-resort) at Schladming are Reiteralm, Hochwurzen, Planai and Hauser Kaibling. Filtering uses the combined area's dataset membership. Operating status in the source is a catalog field. It cannot say which lifts are open today. Downloads are limited to once daily for automated use. No direct tile requests. The [OSM attribution guidance](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines#Interactive_maps) allows credits to collapse on interaction or after five seconds with a discoverable license notice. The 1.4 picker keeps the credits and copyright URL available.

## GPS and magnetic heading

The [Oakley GPS guide](https://www.oakley.com/_ui/downloads/electronics/airwave/manuals/airwave-1.5-manual-english.pdf#page=20) identifies indoor operation, first use and long storage as causes of slow acquisition. See also [GPS signal blockage](https://www.gps.gov/gps-accuracy). The old assisted data workflow used Uplink and Engage. No verified current assistance file was found. The local app reads [satellite status](https://developer.android.com/reference/android/location/GpsStatus) separately from actual fixes. The provider was enabled, navd was running and zero satellites were visible indoors. No location injection, network workaround or receiver configuration change was made.

On this `lean_jet` unit the backed-up HeadingService transforms raw acceleration to (−Y, X, Z) and magnetic field to (−Y, X, −Z) before the enclosure rotation and Android axis remap. The app now uses that order. The first comparison exposed a large disagreement despite smooth motion. The corrected sample was 30° versus 25° in Recon moments earlier. This is a relative check at one orientation. Absolute calibration and magnetic interference remain open. No GPS bearing or old geomagnetic model is substituted for magnetic north.

## Recording

The [flight-converter source](https://github.com/evilwombat/flight-converter/blob/bbbd60f/FlightConverter.java) targets MOD and Flight. Its RIB layout was a starting point. The project JAR and batch file were not run. This unit's `ReconDataLogHandler.writeLogEntry`, actual DAY files and consistent UTC sequences support a dedicated parser.

The observed DAY header is nine bytes. Each subsequent 20 byte big endian record is a date marker or observation. The high bit of the first byte marks a date. Coordinates store degrees, signed hemisphere in the minute high bit and decimal minute digits. Speed is in tenths of km/h, height is signed with a missing sentinel of −10000, pressure is divided by 50 and the temperature field has an offset of 40. The final word combines satellite count and accuracy. All historical temperatures used the same raw 40. Treat those zero Celsius values as possible placeholders. Eight byte EVENT files contained no usable run or jump events.

The exporter writes position, UTC, available height, satellite count and namespaced measurements. It splits gaps over two seconds without manufacturing runs. It keeps both raw reads. Distance and proprietary session totals are not independently recorded in the decoded observations. Other applications can derive distance from coordinates. GPX validation used the [Topografix schema](https://www.topografix.com/GPX/1/1/gpx.xsd). [Strava supports GPX](https://developers.strava.com/docs/uploads/) but may ignore extensions or recalculate values. No upload or FIT/TCX conversion was warranted for these records.

## Airwave Link and the earlier phone trial

Airwave Local has no Music screen, Bluetooth permission, background connection or startup component. The separate Airwave Link apps now handle media keys and DAY transfers. A physical Snow2 and Android 10 Huawei completed both a secure transfer with a matching offline GPX and a silent media control check. See the [phone guide](docs/LINK.md). The trial described below predates the separate app.

Transfers use a second secure RFCOMM service, a bonded peer, a four-digit connection code for visual comparison and confirmation on the HUD. The code is a check for the intended destination. Bluetooth pairing is responsible for authentication. The sender reads a selected DAY file twice, checks equality and sends its length, SHA-256 digest and bytes. The phone validates the format and reads back the private copy before acknowledging. Only explicit [Android document creation](https://developer.android.com/training/data-storage/shared/documents-files#create-file) writes an external GPX. The selected provider controls its storage and synchronization.

Recon software has vendor BLE components for the remote, StoneStreet One libraries, Bluetooth phone and messaging services, Classic links including BT_CHAT and BTFILE, and a proprietary XML MusicMessage path. A standard phone bond does not implement Engage. Stock call, message, metadata, time and activity protocols remain unverified. No source-backed substitute was found that would justify notification, call or contact access. Generic media keys avoid any Spotify login on the HUD.

The trial used [secure Bluetooth Classic RFCOMM](https://developer.android.com/develop/connectivity/bluetooth/connect-bluetooth-devices). The HUD listened on request for 60 seconds, checked the bond and sent one byte per command. Leaving Music closed the link. The phone used [AudioManager](https://developer.android.com/reference/android/media/AudioManager#dispatchMediaKeyEvent(android.view.KeyEvent)) to send media keys to the current player. No song data, locations, audio or message content crossed this link. Both manifests omitted Internet permission.

The phone targets API 35, minimum 26. Android 12 and newer use [Nearby devices](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions). A [connectedDevice foreground service](https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device) maintains the link while the player is in front. Only Huawei API 29 was exercised. Modern Samsung permission, pairing and background behavior remain unverified. No attempt to weaken Android security.

The [historic SDK reference](https://github.com/c0inz/recon-hud-sdk) could not be retrieved reliably. The [gstarnet archive](https://github.com/gstarnet/sdk/tree/3735817) references the Recon API 16 SDK add-on, an old HTTP repository.xml and example projects. There is no need to run those binaries or rely on undocumented service permissions for the new features. Standard Activity, Canvas, DPAD, LocationManager, battery and Bluetooth APIs worked on the original display. The installed stock apps continue to own skiing statistics.

## Battery

The [manual, PDF pages 19, 23 and 24](https://www.oakley.com/_ui/downloads/electronics/airwave/manuals/airwave-1.5-manual-english.pdf#page=19) describes a rechargeable 3.7 V 1,200 mAh HUD battery and about five to six hours when new. It advises against owner servicing. The CR2032 is for the remote only. [A repair discussion](https://www.ifixit.com/Answers/View/365189/How%2Bdo%2BI%2Bchange%2Bthe%2Bbattery%2Bin%2Ba%2Brecon%2BHUD%2Bski%2Bgoggle) is anecdotal. No pack with verified Snow2 fit, protection, connector, polarity, temperature sensing and sealing was established. Runtime and degradation require an unplugged test. Software cannot restore lost cell capacity.

[Local source fingerprints](research/SOURCES.md) identify the exact retained inputs.
