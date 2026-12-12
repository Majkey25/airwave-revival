"""Preview one checked Snow2 APK install. Only --apply can write to the HUD."""

import argparse
import re
import subprocess
import tempfile
from pathlib import Path

from capture import ROOT, digest, target

PACKAGES = {
    "hud": "com.majkeylab.airwave",
    "link": "com.majkeylab.airwavelink",
    "offline": "com.majkeylab.airwaveoffline",
}


def shell(adb: list[str], *args: str) -> str:
    return subprocess.check_output(
        [*adb, "shell", *args], timeout=30, encoding="utf-8"
    ).strip()


def check_build(adb: list[str]) -> None:
    for key, expected in {
        "ro.product.name": "lean_jet",
        "ro.product.device": "jet",
        "ro.build.version.sdk": "16",
    }.items():
        if shell(adb, "getprop", key) != expected:
            raise SystemExit(f"Unsupported build ({key}). No install.")
    info = shell(adb, "dumpsys", "package", "com.reconinstruments.dashsettings")
    if not re.search(r"(?m)^\s*versionCode=6766(?:\s|$)", info) or not re.search(
        r"(?m)^\s*versionName=3\.0\s*$", info
    ):
        raise SystemExit("Expected Recon 3.0 build 6766. No install.")


def release_apk(name: str) -> Path:
    relative = f"apps/{name}.apk"
    apk = ROOT / relative
    if not apk.is_file() or not (ROOT / "SHA256SUMS").is_file():
        raise SystemExit("Extract the complete release ZIP including SHA256SUMS.")
    hashes = (ROOT / "SHA256SUMS").read_text(encoding="ascii").splitlines()
    if hashes.count(f"{digest(apk)}  {relative}") != 1:
        raise SystemExit("APK checksum mismatch. Download a fresh release.")
    return apk


def installed(adb: list[str], package: str, *, save: bool = False) -> str | None:
    result = shell(adb, "pm", "path", package)
    if not result:
        if f"package:{package}" in shell(adb, "pm", "list", "packages").splitlines():
            raise SystemExit("Cannot locate installed APK. Stop and inspect the HUD.")
        return None
    if not re.fullmatch(
        r"package:/data/app/" + re.escape(package) + r"-\d+\.apk", result
    ):
        raise SystemExit("Unexpected Android package path. No replacement.")
    scratch = ROOT / ".reference/tmp"
    scratch.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=scratch) as work:
        prior = Path(work) / "installed.apk"
        subprocess.run([*adb, "pull", result[8:], str(prior)], timeout=60, check=True)
        checksum = digest(prior)
        if save:
            backup = ROOT / "backups" / f"{package}-{checksum}.apk"
            backup.parent.mkdir(exist_ok=True)
            if not backup.exists():
                with backup.open("xb") as out:
                    out.write(prior.read_bytes())
            if digest(backup) != checksum:
                raise SystemExit("Previous APK checksum mismatch. No update.")
            print(f"Previous APK saved under backups/{backup.name}")
        return checksum


def install(serial: str, app: str, apply: bool, update: bool) -> None:
    apk = release_apk(app)
    package = PACKAGES[app]
    adb = target(serial)
    check_build(adb)
    expected = digest(apk)
    before = installed(adb, package)
    print(f"Snow2 | Recon 3.0 (6766) | {package}")
    if before == expected:
        print("Already installed. The APK matches this release.")
        return
    if before and not update:
        raise SystemExit(
            "Different APK installed. Keep a backup before using --update."
        )
    if not apply:
        print("Preview only. Add --apply to " + ("update." if before else "install."))
        return
    if installed(adb, package, save=bool(before)) != before or digest(apk) != expected:
        raise SystemExit("APK changed during verification. No install.")
    subprocess.run(
        [*adb, "install", *(["-r"] if before else []), str(apk)],
        check=True,
        timeout=120,
    )
    if installed(adb, package) != expected:
        raise SystemExit("Installed bytes could not be verified. See RECOVERY.md.")
    print("APK verified. Follow INSTALL.md to check the app on the goggles.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--serial", required=True, help="Snow2 serial from adb devices -l"
    )
    parser.add_argument("app", choices=PACKAGES)
    parser.add_argument(
        "--apply", action="store_true", help="Allow the selected install"
    )
    parser.add_argument(
        "--update", action="store_true", help="Permit a backed up update"
    )
    args = parser.parse_args()
    install(args.serial, args.app, args.apply, args.update)
