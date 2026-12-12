package com.majkeylab.airwavephone;

import android.app.Activity;
import android.graphics.*;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.ArrayBlockingQueue;

/** The ADB daemon is the only permitted peer. No TCP listener or background service. */
public final class Mirror extends Activity {
    private Layout layout;
    private ImageView image;
    private TextView status;
    private LinearLayout pad;
    private Bridge bridge;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        layout=new Layout(this,2);
        LinearLayout body=layout.body;
        layout.text(body,"Goggle display",31,layout.SNOW);
        image=new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setContentDescription("Live Snow2 screen");
        image.setBackground(layout.round(0xff000000,16));
        image.setClipToOutline(true);
        body.addView(image,-1,layout.dp(190));
        status=layout.text(body,"",15,layout.MUTED);
        pad=layout.column();
        body.addView(pad,-1,-2);
        LinearLayout row=row();
        control(row,"Back",4);
        control(row,"↑",19);
        control(row,"↓",20);
        row=row();
        control(row,"←",21);
        control(row,"OK",23);
        control(row,"→",22);
        row=row();
        control(row,"Dashboard",100);
        control(row,"Airwave Link",101);
        layout.text(body,"Connect both devices to ADB on your computer. Start mirror.py from the matching release. Leaving this tab ends the session.",14,layout.MUTED);
        offline("Waiting for your computer");
    }

    private LinearLayout row() {
        LinearLayout row=new LinearLayout(this);
        pad.addView(row,-1,-2);
        return row;
    }
    private void control(LinearLayout row,String label,int code) {
        layout.action(row,label,code==23,v->{
            Bridge b=bridge;
            if(b!=null && b.keys.offer(code))v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        });
    }
    private void offline(String message) {
        status.setText(message);
        status.setTextColor(layout.MUTED);
        image.setImageBitmap(null);
        image.setKeepScreenOn(false);
        pad.setVisibility(View.GONE);
    }
    @Override protected void onResume() {
        super.onResume();
        layout.refresh();
        bridge=new Bridge();
        new Thread(bridge,"Snow2 screen").start();
    }
    @Override protected void onPause() {
        Bridge b=bridge;
        bridge=null;
        if(b!=null)b.close();
        offline("Waiting for your computer");
        super.onPause();
    }

    private final class Bridge implements Runnable {
        final ArrayBlockingQueue<Integer> keys=new ArrayBlockingQueue<>(4);
        private volatile LocalServerSocket server;
        private volatile LocalSocket client;
        private volatile boolean stopped;
        void close() {
            stopped=true;
            try { if(client!=null)client.close(); } catch(IOException ignored) {}
            try { if(server!=null)server.close(); } catch(IOException ignored) {}
        }
        public void run() {
            try {
                server=new LocalServerSocket(getPackageName()+".mirror");
                while(!stopped) {
                    try(LocalSocket peer=server.accept()) {
                        client=peer;
                        if(stopped)return;
                        int uid=peer.getPeerCredentials().getUid();
                        if(uid!=2000 && uid!=0)continue;
                        peer.setSoTimeout(12000);
                        InputStream stream=peer.getInputStream();
                        OutputStream out=peer.getOutputStream();
                        DataInputStream input=new DataInputStream(stream);
                        out.write('V');
                        keys.clear();
                        while(!stopped) {
                            int header=input.readInt();
                            Layout.sync(Mirror.this,header>>>24);
                            int size=header & 0x00ffffff;
                            if(size<32 || size>1024*1024)break;
                            byte[] data=new byte[size];
                            input.readFully(data);
                            BitmapFactory.Options opt=new BitmapFactory.Options();
                            opt.inJustDecodeBounds=true;
                            BitmapFactory.decodeByteArray(data,0,size,opt);
                            if(opt.outWidth!=428 || opt.outHeight!=240 || !"image/png".equals(opt.outMimeType))break;
                            Bitmap frame=BitmapFactory.decodeByteArray(data,0,size);
                            if(frame==null)break;
                            runOnUiThread(()->{
                                if(bridge!=this || client!=peer)return;
                                if(pad.getVisibility()!=View.VISIBLE) {
                                    status.setText("Live   ·   Snow2");
                                    status.setTextColor(layout.LIME);
                                    image.setKeepScreenOn(true);
                                    pad.setVisibility(View.VISIBLE);
                                }
                                image.setImageBitmap(frame);
                            });
                            Integer key=keys.poll();
                            out.write(key==null?0:key);
                        }
                    } catch(IOException e) {
                        if(stopped)return;
                    } finally {
                        client=null;
                        runOnUiThread(()->{if(bridge==this)offline("Session ended. Start mirror.py again to reconnect.");});
                    }
                }
            } catch(IOException e) {
                runOnUiThread(()->{if(bridge==this)offline("Link unavailable. Reopen this tab.");});
            } finally { close(); }
        }
    }
}
