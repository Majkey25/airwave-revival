package com.majkeylab.airwavephone;

import android.graphics.*;
import android.view.*;
import android.widget.TextView;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Profile extends View {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RouteView map;
    private final Layout layout;
    private final TextView label;
    private final float dp=getResources().getDisplayMetrics().density;
    private final DateTimeFormatter clock=DateTimeFormatter.ofPattern("HH:mm:ss", Locale.UK);
    private Trip trip;
    private int point;
    private boolean speed;

    Profile(Layout layout,RouteView map,TextView label) {
        super(layout.owner);
        this.layout=layout;
        this.map=map;this.label=label;
        setContentDescription("Drag along the chart to inspect the route");
    }
    void show(Trip trip){
        this.trip=trip;
        speed=trip.low>trip.high;
        rebuild();
        select(0);
    }
    void toggle(){if(trip!=null&&trip.low<=trip.high){speed=!speed;rebuild();select(point);}}
    boolean speed(){return speed;}
    private float x(int i){
        return 8*dp+(getWidth()-16*dp)*(trip.time[i]-trip.time[0])/
            Math.max(1,trip.time[trip.count-1]-trip.time[0]);
    }
    private float y(int i){
        float f=speed?trip.speed[i]/(float)Math.max(1,trip.peak):
            (trip.height[i]-trip.low)/(float)Math.max(1,trip.high-trip.low);
        return getHeight()-10*dp-f*(getHeight()-20*dp);
    }
    private void rebuild(){
        path.rewind();
        if(trip==null)return;
        boolean gap=true;
        for(int i=0;i<trip.count;i++){
            if(!speed&&trip.height[i]==-10000){gap=true;continue;}
            if(gap||trip.startsSegment(i))path.moveTo(x(i),y(i));else path.lineTo(x(i),y(i));
            gap=false;
        }
        invalidate();
    }
    private void select(int i){
        point=i;
        map.cursor(i);
        label.setText(String.format(Locale.UK,"%s    ·    %s    ·    %.1f km/h",
            clock.format(Instant.ofEpochSecond(trip.time[i]).atZone(ZoneId.systemDefault())),
            trip.height[i]==-10000?"—":trip.height[i]+" m",trip.speed[i]/10.0));
        invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){rebuild();}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(trip==null)return false;
        int a=e.getActionMasked();
        getParent().requestDisallowInterceptTouchEvent(a!=MotionEvent.ACTION_UP&&a!=MotionEvent.ACTION_CANCEL);
        int start=0,end=trip.count-1;
        while(start<end){
            int m=(start+end)/2;
            if(x(m)<e.getX())start=m+1; else end=m;
        }
        if(start>0&&e.getX()-x(start-1)<x(start)-e.getX())start--;
        select(start);
        if(a==MotionEvent.ACTION_UP)performClick();
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override protected void onDraw(Canvas c) {
        if(trip==null)return;
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(dp);ink.setColor(layout.EDGE);
        for(int i=1;i<=3;i++)c.drawLine(0,i*getHeight()/4f,getWidth(),i*getHeight()/4f,ink);
        ink.setColor(layout.LIME);ink.setStrokeWidth(1.7f*dp);c.drawPath(path,ink);
        ink.setColor(0xffffc246);ink.setStrokeWidth(dp);
        c.drawLine(x(point),0,x(point),getHeight(),ink);
        ink.setStyle(Paint.Style.FILL);
        if(speed||trip.height[point]!=-10000)c.drawCircle(x(point),y(point),4*dp,ink);
    }
}
