package com.majkeylab.airwavemap;

import android.graphics.*;

/** Shared piste grades use the phone atlas wire values. Widths are screen pixels or dp. */
public final class TrailStyle {
    public static final int LIFT=6, EASY=7, INTERMEDIATE=8, DIFFICULT=9, OTHER=10;
    private DashPathEffect liftDashes;
    private float dashUnit;

    public static int grade(String grade) {
        if ("easy".equals(grade) || "novice".equals(grade)) return EASY;
        if ("intermediate".equals(grade)) return INTERMEDIATE;
        if ("advanced".equals(grade) || "expert".equals(grade)) return DIFFICULT;
        return OTHER;
    }

    private static int color(int kind, boolean light) {
        switch (kind) {
            case LIFT: return light ? 0xff965000 : 0xffffcc42;
            case EASY: return light ? 0xff0055c8 : 0xff419fff;
            case INTERMEDIATE: return light ? 0xffc91329 : 0xffff5053;
            case DIFFICULT: return Color.BLACK;
            default: return light ? 0xff596363 : 0xffa4afaf;
        }
    }

    public void draw(Canvas c, Paint pen, Path path, int kind, boolean light, float unit, float width) {
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeCap(kind == LIFT ? Paint.Cap.BUTT : Paint.Cap.ROUND);
        if (kind == LIFT) {
            if (dashUnit != unit) {
                dashUnit=unit;
                liftDashes=new DashPathEffect(new float[]{5*unit,3*unit},0);
            }
            pen.setPathEffect(liftDashes);
            width=1.8f;
        }
        if (kind == DIFFICULT || kind == LIFT) {
            pen.setStrokeWidth((width + (kind == LIFT ? 1.3f : 2f))*unit);
            pen.setColor(kind == LIFT && !light ? 0xff171408 : Color.WHITE);
            c.drawPath(path,pen);
        }
        pen.setStrokeWidth(width*unit);
        pen.setColor(color(kind,light));
        c.drawPath(path,pen);
        if (kind == LIFT) pen.setPathEffect(null);
    }
}
