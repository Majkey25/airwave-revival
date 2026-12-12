# Contributing

Start with [the build guide](BUILD.md). Keep the speed and map app independent from Bluetooth. Use stock Android APIs available on the target. Preserve the original launcher, pairing, activity recording and power management. Include a reversible test procedure for device changes.

Report the HUD model, Recon version, Android API level, app version, exact steps and observed result. Distinguish a physical remote from ADB input. For phone issues include the phone model, Android version and the failed step. Do not share serials, Bluetooth addresses, pairing codes, logs, GPX, RIB files, diagnostic dumps, keys, APKs from original firmware or screenshots containing private information.

Use synthetic examples in tests. Keep the upstream credit and license with any new map database. Run the Python and Java checks before submission. For UI changes include redacted screenshots and say which display you tested. Never upload private recordings to reproduce a bug.
