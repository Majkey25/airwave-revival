package com.majkeylab.airwavephone;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import com.majkeylab.airwavemap.TrailStyle;
import java.util.ArrayList;

/** Offline map with a separate track overlay. A GPS gap starts a new path. */
final class RouteView extends View {
    private final TrailStyle trails=new TrailStyle();
    private final boolean light;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path route=new Path();
    private final RectF track=new RectF(), visible=new RectF();
    private final float dp=getResources().getDisplayMetrics().density;
    private final ArrayList<RectF> occupied=new ArrayList<>();
    private final ScaleGestureDetector pinch;
    private final GestureDetector drag;
    private Atlas atlas;
    private Trip trip;
    private float scale,cx,cy;
    private int point=-1;

    RouteView(Context context,boolean light) {
        super(context);
        this.light=light;
        setContentDescription("Offline map. Pinch to zoom. Double tap to fit.");
        pinch=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoom(d.getScaleFactor(),d.getFocusX(),d.getFocusY());
                return true;
            }
        });
        drag=new GestureDetector(context,new GestureDetector.SimpleOnGestureListener(){
            @Override public boolean onDown(MotionEvent e){return true;}
            @Override public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
                if(!pinch.isInProgress() && b.getPointerCount()==1 && scale>0){
                    cx+=dx/scale;cy+=dy/scale;limit();
                }
                return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e){fit();return true;}
            @Override public boolean onSingleTapConfirmed(MotionEvent e){
                if(atlas!=null && scale/dp<250){
                    Atlas.Area best=null;
                    double radius=24*dp;
                    for(Atlas.Area a:atlas.areas){
                        double d=Math.hypot(e.getX()-px(a.box.centerX()),e.getY()-py(a.box.centerY()));
                        if(d<radius){best=a;radius=d;}
                    }
                    if(best!=null){focus(best.box);return true;}
                }
                return performClick();
            }
        });
    }
    void atlas(Atlas value){atlas=value;invalidate();}
    void show(Trip t) {
        trip=t;
        point=-1;
        route.rewind();
        for(int i=0;i<t.count;i++) {
            float x=(float)t.longitude[i], y=Atlas.y(t.latitude[i]);
            if(t.startsSegment(i))route.moveTo(x,y);else route.lineTo(x,y);
        }
        route.computeBounds(track,true);
        track.inset(-.0001f,-.0001f);
        fit();
    }
    void cursor(int i){point=i;invalidate();}
    void fit(){focus(trip==null?new RectF(11,Atlas.y(51),19,Atlas.y(46)):track);}
    void focus(RectF box){
        cx=box.centerX();cy=box.centerY();
        scale=.82f*Math.min(getWidth()/box.width(),getHeight()/box.height());
        limit();
    }
    void zoom(float factor){zoom(factor,getWidth()/2f,getHeight()/2f);}
    private void zoom(float factor,float x,float y) {
        if(scale<=0)return;
        float next=Math.max(getWidth()/360f,Math.min(scale*factor,500000*dp));
        cx+=(x-getWidth()/2f)*(1/scale-1/next);
        cy+=(y-getHeight()/2f)*(1/scale-1/next);
        scale=next;
        limit();
    }
    private void limit(){
        cx=Math.max(-180,Math.min(180,cx));cy=Math.max(-180,Math.min(180,cy));
        scale=Math.max(getWidth()/360f,Math.min(scale,500000*dp));
        invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        getParent().requestDisallowInterceptTouchEvent(e.getActionMasked()!=MotionEvent.ACTION_UP
            && e.getActionMasked()!=MotionEvent.ACTION_CANCEL);
        pinch.onTouchEvent(e);drag.onTouchEvent(e);
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){fit();}
    private float px(float x){return (x-cx)*scale+getWidth()/2f;}
    private float py(float y){return (y-cy)*scale+getHeight()/2f;}
    private void stroke(float width,int color) {
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(width);
        pen.setColor(color);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }
    private void marker(Canvas c,int i,float radius,int color,boolean square){
        float x=px((float)trip.longitude[i]),y=py(Atlas.y(trip.latitude[i]));
        pen.setStyle(Paint.Style.FILL);
        for(int pass=0;pass<2;pass++){
            pen.setColor(pass==0?0xff090b0b:color);
            float r=(radius+(pass==0?2:0))*dp;
            if(square)c.drawRect(x-r,y-r,x+r,y+r,pen);else c.drawCircle(x,y,r,pen);
        }
    }
    @Override protected void onDraw(Canvas c) {
        c.drawColor(light?0xffcadbe4:0xff102630);
        if(scale<=0)return;
        float w=getWidth()/(2*scale),h=getHeight()/(2*scale);
        visible.set(cx-w,cy-h,cx+w,cy+h);
        float density=scale/dp;
        c.save();
        c.translate(getWidth()/2f,getHeight()/2f);
        c.scale(scale,scale);
        c.translate(-cx,-cy);
        if(atlas!=null){
            pen.setStyle(Paint.Style.FILL);
            int land=light?0xfff1f5f4:0xff172220;
            pen.setColor(land);
            if(density<250) {
                for(Atlas.Line l:atlas.land)if(RectF.intersects(visible,l.bounds))c.drawPath(l.path,pen);
            } else {
                c.drawColor(land);
                for(Atlas.Area a:atlas.areas)if(RectF.intersects(visible,a.box)){
                    for(Atlas.Line l:atlas.trails(a))if(RectF.intersects(visible,l.bounds)){
                        trails.draw(c,pen,l.path,l.type,light,dp/scale,2.5f);
                    }
                }
            }
        }
        if(trip!=null){
            stroke(6*dp/scale,0xe8081309);c.drawPath(route,pen);
            stroke(3.2f*dp/scale,0xffa4f86d);c.drawPath(route,pen);
        }
        c.restore();
        if(atlas!=null)labels(c,density);
        if(trip!=null) {
            marker(c,0,5,0xffa4f86d,false);
            marker(c,trip.count-1,4,Color.WHITE,true);
            if(point>=0)marker(c,point,7,0xffffc246,false);
        }
        double metres=Math.cos(Math.atan(Math.sinh(Math.toRadians(cy))))*111320/scale;
        double target=metres*72*dp;
        double unit=Math.pow(10,Math.floor(Math.log10(target)));
        float distance=(float)(unit*(target/unit>=5?5:target/unit>=2?2:1));
        float bottom=getHeight()-12*dp;
        stroke(2*dp,light?0xff101615:0xfff4f8f6);
        c.drawLine(13*dp,bottom,13*dp+(float)(distance/metres),bottom,pen);
        pen.setStyle(Paint.Style.FILL);pen.setTextSize(11*dp);
        c.drawText(distance>=1000?(int)(distance/1000)+" km":(int)distance+" m",13*dp,bottom-5*dp,pen);
        c.drawText("N ↑",getWidth()-34*dp,22*dp,pen);
    }
    private void labels(Canvas c,float density){
        occupied.clear();
        for(Atlas.Area a:atlas.areas){
            if(!RectF.intersects(visible,a.box))continue;
            float x=px(a.box.centerX()),y=py(a.box.centerY());
            if(density<250) {
                pen.setStyle(Paint.Style.FILL);pen.setColor(light?0xff18633c:0xffa4f86d);
                c.drawCircle(x,y,(density<15?1.45f:3)*dp,pen);
                if(density>25||a.runs>60)label(c,a.name,x,y,12,false);
            } else if(density<2500)label(c,a.name,x,y,13,false);
            else for(Atlas.Line l:atlas.trails(a)) {
                if(l.name.isEmpty()||!RectF.intersects(visible,l.bounds))continue;
                label(c,l.name,px(l.bounds.centerX()),py(l.bounds.centerY()),11,l.type==TrailStyle.LIFT);
            }
        }
    }

    private void label(Canvas c,String name,float x,float y,int size,boolean lift){
        if(name.isEmpty()||occupied.size()>=26)return;
        pen.setTextSize(size*dp);
        float width=pen.measureText(name);
        x=Math.max(6*dp,Math.min(x-width/2,getWidth()-width-6*dp));
        RectF box=new RectF(x-5*dp,y-19*dp,x+width+5*dp,y+4*dp);
        if(box.right>getWidth()||box.top<0||box.bottom>getHeight()-28*dp)return;
        for(RectF prior:occupied)if(RectF.intersects(box,prior))return;
        occupied.add(box);
        stroke(3*dp,light?Color.WHITE:0xff0a0e0e);
        c.drawText(name,x,y-4*dp,pen);
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(lift?(light?0xff864400:0xffffd15e):(light?Color.BLACK:Color.WHITE));
        c.drawText(name,x,y-4*dp,pen);
    }
}
