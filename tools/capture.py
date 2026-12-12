"""Collect a private read-only snapshot of a Recon Snow2 via USB."""

import argparse
import hashlib
import re
import subprocess
import zipfile
from datetime import UTC, datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SAMPLES = """date
cat /proc/uptime
dumpsys battery
dumpsys batteryinfo
cat /sys/class/power_supply/twl6030_battery/uevent
cat /proc/meminfo
ps
dumpsys meminfo
dumpsys cpuinfo
dumpsys power
dumpsys alarm
dumpsys location
dumpsys sensorservice
dumpsys activity
dumpsys window
df"""
INVENTORY = """getprop
id
uname -a
mount
cat /proc/partitions
cat /proc/cpuinfo
cat /proc/cmdline
cat /proc/version
ls -la /dev/block/
ls -la /dev/block/platform/omap/omap_hsmmc.1/by-name/
ls -la / /data/ /cache/ /data/app/ /data/data/ /data/local/tmp/
ls -la /system/bin/su /system/xbin/su
ls -la /sdcard/
ls -laR /system
ls -laR /factory
ls -laR /storage/sdcard0
content query --uri content://settings/system
content query --uri content://settings/secure
pm list packages -f
pm list packages -3
pm list features
pm list libraries
service list
dumpsys package
dumpsys input
dumpsys wifi
dumpsys bluetooth
dumpsys connectivity
dumpsys settings
dumpsys batterystats
cat /sys/class/graphics/fb0/virtual_size
cat /sys/class/power_supply/twl6030_usb/uevent
cat /default.prop
logcat -d -v time"""


def target(serial: str) -> list[str]:
    adb = ["adb", "-s", serial]
    for prop, expected in (
        ("ro.product.model", "Snow2"),
        ("ro.product.manufacturer", "Recon_Instruments"),
    ):
        actual = (
            subprocess.check_output([*adb, "shell", "getprop", prop], timeout=15)
            .strip()
            .decode("ascii")
        )
        if actual != expected:
            raise SystemExit("Target is not a Recon Snow2.")
    return adb


def digest(path: Path) -> str:
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def verify(folder: Path) -> None:
    count = size = archives = 0
    seen: set[Path] = set()
    for line in (folder / "SHA256SUMS").read_text(encoding="utf-8").splitlines():
        expected, name = line.split(" ", 1)
        name = name.removeprefix(" ")
        path = (folder / name).resolve()
        if (
            path in seen
            or not path.is_relative_to(folder.resolve())
            or digest(path) != expected
        ):
            raise ValueError(f"Checksum failed for {name}")
        seen.add(path)
        if (
            path.suffix.lower() in {".apk", ".jar", ".zip"}
            or path.name == "factory.bin"
        ):
            with zipfile.ZipFile(path) as archive:
                bad = archive.testzip()
                if bad:
                    raise ValueError(f"CRC failed for {name}/{bad}")
            archives += 1
        count += 1
        size += path.stat().st_size
    if not count:
        raise ValueError("Empty manifest")
    if seen != {
        p.resolve()
        for p in folder.rglob("*")
        if p.is_file() and p != folder / "SHA256SUMS"
    }:
        raise ValueError("Snapshot contains files missing from the manifest")
    print(f"Verified {count} files, {size} bytes, {archives} archives.")


def capture(serial: str, sample: bool) -> None:
    adb = target(serial)
    stamp = datetime.now(UTC).strftime("%Y%m%dT%H%M%SZ")
    out = ROOT / "diagnostics" / stamp
    out.mkdir(parents=True)
    print(out.name, flush=True)
    commands = SAMPLES.splitlines()
    if not sample:
        commands.extend(INVENTORY.splitlines())
    with (out / "commands.txt").open("x", encoding="utf-8") as log:
        for cmd in commands:
            name = cmd.replace(" ", "_").replace("/", "_").replace(":", "_") + ".txt"
            proc = subprocess.run(
                [*adb, "shell", cmd], capture_output=True, timeout=60, check=False
            )
            (out / name).write_bytes(
                (proc.stdout + proc.stderr).replace(b"\r\r\n", b"\n")
            )
            print(name, proc.returncode, cmd, file=log, flush=True)
            proc.check_returncode()
    if sample:
        return
    folder = ROOT / "backups" / stamp
    folder.mkdir(parents=True)
    packages = (out / "pm_list_packages_-f.txt").read_text(encoding="utf-8")
    # This build has a dangling /system/vendor/firmware/hdcp.keys link.
    # Pulling the parent in one operation aborts the whole transfer.
    sources = ["/storage/sdcard0", "/factory", "/default.prop"]
    sources.extend(
        "/system/" + child
        for child in (
            "app",
            "build.prop",
            "framework",
            "lib",
            "fonts",
            "media",
            "tts",
            "usr",
            "xbin",
            "bin",
            "vendor/bin",
            "vendor/lib",
            "vendor/firmware/tesla-dsp.bin",
        )
    )
    listing = (out / "ls_-laR__system.txt").read_text(encoding="utf-8")
    root = listing.split("/system/etc:\n", 1)[1].split("\n\n", 1)[0]
    sources.extend(
        "/system/etc/" + row.split()[-1]
        for row in root.splitlines()
        if row.split()[-1] not in {"bluetooth", "dbus.conf"}
    )
    sources.append("/system/etc/bluetooth/blacklist.conf")
    sources.extend(
        line[8:].rsplit("=", 1)[0]
        for line in packages.splitlines()
        if line.startswith("package:/data/app/")
    )
    failures = 0
    with (out / "pull.txt").open("xb") as log:
        for source in sources:
            if not re.fullmatch(r"/[A-Za-z0-9._/-]+", source) or ".." in source.split(
                "/"
            ):
                raise ValueError("Unexpected device path")
            dest = folder / source.lstrip("/")
            if not dest.resolve().is_relative_to(folder.resolve()):
                raise ValueError("Path leaves backup folder")
            dest.parent.mkdir(parents=True, exist_ok=True)
            print("Reading", source, flush=True)
            proc = subprocess.run(
                [*adb, "pull", source, str(dest)],
                stdout=log,
                stderr=subprocess.STDOUT,
                timeout=900,
                check=False,
            )
            if proc.returncode:
                failures += 1
    files = sorted(path for path in folder.rglob("*") if path.is_file())
    with (folder / "SHA256SUMS").open("x", encoding="utf-8") as manifest:
        for path in files:
            print(
                digest(path),
                "  ",
                path.relative_to(folder).as_posix(),
                sep="",
                file=manifest,
            )
    verify(folder)
    if failures:
        raise SystemExit(
            f"{failures} pulls reported errors. Inspect the private pull log."
        )


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--serial")
    source.add_argument("--verify", type=Path)
    parser.add_argument("--sample", action="store_true", help="Diagnostics only")
    args = parser.parse_args()
    if args.verify:
        verify(args.verify)
    else:
        capture(args.serial, args.sample)
