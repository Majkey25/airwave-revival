import json
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
import atlas
import capture
import mirror
import resort
import ski_data
import trips


def setUpModule() -> None:
    (ROOT / ".reference/tmp").mkdir(parents=True, exist_ok=True)


class ScreenTests(unittest.TestCase):
    def test_snow2_shell_newlines_and_damaged_frame(self) -> None:
        image = (ROOT / "docs" / "speed.png").read_bytes()
        self.assertEqual(mirror.frame(image), image)
        self.assertEqual(mirror.frame(image.replace(b"\n", b"\r\n")), image)
        for invalid in (image[:-1], image + b"junk", image[:42] + b"!" + image[43:]):
            with self.assertRaises(ValueError):
                mirror.frame(invalid)

    def test_controls_cannot_execute_arbitrary_keys(self) -> None:
        self.assertEqual(mirror.action(21), ["input", "keyevent", "21"])
        self.assertEqual(mirror.action(100)[-1], "com.majkeylab.airwave/.Hud")
        for code in (0, 3, 26, 255):
            with self.assertRaises(ValueError):
                mirror.action(code)


class TripTests(unittest.TestCase):
    # Synthetic DAY data. UTC date marker and sample with S/W hemispheres.
    header = bytes.fromhex("0880c1c24344450647")
    day = bytes([154, 12, 11]) + bytes(17)
    point = bytes.fromhex("0e1e2d 329e0000 0f8f0000 0168 fffb bb80 23 2005")

    def test_metrics_and_time(self) -> None:
        xml, count = trips.convert(self.header + self.day + self.point)
        self.assertEqual(count, 1)
        p = ET.fromstring(xml).find(".//{*}trkpt")
        assert p is not None
        self.assertEqual(float(p.attrib["lat"]), -50.5)
        self.assertEqual(float(p.attrib["lon"]), -15.25)
        for tag, value in {
            "time": "2026-12-11T14:30:45Z",
            "ele": "-5",
            "speedKmh": "36.0",
            "pressureHpa": "960.00",
            "temperatureC": "-5",
            "accuracyM": "5",
            "sat": "8",
        }.items():
            self.assertEqual(p.findtext(".//{*}" + tag), value)

    def test_empty_missing_and_truncated(self) -> None:
        for record in [self.header, self.header + self.day]:
            self.assertEqual(trips.convert(record), (b"", 0))
        point = self.point[:13] + bytes.fromhex("d8f00000000000")
        xml, _ = trips.convert(self.header + self.day + point)
        self.assertIsNone(ET.fromstring(xml).find(".//{*}ele"))
        for bad in [
            b"",
            self.header + self.point,
            self.header + self.day + self.point[:-1],
            self.header + self.day + self.point[:3] + bytes([91]) + self.point[4:],
            self.header + self.day + self.point + bytes([13]) + self.point[1:],
        ]:
            with self.assertRaises(ValueError):
                trips.convert(bad)

    def test_midnight_and_gap(self) -> None:
        data = (
            self.header
            + self.day
            + b"".join(
                bytes(t) + self.point[3:] for t in [(23, 59, 59), (0, 0, 0), (0, 5, 0)]
            )
        )
        doc = ET.fromstring(trips.convert(data)[0])
        self.assertEqual(len(doc.findall(".//{*}trkseg")), 2)
        self.assertEqual(doc.findall(".//{*}time")[1].text, "2026-12-12T00:00:00Z")

    def test_existing_export_bytes_with_gap_and_optional_fields(self) -> None:
        # A repeat export compares the entire file, including the XML declaration.
        sparse = bytes.fromhex("0e1e30 00000000 00000000 0000 d8f0 0000 00 0000")
        xml, count = trips.convert(self.header + self.day + self.point + sparse)
        self.assertEqual(count, 2)
        self.assertEqual(
            xml,
            b"<?xml version='1.0' encoding='utf-8'?>\n"
            b'<gpx xmlns="http://www.topografix.com/GPX/1/1" '
            b'xmlns:aw="urn:airwave-revival:snow2:1" version="1.1" creator="Airwave Revival">'
            b'<trk><name>Snow2</name><trkseg><trkpt lat="-50.50000000" lon="-15.25000000">'
            b"<ele>-5</ele><time>2026-12-11T14:30:45Z</time><sat>8</sat>"
            b"<extensions><aw:speedKmh>36.0</aw:speedKmh><aw:accuracyM>5</aw:accuracyM>"
            b"<aw:pressureHpa>960.00</aw:pressureHpa><aw:temperatureC>-5</aw:temperatureC>"
            b"</extensions></trkpt></trkseg><trkseg>"
            b'<trkpt lat="0.00000000" lon="0.00000000"><time>2026-12-11T14:30:48Z</time>'
            b"<extensions><aw:speedKmh>0.0</aw:speedKmh><aw:accuracyM>0</aw:accuracyM>"
            b"</extensions></trkpt></trkseg></trk></gpx>",
        )

    def test_failed_write_allows_retry(self) -> None:
        with tempfile.TemporaryDirectory(dir=ROOT / ".reference/tmp") as tmp:
            src = Path(tmp)
            data = self.header + self.day + self.point
            (src / "DAY01.RIB").write_bytes(data)
            dest = src / "gpx"
            original = Path.open

            def interrupt(path, mode="r", *args, **kwargs):
                if mode != "xb":
                    return original(path, mode, *args, **kwargs)
                stream = original(path, mode, *args, **kwargs)

                write = stream.write

                def fail(xml):
                    write(xml[:10])
                    raise OSError("disk full")

                stream.write = fail
                return stream

            with (
                patch.object(Path, "open", interrupt),
                self.assertRaisesRegex(OSError, "disk full"),
            ):
                trips.export(src, dest)
            self.assertEqual(list(dest.glob("*.gpx")), [])
            self.assertEqual(trips.export(src, dest), 1)
            (out,) = dest.glob("*.gpx")
            self.assertEqual(out.read_bytes(), trips.convert(data)[0])

    def test_repeat_export_preserves_originals(self) -> None:
        with tempfile.TemporaryDirectory(dir=ROOT / ".reference/tmp") as tmp:
            src = Path(tmp)
            (src / "DAY01.RIB").write_bytes(self.header + self.day + self.point)
            for _ in range(2):
                self.assertEqual(trips.export(src, src / "gpx"), 1)
            (path,) = list((src / "gpx").glob("*.gpx"))
            path.write_bytes(b"edited")
            with self.assertRaises(FileExistsError):
                trips.export(src, src / "gpx")
            self.assertEqual(path.read_bytes(), b"edited")


class MapTests(unittest.TestCase):
    def test_ski_area_membership_and_upper_station(self) -> None:
        def line(area: str, state: str, use: str) -> str:
            return json.dumps(
                {
                    "type": "Feature",
                    "properties": {
                        "name": "Ridge",
                        "status": state,
                        "skiAreas": [
                            {
                                "properties": {
                                    "name": area,
                                    "id": area,
                                    "status": "operating",
                                    "activities": ["downhill"],
                                }
                            }
                        ],
                        "places": [{"iso3166_1Alpha2": "AT"}],
                        "uses": [use],
                        "difficulty": "easy",
                        "liftType": "gondola",
                    },
                    "geometry": {
                        "type": "LineString",
                        "coordinates": [[15, 50, 900], [15.01, 50, 800]],
                    },
                }
            )

        areas = {"test": ("Test map", "Ridge")}
        with tempfile.TemporaryDirectory(dir=ROOT / ".reference/tmp") as tmp:
            folder = Path(tmp)
            header = '{"type":"FeatureCollection","features":[\n'
            active = line("Ridge", "operating", "downhill")
            runs = [
                active,
                line("Ridge", "operating", "nordic"),
                line("Ridge", "abandoned", "downhill"),
                line("Elsewhere", "operating", "downhill"),
            ]
            (folder / "runs.geojson").write_text(header + ",\n".join(runs) + "\n]}\n")
            lifts = folder / "lifts.geojson"
            lifts.write_text(header + active + "\n]}\n")
            data = json.loads(ski_data.extract(folder, areas)["test"])
            self.assertEqual([row[0] for row in data["lines"]], ["piste", "lift"])
            self.assertEqual(data["points"], [["station", "Ridge 900 m", [15, 50]]])
            worldwide = atlas.collect(folder)
            self.assertEqual(set(worldwide), {"Ridge", "Elsewhere"})
            ridge = worldwide["Ridge"]
            self.assertEqual((ridge.country, ridge.runs, ridge.lifts), ("AT", 1, 1))
            self.assertEqual(worldwide["Elsewhere"].lifts, 0)
            lifts.write_text(header + active + "\n")
            with self.assertRaisesRegex(ValueError, "Truncated"):
                ski_data.extract(folder, areas)
            with self.assertRaisesRegex(ValueError, "Truncated"):
                atlas.collect(folder)
            lifts.write_text(header + "]}\n")
            with self.assertRaisesRegex(ValueError, "missing lifts"):
                ski_data.extract(folder, areas)

    def test_extract(self) -> None:
        nodes = [
            {"type": "node", "id": i, "lat": 50 + i / 100, "lon": 15.0} for i in [1, 2]
        ]
        ways = [
            {"type": "way", "nodes": [1, 2], "tags": tags}
            for tags in [
                {"piste:type": "downhill", "piste:difficulty": "easy"},
                {"aerialway": "chair_lift"},
                {"highway": "motorway"},
            ]
        ]
        data = json.dumps({"elements": nodes + ways}).encode()
        record = json.loads(resort.build("Špindl", data))
        self.assertEqual(
            record["lines"],
            [
                ["piste", "easy", [[15, 50.01], [15, 50.02]]],
                ["lift", "", [[15, 50.01], [15, 50.02]]],
            ],
        )
        with self.assertRaises(ValueError):
            resort.build("Empty", b'{"elements":[]}')
        with self.assertRaises(ValueError):
            resort.fetch([1, 1, 3, 3])

    def test_modified_snapshot(self) -> None:
        with tempfile.TemporaryDirectory(dir=ROOT / ".reference/tmp") as tmp:
            root = Path(tmp)
            p = root / "sample"
            p.write_bytes(b"good")
            (root / "SHA256SUMS").write_text(capture.digest(p) + "  sample\n")
            capture.verify(root)
            p.write_bytes(b"bad")
            with self.assertRaises(ValueError):
                capture.verify(root)
