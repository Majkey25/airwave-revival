package com.majkeylab.airwavephone;

import android.content.res.AssetManager;
import android.graphics.*;
import android.util.LruCache;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** World silhouettes and packed ski lines. Decode only nearby areas at trail scale. */
final class Atlas {
    static float y(double lat) {
        double degrees=Math.min(85.05113,Math.max(-85.05113,lat));
        return (float)-Math.toDegrees(Math.log(Math.tan(Math.toRadians(45+degrees/2))));
    }
    static final class Line {
        final Path path=new Path();
        final RectF bounds=new RectF();
        final int type;
        final String name;
        Line(int type,String name) {this.type=type;this.name=name;}
        void point(int i,float x,float y) {
            if(i==0)path.moveTo(x,y); else path.lineTo(x,y);
        }
        void finish() {
            path.computeBounds(bounds,true);
            bounds.inset(-.00001f,-.00001f);
        }
    }

    static String fold(String name) {
        return java.text.Normalizer.normalize(name.toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }
    static final class Area {
        final String name,country,search;
        final RectF box;
        final int runs,lifts;
        final byte[] data;
        Area(DataInputStream in)throws IOException {
            name=string(in);country=string(in);
            search=fold(name+" "+country);
            box=new RectF(in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat());
            box.inset(-.0002f,-.0002f);
            runs=in.readInt();lifts=in.readInt();
            data=new byte[in.readInt()];
            in.readFully(data);
        }
        @Override public String toString(){return country.isEmpty()?name:name+"  ·  "+country;}
    }

    final List<Line> land=new ArrayList<>();
    final List<Area> areas=new ArrayList<>();
    private final LruCache<Area,List<Line>> paths=new LruCache<Area,List<Line>>(16000){
        @Override protected int sizeOf(Area a,List<Line> lines){return lines.size();}
        @Override protected List<Line> create(Area a) {
            List<Line> lines=new ArrayList<>(a.runs+a.lifts);
            ByteBuffer data=ByteBuffer.wrap(a.data);
            while(data.hasRemaining()) {
                int type=data.get()&255;
                byte[] name=new byte[data.getShort()&65535];data.get(name);
                Line l=new Line(type,new String(name,StandardCharsets.UTF_8));
                int count=data.getInt(), x=data.getInt(), y=data.getInt();
                l.point(0,x/100000f,y/100000f);
                for(int j=1;j<count;j++){
                    int dx=data.getShort();
                    if(dx==Short.MIN_VALUE){x=data.getInt();y=data.getInt();}
                    else{x+=dx;y+=data.getShort();}
                    l.point(j,x/100000f,y/100000f);
                }
                l.finish();
                lines.add(l);
            }
            return lines;
        }
    };
    List<Line> trails(Area a){return paths.get(a);}

    private static String string(DataInputStream in)throws IOException {
        byte[] text=new byte[in.readUnsignedShort()];
        in.readFully(text);
        return new String(text,StandardCharsets.UTF_8);
    }

    Atlas(AssetManager assets) throws IOException {
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(assets.open("world.awm")))) {
            if(in.readInt()!=0x41575332)throw new IOException("Unknown map");
            for(int count;(count=in.readInt())>0;){
                Line l=new Line(0,"");
                for(int i=0;i<count;i++)l.point(i,in.readFloat(),in.readFloat());
                l.finish();
                land.add(l);
            }
            int size=in.readInt();
            for(int i=0;i<size;i++)areas.add(new Area(in));
        }
    }
}
