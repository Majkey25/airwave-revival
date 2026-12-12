package com.majkeylab.airwave;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.hardware.SensorManager;
import android.location.*;
import android.os.*;
import android.view.*;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.*;
import java.text.SimpleDateFormat;

public final class Hud extends Activity implements LocationListener, GpsStatus.Listener {
    private static final int LIVE = 0, MAP = 1, MENU = 2, PICKER = 3, WATCH = 4;
    private final Stopwatch watch = new Stopwatch();
    private Intent link;
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm", Locale.US);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Runnable readCharge = new Runnable() {
        public void run() {
            int level = -1;
            try (BufferedReader reader = new BufferedReader(new FileReader(
                    "/sys/class/power_supply/twl6030_battery/capacity"))) {
                level = Integer.parseInt(reader.readLine().trim());
            } catch (IOException | RuntimeException ignored) {
                // Other firmware can restrict sysfs. Fall back to the battery broadcast.
            }
            final int observed = level;
            ui.post(new Runnable() {
                public void run() {
                    if (!active) return;
                    ui.removeCallbacks(sample);
                    gauge = observed >= 0 && observed <= 100 ? observed : -1;
                    screen.invalidate();
                    ui.postDelayed(sample, 30000);
                }
            });
        }
    };
    private final Runnable sample = new Runnable() {
        public void run() { worker.execute(readCharge); }
    };
    private LocationManager gps;
    private Location fix;
    private long received;
    private int page, battery = -1, gauge = -1, index, choice, style, compassStyle, theme;
    private boolean active, motion;
    private SharedPreferences prefs;
    private Compass compass;
    private String[] resorts = {}, titles = {};
    private int cursor;
    private long nextPan;
    private String gpsState = "Waiting for GPS";
    private GpsStatus satellites;
    private long satelliteAt;
    private Resort map;
    private Screen screen;
    private final Panel panel = new Panel();
    private long clockMinute = -1;
    private String time = "";
    private final Runnable tick = new Runnable() {
        public void run() {
            int angle = compass.degrees();
            long minute = System.currentTimeMillis() / 60000;
            boolean stale = fix != null && SystemClock.elapsedRealtime() - received >= 5000;
            if (stale) fix = null;
            if (satelliteAt != 0 && SystemClock.elapsedRealtime() - satelliteAt > 6000) {
                satelliteAt = 0;
                gpsState = "Waiting for GPS";
                stale = true;
            }
            if (panel.headingChanged(angle, motion && page == LIVE && compassStyle != 2)
                    || stale || minute != clockMinute) {
                if (minute != clockMinute) time = clock.format(new Date());
                clockMinute = minute;
                if (page == LIVE || page == MAP || page == WATCH) screen.invalidate();
            }
            ui.postDelayed(this, page == LIVE ? 200 : 750);
        }
    };
    private final BroadcastReceiver charge = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 0);
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            battery = scale > 0 && level >= 0 && level <= scale ? 100 * level / scale : -1;
            // Snow2 reports EXTRA_PRESENT=false even with a working battery.
            panel.charging = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    == BatteryManager.BATTERY_STATUS_CHARGING;
            screen.invalidate();
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("display", MODE_PRIVATE);
        style = prefs.getInt("style", 0);
        theme = prefs.getInt("theme", 0);
        panel.setTheme(theme);
        compassStyle = prefs.getInt("compass", 0);
        motion = prefs.getBoolean("motion", true);
        compass = new Compass((SensorManager) getSystemService(SENSOR_SERVICE));
        gps = (LocationManager) getSystemService(LOCATION_SERVICE);
        screen = new Screen();
        setContentView(screen);
        try {
            resorts = getAssets().list("resorts");
            Arrays.sort(resorts);
            titles = new String[resorts.length];
            for (int i = 0; i < resorts.length; i++) titles[i] = Resort.title(getAssets(), resorts[i]);
            int saved = Arrays.asList(resorts).indexOf(prefs.getString("resort", ""));
            if (saved >= 0) index = saved;
        } catch (IOException ignored) {
            titles = resorts = new String[0];
        }
    }

    @Override protected void onResume() {
        super.onResume();
        active = true;
        link = getPackageManager().getLaunchIntentForPackage("com.majkeylab.airwavelink");
        if (page == MENU && choice >= menuSize()) choice = 0;
        compass.start();
        screen.transition(0);
        sample.run();
        registerReceiver(charge, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        try {
            if (!gps.isProviderEnabled(LocationManager.GPS_PROVIDER)) gpsState = "GPS off";
            else gpsState = "Waiting for GPS";
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
            gps.addGpsStatusListener(this);
        } catch (SecurityException | IllegalArgumentException e) {
            gpsState = "GPS unavailable";
        }
        tick.run();
    }

    @Override protected void onPause() {
        active = false;
        ui.removeCallbacks(sample);
        ui.removeCallbacks(tick);
        unregisterReceiver(charge);
        try { gps.removeUpdates(this); } catch (SecurityException ignored) {}
        gps.removeGpsStatusListener(this);
        satelliteAt = 0;
        compass.stop();
        panel.headingChanged(-1, false);
        fix = null;
        super.onPause();
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    @Override public void onLocationChanged(Location location) {
        if (!active) return;
        received = SystemClock.elapsedRealtime();
        panel.speedChanged(fix, location, motion);
        fix = location;
        screen.invalidate();
    }

    @Override public void onGpsStatusChanged(int event) {
        if (!active || event != GpsStatus.GPS_EVENT_SATELLITE_STATUS) return;
        satellites = gps.getGpsStatus(satellites);
        if (satellites == null) return;
        int visible = 0, used = 0;
        for (GpsSatellite satellite : satellites.getSatellites()) {
            visible++;
            if (satellite.usedInFix()) used++;
        }
        satelliteAt = SystemClock.elapsedRealtime();
        String status = "GPS " + used + "/" + visible;
        if (!status.equals(gpsState) && fix == null && (page == LIVE || page == MAP)) screen.invalidate();
        gpsState = status;
    }

    @Override public void onProviderDisabled(String provider) {
        fix = null;
        satelliteAt = 0;
        gpsState = "GPS off";
        screen.invalidate();
    }
    @Override public void onProviderEnabled(String provider) {
        gpsState = "Waiting for GPS";
        screen.invalidate();
    }
    @Override public void onStatusChanged(String p, int status, Bundle extras) {
        if (status != LocationProvider.AVAILABLE) {
            fix = null;
            screen.invalidate();
        }
    }

    private void loadMap() {
        map = null;
        if (resorts.length == 0) return;
        try {
            map = new Resort(getAssets(), resorts[index]);
        } catch (java.io.IOException | org.json.JSONException e) {
            screen.invalidate();
        }
    }

    private void show(int destination, int direction) {
        page = destination;
        if (page == MAP && map == null) loadMap();
        if (page == MENU) choice = 0;
        if (page == PICKER) cursor = index;
        screen.transition(direction);
    }

    @Override public void onBackPressed() {
        if (page == PICKER) show(MENU, -1);
        else if (page == MAP && map != null && map.zoomed()) {
            map.overview(motion);
            screen.invalidate();
        } else if (page != LIVE) show(LIVE, page == MAP ? 1 : -1);
        else finish();
    }

    private void selectMap(int selected) {
        index = selected;
        map = null;
        show(MAP, 1);
        if (map != null) prefs.edit().putString("resort", resorts[index]).apply();
    }

    private int menuSize() { return Panel.ROWS.length + (link == null ? 0 : 1); }

    private void changeSetting(int delta) {
        switch (choice) {
            case 0:
                if (resorts.length > 0) show(PICKER, 1);
                break;
            case 1:
                style = (style + delta + Panel.STYLES.length) % Panel.STYLES.length;
                prefs.edit().putInt("style", style).apply();
                break;
            case 2:
                compassStyle = (compassStyle + delta + Panel.COMPASS.length) % Panel.COMPASS.length;
                prefs.edit().putInt("compass", compassStyle).apply();
                break;
            case 3:
                theme = (theme + delta + Panel.THEMES.length) % Panel.THEMES.length;
                panel.setTheme(theme);
                prefs.edit().putInt("theme", theme).apply();
                break;
            case 4:
                motion = !motion;
                prefs.edit().putBoolean("motion", motion).apply();
                break;
            case 5:
                if (link != null) {
                    try { startActivity(link); }
                    catch (ActivityNotFoundException e) { link = null; choice = 0; }
                    break;
                }
                // Without the companion, Return to Recon follows Motion.
            case 6:
                finish();
                return;
        }
        screen.invalidate();
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_BACK) return super.onKeyDown(code, event);
        boolean select = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER;
        boolean left = code == KeyEvent.KEYCODE_DPAD_LEFT, right = code == KeyEvent.KEYCODE_DPAD_RIGHT;
        boolean up = code == KeyEvent.KEYCODE_DPAD_UP, down = code == KeyEvent.KEYCODE_DPAD_DOWN;
        if (!(select || left || right || up || down)) return super.onKeyDown(code, event);
        boolean panning = page == MAP && map != null && map.zoomed() && !select;
        if (event.getRepeatCount() > 0 && (!panning || event.getEventTime() < nextPan)) return true;
        if (panning) {
            nextPan = event.getEventTime() + 130;
            map.pan(code, motion);
        } else if (page == PICKER) {
            if (select) selectMap(cursor);
            else cursor = (cursor + (up || left ? -1 : 1) + resorts.length) % resorts.length;
        } else if (page == MENU) {
            if (up || down) {
                int old = choice;
                choice = (choice + (up ? -1 : 1) + menuSize()) % menuSize();
                panel.moveSelection(old, choice, motion);
            } else if (select || choice < 5) changeSetting(left ? -1 : 1);
        } else if (page == LIVE) {
            if (left) show(MAP, -1);
            else if (right) show(MENU, 1);
            else if (select) show(WATCH, 0);
        } else if (page == WATCH) {
            if (select) watch.toggle(SystemClock.elapsedRealtime());
            else if (down) watch.reset();
        } else if (left || right) {
            show(LIVE, right ? 1 : -1);
        } else if (select) {
            if (map != null) map.zoom(motion);
        } else if (page == MAP && resorts.length > 1) {
            selectMap((index + (up ? 1 : resorts.length - 1)) % resorts.length);
        }
        screen.invalidate();
        return true;
    }

    private final class Screen extends View {
        private int direction;
        private long started;

        Screen() { super(Hud.this); }

        void transition(int sign) {
            // Only map paths exceed the OMAP4 texture limit of 2048 px.
            setLayerType(page == MAP ? View.LAYER_TYPE_SOFTWARE : View.LAYER_TYPE_NONE, null);
            if (page == MAP && map != null) {
                map.showCredits();
                postInvalidateDelayed(Resort.CREDIT_MS);
            }
            direction = sign;
            started = motion ? SystemClock.uptimeMillis() : 0;
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            c.drawColor(panel.background);
            c.scale(getWidth() / 428f, getHeight() / 240f);
            float progress = motion ? Panel.ease(started, direction == 0 ? 420 : 200) : 1;
            if (progress < 1) {
                c.translate(direction * 44 * (1 - progress), 0);
                if (direction == 0) c.scale(.94f + .06f*progress, .94f + .06f*progress, 214,120);
            }
            Location pos = SystemClock.elapsedRealtime() - received < 5000 ? fix : null;
            boolean moving = false;
            int level = gauge < 0 ? battery : gauge;
            if (page == MAP && map != null) {
                moving = map.draw(c, pos, panel, gpsState);
            } else if (page == MENU) {
                moving = panel.menu(c, choice, style, compassStyle, theme, motion, link != null,
                        titles.length > 0 ? titles[index] : "Unavailable");
            } else if (page == WATCH) {
                long elapsed = watch.elapsed(SystemClock.elapsedRealtime());
                panel.stopwatch(c, time, level, elapsed, watch.running());
                if (active && watch.running() && progress >= 1) postInvalidateDelayed(100 - elapsed % 100);
            } else if (page == PICKER) {
                panel.picker(c, titles, cursor, index);
            } else if (page == LIVE) {
                moving = panel.live(c, time, level, pos, gpsState, compassStyle, style, progress);
                if (watch.running()) panel.timerIcon(c);
            } else panel.unavailable(c);
            if (active && (progress < 1 || moving)) postInvalidateDelayed(32);
        }
    }
}
