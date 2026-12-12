"""Pack worldwide named downhill areas into an indexed offline phone map."""

import hashlib
import json
import math
import struct
from dataclasses import dataclass, field
from itertools import pairwise
from pathlib import Path
from typing import TypedDict
from zipfile import ZipFile

from capture import ROOT
from ski_data import AREAS, Geometry

LAND = "0b8e670cf80dce9cbebe2a193bc44ba5602758c22e1fa603980553646d7ff162"
SHORT = {source: title for title, source in AREAS.values()}


class Membership(TypedDict):
    id: str
    name: str | None
    status: str
    activities: list[str]


class Area(TypedDict):
    properties: Membership


class Place(TypedDict):
    iso3166_1Alpha2: str | None


class Properties(TypedDict):
    name: str | None
    ref: str | None
    skiAreas: list[Area]
    places: list[Place]
    status: str
    uses: list[str]
    difficulty: str | None


class Feature(TypedDict):
    geometry: Geometry
    properties: Properties


def y(lat: float) -> float:
    return -math.degrees(
        math.asinh(math.tan(math.radians(max(-85.05113, min(85.05113, lat)))))
    )


def world(file: Path) -> bytearray:
    if hashlib.sha256(file.read_bytes()).hexdigest() != LAND:
        raise ValueError("Unexpected Natural Earth land source")
    with ZipFile(file) as archive:
        data = archive.read("ne_50m_land.shp")
    output = bytearray(b"AWS2")
    cursor = 100
    while cursor < len(data):
        size = struct.unpack_from(">I", data, cursor + 4)[0] * 2
        record = data[cursor + 8 : cursor + 8 + size]
        cursor += size + 8
        parts, total = struct.unpack_from("<II", record, 36)
        indices = (*struct.unpack_from(f"<{parts}I", record, 44), total)
        base = 44 + parts * 4
        for start, end in pairwise(indices):
            output.extend(struct.pack(">I", end - start))
            for lon, lat in struct.iter_unpack(
                "<dd", record[base + start * 16 : base + end * 16]
            ):
                output.extend(struct.pack(">ff", lon, y(lat)))
    output.extend(bytes(4))
    return output


def label(text: str) -> bytes:
    value = text[:180].encode("utf-8")
    return struct.pack(">H", len(value)) + value


@dataclass
class Resort:
    name: str
    country: str
    west: float = 180
    north: float = 180
    east: float = -180
    south: float = -180
    lines: bytearray = field(default_factory=bytearray)
    runs: int = 0
    lifts: int = 0

    def add(self, kind: int, points: list[tuple[int, int]], wire: bytes) -> None:
        self.lines.extend(wire)
        self.runs += int(kind != 6)
        self.lifts += int(kind == 6)
        xs, ys = zip(*points)
        self.west = min(self.west, min(xs) / 100000)
        self.east = max(self.east, max(xs) / 100000)
        self.north = min(self.north, min(ys) / 100000)
        self.south = max(self.south, max(ys) / 100000)


def encode(kind: int, title: str, points: list[tuple[int, int]]) -> bytes:
    data = bytearray([kind])
    data.extend(label(title))
    x, y0 = points[0]
    data.extend(struct.pack(">Iii", len(points), x, y0))
    for a, b in points[1:]:
        dx, dy = a - x, b - y0
        if abs(dx) > 32767 or abs(dy) > 32767:
            data.extend(struct.pack(">hii", -32768, a, b))
        else:
            data.extend(struct.pack(">hh", dx, dy))
        x, y0 = a, b
    return bytes(data)


def collect(folder: Path) -> dict[str, Resort]:
    areas: dict[str, Resort] = {}
    for layer in ("runs", "lifts"):
        with (folder / (layer + ".geojson")).open("rb") as stream:
            if (
                json.loads(stream.readline().strip() + b"]}").get("type")
                != "FeatureCollection"
            ):
                raise ValueError("Expected OpenSkiData v16")
            for row in stream:
                row = row.strip()
                if row == b"," or not row:
                    continue
                if row == b"]}":
                    break
                item: Feature = json.loads(row.removesuffix(b","))
                p, g = item["properties"], item["geometry"]
                if p["status"] != "operating" or g["type"] != "LineString":
                    continue
                if layer == "runs" and "downhill" not in p["uses"]:
                    continue
                members = [
                    a["properties"]
                    for a in p["skiAreas"]
                    if a["properties"]["status"] == "operating"
                    and "downhill" in a["properties"]["activities"]
                    and a["properties"]["name"]
                ]
                if not members:
                    continue
                country = (
                    next(
                        (
                            v["iso3166_1Alpha2"]
                            for v in p["places"]
                            if v.get("iso3166_1Alpha2")
                        ),
                        "",
                    )
                    or ""
                )
                points = [
                    (round(v[0] * 100000), round(y(v[1]) * 100000))
                    for v in g["coordinates"]
                ]
                if len(points) < 2:
                    continue
                kind = (
                    6
                    if layer == "lifts"
                    else {
                        "easy": 7,
                        "novice": 7,
                        "intermediate": 8,
                        "advanced": 9,
                        "expert": 9,
                    }.get(p.get("difficulty") or "", 10)
                )
                title = " ".join(
                    dict.fromkeys(t for t in (p.get("ref"), p.get("name")) if t)
                )
                wire = encode(kind, title, points)
                for member in members:
                    key = member["id"]
                    name = member["name"] or ""
                    if key not in areas:
                        areas[key] = Resort(SHORT.get(name, name), country)
                    areas[key].add(kind, points, wire)
            else:
                raise ValueError("Truncated " + layer)
    return areas


def main() -> None:
    folder = ROOT / ".reference"
    data = world(folder / "ne_50m_land.zip")
    areas = sorted(collect(folder).values(), key=lambda area: area.name.casefold())
    data.extend(struct.pack(">I", len(areas)))
    for area in areas:
        data.extend(label(area.name))
        data.extend(label(area.country))
        data.extend(
            struct.pack(
                ">ffffIII",
                area.west,
                area.north,
                area.east,
                area.south,
                area.runs,
                area.lifts,
                len(area.lines),
            )
        )
        data.extend(area.lines)
    (ROOT / "maps" / "world.awm").write_bytes(data)
    print(
        len(areas),
        "areas",
        len({a.country for a in areas if a.country}),
        "countries",
        len(data),
        "bytes",
        hashlib.sha256(data).hexdigest(),
    )
    print(sum(a.runs for a in areas), "runs", sum(a.lifts for a in areas), "lifts")


if __name__ == "__main__":
    main()
