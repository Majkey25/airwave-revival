# Build and test

For everyday use, [install the release ZIP](INSTALL.md). The repository includes original app source, five licensed goggle maps and a phone atlas. No vendor SDK is needed.

## Windows

Use Python 3.11 or newer, a JDK 17 with `java` and `javac` on PATH, Android SDK Platform 36, Build Tools 36.0.0 and Git for Windows OpenSSL. Run from the checkout root. The builder defaults to the Android SDK under your local AppData directory. Use `--sdk` or `--openssl` to supply other paths.

```powershell
python -B tools/build.py hud
python -B tools/build.py link
python -B tools/build.py offline
python -B tools/build.py phone
```

The builder uses javac, D8, aapt, zipalign and apksigner. The HUD apps target API 16. The phone targets API 35 with minimum API 26. Output is `apps/NAME.apk`. On the first build it creates a private local signing identity in `backups/local-signing`. Keep that folder secure. Do not copy it to Git or reuse the project’s release digest list for a personal build.

Build in a separate checkout from the release. Self-signed copies have different digests and cannot update apps signed by someone else. The release installer deliberately refuses them. For your own development build on a compatible device with no conflicting package, check the device and backup as in [installation](INSTALL.md), inspect the signing result and use `adb -s HUD_SERIAL install apps/hud.apk`. Change the APK name for a separate component. Only use the phone APK on a verified phone. Check the actual UI after installation. Keep a previous copy for rollback.

## Offline checks

```powershell
python -B -m unittest discover -s tests -v
javac -encoding UTF-8 -d .reference/tmp/classes apps/shared/TripTransfer.java apps/phone/Trip.java tests/CheckTransfer.java
java -cp .reference/tmp/classes com.majkeylab.airwavephone.CheckTransfer
javac -encoding UTF-8 -d .reference/tmp/classes apps/hud/Stopwatch.java tests/CheckStopwatch.java
java -cp .reference/tmp/classes com.majkeylab.airwave.CheckStopwatch
```

The Java runner optionally accepts pairs of input DAY and unused output GPX paths. It refuses to overwrite an existing GPX. To validate real exports separately, store the official [GPX 1.1 schema](https://www.topografix.com/GPX/1/1/gpx.xsd) as `.reference/gpx.xsd`, check its [source digest](research/SOURCES.md), then run `java tests/CheckGpx.java` after the USB export. Keep the results private. The public workflow uses synthetic inputs only.

## Resort maps

The original encrypted map collection is untouched. Airwave Local instead includes the JSON files in `maps` as APK assets. Each stores the area name, lines, points and source credit. Coordinates are longitude then latitude. Keep only the desired files and preserve [map licensing](maps/LICENSE.md). Back up your previous APK before a rebuild.

### OpenSkiData

The four larger coverage areas were generated with the v16 line-oriented [OpenSkiData export](https://openskidata.org/). See [source links and hashes](research/SOURCES.md). Download the runs and lifts GeoJSON files into `.reference` once. Respect the provider’s frequency limits. Daily data and names change. There is no tile crawler.

1. Find the exact ski area name in the data. Add a unique lowercase key, short title and exact upstream name to `AREAS` in [ski_data.py](tools/ski_data.py).
2. Keep the old map files separately if the incoming data is newer. The generator refuses to replace different bytes at the same path. Run `python -B tools/ski_data.py` from the root.
3. Review the counts and selected area. The filter keeps operating downhill line features and lifts by area membership, rounds the coordinates and labels selected upper stations. Rebuild the HUD. Verify the list, geometry, credits, zoom, panning and Back on the device.

### Phone atlas

Normal builds use the checked-in `maps/world.awm` and both guides in `docs`. To regenerate the atlas, put the two [v16 GeoJSON inputs](research/SOURCES.md) and [Natural Earth 1:50m land](https://naturalearth.s3.amazonaws.com/50m_physical/ne_50m_land.zip) in `.reference`. Keep the ZIP named `ne_50m_land.zip`. Its SHA-256 must be `0b8e670cf80dce9cbebe2a193bc44ba5602758c22e1fa603980553646d7ff162`.

Run `python -B tools/atlas.py` in a clean checkout. It replaces the phone atlas. The recorded inputs produce SHA-256 `701d2ea98ea0cab43be0d38f6fcfc86df366c45193e0fe3a3166d1d8d62512dc`. New daily inputs change the result. Review the counts and [license](maps/LICENSE.md), then rebuild the phone APK.

The generator keeps operating downhill lines and lifts assigned to named operating downhill areas. A line can belong to multiple areas. It stores projected coordinates, names and difficulty. The phone decodes trail paths for visible areas and keeps a bounded cache. Public ski data and coarse land outlines are the only map inputs.

### OpenStreetMap extracts

For a small area use a local OSM API 0.6 JSON extract containing nodes and ways with node IDs. This is different from GeoJSON, PBF or raster tiles. For example, with the [Špindlerův Mlýn input](research/SOURCES.md) saved locally, use

```powershell
python -B tools/resort.py spindl "Špindlerův Mlýn" --file .reference/spindl.json
```

The optional `--bbox WEST SOUTH EAST NORTH` makes a single request to the OSM API. Supply public resort bounds only. Follow the [API policy](https://operations.osmfoundation.org/policies/api/). The tool rejects an area above 0.01 square degrees, missing lift or downhill lines, and maps over 250,000 bytes. It can miss relation-only routes or area features. Use local licensed extracts for larger work.
