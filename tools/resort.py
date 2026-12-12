"""Build a compact vector map from one small OpenStreetMap API 0.6 JSON extract."""

import argparse
import json
import math
import re
import urllib.request
from collections import Counter
from pathlib import Path
from typing import Literal, NotRequired, TypedDict

from capture import ROOT


class Node(TypedDict):
    type: Literal["node"]
    id: int
    lat: float
    lon: float
    tags: NotRequired[dict[str, str]]


class Way(TypedDict):
    type: Literal["way"]
    nodes: list[int]
    tags: NotRequired[dict[str, str]]


class Relation(TypedDict):
    type: Literal["relation"]


Point = tuple[float, float]
LIFTS = {
    "chair_lift",
    "mixed_lift",
    "gondola",
    "cable_car",
    "drag_lift",
    "t-bar",
    "j-bar",
    "platter",
    "rope_tow",
    "magic_carpet",
}


def feature(tags: dict[str, str]) -> str | None:
    if tags.get("aerialway") in LIFTS:
        return "lift"
    if "downhill" in tags.get("piste:type", "").split(";"):
        return "piste"
    if tags.get("natural") == "peak":
        return "peak"
    if tags.get("amenity") in {"shelter", "restaurant", "toilets", "parking"}:
        return tags["amenity"]
    return None


def build(name: str, data: bytes) -> bytes:
    if not name.strip() or len(name) > 32:
        raise ValueError("Use a resort name of 1 to 32 characters")
    elements: list[Node | Way | Relation] = json.loads(data)["elements"]
    nodes: dict[int, Point] = {}
    for e in elements:
        if e["type"] == "node":
            lon, lat = e["lon"], e["lat"]
            if not (-180 <= lon <= 180 and -90 <= lat <= 90):
                raise ValueError("Invalid coordinates")
            nodes[e["id"]] = round(lon, 6), round(lat, 6)
    lines: list[tuple[str, str, list[Point]]] = []
    landmarks: list[tuple[str, str, Point]] = []
    for e in elements:
        if e["type"] == "relation":
            continue
        tags = e.get("tags", {})
        kind = feature(tags)
        if not kind or e["type"] not in ("way", "node"):
            continue
        coords = (
            [nodes[i] for i in e["nodes"]] if e["type"] == "way" else [nodes[e["id"]]]
        )
        if kind in {"lift", "piste"}:
            if len(coords) >= 2 and tags.get("area") != "yes":
                lines.append((kind, tags.get("piste:difficulty", ""), coords))
        elif coords:
            title = tags.get("name", "")
            if kind == "peak" and tags.get("ele"):
                title += f" {tags['ele']} m"
            center = (
                round(sum(p[0] for p in coords) / len(coords), 6),
                round(sum(p[1] for p in coords) / len(coords), 6),
            )
            landmarks.append((kind, title[:40], center))
    counts = Counter(row[0] for row in lines)
    if not counts["piste"] or not counts["lift"]:
        raise ValueError("No complete ski area. Include downhill pistes and lifts.")
    print(
        f"{name} | {counts['piste']} piste ways, {counts['lift']} lift ways, {len(landmarks)} landmarks"
    )
    result = json.dumps(
        {
            "name": name,
            "lines": lines,
            "points": landmarks,
            "source": "© OpenStreetMap contributors | ODbL 1.0 | https://openstreetmap.org/copyright",
        },
        separators=(",", ":"),
        ensure_ascii=False,
        allow_nan=False,
    ).encode()
    if len(result) > 250_000:
        raise ValueError("Split the resort into smaller areas for the HUD")
    return result


def fetch(bounds: list[float]) -> bytes:
    w, s, e, n = bounds
    if not (
        -180 <= w < e <= 180
        and -90 <= s < n <= 90
        and (e - w) * (n - s) <= 0.01
        and math.isfinite(n)
    ):
        raise ValueError("Use a small area up to 0.01 square degrees")
    url = "https://api.openstreetmap.org/api/0.6/map.json?bbox=" + ",".join(
        map(str, bounds)
    )
    req = urllib.request.Request(
        url, headers={"User-Agent": "AirwaveRevival/1.0 (personal offline ski map)"}
    )
    with urllib.request.urlopen(req, timeout=60) as response:
        return response.read(32 * 1024 * 1024)


def save(slug: str, asset: bytes) -> None:
    if not re.fullmatch("[a-z][a-z0-9_]{0,40}", slug):
        raise ValueError(
            "Use a short lowercase filename of letters, digits and underscores"
        )
    output = ROOT / "maps" / (slug + ".json")
    output.parent.mkdir(exist_ok=True)
    if output.exists() and output.read_bytes() != asset:
        raise FileExistsError("Use a fresh filename to keep the previous version")
    if not output.exists():
        with output.open("xb") as file:
            file.write(asset)
    print(f"{output.name} | {len(asset)} bytes")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("slug")
    parser.add_argument("name")
    inputs = parser.add_mutually_exclusive_group(required=True)
    inputs.add_argument("--file", type=Path)
    inputs.add_argument(
        "--bbox", nargs=4, type=float, metavar=("WEST", "SOUTH", "EAST", "NORTH")
    )
    args = parser.parse_args()
    asset = build(args.name, args.file.read_bytes() if args.file else fetch(args.bbox))
    save(args.slug, asset)
