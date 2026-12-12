"""Preserve private remote state and case-colliding files omitted by Windows."""

import argparse
import re
import subprocess
import zipfile

from capture import ROOT, digest, target, verify


def collect(serial: str, stamp: str) -> None:
    if not re.fullmatch(r"[0-9]{8}T[0-9]{6}Z", stamp):
        raise ValueError("Invalid snapshot name")
    adb = target(serial)
    original = ROOT / "backups" / stamp
    verify(original)
    out = original.with_name(stamp + "-extra")
    if out.exists():
        verify(out)
        return
    out.mkdir()
    files = ["/data/system/BLE.RIB", "/data/system/uiderrors.txt"]
    with zipfile.ZipFile(original / "factory/images/factory.bin") as factory:
        for item in factory.infolist():
            name = item.filename
            if re.fullmatch(r"system/media/audio/[a-z]+/[A-Za-z0-9_]+\.ogg", name):
                local = original / name
                if local.read_bytes() != factory.read(item):
                    files.append("/" + name)
        for source in files:
            dest = out / source[1:]
            dest.parent.mkdir(parents=True, exist_ok=True)
            subprocess.run([*adb, "pull", source, str(dest)], check=True, timeout=30)
            if source.startswith("/system/") and dest.read_bytes() != factory.read(
                source[1:]
            ):
                raise ValueError(f"Different content for {source}")
    with (out / "SHA256SUMS").open("x", encoding="utf-8") as manifest:
        for source in files:
            print(digest(out / source[1:]), source[1:], sep="  ", file=manifest)
    verify(out)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("snapshot")
    opts = parser.parse_args()
    collect(opts.serial, opts.snapshot)
