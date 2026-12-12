# Retained reference inputs

Retrieved for local analysis on 11 December 2026 UTC. The public source archives in `.reference` were inspected as data. These local fingerprints identify the inputs to the research. They do not authenticate prebuilt binaries. The original archives and full downloads are excluded from the distribution.

| Archive | Source revision | SHA-256 |
| --- | --- | --- |
| api-hud-goggle.zip | [recom3](https://github.com/recom3/api-hud-goggle/tree/5b8303d7b696352f377204d136f7fb6bffcee4a8) | `b2159525bb9666fbeb0a7bb94c3ded6bf306e59fc32dcb27f49cef2a6a0965c4` |
| recon_maps.zip | [recom3](https://github.com/recom3/recon_maps/tree/32333bba15b7f0a3cf61ed50a94fa529c86ff7e7) | `0e6c61c4eeba53412b9fc067389f4fbc8601db3282dc9c8bfaad8b04e068f3e9` |
| flight-converter.zip | [evilwombat](https://github.com/evilwombat/flight-converter/tree/bbbd60f97da68ef2110987f896c87c7e947cff70) | `c70f57c6eee2c4c449e0c026eaaf6f9a70fd0a1ce8cb480473a8403f7941c58f` |
| sdk.zip | [gstarnet](https://github.com/gstarnet/sdk/tree/3735817990a1a9e46651936a594dd075ba4ccab0) | `472443edd0b9d84af2d8a5e68ea60db38548fc5ddac6a7975c3cc41b9ef0f0bc` |

* `.reference/spindl.json` is the [Špindlerův Mlýn API extract](https://api.openstreetmap.org/api/0.6/map.json?bbox=15.587,50.712,15.637,50.745). The latest element timestamp is 2026-12-10T08:57:38Z. SHA-256 `a9d0904e8393d442c307694478a3caba1b1c35bc0f614cb09eb3a5637475b1f4`. The live endpoint changes. Prefer the retained file to repeat this test.
* `maps/spindl.json` is the derived map. SHA-256 `9ec98133614900739456d64b31ac72b03e0c5754131fca4053442d10f98235f9`. Source and derived database © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Keep attribution and license with the data.
* `.reference/gpx.xsd` is the [GPX 1.1 schema](https://www.topografix.com/GPX/1/1/gpx.xsd). SHA-256 `9e4d1988b862edbe556305b130f8f6f1b29864fefd0dc02d5dab04ccdd1f34d6`.

## Additional map inputs | 12 December 2026 UTC

[OpenSkiData](https://openskidata.org/) export 16.0.0, OSM data timestamp 2026-12-11T01:00Z, completed 2026-12-12T00:55:55Z. The daily endpoints change. These digests identify the retained files in `.reference`.

| Input | SHA-256 |
| --- | --- |
| [runs.geojson](https://tiles.openskimap.org/geojson/runs.geojson) | `07f579c8fded52f429d809638874448a311be37cb32ea05aa6bb1175f6c9c513` |
| [lifts.geojson](https://tiles.openskimap.org/geojson/lifts.geojson) | `af4e78c99bac2350212daafd24bf0ffc7a1838a4f9b2d21e7f9ae9b342b0ef11` |
| [skidata-metadata.json](https://tiles.openskimap.org/metadata.json) | `0cbd53baa076f8619b4b30ded5c573eb6c53c42b4a5d4cbfdd07e96b0a0012bd` |

Data from OpenSkiData / OpenSkiMap.org, © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright) (ODbL), Skimap.org, Who's On First, © Mapterhorn. See [research](../RESEARCH.md) for what each input establishes.
