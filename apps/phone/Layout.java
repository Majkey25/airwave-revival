package com.majkeylab.airwavephone;

import android.app.Activity;
import android.content.Intent;
import android.content.Context;
import com.majkeylab.airwavewire.TripTransfer;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

/** Shared chrome for the three phone screens. */
final class Layout {
    final int INK, SURFACE, SNOW, MUTED, LIME, EDGE;
    final int theme;
    static int theme(Context context) {
        return context.getSharedPreferences("display",0).getInt("theme",0);
    }

    static boolean sync(Context context,int code) {
        int value=code-TripTransfer.THEME_BASE;
        if(value<0||value>3)return false;
        if(value!=theme(context))context.getSharedPreferences("display",0).edit().putInt("theme",value).apply();
        return true;
    }
    final Activity owner;
    final LinearLayout body;
    final TextView badge;
    private final float density;

    Layout(Activity a, int tab) {
        owner=a;
        theme=theme(a);
        boolean light=theme==3;
        INK=light?0xffffffff:0xff090b0b;
        SNOW=light?0xff070908:0xfff4f8f6;
        SURFACE=light?0xffe6e9e9:0xff191e1e;
        MUTED=light?0xff484e4c:0xffb2bfbb;
        EDGE=light?0xffc1c6c5:0xff30413c;
        LIME=theme==0?0xff84ff49:theme==1?0xffff5555:SNOW;
        if(light)a.getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        density=a.getResources().getDisplayMetrics().density;
        LinearLayout root=column();
        root.setBackgroundColor(INK);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout head=new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(20),dp(10),dp(16),dp(8));
        head.addView(new Symbol(a,3,LIME),dp(36),dp(36));
        TextView logo=label("  Airwave",20,SNOW,true);
        logo.setSingleLine(true);
        head.addView(logo,new LinearLayout.LayoutParams(0,-2,1));
        badge=label("",13,MUTED,true);
        badge.setMinHeight(dp(48));
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(8),0,dp(8),0);
        badge.setOnClickListener(v->a.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        head.addView(badge);
        TextView help=label("?",20,LIME,true);
        help.setGravity(Gravity.CENTER);
        help.setBackground(round(SURFACE,24));
        help.setContentDescription("Guides");
        help.setOnClickListener(v->Guide.open(this));
        head.addView(help,dp(46),dp(46));
        root.addView(head,-1,-2);
        ScrollView scroll=new ScrollView(a);
        scroll.setFillViewport(true);
        body=column();
        body.setPadding(dp(20),0,dp(20),dp(24));
        scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        View line=new View(a);
        line.setBackgroundColor(EDGE);
        root.addView(line,-1,dp(1));
        LinearLayout nav=new LinearLayout(a);
        String[] names={"Trips","Music","HUD"};
        Class<?>[] destinations={Trips.class,Phone.class,Mirror.class};
        for(int i=0;i<names.length;i++) {
            int color=tab==i?LIME:MUTED;
            LinearLayout cell=column();
            cell.setGravity(Gravity.CENTER);
            cell.addView(new Symbol(a,i,color),dp(28),dp(28));
            TextView caption=label(names[i],13,color,true);
            caption.setGravity(Gravity.CENTER);
            cell.addView(caption);
            cell.setContentDescription(names[i]);
            cell.setSelected(tab==i);
            cell.setBackground(round(INK,0));
            Class<?> destination=destinations[i];
            if(tab!=i)cell.setOnClickListener(v->{
                a.startActivity(new Intent(a,destination).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
                if(tab!=0)a.finish();
            });
            nav.addView(cell,new LinearLayout.LayoutParams(0,dp(74),1));
        }
        root.addView(nav,-1,-2);
        a.setContentView(root);
        refresh();
    }

    void refresh() {
        if(theme!=theme(owner) && !(owner instanceof Mirror)) {
            owner.recreate();
            return;
        }
        boolean paired=!Phone.paired(owner).isEmpty();
        badge.setText(paired?"●  Snow2 paired":"Bluetooth  ›");
        badge.setTextColor(paired?LIME:MUTED);
        badge.setContentDescription((paired?"Snow2 paired. ":"")+"Bluetooth settings");
    }

    int dp(int n) { return Math.round(n*density); }
    LinearLayout column() {
        LinearLayout box=new LinearLayout(owner);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }
    TextView label(String s,int size,int color,boolean bold) {
        TextView t=new TextView(owner);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        return t;
    }
    TextView text(LinearLayout parent,String s,int size,int color) {
        TextView t=label(s,size,color,size>=18);
        if(size>=28) {
            t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            t.setLetterSpacing(-0.035f);
        }
        t.setPadding(0,dp(6),0,dp(8));
        t.setLineSpacing(0,1.08f);
        parent.addView(t,-1,-2);
        return t;
    }
    Drawable round(int color,int radius) {
        GradientDrawable shape=new GradientDrawable();
        shape.setCornerRadius(dp(radius));
        shape.setColor(color);
        GradientDrawable mask=new GradientDrawable();
        mask.setCornerRadius(dp(radius));
        mask.setColor(Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(0x38758278),shape,mask);
    }
    Button action(LinearLayout parent,String title,boolean primary,View.OnClickListener click) {
        Button b=new Button(owner);
        b.setText(title);
        b.setTextSize(16);
        b.setAllCaps(false);
        b.setLetterSpacing(0);
        b.setTextColor(primary?INK:SNOW);
        b.setMinHeight(dp(54));
        b.setMinWidth(0);
        b.setPadding(dp(8),dp(10),dp(8),dp(10));
        b.setBackground(round(primary?LIME:SURFACE,16));
        b.setOnClickListener(click);
        boolean row=parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(row?0:-1,-2,row?1:0);
        p.topMargin=dp(10);
        if(row && parent.getChildCount()>0)p.leftMargin=dp(10);
        parent.addView(b,p);
        return b;
    }
    void clip(View v) {
        v.setBackground(round(SURFACE,20));
        v.setClipToOutline(true);
    }

    private static final class Symbol extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int type;
        Symbol(Activity a,int type,int color) {
            super(a);
            this.type=type;
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.8f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override protected void onDraw(Canvas c) {
            c.scale(getWidth()/28f,getHeight()/28f);
            Path path=new Path();
            if(type==0) {
                c.drawCircle(6,19,2.4f,p);
                c.drawCircle(22,7,2.4f,p);
                path.moveTo(8.5f,19);path.lineTo(19,19);
                path.cubicTo(24,19,24,13,19,13);path.lineTo(9,13);
                path.cubicTo(4,13,4,7,9,7);path.lineTo(19,7);
            } else if(type==1) {
                for(int i=0;i<5;i++){
                    int h=new int[]{3,7,10,5,3}[i];
                    c.drawLine(4+i*5,14-h,4+i*5,14+h,p);
                }
            } else if(type==2) {
                path.moveTo(4,7);path.lineTo(24,7);path.quadTo(27,8,25,17);
                path.quadTo(23,24,16,18);path.quadTo(14,16,12,18);
                path.quadTo(4,24,3,16);path.quadTo(1,8,4,7);
                c.drawLine(8,11,12,11,p);
            } else {
                p.setStrokeWidth(2.6f);
                path.moveTo(2,21); path.lineTo(11,6); path.lineTo(19,21);path.lineTo(10,21);
                path.lineTo(19,9);path.lineTo(26,21);
            }
            c.drawPath(path,p);
        }
    }
}
