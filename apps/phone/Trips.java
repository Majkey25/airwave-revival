package com.majkeylab.airwavephone;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import com.majkeylab.airwavewire.TripTransfer;
import java.io.*;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Trips extends Activity {
    static final int LIME = 0xff84ff49;
    private static final int INK = 0xff0b0d0b, SNOW = 0xfff6f7f3, MUTED = 0xffb9bdb6;
    private static final String CONNECT = "android.permission.BLUETOOTH_CONNECT";
    private static final String FIRST = "On the goggles, open Airwave Link › Pair phone. Choose Snow2 on this phone and check that both codes match.";
    private static final String READY = "Snow2 paired. On the goggles, select Send trip and a date, then tap Receive trip here.";
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout body, detail;
    private TextView status, date, summary, count;
    private Button receive, history, save, music;
    private RouteView route;
    private Trip current;
    private File selected, pending;
    private Transfer transfer;
    private boolean busy;
    private boolean paired;

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private TextView text(LinearLayout parent, String label, int size, int color) {
        TextView v = new TextView(this);
        v.setText(label);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setPadding(0,dp(6),0,dp(8));
        parent.addView(v);
        return v;
    }

    private Button action(LinearLayout parent, String label, boolean primary, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setTextColor(primary ? INK : SNOW);
        b.setMinHeight(dp(54));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? LIME : 0xff282d28));
        b.setOnClickListener(click);
        parent.addView(b,new LinearLayout.LayoutParams(-1,-2,parent.getOrientation()==LinearLayout.HORIZONTAL ? 1 : 0));
        return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(INK);
        scroll.setFitsSystemWindows(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(18),dp(18),dp(24));
        scroll.addView(body);
        setContentView(scroll);
        text(body,"AIRWAVE   /   LINK",14,LIME).setLetterSpacing(0.13f);
        text(body,"Trips",36,SNOW).setTypeface(Typeface.DEFAULT_BOLD);
        status = text(body,FIRST,16,MUTED);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        receive = action(body,"Pair Snow2",true,v -> {
            if (transfer == null) choose();
            else cancel("Transfer cancelled");
        });
        detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setVisibility(View.GONE);
        body.addView(detail);
        date = text(detail,"",19,SNOW);
        route = new RouteView(this);
        detail.addView(route,new LinearLayout.LayoutParams(-1,dp(230)));
        summary = text(detail,"",23,SNOW);
        summary.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        count = text(detail,"",15,MUTED);
        save = action(detail,"Save GPX",true,v -> export());
        history = action(body,"Saved trips",false,v -> history());
        history.setVisibility(View.GONE);
        LinearLayout row = new LinearLayout(this);
        body.addView(row);
        action(row,"Bluetooth",false,v -> startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        music = action(row,"Music",false,v -> startActivity(new Intent(this,Phone.class)));
        text(body,"Trips stay on this phone. Choose local storage when saving GPX to keep it offline.",14,MUTED);
        File[] files = saved();
        if (files.length > 0) {
            history.setVisibility(View.VISIBLE);
            File restore = state == null ? null : (File)state.getSerializable("selected");
            open(restore == null ? files[0] : restore);
        }
        if (state != null) pending = (File)state.getSerializable("pending");
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putSerializable("selected",selected);
        state.putSerializable("pending",pending);
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        boolean previous = paired;
        paired = !Phone.paired(this).isEmpty();
        if (!busy && transfer == null && (paired != previous || FIRST.contentEquals(status.getText()))) {
            update(paired ? READY : FIRST);
        }
    }

    private void update(String message) {
        boolean idle = transfer == null && !busy;
        status.setText(message);
        receive.setText(transfer != null ? "Cancel" : paired ? "Receive trip" :
            Phone.permitted(this) ? "Pair Snow2" : "Set up Bluetooth");
        receive.setEnabled(!busy);
        save.setEnabled(idle);
        history.setEnabled(idle);
        music.setEnabled(idle);
        getWindow().getDecorView().setKeepScreenOn(transfer != null);
    }

    private void choose() {
        if (!Phone.permitted(this)) {
            requestPermissions(new String[]{CONNECT},1);
            return;
        }
        Phone.chooseHud(this,device -> {
            paired = true;
            transfer = new Transfer(device);
            update("Connecting to Snow2…");
            ui.postDelayed(transfer.timeout,120000);
            new Thread(transfer,"Receive trip").start();
        },error -> {
            paired = !Phone.paired(this).isEmpty();
            update(error);
        });
    }

    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code == 1 && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            paired = !Phone.paired(this).isEmpty();
            if (paired) update(READY);
            else choose();
        } else update("Allow Nearby devices in App info › Permissions to connect to Snow2.");
    }

    private File[] saved() {
        File[] files = getNoBackupFilesDir().listFiles((dir,name) -> name.matches("[0-9T-]+_[a-f0-9]{64}\\.rib"));
        if (files == null) return new File[0];
        Arrays.sort(files,Collections.reverseOrder());
        return files;
    }

    private void history() {
        File[] files = saved();
        String[] labels = new String[files.length];
        for (int i=0; i<files.length; i++) {
            String name = files[i].getName();
            labels[i] = name.substring(0,10) + "   " + name.substring(11,19).replace('-',':')
                + " UTC   ·   " + ((files[i].length()+1023)/1024) + " KB";
        }
        new AlertDialog.Builder(this).setTitle("Saved trips").setItems(labels,(d,i) -> open(files[i]))
            .setNegativeButton("Cancel",null).show();
    }

    private void open(File file) {
        busy = true;
        update("Opening trip…");
        new Thread(() -> {
            try {
                Trip trip = new Trip(Files.readAllBytes(file.toPath()));
                runOnUiThread(() -> show(file,trip,"Saved on this phone"));
            } catch (IOException e) {
                runOnUiThread(() -> { busy = false; update("Cannot open trip. Receive it again."); });
            }
        },"Open trip").start();
    }

    private void show(File file,Trip t,String message) {
        busy = false;
        selected = file;
        current = t;
        detail.setVisibility(View.VISIBLE);
        history.setVisibility(View.VISIBLE);
        date.setText(DateTimeFormatter.ofPattern("d MMM yyyy   ·   HH:mm z",Locale.UK)
            .format(Instant.ofEpochSecond(t.time[0]).atZone(ZoneId.systemDefault())));
        route.show(t);
        summary.setText(String.format(Locale.UK,"≈ %.2f km     %.1f km/h max",t.distanceKm,t.peak/10.0));
        long elapsed = t.time[t.count-1]-t.time[0];
        count.setText(String.format(Locale.UK,"%d:%02d:%02d elapsed    ·    %,d GPS points",
            elapsed/3600,elapsed/60%60,elapsed%60,t.count));
        update(message);
    }

    private static String stamp(Trip t) {
        return Instant.ofEpochSecond(t.time[0]).toString().substring(0,19).replace(':','-');
    }

    private File store(Trip t) throws IOException {
        StringBuilder id = new StringBuilder(stamp(t)).append('_');
        for (byte b : TripTransfer.hash(t.raw)) id.append(String.format(Locale.US,"%02x",b & 255));
        File file = new File(getNoBackupFilesDir(),id + ".rib");
        if (!file.exists()) {
            File tmp = File.createTempFile("trip",".part",getNoBackupFilesDir());
            try {
                try (FileOutputStream stream = new FileOutputStream(tmp)) {
                    stream.write(t.raw);
                    stream.getFD().sync();
                }
                if (!tmp.renameTo(file)) throw new IOException("Cannot store trip");
            } finally { tmp.delete(); }
        }
        if (!Arrays.equals(t.raw,Files.readAllBytes(file.toPath()))) throw new IOException("Storage mismatch");
        return file;
    }

    private void export() {
        pending = selected;
        try {
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/gpx+xml").putExtra(Intent.EXTRA_TITLE,"Snow2-"+stamp(current)+"Z.gpx"),2);
        } catch (ActivityNotFoundException e) {
            pending = null;
            update("No document picker available. Use USB export.");
        }
    }

    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if (request != 2) return;
        File source = pending;
        pending = null;
        if (result != RESULT_OK || data == null || data.getData() == null || source == null) return;
        Uri uri = data.getData();
        busy = true;
        update("Saving GPX…");
        new Thread(() -> {
            String message;
            try (OutputStream out = getContentResolver().openOutputStream(uri,"wt")) {
                if (out == null) throw new IOException("File unavailable");
                new Trip(Files.readAllBytes(source.toPath())).export(out);
                message = "GPX saved";
            } catch (IOException | RuntimeException e) {
                message = "Save failed. Check storage and retry with a new file.";
            }
            String resultText = message;
            runOnUiThread(() -> { busy = false; update(resultText); });
        },"Save GPX").start();
    }

    private void cancel(String reason) {
        Transfer t = transfer;
        if (t == null) return;
        transfer = null;
        ui.removeCallbacks(t.timeout);
        t.cancelled = true;
        try { if (t.socket != null) t.socket.close(); } catch (IOException ignored) {}
        update(reason);
    }

    @Override protected void onStop() {
        cancel("Transfer stopped. Keep this screen open to receive.");
        super.onStop();
    }

    private final class Transfer implements Runnable {
        final BluetoothDevice device;
        volatile BluetoothSocket socket;
        volatile boolean cancelled;
        final Runnable timeout = () -> cancel("Timed out. Select Send trip again on Snow2.");
        Transfer(BluetoothDevice device) { this.device = device; }

        @Override public void run() {
            try (BluetoothSocket s = device.createRfcommSocketToServiceRecord(TripTransfer.TRIPS)) {
                socket = s;
                if (cancelled || device.getBondState()!=BluetoothDevice.BOND_BONDED) throw new IOException();
                s.connect();
                int code = 1000 + new SecureRandom().nextInt(9000);
                DataOutputStream out = new DataOutputStream(s.getOutputStream());
                out.writeShort(code);
                out.flush();
                ui.post(() -> {
                    if (transfer == this) update("Code " + code + "   ·   Press OK on the goggles if it matches.");
                });
                Trip trip = new Trip(TripTransfer.receive(s.getInputStream()));
                if (cancelled) return;
                File file = store(trip);
                // Some Bluetooth stacks discard the last queued byte on local close.
                // Let Snow2 read the receipt and disconnect first, with a bounded fallback.
                Runnable close = () -> {
                    try { s.close(); } catch (IOException ignored) {}
                };
                ui.postDelayed(close, 3000);
                try {
                    out.writeByte(TripTransfer.SAVED);
                    out.flush();
                    s.getInputStream().read();
                } catch (IOException ignored) {
                    // A remote close can signal EOF as a socket error. The file is already verified.
                } finally {
                    ui.removeCallbacks(close);
                    ui.post(() -> {
                        if (transfer != this) return;
                        ui.removeCallbacks(timeout);
                        transfer = null;
                        show(file,trip,"Trip saved on this phone");
                    });
                }
            } catch (IOException | SecurityException e) {
                ui.post(() -> {
                    if (transfer == this) cancel("Could not receive the trip. Check pairing, select a finished trip on Snow2 and retry.");
                });
            }
        }
    }
}
