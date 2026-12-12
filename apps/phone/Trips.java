package com.majkeylab.airwavephone;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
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
    private static final String CONNECT = "android.permission.BLUETOOTH_CONNECT";
    private static final String FIRST = "Open Airwave Link on Snow2 and select Pair phone. Check that the codes match.";
    private static final String READY = "On Snow2, choose Send trip and a date.";
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Layout layout;
    private LinearLayout detail;
    private TextView status, date, summary, count, terrain, mapTitle, source;
    private Button receive, history, save, chart;
    private RouteView route;
    private Profile profile;
    private Atlas atlas;
    private Trip current;
    private File selected, pending;
    private Transfer transfer;
    private boolean busy, paired;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        layout=new Layout(this,0);
        LinearLayout body=layout.body;
        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(top,-1,-2);
        mapTitle=layout.label("Trips",29,layout.SNOW,true);
        mapTitle.setSingleLine(true);
        mapTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mapTitle.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(mapTitle,new LinearLayout.LayoutParams(0,-2,1));
        history=layout.action(top,"History",false,v->history());
        history.setLayoutParams(new LinearLayout.LayoutParams(layout.dp(94),-2));
        history.setVisibility(View.GONE);
        date=layout.text(body,"Offline map",15,layout.MUTED);
        route=new RouteView(this,layout.theme==3);
        layout.clip(route);
        body.addView(route,-1,layout.dp(265));
        LinearLayout row=new LinearLayout(this);
        body.addView(row,-1,-2);
        layout.action(row,"−",false,v->route.zoom(.5f)).setContentDescription("Zoom out");
        layout.action(row,"+",false,v->route.zoom(2)).setContentDescription("Zoom in");
        layout.action(row,"Fit",false,v->{ route.fit(); mapTitle.setText("Trips"); });
        layout.action(row,"Maps",false,v->areas());
        source=layout.text(body,"Loading offline map…",12,layout.MUTED);
        source.setOnClickListener(v->credits());
        detail=layout.column();
        detail.setVisibility(View.GONE);
        body.addView(detail,-1,-2);
        summary=layout.text(detail,"",24,layout.SNOW);
        count=layout.text(detail,"",14,layout.MUTED);
        terrain=layout.text(detail,"",15,layout.MUTED);
        TextView sample=layout.text(detail,"",16,layout.LIME);
        profile=new Profile(layout,route,sample);
        layout.clip(profile);
        detail.addView(profile,-1,layout.dp(104));
        row=new LinearLayout(this);
        detail.addView(row,-1,-2);
        chart=layout.action(row,"Elevation",false,v->{profile.toggle();chartLabel();});
        save=layout.action(row,"Save GPX",false,v->export());
        status=layout.text(body,FIRST,15,layout.MUTED);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        receive=layout.action(body,"Pair Snow2",true,v->{
            if(transfer==null)choose();else cancel("Transfer cancelled");
        });
        new Thread(()->{
            try {
                Atlas loaded=new Atlas(getAssets());
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    atlas=loaded;
                    route.atlas(loaded);
                    source.setText("OpenSkiMap.org · © OpenStreetMap contributors  ⓘ");
                });
            } catch (IOException e) {
                runOnUiThread(()->source.setText("Map unavailable. Reinstall the official release."));
            }
        },"Offline map").start();
        File[] files=saved();
        if(files.length>0){
            history.setVisibility(View.VISIBLE);
            File restore=state==null?null:(File)state.getSerializable("selected");
            open(restore==null?files[0]:restore);
        }
        if(state!=null)pending=(File)state.getSerializable("pending");
    }

    private void chartLabel(){
        chart.setText(profile.speed()?"Speed  ⇄":"Elevation  ⇄");
        chart.setEnabled(current!=null&&current.low<=current.high);
    }

    private void areas(){
        if(atlas==null)return;
        LinearLayout box=layout.column();
        box.setPadding(layout.dp(16),0,layout.dp(16),0);
        EditText search=new EditText(this);
        search.setHint("Resort or country code");
        search.setSingleLine(true);
        box.addView(search,-1,-2);
        ListView list=new ListView(this);
        box.addView(list,-1,layout.dp(350));
        ArrayAdapter<Atlas.Area> results=new ArrayAdapter<>(this,
            android.R.layout.simple_list_item_1,new ArrayList<>(atlas.areas));
        list.setAdapter(results);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Ski areas  ·  "+atlas.areas.size())
            .setView(box).setNegativeButton("World",(d,i)->{
                route.focus(new RectF(-180,-85,180,85));mapTitle.setText("World");
            }).setPositiveButton("Fit trip",(d,i)->{route.fit();mapTitle.setText("Trips");}).create();
        list.setOnItemClickListener((parent,view,index,id)->{
            Atlas.Area area=results.getItem(index);
            route.focus(area.box);
            mapTitle.setText(area.name);
            dialog.dismiss();
        });
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable s){
                String term=Atlas.fold(s.toString().trim());
                ArrayList<Atlas.Area> matches=new ArrayList<>();
                for(Atlas.Area a:atlas.areas)if(a.search.contains(term))matches.add(a);
                results.setNotifyOnChange(false);
                results.clear();
                results.addAll(matches);
                results.notifyDataSetChanged();
                dialog.setTitle(matches.isEmpty()?"No matching ski area":"Ski areas  ·  "+matches.size());
            }
        });
        dialog.show();
    }

    private void credits(){
        new AlertDialog.Builder(this).setTitle("Offline ski maps")
            .setMessage("Blue   Beginner or easy\nRed   Intermediate\nBlack with white edge   Advanced or expert\nGray   Other or unknown\nDashed amber   Lift\nLime with dark edge   Your track\n\nTap a resort dot or search Maps. Pinch to see names. Grading varies by country. Follow local signs.\n\nOpenSkiData / OpenSkiMap.org, © OpenStreetMap contributors (ODbL), Skimap.org, Who’s On First and © Mapterhorn. openstreetmap.org/copyright\nWorld outline from Natural Earth.\n\nCoverage is partial. Elevation changes use raw readings and may include noise.")
            .setPositiveButton("OK",null).show();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putSerializable("selected",selected);
        state.putSerializable("pending",pending);
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        layout.refresh();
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
            ui.postDelayed(transfer.timeout,TripTransfer.IDLE_MS);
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
        mapTitle.setText("Trips");
        profile.show(t);
        chartLabel();
        summary.setText(String.format(Locale.UK,"%.2f km    ·    %.1f km/h max",t.distanceKm,t.peak/10.0));
        terrain.setText(t.low>t.high?"Elevation unavailable":String.format(Locale.UK,
            "Range   %d to %d m\nRaw changes   ↑ %,d m    ↓ %,d m",t.low,t.high,t.gain,t.loss));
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
        // A temporary tab switch must not discard a transfer already approved on Snow2.
        if (transfer != null && !transfer.receiving)
            cancel("Transfer stopped. Stay in Trips until the percentage appears.");
        super.onStop();
    }

    @Override protected void onDestroy() {
        cancel("Transfer stopped.");
        super.onDestroy();
    }

    private final class Transfer implements Runnable {
        final BluetoothDevice device;
        volatile BluetoothSocket socket;
        volatile boolean cancelled;
        volatile boolean receiving;
        final Runnable timeout = () -> cancel("Timed out. Select Send trip again on Snow2.");
        Transfer(BluetoothDevice device) { this.device = device; }

        private void progress(String message) {
            ui.post(() -> {
                if (transfer != this) return;
                ui.removeCallbacks(timeout);
                ui.postDelayed(timeout,TripTransfer.IDLE_MS);
                update(message);
            });
        }

        @Override public void run() {
            try (BluetoothSocket s = connect()) {
                if (cancelled) return;
                int code = 1000 + new SecureRandom().nextInt(9000);
                DataOutputStream out = new DataOutputStream(s.getOutputStream());
                out.writeShort(code);
                out.flush();
                progress("Code " + code + "   ·   Press OK on the goggles if it matches.");
                Trip trip = new Trip(TripTransfer.receive(s.getInputStream(), percent -> {
                    receiving = true;
                    progress(percent == 100 ? "Checking trip…" : "Receiving trip   " + percent + "%");
                }));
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
                    Layout.sync(Trips.this,s.getInputStream().read());
                } catch (IOException ignored) {
                    // A remote close can signal EOF as a socket error. The file is already verified.
                } finally {
                    ui.removeCallbacks(close);
                    ui.post(() -> {
                        if (transfer != this) return;
                        ui.removeCallbacks(timeout);
                        transfer = null;
                        show(file,trip,"Trip saved on this phone");
                        if(layout.theme!=Layout.theme(Trips.this))recreate();
                    });
                }
            } catch (IOException | SecurityException | InterruptedException e) {
                ui.post(() -> {
                    if (transfer == this) cancel("Could not receive the trip. Check pairing, select a finished trip on Snow2 and retry.");
                });
            }
        }

        private BluetoothSocket connect() throws IOException, InterruptedException {
            for(int attempt=0;attempt<5;attempt++) {
                if(cancelled || device.getBondState()!=BluetoothDevice.BOND_BONDED)throw new IOException();
                BluetoothSocket next=device.createRfcommSocketToServiceRecord(TripTransfer.TRIPS);
                socket=next;
                try {
                    if(cancelled)throw new IOException();
                    next.connect();
                    return next;
                } catch(IOException failure) {
                    next.close();
                    if(cancelled||attempt==4)throw failure;
                    ui.post(()->{if(transfer==this)update("Waiting for Snow2. Open Send trip and select a date.");});
                    Thread.sleep(1000L<<attempt);
                }
            }
            throw new IOException();
        }
    }
}
