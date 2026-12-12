package com.majkeylab.airwavelink;

import android.app.Activity;
import android.bluetooth.*;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.graphics.*;
import android.os.*;
import android.view.*;
import com.majkeylab.airwavewire.TripTransfer;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class Link extends Activity {
    private static final String[] MENU = {"Send trip", "Music", "Pair phone"};
    private final Handler ui = new Handler();
    private final List<File> files = new ArrayList<File>();
    private final List<String> dates = new ArrayList<String>();
    private int item, trip;
    private boolean picking, confirming, music;
    private String title, hint;
    private View screen;
    private Session session;
    private int accent = 0xff84ff49, background = Color.BLACK, foreground = Color.WHITE;

    private int displayTheme() {
        try (Cursor cursor = getContentResolver().query(
                Uri.parse("content://com.majkeylab.airwave.display/theme"),null,null,null,null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int theme=cursor.getInt(0);
                if (theme>=0 && theme<=3) return theme;
            }
        } catch (RuntimeException unavailable) { /* Link also works without the dashboard. */ }
        return -1;
    }

    @Override protected void onResume() {
        super.onResume();
        int theme=displayTheme();
        background=theme==3?Color.WHITE:Color.BLACK;
        foreground=theme==3?Color.BLACK:Color.WHITE;
        accent=theme<=0?0xff84ff49:theme==1?0xffff5555:foreground;
        screen.invalidate();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        screen = new Screen();
        setContentView(screen);
    }

    private void message(String line, String caption) {
        title = line;
        hint = caption;
        screen.setContentDescription(line == null ? null : line + " " + caption);
        screen.invalidate();
    }

    private void chooseDay() {
        files.clear();
        dates.clear();
        File dir = new File(Environment.getExternalStorageDirectory(), "ReconApps/TripData");
        File[] entries = dir.listFiles();
        if (entries != null) {
            Arrays.sort(entries, Collections.reverseOrder());
            for (File f : entries) {
                if (!f.getName().matches("DAY[0-9]+\\.RIB") || f.length() < 49) continue;
                try {
                    DataInputStream in = new DataInputStream(new FileInputStream(f));
                    try {
                        byte[] header = new byte[12];
                        in.readFully(header);
                        if (header[9] >= 0) continue;
                        dates.add(String.format(Locale.US, "%04d-%02d-%02d   %s",
                            2000 + (header[9] & 127), header[10], header[11], f.getName().split("\\.")[0]));
                        files.add(f);
                    } finally { in.close(); }
                } catch (IOException ignored) { /* Skip unreadable entries. */ }
            }
        }
        if (files.isEmpty()) message("No trips yet", "Finish a recording first");
        else { picking = true; trip = 0; screen.invalidate(); }
    }

    private void stop() {
        Session prior = session;
        session = null;
        if (prior != null) {
            ui.removeCallbacks(prior.timeout);
            prior.close();
        }
        confirming = music = false;
        screen.setKeepScreenOn(false);
    }

    @Override protected void onPause() {
        stop();
        message(null, null);
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (title != null) { stop(); message(null, null); }
        else if (picking) { picking = false; screen.invalidate(); }
        else super.onBackPressed();
    }

    private void select() {
        if (session != null) {
            if (confirming) {
                confirming = false;
                message("Sending…", "Keep both devices nearby");
                session.approval.countDown();
            } else if (music) session.keys.offer((int)'P');
        } else if (title != null) message(null, null);
        else if (!picking && item == 0) chooseDay();
        else if (!picking && item == 2) {
            try {
                startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                    .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120), 1);
            } catch (RuntimeException e) { message("Pairing unavailable", "Check Bluetooth settings"); }
        } else {
            session = new Session(picking ? files.get(trip) : null);
            message("Waiting for phone", picking ? "Tap Receive trip on phone" : "Connect from Music on phone");
            screen.setKeepScreenOn(true);
            ui.postDelayed(session.timeout, TripTransfer.IDLE_MS);
            new Thread(session, "Airwave Link").start();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 1 && result > 0) {
            item = 0;
            message("Choose Snow2", "Phone Bluetooth   •   Match the codes");
        }
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
            if (event.getRepeatCount() == 0) select();
            return true;
        }
        if (music) {
            if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getRepeatCount() == 0)
                    session.keys.offer(code == KeyEvent.KEYCODE_DPAD_LEFT ? (int)'B' : (int)'N');
                return true;
            }
            return super.onKeyDown(code, event);
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN) {
            int dir = code == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1;
            if (title == null) {
                if (picking) trip = (trip + dir + dates.size()) % dates.size();
                else item = (item + dir + MENU.length) % MENU.length;
                screen.invalidate();
            }
            return true;
        }
        return super.onKeyDown(code, event);
    }

    private static byte[] read(File file) throws IOException {
        long size = file.length();
        if (size < 49 || size > TripTransfer.LIMIT) throw new IOException("Size");
        byte[] bytes = new byte[(int)size];
        DataInputStream stream = new DataInputStream(new FileInputStream(file));
        try {
            stream.readFully(bytes);
            if (stream.read() != -1) throw new IOException("Changed");
            return bytes;
        } finally { stream.close(); }
    }

    private final class Session implements Runnable {
        final File file;
        final CountDownLatch approval = new CountDownLatch(1);
        final BlockingQueue<Integer> keys = new ArrayBlockingQueue<Integer>(4);
        volatile boolean cancelled;
        volatile BluetoothServerSocket listener;
        volatile BluetoothSocket client;
        final Runnable timeout = () -> finishWith("Timed out", "Press OK to return");

        Session(File file) { this.file = file; }

        void close() {
            cancelled = true;
            approval.countDown();
            keys.offer(-1);
            try { if (listener != null) listener.close(); } catch (IOException ignored) {}
            try { if (client != null) client.close(); } catch (IOException ignored) {}
        }

        void finishWith(String line, String caption) {
            if (session != this) return;
            stop();
            message(line, caption);
        }

        private void serveMusic(Set<BluetoothDevice> paired) throws IOException, InterruptedException {
            // Keep the SDP record and channel stable while this screen is open.
            BluetoothDevice peer = null;
            while (!cancelled) {
                BluetoothSocket next = listener.accept();
                client = next;
                try {
                    if (cancelled) return;
                    BluetoothDevice device = next.getRemoteDevice();
                    if (!paired.contains(device) || device.getBondState() != BluetoothDevice.BOND_BONDED
                            || (peer != null && !peer.equals(device))) continue;
                    peer = device;
                    OutputStream out = next.getOutputStream();
                    InputStream requests = next.getInputStream();
                    out.write(0);
                    out.flush();
                    ui.post(() -> {
                        if (session != this || client != next) return;
                        ui.removeCallbacks(timeout);
                        keys.clear();
                        music = true;
                        screen.setKeepScreenOn(false);
                        message("Music connected", "<< Previous    OK Play / pause    >> Next");
                    });
                    boolean requested=false;
                    while (!cancelled) {
                        Integer key = keys.poll(requested?5000:700, TimeUnit.MILLISECONDS);
                        if (cancelled || (key != null && key < 0)) return;
                        if (!requested) {
                            requested=true;
                            if (requests.available()>0 && requests.read()==TripTransfer.THEME_REQUEST) {
                                int theme=displayTheme();
                                if (theme>=0) out.write(TripTransfer.THEME_BASE+theme);
                            }
                        }
                        out.write(key == null ? 0 : key);
                        out.flush();
                    }
                } catch (IOException dropped) {
                    if (cancelled) return;
                    ui.post(() -> {
                        if (session != this) return;
                        music = false;
                        message("Waiting for phone", "Reconnect in Music   •   Back to exit");
                        ui.removeCallbacks(timeout);
                        ui.postDelayed(timeout, 45000);
                    });
                } finally {
                    try { next.close(); } catch (IOException ignored) {}
                    client = null;
                }
            }
        }

        @Override public void run() {
            try {
                BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
                if (adapter == null || !adapter.isEnabled()) throw new IOException("Bluetooth off");
                Set<BluetoothDevice> paired = new HashSet<BluetoothDevice>(adapter.getBondedDevices());
                listener = adapter.listenUsingRfcommWithServiceRecord("Airwave Link",
                    file == null ? TripTransfer.MUSIC : TripTransfer.TRIPS);
                if (cancelled) return;
                if (file == null) {
                    serveMusic(paired);
                    return;
                }
                client = listener.accept();
                if (cancelled || !paired.contains(client.getRemoteDevice())) throw new IOException("Pair first");
                OutputStream out = client.getOutputStream();
                sendTrip(out);
            } catch (IOException | SecurityException | InterruptedException e) {
                ui.post(() -> finishWith("Link closed", "Check pairing and retry"));
            } finally { close(); }
        }

        private void sendTrip(OutputStream out) throws IOException, InterruptedException {
            DataInputStream in = new DataInputStream(client.getInputStream());
            int code = in.readUnsignedShort();
            if (code < 1000 || code > 9999) throw new IOException("Invalid code");
            ui.post(() -> {
                if (session != this) return;
                confirming = true;
                ui.removeCallbacks(timeout);
                ui.postDelayed(timeout, TripTransfer.IDLE_MS);
                message("Send to " + code + "?", "Match phone code   •   OK to send");
            });
            approval.await();
            if (cancelled) return;
            byte[] data = read(file);
            if (!Arrays.equals(data, read(file))) {
                ui.post(() -> finishWith("Trip changed", "Stop recording and retry"));
                return;
            }
            if (cancelled) return;
            TripTransfer.send(out, data, percent -> ui.post(() -> {
                if (session != this) return;
                ui.removeCallbacks(timeout);
                ui.postDelayed(timeout, TripTransfer.IDLE_MS);
                message(percent == 100 ? "Waiting for receipt" : "Sending   " + percent + "%",
                    "Keep both devices nearby");
            }));
            int theme=displayTheme();
            if (theme>=0) { out.write(TripTransfer.THEME_BASE+theme); out.flush(); }
            try {
                if (in.read() != TripTransfer.SAVED) throw new IOException("No receipt");
            } catch (IOException missing) {
                ui.post(() -> finishWith("No receipt", "Check Saved trips on the phone"));
                return;
            }
            ui.post(() -> finishWith("Trip saved", "Open the trip on your phone"));
        }
    }

    private final class Screen extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Screen() { super(Link.this); }
        private void line(Canvas canvas, String text, int x, int y, int size, int color) {
            paint.setTextSize(size);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setColor(color);
            canvas.drawText(text, x, y, paint);
        }
        @Override protected void onDraw(Canvas canvas) {
            canvas.scale(getWidth()/428f, getHeight()/240f);
            canvas.drawColor(background);
            int muted=background==Color.BLACK?0xffc7ccc5:0xff373737;
            if (music) {
                line(canvas, "MUSIC", 22, 38, 21, accent);
                line(canvas, "Connected", 294, 38, 19, accent);
                paint.setTextAlign(Paint.Align.CENTER);
                line(canvas, "<<", 69, 132, 46, foreground);
                line(canvas, "OK", 214, 132, 46, accent);
                line(canvas, ">>", 359, 132, 46, foreground);
                line(canvas, "Previous", 69, 178, 21, muted);
                line(canvas, "Play / pause", 214, 178, 21, foreground);
                line(canvas, "Next", 359, 178, 21, muted);
                paint.setTextAlign(Paint.Align.LEFT);
                return;
            }
            line(canvas, picking ? "TRIPS   /   UTC" : "AIRWAVE   /   LINK", 23, 36, 20, accent);
            if (title != null) {
                line(canvas, title, 22, 126, 36, foreground);
                line(canvas, hint, 23, 172, 21, muted);
                return;
            }
            int selected = picking ? trip : item;
            int count = picking ? dates.size() : MENU.length;
            int start = Math.max(0, Math.min(selected-1, count-3));
            for (int i = start; i < Math.min(start+3,count); i++) {
                int top = 52 + (i-start)*60;
                if (i == selected) {
                    paint.setColor(accent);
                    canvas.drawRect(15,top,413,top+55,paint);
                }
                line(canvas, picking ? dates.get(i) : MENU[i], 28, top+38, 27,
                    i == selected ? background : foreground);
            }
        }
    }
}
