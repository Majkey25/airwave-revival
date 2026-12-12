# Airwave Link guides

## Pair once

On Snow2, open Apps → Airwave Link → Pair phone. Select Yes for two minutes of visibility.

Tap Set up Bluetooth or Pair Snow2 on the phone. Allow Nearby devices if asked. Choose your Snow2 in Bluetooth settings. Confirm only matching codes on both devices. Decline contacts and messages.

Return to the app. Snow2 paired means the devices remember each other. Music and trip transfer open their own connections when needed. There is no permanent audio connection to the goggles.

## Goggle controls and stopwatch

Open Apps → Airwave Local. From speed, Left opens the map, Right opens the menu and OK opens the stopwatch. Back returns to Recon.

OK starts, pauses or resumes timing. Down resets only when paused. Timing continues while viewing maps. Leaving the dashboard app can clear the timer.

Select Map from the menu to change resorts. At 1× use Up or Down to change areas. OK cycles through 2×, 4×, 8× and 1×. Pan with the arrows while zoomed. Back restores the overview. Press Back again to return to speed.

## Customize the dashboard

From speed press Right. Pick a row with Up or Down and change it with Left, Right or OK. Speedometer offers Combined, Digits and Dial. Compass offers Needle, Ribbon and Bearing. The arrow points to magnetic north. Motion turns transitions on or off without freezing the readings.

The goggles keep five local maps. The phone has a separate worldwide collection. Choosing a resort on the phone does not replace a goggle map. A position dot on the goggles requires a fresh GPS fix inside the selected resort. Outside means the fix is beyond that map.

## GPS, battery and recording

GPS shows satellites used and visible. A reading of 0/9 means nine are visible and none are in use. Move outside under open sky. Dashes mean there is no fresh speed sample.

A lightning bolt indicates charging. Magnetic heading can work without a GPS fix. Keep away from metal and electronics when checking it.

Start and end recording with Recon. Check the clock and recording indicator before heading out. The dashboard and stopwatch do not start a recording. Stop before using menus or maps.

## Receive a trip

Finish recording. On Snow2 select Airwave Link → Send trip, choose the UTC date and press OK. Trip details on the phone use local time.

Scroll down in Trips and tap Receive trip. Compare the four digits. If they match, press OK on the goggles. Keep both screens open until Trip saved appears. If the codes differ, press Back on Snow2 and Cancel on the phone.

Once the percentage appears, no further confirmation is needed. Sending can run ahead of receiving. Wait for the receipt. Two minutes without progress ends the transfer.

Use History to reopen trips. Identical transfers reuse the same file. If the goggles show No receipt, check History first.

## Ski maps and labels

Tap Maps in Trips. Enter a resort name, part of a name or a country code such as AT. Accents are optional. World shows an overview. Tap a dot to open a resort. Pinch or use + and − to zoom. Drag to pan. Double tap or use Fit to see the whole recording.

Both screens use solid lines for pistes. Blue means beginner or easy, red intermediate and black with a white edge advanced or expert. Gray means another grade or missing data. Dashed amber lines mark lifts. Your recorded track is lime with a dark edge on the phone.

Zoom in for names where available. Tap the map credit to see the legend. These colors use the same scale worldwide. Local signs can use different symbols or grades.

Outside ski areas you can still see the track without streets. The offline map has no live closures. Follow local signs.

## Explore the chart

A circle marks the start and a square marks the end. Drag across the chart to inspect time, altitude and speed at a point. The yellow marker follows the selected sample. Tap Elevation or Speed to switch charts. Tap Fit to return to the route.

Distance is estimated between nearby observations. Long recording gaps break the line. Elapsed time includes stops. Raw changes include noise from the sensor and are unsuitable for measuring total ski descent.

## Export and privacy

Open History and choose a trip. Tap Save GPX and choose internal storage. A cloud document provider may synchronize exported files. GPX contains locations and timestamps.

The app uses no internet connection. Trips are private to the app. Export before uninstalling. Install the next signed APK over the existing app to preserve saved recordings.

## Music and Spotify

Select Airwave Link → Music on Snow2. On the phone, open Music, leave Silent test on and tap Connect. The phone displays the commands without sending them to your player.

Left << selects the previous track. OK plays or pauses. Right >> selects the next track.

For playback tap Disconnect, turn off Silent test, start Spotify quietly on the phone and tap Connect. Keep Music open on the goggles. Sound stays on your phone or headphones. The active player decides which commands to accept.

## Match the goggle theme

From speed in Airwave Local press Right. In Theme choose green, red, white on black or black on white.

The phone reads the theme when you connect Music or receive a trip. Mirroring also remembers the theme for the next screen. Use matching app versions from the same release.

## View and control Snow2 over ADB

Use a trusted computer with Android Platform Tools, Python 3.11 or newer and the extracted ZIP for this release. Connect the goggles with a USB data cable. Connect your phone by USB or authorized wireless debugging.

Open HUD on the phone. In the release folder run adb devices -l. Replace GOGGLES and PHONE with the corresponding identifiers.

python -B tools/mirror.py --hud GOGGLES --phone PHONE

This verifies the devices and APK. Run the same command with --apply at the end to start sharing. Use the arrows, OK and Back to control the real display. Dashboard and Airwave Link open the two apps.

Leave HUD or press Ctrl+C on the computer to end the session. The default limit is 15 minutes. Turn off wireless debugging when no longer needed. Bluetooth alone does not carry the display.

## Connection problems

Check Bluetooth, Nearby devices and the selected mode. For music, select Music on Snow2. For transfer, select Send trip and a date. Opening Bluetooth settings alone does not start either operation.

After a brief interruption leave Music open. If it does not reconnect, tap Disconnect, go back one screen on Snow2, select Music again and tap Connect.

For HUD, check both rows in adb devices -l, unlock the phone and verify the APK matches the ZIP. Wireless debugging ports can change. Never unpair the glove remote.

## Updates and original interface

Install phone.apk on Android. Use hud.apk and link.apk on Snow2. In Brave, confirm the destination folder and review any warning. Only install a verified release file.

Press Back from speed to return to Recon. The optional Update later app marks matching English reminders read. It leaves activation and firmware alone. The first safety screen starts original services.
