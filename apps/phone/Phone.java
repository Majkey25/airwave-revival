package com.majkeylab.airwavephone;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

public final class Phone extends Activity {
    private static final String CONNECT = "android.permission.BLUETOOTH_CONNECT";
    private TextView status;
    private Button connect;
    private Switch silent;
    private final Runnable refresh = new Runnable() {
        public void run() {
            if (!Remote.state.contentEquals(status.getText())) status.setText(Remote.state);
            String caption = Remote.active ? "Disconnect" : "Choose paired HUD";
            if (!caption.contentEquals(connect.getText())) connect.setText(caption);
            if (silent.isEnabled() == Remote.active) silent.setEnabled(!Remote.active);
            status.postDelayed(this, 750);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setBackgroundColor(0xff0b0d0b);
        int edge = Math.round(24 * getResources().getDisplayMetrics().density);
        body.setPadding(edge,edge*3,edge,edge*2);
        scroll.addView(body);
        setContentView(scroll);
        text(body, "Airwave Music", 32, Color.WHITE);
        status = text(body, "", 21, 0xff84ff49);
        text(body, "In Airwave Link on the goggles, select Music. Connect to the paired Snow2 below.", 17, Color.WHITE);
        Button settings = new Button(this);
        settings.setText("Bluetooth settings");
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        body.addView(settings);
        silent = new Switch(this);
        silent.setText("Silent test");
        silent.setTextSize(18);
        silent.setChecked(Remote.silent);
        silent.setPadding(0,edge,0,edge);
        body.addView(silent);
        connect = new Button(this);
        connect.setOnClickListener(v -> {
            if (Remote.active) stopService(new Intent(this, Remote.class));
            else if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(CONNECT) != PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{CONNECT}, 1);
            else choose();
        });
        body.addView(connect);
        text(body, "Silent test shows commands without playing audio. To control music, turn it off before connecting. Start your player on this phone.", 16, 0xffb9bdb6);
        text(body, "OK    Play or pause\nUp    Next track\nDown    Previous track", 17, Color.WHITE);
    }

    private TextView text(LinearLayout body, String s, int size, int color) {
        TextView view = new TextView(this);
        view.setText(s);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0,0,0,(int)(18*getResources().getDisplayMetrics().density));
        body.addView(view);
        return view;
    }

    private void choose() {
        chooseHud(this, device ->
            startForegroundService(new Intent(this,Remote.class).putExtra("hud",device).putExtra("silent",silent.isChecked())),
            error -> Remote.state = error);
    }

    static void chooseHud(Activity owner, java.util.function.Consumer<BluetoothDevice> connect,
                          java.util.function.Consumer<String> fail) {
        BluetoothAdapter adapter = owner.getSystemService(BluetoothManager.class).getAdapter();
        if (adapter == null || !adapter.isEnabled()) { fail.accept("Turn on Bluetooth"); return; }
        ArrayList<BluetoothDevice> devices = new ArrayList<>();
        for (BluetoothDevice d : adapter.getBondedDevices()) {
            String name = d.getName();
            if (name != null && name.startsWith("Snow2")) devices.add(d);
        }
        if (devices.isEmpty()) { fail.accept("Pair Snow2 first in Bluetooth settings"); return; }
        String[] names = new String[devices.size()];
        for (int i=0; i<devices.size(); i++) names[i]=devices.get(i).getName();
        new AlertDialog.Builder(owner).setTitle("Connect to your HUD").setItems(names,(dialog, i) ->
            connect.accept(devices.get(i)))
            .setNegativeButton("Cancel",null).show();
    }

    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code==1 && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) choose();
        else Remote.state = "Nearby devices permission required";
    }
    @Override protected void onResume() { super.onResume(); refresh.run(); }
    @Override protected void onPause() { status.removeCallbacks(refresh); super.onPause(); }
}
