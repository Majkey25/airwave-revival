package com.majkeylab.airwavephone;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class RouteView extends View {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path route = new Path();
    private final float dp = getResources().getDisplayMetrics().density;
    private final RectF bounds = new RectF();
    private final Matrix transform = new Matrix();
    private final float[] ends = new float[4];
    private Trip trip;

    RouteView(Context context) {
        super(context);
        setBackgroundColor(0xff141714);
    }

    void show(Trip t) {
        trip = t;
        route.rewind();
        if (t != null) {
            double cos = Math.cos(Math.toRadians(t.latitude[0]));
            for (int i=0; i<t.count; i++) {
                float x = (float)(Math.IEEEremainder(t.longitude[i]-t.longitude[0],360)*cos*111195);
                float y = (float)((t.latitude[0]-t.latitude[i])*111195);
                if (t.startsSegment(i)) route.moveTo(x,y);
                else route.lineTo(x,y);
                ends[2] = x;
                ends[3] = y;
            }
            route.computeBounds(bounds,true);
            if (bounds.width()<1) bounds.inset(-0.5f,0);
            if (bounds.height()<1) bounds.inset(0,-0.5f);
            setContentDescription("Route from the start circle to the finish square. North is up.");
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float width=getWidth(), height=getHeight(), pad=26*dp;
        pen.setStyle(Paint.Style.STROKE);
        pen.setColor(0xff242924);
        pen.setStrokeWidth(dp);
        for (float x=width/2; x<width; x+=36*dp) {
            c.drawLine(x,0,x,height,pen);
            c.drawLine(width-x,0,width-x,height,pen);
        }
        for (float y=height/2; y<height; y+=36*dp) {
            c.drawLine(0,y,width,y,pen);
            c.drawLine(0,height-y,width,height-y,pen);
        }
        if (trip == null) return;
        transform.setRectToRect(bounds,new RectF(pad,pad,width-pad,height-pad),Matrix.ScaleToFit.CENTER);
        Path display = new Path();
        route.transform(transform,display);
        pen.setColor(Trips.LIME);
        pen.setStrokeWidth(2.5f*dp);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeCap(Paint.Cap.ROUND);
        c.drawPath(display,pen);
        float[] p = ends.clone();
        transform.mapPoints(p);
        pen.setColor(Color.WHITE);
        c.drawCircle(p[0],p[1],6*dp,pen);
        pen.setStyle(Paint.Style.FILL);
        c.drawRect(p[2]-4*dp,p[3]-4*dp,p[2]+4*dp,p[3]+4*dp,pen);
        pen.setTextSize(12*dp);
        c.drawText("N ↑",12*dp,21*dp,pen);
    }
}
