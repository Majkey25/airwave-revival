package com.majkeylab.airwavephone;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

public final class Phone extends Activity {
    private static final String CONNECT = "android.permission.BLUETOOTH_CONNECT";
    private Layout layout;
    private TextView status, hint;
    private Button connect;
    private Switch silent;
    private Wave wave;
    private final Runnable refresh = new Runnable() {
        public void run() {
            if(layout.theme!=Layout.theme(Phone.this)){recreate();return;}
            if (!Remote.state.contentEquals(status.getText())) {
                status.setText(Remote.state);
                boolean linked=Remote.active && (Remote.state.equals("Silent test connected") || Remote.state.equals("Connected")
                    || Remote.state.startsWith("Test |") || Remote.state.startsWith("Sent |"));
                wave.linked=linked;
                wave.invalidate();
                status.setTextColor(linked?layout.LIME:layout.SNOW);
                hint.setText(linked?(Remote.silent?"Silent test is on. No audio commands are sent.":"Use the goggle remote with your active player."):
                    "On the goggles, open Airwave Link and select Music.");
            }
            String caption = Remote.active ? "Disconnect" : "Connect";
            if (!caption.contentEquals(connect.getText())) connect.setText(caption);
            if (silent.isEnabled() == Remote.active) silent.setEnabled(!Remote.active);
            status.postDelayed(this, 400);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        layout=new Layout(this,1);
        LinearLayout body=layout.body;
        layout.text(body,"Music",32,layout.SNOW);
        LinearLayout panel=layout.column();
        panel.setPadding(layout.dp(16),layout.dp(14),layout.dp(16),layout.dp(18));
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.clip(panel);
        body.addView(panel,-1,-2);
        wave=new Wave();
        panel.addView(wave,-1,layout.dp(90));
        status=layout.text(panel,"",22,layout.SNOW);
        status.setGravity(Gravity.CENTER);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hint=layout.text(panel,"",15,layout.MUTED);
        hint.setGravity(Gravity.CENTER);
        LinearLayout controls=new LinearLayout(this);
        body.addView(controls,-1,-2);
        for(String[] entry:new String[][]{{"<<","Previous"},{"OK","Play / pause"},{">>","Next"}}){
            LinearLayout cell=layout.column();
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(0,layout.dp(20),0,layout.dp(18));
            TextView key=layout.label(entry[0],26,entry[0].equals("OK")?layout.LIME:layout.SNOW,true);
            TextView action=layout.label(entry[1],14,layout.MUTED,false);
            key.setGravity(Gravity.CENTER);
            action.setGravity(Gravity.CENTER);
            cell.addView(key);
            cell.addView(action);
            controls.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
        }
        silent = new Switch(this);
        silent.setText("Silent test");
        silent.setTextColor(layout.SNOW);
        silent.setTextSize(18);
        silent.setChecked(Remote.silent);
        silent.setThumbTintList(android.content.res.ColorStateList.valueOf(layout.LIME));
        silent.setMinHeight(layout.dp(52));
        body.addView(silent,-1,-2);
        layout.text(body,"Turn off Silent test before connecting to control Spotify or another player on your phone.",15,layout.MUTED);
        connect=layout.action(body,"Connect",true,v->{
            if (Remote.active) stopService(new Intent(this, Remote.class));
            else if (!permitted(this)) requestPermissions(new String[]{CONNECT}, 1);
            else choose();
        });
    }

    private final class Wave extends View {
        final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        boolean linked;
        Wave(){super(Phone.this);}
        @Override protected void onDraw(android.graphics.Canvas c){
            float pitch=getWidth()/39f;
            ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            ink.setStrokeWidth(pitch*.48f);
            for(int i=1;i<=37;i++){
                double a=(i-19)/18.0;
                float size=(float)((.07+.35*(1-a*a)*Math.pow(Math.cos(i*1.6)*Math.sin(i*.49),2))*getHeight());
                ink.setColor(linked||Math.abs(a)<.29?layout.LIME:0xff50665b);
                c.drawLine((i+.5f)*pitch,getHeight()/2f-size,(i+.5f)*pitch,getHeight()/2f+size,ink);
            }
        }
    }

    private void choose() {
        chooseHud(this, device ->
            startForegroundService(new Intent(this,Remote.class).putExtra("hud",device).putExtra("silent",silent.isChecked())),
            error -> Remote.state = error);
    }

    static boolean permitted(Activity owner) {
        return Build.VERSION.SDK_INT < 31 || owner.checkSelfPermission(CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    static ArrayList<BluetoothDevice> paired(Activity owner) {
        ArrayList<BluetoothDevice> devices = new ArrayList<>();
        BluetoothManager manager = owner.getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null || !permitted(owner)) return devices;
        try {
            for (BluetoothDevice d : adapter.getBondedDevices()) {
                String name = d.getName();
                if (name != null && name.startsWith("Snow2")) devices.add(d);
            }
        } catch (SecurityException e) {
            devices.clear();
        }
        return devices;
    }

    static void chooseHud(Activity owner, java.util.function.Consumer<BluetoothDevice> connect,
                          java.util.function.Consumer<String> fail) {
        ArrayList<BluetoothDevice> devices = paired(owner);
        if (devices.isEmpty()) {
            fail.accept("On the goggles, select Airwave Link › Pair phone. Turn on Bluetooth and select Snow2.");
            try { owner.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
            catch (ActivityNotFoundException e) { fail.accept("Open Bluetooth settings and pair Snow2."); }
        } else if (devices.size() == 1) connect.accept(devices.get(0));
        else {
            String[] names = new String[devices.size()];
            try {
                for (int i=0; i<devices.size(); i++) names[i]=devices.get(i).getName();
            } catch (SecurityException e) {
                fail.accept("Allow Nearby devices and retry.");
                return;
            }
            new AlertDialog.Builder(owner).setTitle("Connect to your HUD").setItems(names,(dialog, i) ->
                connect.accept(devices.get(i))).setNegativeButton("Cancel",null).show();
        }
    }

    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code==1 && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) choose();
        else Remote.state = "Nearby devices permission required";
    }
    @Override protected void onResume() { super.onResume(); layout.refresh(); refresh.run(); }
    @Override protected void onPause() { status.removeCallbacks(refresh); super.onPause(); }
}
