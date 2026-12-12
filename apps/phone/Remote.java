package com.majkeylab.airwavephone;

import android.app.*;
import android.bluetooth.*;
import android.content.Intent;
import android.media.AudioManager;
import android.os.*;
import android.view.KeyEvent;
import java.io.*;
import com.majkeylab.airwavewire.TripTransfer;

public final class Remote extends Service {
    static volatile boolean active, silent = true;
    static volatile String state = "Disconnected";
    private volatile BluetoothSocket socket;
    private volatile boolean stopping;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (active) return START_NOT_STICKY;
        BluetoothDevice hud = intent.getParcelableExtra("hud");
        silent = intent.getBooleanExtra("silent",true);
        NotificationManager manager = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel("music", "HUD controls", NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null,null);
        manager.createNotificationChannel(channel);
        PendingIntent open = PendingIntent.getActivity(this,0,new Intent(this,Phone.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,"music").setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(silent ? "Airwave silent test" : "Airwave music controls")
            .setContentText("Open controls to disconnect").setContentIntent(open).setOngoing(true).build());
        active = true;
        state = "Connecting…";
        new Thread(() -> receive(hud),"HUD remote").start();
        return START_NOT_STICKY;
    }

    private void receive(BluetoothDevice hud) {
        try {
            if (hud == null || hud.getBondState()!=BluetoothDevice.BOND_BONDED) return;
            try (BluetoothSocket s = hud.createRfcommSocketToServiceRecord(TripTransfer.MUSIC)) {
                socket = s;
                if (stopping) return;
                s.connect();
                if (stopping) return;
                state = silent ? "Silent test connected" : "Connected";
                InputStream stream = s.getInputStream();
                int value;
                while ((value=stream.read())!=-1 && !stopping) {
                    if (value==0) continue;
                    int key;
                    String label;
                    switch (value) {
                        case 'P': key=KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE; label="Play / pause"; break;
                        case 'N': key=KeyEvent.KEYCODE_MEDIA_NEXT; label="Next"; break;
                        case 'B': key=KeyEvent.KEYCODE_MEDIA_PREVIOUS; label="Previous"; break;
                        default: return;
                    }
                    if (!silent) {
                        AudioManager audio = getSystemService(AudioManager.class);
                        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));
                        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));
                    }
                    state = (silent ? "Test | " : "Sent | ") + label;
                }
            }
        } catch (IOException | SecurityException e) {
            if (!stopping) state = "Link lost. Start Music on the HUD.";
        } finally {
            if (!stopping) stopSelf();
        }
    }

    @Override public void onDestroy() {
        stopping = true;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        active = false;
        if (!state.startsWith("Link lost")) state = "Disconnected";
        super.onDestroy();
    }
}
