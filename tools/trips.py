"""Copy Snow2 trips over USB and export recorded UTC observations to GPX 1.1."""

import argparse
import hashlib
import os
import struct
import subprocess
from collections.abc import Iterator
from contextlib import suppress
from datetime import UTC, date, datetime, timedelta
from io import BytesIO
from pathlib import Path

from capture import ROOT, digest, target

HEADER = bytes.fromhex("08 80 c1 c2 43 44 45 06 47")
GPX = "http://www.topografix.com/GPX/1/1"
EXT = "urn:airwave-revival:snow2:1"
RECORD = struct.Struct(">BBB4s4sHhHBH")


def coordinate(raw: bytes, limit: int) -> float:
    degrees, sign_minutes, hundredths, remainder = raw
    minutes = sign_minutes & 127
    value = degrees + (minutes + hundredths / 100 + remainder / 10000) / 60
    if minutes >= 60 or max(hundredths, remainder) >= 100 or value > limit:
        raise ValueError("Invalid RIB coordinate")
    return -value if sign_minutes & 128 else value


def observations(data: bytes) -> Iterator[tuple[datetime, bytes]]:
    if not data.startswith(HEADER) or (len(data) - len(HEADER)) % RECORD.size:
        raise ValueError(
            "Unexpected DAY header or partial record. Keep the original and retry after recording stops."
        )
    day: date | None = None
    last: datetime | None = None
    for (
        hour,
        minute,
        second,
        lat,
        lon,
        speed,
        altitude,
        pressure,
        temp,
        quality,
    ) in RECORD.iter_unpack(memoryview(data)[len(HEADER) :]):
        if hour & 128:
            day = date(2000 + (hour & 127), minute, second)
            continue  # Date markers have no time of day.
        if day is None:
            raise ValueError("Missing UTC date marker")
        when = datetime(day.year, day.month, day.day, hour, minute, second, tzinfo=UTC)
        if last and when < last:
            if last.hour != 23 or hour != 0 or day != last.date():
                raise ValueError("Clock moved backwards. Inspect source before import.")
            day += timedelta(days=1)
            when += timedelta(days=1)
        last = when
        # Only numbers and UTC timestamps enter the XML. Keep the original byte
        # format so repeat exports still match files made with ElementTree.
        point = (
            f'<trkpt lat="{coordinate(lat, 90):.8f}" lon="{coordinate(lon, 180):.8f}">'
        )
        if altitude != -10000:
            point += f"<ele>{altitude}</ele>"
        point += f"<time>{when:%Y-%m-%dT%H:%M:%SZ}</time>"
        if quality >> 10:
            point += f"<sat>{quality >> 10}</sat>"
        point += (
            f"<extensions><aw:speedKmh>{speed / 10:.1f}</aw:speedKmh>"
            f"<aw:accuracyM>{quality & 1023}</aw:accuracyM>"
        )
        if pressure:
            point += f"<aw:pressureHpa>{pressure / 50:.2f}</aw:pressureHpa>"
        if temp:
            point += f"<aw:temperatureC>{temp - 40}</aw:temperatureC>"
        yield when, (point + "</extensions></trkpt>").encode("utf-8")


def convert(data: bytes) -> tuple[bytes, int]:
    xml = BytesIO()
    xml.write(
        (
            "<?xml version='1.0' encoding='utf-8'?>\n"
            f'<gpx xmlns="{GPX}" xmlns:aw="{EXT}" version="1.1" creator="Airwave Revival">'
            "<trk><name>Snow2</name><trkseg>"
        ).encode("utf-8")
    )
    previous: datetime | None = None
    count = 0
    for when, point in observations(data):
        # Do not draw straight lines across gaps in the one-second recording.
        if previous and when - previous > timedelta(seconds=2):
            xml.write(b"</trkseg><trkseg>")
        xml.write(point)
        previous = when
        count += 1
    xml.write(b"</trkseg></trk></gpx>")
    return (xml.getvalue() if count else b"", count)


def export(source: Path, dest: Path) -> int:
    files = sorted(source.glob("DAY*.RIB"))
    if not files:
        raise ValueError("No DAY files in the selected TripData folder")
    dest.mkdir(parents=True, exist_ok=True)
    total = 0
    for path in files:
        data = path.read_bytes()
        xml, count = convert(data)
        if count:
            out = dest / f"{path.stem}-{hashlib.sha256(data).hexdigest()[:16]}.gpx"
            if out.exists():
                if out.read_bytes() != xml:
                    raise FileExistsError(f"Different export already exists at {out}")
            else:
                stream = out.open("xb")
                created = None
                try:
                    with stream:
                        created = os.fstat(stream.fileno())
                        stream.write(xml)
                except OSError:
                    # A different file may have taken this name during the write.
                    with suppress(OSError):
                        if created is not None and os.path.samestat(created, out.stat()):
                            out.unlink()
                    raise
            total += count
        print(f"{path.name} | {count} timed samples")
    return total


def pull(serial: str, dest: Path) -> Path:
    adb = target(serial)
    folder = dest / datetime.now(UTC).strftime("%Y%m%dT%H%M%SZ")
    folder.mkdir(parents=True)
    for name in ("TripData", "Verification"):
        subprocess.run(
            [*adb, "pull", "/sdcard/ReconApps/TripData", str(folder / name)],
            check=True,
            timeout=180,
        )

    def manifest(name: str) -> dict[str, str]:
        root = folder / name
        return {
            p.relative_to(root).as_posix(): digest(p)
            for p in root.rglob("*")
            if p.is_file()
        }

    if manifest("TripData") != manifest("Verification"):
        raise ValueError("Trip changed during transfer. Stop recording before export.")
    return folder / "TripData"


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--serial")
    source.add_argument("--folder", type=Path)
    parser.add_argument("--out", type=Path, default=ROOT / "activities")
    args = parser.parse_args()
    folder = args.folder or pull(args.serial, args.out / "raw")
    print(f"Exported {export(folder, args.out / 'gpx')} points locally.")
