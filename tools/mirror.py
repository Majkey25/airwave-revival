"""View and control a connected Snow2 from the paired PC's Android phone."""

import argparse
import re
import socket
import struct
import subprocess
import time
import zlib

from capture import digest, target
from install import check_build, release_apk, shell

PACKAGE = "com.majkeylab.airwavephone"
SOCKET = "localabstract:com.majkeylab.airwavephone.mirror"
KEYS = {4, 19, 20, 21, 22, 23}
APPS = {100: "com.majkeylab.airwave/.Hud", 101: "com.majkeylab.airwavelink/.Link"}


def frame(raw: bytes) -> bytes:
    """Old ADB shells add CR before LF, even inside compressed image data."""
    for image in (raw, raw.replace(b"\r\n", b"\n"), raw.replace(b"\r\r\n", b"\n")):
        if not image.startswith(b"\x89PNG\r\n\x1a\n"):
            continue
        i = 8
        while i + 12 <= len(image):
            end = i + 8 + int.from_bytes(image[i : i + 4], "big")
            if end + 4 > len(image) or zlib.crc32(image[i + 4 : end]) != int.from_bytes(
                image[end : end + 4], "big"
            ):
                break
            if image[i + 4 : i + 8] == b"IEND" and end + 4 == len(image):
                return image
            i = end + 4
    raise ValueError("Invalid Snow2 frame")


def action(key: int) -> list[str]:
    if key in KEYS:
        return ["input", "keyevent", str(key)]
    if key in APPS:
        return ["am", "start", "-n", APPS[key]]
    raise ValueError("Unknown remote control")


def theme(hud: list[str]) -> int:
    value = shell(
        hud,
        "content",
        "query",
        "--uri",
        "content://com.majkeylab.airwave.display/theme",
    )
    match = re.fullmatch(r"Row: 0 theme=([0-3])", value)
    return ord(match[1]) if match else 0


def run(hud_id: str, phone_id: str, apply: bool, minutes: int) -> None:
    if hud_id == phone_id:
        raise SystemExit("Select two different devices.")
    hud = target(hud_id)
    check_build(hud)
    phone = ["adb", "-s", phone_id]
    path = shell(phone, "pm", "path", "--user", "0", PACKAGE).removeprefix("package:")
    if not re.fullmatch(r"/data/app/[\w.=/~-]+/base\.apk", path):
        raise SystemExit("Install Airwave Link on the phone first.")
    if not shell(phone, "sha256sum", path).startswith(
        digest(release_apk("phone")) + " "
    ):
        raise SystemExit("Use the matching Airwave Link release on the phone and PC.")
    if not apply:
        print("Verified both devices. Open HUD on the phone and add --apply to share.")
        return
    focus = shell(phone, "dumpsys window | grep mCurrentFocus")
    if PACKAGE not in focus or ".Mirror" not in focus:
        raise SystemExit("Open HUD in Airwave Link and keep the screen unlocked.")
    port = subprocess.check_output(
        [*phone, "forward", "tcp:0", SOCKET], timeout=10, text=True
    ).strip()
    if not port.isdecimal():
        raise SystemExit("Could not allocate a local ADB port.")
    try:
        with socket.create_connection(("127.0.0.1", int(port)), timeout=8) as conn:
            conn.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
            if conn.recv(1) != b"V":
                raise SystemExit("Open the HUD tab on the phone first.")
            print("Sharing Snow2. Leave HUD on the phone to stop.", flush=True)
            until = time.monotonic() + 60 * minutes
            count = 0
            start = time.monotonic()
            color = theme(hud)
            while time.monotonic() < until:
                raw = subprocess.check_output(
                    [*hud, "shell", "screencap", "-p"], timeout=8
                )
                png = frame(raw)
                conn.sendall(struct.pack(">I", (color << 24) | len(png)) + png)
                count += 1
                reply = conn.recv(1)
                if not reply:
                    break
                if reply != b"\x00":
                    shell(hud, *action(reply[0]))
                    if reply[0] in (21, 22, 23):
                        color = theme(hud)
            print(f"{count} frames in {time.monotonic() - start:.1f} seconds")
    finally:
        subprocess.run(
            [*phone, "forward", "--remove", f"tcp:{port}"], check=True, timeout=10
        )


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--hud", required=True)
    parser.add_argument("--phone", required=True)
    parser.add_argument("--minutes", type=int, default=15, choices=range(1, 61))
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    try:
        run(args.hud, args.phone, args.apply, args.minutes)
    except KeyboardInterrupt:
        print("Sharing stopped.")
    except (OSError, ValueError, subprocess.SubprocessError):
        raise SystemExit(
            "Link ended. Check both devices and reopen the HUD tab."
        ) from None
