package com.majkeylab.airwavephone;

import android.app.*;
import android.content.SharedPreferences;
import android.view.*;
import android.widget.*;
import java.io.*;

/** The same offline guide is packaged in the app and published with the release. */
final class Guide {
    private Guide(){}
    static void open(Layout layout) {
        Activity owner=layout.owner;
        SharedPreferences settings=owner.getSharedPreferences("display",0);
        boolean cs=settings.getBoolean("czech",false);
        StringBuilder text=new StringBuilder();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(
                owner.getAssets().open(cs?"PHONE_CS.md":"PHONE.md"),"UTF-8"))) {
            for(String line;(line=reader.readLine())!=null;)text.append(line).append('\n');
        } catch(IOException missing) {
            Toast.makeText(owner,"Guide unavailable. Reinstall Airwave Link.",Toast.LENGTH_LONG).show();
            return;
        }
        ScrollView scroll=new ScrollView(owner);
        LinearLayout body=layout.column();
        body.setPadding(layout.dp(16),layout.dp(14),layout.dp(16),layout.dp(18));
        body.setBackgroundColor(layout.INK);
        scroll.addView(body);
        String[] parts=text.toString().split("\n## ");
        layout.text(body,parts[0].substring(2).trim(),26,layout.SNOW);
        for(int i=1;i<parts.length;i++){
            int split=parts[i].indexOf('\n');
            String title=parts[i].substring(0,split);
            Button topic=layout.action(body,"+   "+title,false,null);
            topic.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            topic.setPadding(layout.dp(14),layout.dp(10),layout.dp(8),layout.dp(10));
            TextView detail=layout.text(body,parts[i].substring(split).trim(),16,layout.SNOW);
            detail.setTextIsSelectable(true);
            detail.setVisibility(View.GONE);
            topic.setOnClickListener(v->{
                boolean open=detail.getVisibility()!=View.VISIBLE;
                detail.setVisibility(open?View.VISIBLE:View.GONE);
                topic.setText((open?"−   ":"+   ")+title);
                if(open)scroll.post(()->scroll.smoothScrollTo(0,topic.getTop()));
            });
        }
        new AlertDialog.Builder(owner).setView(scroll)
            .setPositiveButton(cs?"Zavřít":"Close",null)
            .setNeutralButton(cs?"English":"Česky",(dialog,id)->{
                settings.edit().putBoolean("czech",!cs).apply();
                open(layout);
            }).show();
    }
}
