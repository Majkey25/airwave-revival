# A day with Airwave

**Use the display while stopped.** Follow posted signs, closures and the [Oakley safety guidance](https://www.oakley.com/_ui/downloads/electronics/airwave/manuals/airwave-1.5-manual-english.pdf). Offline maps have no live hazard or lift status.

1. Charge with the HUD off. Hold the right power button for three seconds to turn it on. Read the warning, press Select and choose **Update later** if offered. Check the clock and battery. Verify the unit stays on away from USB before relying on it in the cold.
2. Stand outside under clear sky with a clear view above the goggles. Check the original GPS and activity indicators. Leave session recording, runs, jumps and totals to Recon. Airwave Local does not record.
3. Open **Apps → Airwave Local** with the remote. No USB cable or phone is needed. The GPS numbers mean **used / visible** satellites. Indoors, 0/0 is possible. Dashes mean no fresh speed. A compass reading alone cannot confirm a GPS fix. Check the date again after the first fix.
4. To save power at a stop, use Recon Quick Nav → Down → Power Options → Display Off if offered.

## Remote

| Starting point | Action |
| --- | --- |
| Speed | Left or Right opens the saved map. Select opens Display. Back returns to Recon. |
| Display | Select the first row, **Map**, to list resorts. Choose with Up or Down, then Select to save and open. Back cancels browsing. |
| Display settings | Up or Down picks a row. Left, Right or Select changes it. Back returns to speed. |
| Map at 1× | Up or Down switches resorts. Select zooms in. Left, Right or Back returns to speed. |
| Zoomed map | All four arrows pan. Select cycles 2×, 4×, 8× and 1×. Back returns straight to 1×. The small box above the map shows the visible area. |

Speed styles are **Combined**, **Digits** and **Dial**. Compass styles are **Needle**, **Ribbon** and **Bearing**. The arrow points toward magnetic north. Test away from metal and electronics before trusting a bearing. Choose black with green, red or white accents, or white with black. Turning Motion off keeps the readings live.

## Maps

Schladming, Jasná, Klínovec, Kronplatz and part of Špindlerův Mlýn work offline. North is up. Amber lines are lifts. Pale green and green indicate novice and easy, red intermediate, white or black advanced and expert, gray other or unknown. Signs at the resort take priority. Selected lift labels appear from 4×. The position dot needs a fresh GPS fix inside the selected map. **Outside** means the fix is beyond the map bounds.

## After skiing

End the session in Recon. For Bluetooth, open **Apps → Airwave Link → Send trip**, choose the UTC date and tap **Receive trip** on the paired phone. Compare both codes before confirming. Tap **Save GPX** and select local storage. See the [companion guide](LINK.md) for pairing, route previews and music.

End the session using the stock controls. Connect USB after recording stops. From the project folder run `adb devices -l`, then `python -B tools/trips.py --serial HUD_SERIAL` with the actual Snow2 serial. Keep `activities/raw` private. Review dates and routes in `activities/gpx` before importing. No automatic uploads.
