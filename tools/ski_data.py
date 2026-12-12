"""Filter the daily OpenSkiData GeoJSON downloads locally, once for all resorts."""

import json
from pathlib import Path
from typing import TypedDict

from capture import ROOT
from resort import Point, save

# Match the daily data by ski area membership, not arbitrary bounding boxes.
AREAS = {
    "a_schladming": (
        "Schladming",
        "4-Berge-Skischaukel Schladming, 4-mountain ski area Schladming",
    ),
    "jasna": ("Jasná", "Jasna Low Tatras"),
    "klinovec": ("Klínovec", "Skiareál Klínovec"),
    "kronplatz": (
        "Kronplatz",
        "Kronplatz - Plan de Corones, Kronplatz, Plan de Corones",
    ),
}
CREDIT = (
    "OpenSkiData / OpenSkiMap.org, © OpenStreetMap contributors (ODbL), "
    "Skimap.org, Who's On First, © Mapterhorn | https://openskidata.org/"
)
Line = tuple[str, str, list[Point]]
Mark = tuple[str, str, Point]


class AreaName(TypedDict):
    name: str | None


class Area(TypedDict):
    properties: AreaName


class Properties(TypedDict):
    status: str
    skiAreas: list[Area]
    name: str | None
    difficulty: str | None
    uses: list[str]
    liftType: str


class Geometry(TypedDict):
    type: str
    coordinates: list[list[float]]


class Feature(TypedDict):
    properties: Properties
    geometry: Geometry


def extract(folder: Path, areas: dict[str, tuple[str, str]]) -> dict[str, bytes]:
    lines: dict[str, list[Line]] = {key: [] for key in areas}
    marks: dict[str, list[Mark]] = {key: [] for key in areas}
    lookup = {name: key for key, (_, name) in areas.items()}
    terms = [json.dumps(name, ensure_ascii=False).encode() for name in lookup]
    for layer in ("runs", "lifts"):
        with (folder / (layer + ".geojson")).open("rb") as stream:
            # The daily v16 download puts one feature on each line. Keep RAM bounded.
            header = json.loads(stream.readline().strip() + b"]}")
            if header.get("type") != "FeatureCollection":
                raise ValueError("Expected the OpenSkiData FeatureCollection export")
            finished = False
            for row in stream:
                row = row.strip()
                if row == b"]}":
                    finished = True
                    break
                if not any(term in row for term in terms):
                    continue
                feature: Feature = json.loads(row.removesuffix(b","))
                props, geo = feature["properties"], feature["geometry"]
                if props["status"] != "operating" or geo["type"] != "LineString":
                    continue
                if layer == "runs" and "downhill" not in props["uses"]:
                    continue
                included = {a["properties"]["name"] for a in props["skiAreas"]}
                for name in included:
                    if not name or name not in lookup:
                        continue
                    key = lookup[name]
                    coords = geo["coordinates"]
                    path = [(round(p[0], 5), round(p[1], 5)) for p in coords]
                    if len(path) < 2 or not all(
                        -180 <= x <= 180 and -90 <= y <= 90 for x, y in path
                    ):
                        raise ValueError("Invalid line in " + name)
                    if layer == "runs":
                        lines[key].append(("piste", props["difficulty"] or "", path))
                    else:
                        lines[key].append(("lift", "", path))
                        if (
                            props["name"]
                            and props["liftType"]
                            in {"chair_lift", "gondola", "cable_car", "mixed_lift"}
                            and len(coords[0]) >= 3
                            and len(coords[-1]) >= 3
                        ):
                            high = max((0, -1), key=lambda i: coords[i][2])
                            label = props["name"][:21] + f" {round(coords[high][2])} m"
                            marks[key].append(("station", label, path[high]))
            if not finished:
                raise ValueError("Truncated GeoJSON download")
    assets: dict[str, bytes] = {}
    for key, (title, _) in areas.items():
        lifts = sum(line[0] == "lift" for line in lines[key])
        pistes = len(lines[key]) - lifts
        if not lifts or not pistes:
            raise ValueError(
                f"{title} missing lifts or downhill runs. Check dataset area names."
            )
        payload = json.dumps(
            {
                "name": title,
                "lines": lines[key],
                "points": marks[key],
                "source": CREDIT,
            },
            ensure_ascii=False,
            separators=(",", ":"),
            allow_nan=False,
        ).encode()
        if len(payload) > 250_000:
            raise ValueError(f"Split {title} into smaller areas")
        print(
            f"{title}: {pistes} runs, {lifts} lifts, {len(marks[key])} station labels"
        )
        assets[key] = payload
    return assets


if __name__ == "__main__":
    for slug, asset in extract(ROOT / ".reference", AREAS).items():
        save(slug, asset)
