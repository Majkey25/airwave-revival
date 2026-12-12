# Tested hardware

One Oakley Airwave 1.5 with a Recon Instruments Snow2. Product names alone are insufficient to establish firmware compatibility. [Check yours](INSTALL.md#prepare) before installing.

| Component | Observed |
| --- | --- |
| Android properties | Manufacturer `Recon_Instruments`, model `Snow2`, product `lean_jet`, board and device `jet`, hardware `omap4jetboard`, revision 16 |
| Software | Recon Settings 3.0 (6766), Android 4.1.1 API 16, JRO03R, Linux 3.0.31 SMP, July 2013 |
| Processor | Two ARMv7 Cortex A9 cores, NEON, 800 MHz maximum reported frequency, armeabi-v7a |
| Display and input | 428 × 240 landscape, OpenGL ES 2.0, Bluetooth glove remote with directional keys, Select and Back |
| Memory | 691,012 kB reported RAM. Available memory varies with the original services. |
| Storage | 251 MiB system, 314 MiB factory, 713 MiB data, 123 MiB cache. Shared storage uses space on data. |
| GPS | TI NaviLink, navd and vendor GPS HAL. Stock GPS provider available. |
| Sensors | Accelerometer, magnetometer, gyro, LPS25 pressure altimeter, Android rotation and gravity sensors |
| Connectivity | USB MTP and ADB, Classic Bluetooth and proprietary remote services. Wi-Fi disabled on the test HUD. |
| Power | TWL6030 driver. Android reported an absent battery even while the driver measured charging and voltage. Capacity and runtime require a physical discharge test. |
| Boot | U-Boot 1.1.4, boot and recovery partitions present. Lock state and rollback capability unconfirmed. |

## Storage layout

The MMC reports 1,875,968 KiB. Partition labels in order are xloader, bootloader, ubootenv, misc, efs, crypto, recovery, boot, system, cache and userdata. On this build efs is mounted at `/factory`. Shared storage is available through `/sdcard` and `/storage/sdcard0`. The unprivileged shell could not read raw partitions. [Backup scope](RECOVERY.md)

## What must keep running

The original inventory contained 57 packages, including 29 Recon packages. The recorder, ReconTranscendService, runs within the phone process and handles position, pressure, statistics and RIB files. Its alarms alone are insufficient evidence of waste. DashWarning starts core services. Dashlauncher, LiveStats, DashSettings, IntroVideo and the app launcher cooperate on the original user interface.

Keep the vendor Bluetooth stack, remote, HUDService, recording service, original maps, power menu and Shutdowner. The Bluetooth MAP messaging profile is separate from the resort map app. No separate active Garmin VIRB workload was identified on this firmware. No system packages were removed.

The tested shell had no root privileges and lacked several modern Android commands. The apps use public Android APIs. They require no legacy Recon SDK or online service. Measurements and remaining uncertainty are documented in [test results](TEST_RESULTS.md).
