package com.majkeylab.airwave;

import android.graphics.*;
import android.location.Location;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;

/** Fixed 428 by 240 optical layout. All animations end without a repeating frame callback. */
final class Panel {
    static final String[] THEMES = {"Black + green", "Black + red", "Black + white", "White + black"};
    static final String[] COMPASS = {"Needle", "Ribbon", "Bearing"};
    int background, accent, foreground, muted;
    private int track;
    static final String[] STYLES = {"Combined", "Digits", "Dial"};
    static final String[] ROWS = {"Map", "Speedometer", "Compass", "Theme", "Motion", "Return to Recon"};
    private static final String[] CARDINALS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final Typeface DISPLAY = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private final TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF(80, 41, 348, 309);
    private final RectF battery = new RectF(378, 12, 409, 29);
    private final Path needle = new Path();
    private final Path north = new Path();
    private float fromSpeed;
    private int heading = -1;
    private float fromAngle;
    private long turnAt;
    private int fromRow;
    private long velocityAt, selectionAt;

    Panel() {
        north.moveTo(0,-15);
        north.lineTo(6,3);
        north.lineTo(0,0);
        north.lineTo(-6,3);
        north.close();
        needle.moveTo(0, -116);
        needle.lineTo(5, 0);
        needle.lineTo(-5, 0);
        needle.close();
    }

    void setTheme(int theme) {
        boolean light = theme == 3;
        background = light ? Color.WHITE : Color.BLACK;
        foreground = light ? Color.BLACK : Color.WHITE;
        muted = light ? 0xff373737 : 0xffd0d0d0;
        track = light ? 0xffc4c4c4 : 0xff404040;
        accent = theme == 0 ? 0xff84ff49 : theme == 1 ? 0xffff5555 : foreground;
    }

    private float angle() {
        return fromAngle + ((heading - fromAngle + 540) % 360 - 180) * ease(turnAt, 180);
    }

    boolean headingChanged(int degrees, boolean motion) {
        if (heading == degrees) return false;
        int delta = Math.abs((degrees - heading + 540) % 360 - 180);
        if (degrees >= 0 && heading >= 0 && delta < 3) return false;
        if (degrees >= 0 && heading >= 0 && motion && delta >= 5) {
            fromAngle = (angle() + 360) % 360;
            turnAt = SystemClock.uptimeMillis();
        } else {
            fromAngle = degrees;
            turnAt = 0;
        }
        heading = degrees;
        return true;
    }

    static float ease(long start, int duration) {
        if (start == 0) return 1;
        float t = Math.max(0, 1 - (float)(SystemClock.uptimeMillis() - start) / duration);
        return 1 - t * t * t;
    }

    private static boolean measured(Location point) {
        return point != null && point.hasSpeed() && point.getSpeed() >= 0 &&
                !Float.isInfinite(point.getSpeed());
    }

    void speedChanged(Location old, Location next, boolean motion) {
        velocityAt = 0;
        if (motion && measured(old) && measured(next) && old.getSpeed() != next.getSpeed()) {
            fromSpeed = old.getSpeed() * 3.6f;
            velocityAt = SystemClock.uptimeMillis();
        }
    }

    void moveSelection(int previous, int next, boolean motion) {
        fromRow = previous;
        selectionAt = motion && Math.abs(next - previous) == 1 ? SystemClock.uptimeMillis() : 0;
    }

    private void text(Canvas c, String s, float x, float y, int size, int color, Paint.Align align) {
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(color);
        ink.setTypeface(size >= 23 ? DISPLAY : Typeface.DEFAULT);
        ink.setTextSize(size);
        ink.setTextAlign(align);
        c.drawText(s, x, y, ink);
    }

    private void center(Canvas c, String s, float y, int size, int color) {
        text(c, s, 214, y, size, color, Paint.Align.CENTER);
    }

    private void stroke(int color, float width) {
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setColor(color);
        ink.setStrokeWidth(width);
    }

    private void header(Canvas c, String time, int level, String status, boolean fix) {
        text(c, time, 14, 29, 24, foreground, Paint.Align.LEFT);
        center(c, status, 27, 19, fix ? accent : muted);
        int color = level >= 0 && level <= 15 ? accent : foreground;
        text(c, level < 0 ? "?" : level + "%", 370, 28, 20, color, Paint.Align.RIGHT);
        stroke(color, 2);
        c.drawRoundRect(battery, 3, 3, ink);
        c.drawLine(413, 18, 413, 23, ink);
        ink.setStyle(Paint.Style.FILL);
        if (level > 0) c.drawRect(381, 15, 381 + level * .25f, 26, ink);
    }

    void drawNorth(Canvas c, float x, float y, float scale) {
        if (heading < 0) return;
        c.save();
        c.translate(x, y);
        c.scale(scale, scale);
        stroke(muted, 1.5f);
        c.drawCircle(0, 0, 18, ink);
        c.rotate(-angle());
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(accent);
        c.drawPath(north,ink);
        c.rotate(180);
        ink.setColor(track);
        c.drawPath(north,ink);
        c.restore();
    }

    String bearing() { return Compass.label(heading); }

    private void ribbon(Canvas c) {
        float current = angle();
        int middle = Math.round(current / 15);
        c.save();
        c.clipRect(102,195,326,240);
        for (int i = middle - 5; i <= middle + 5; i++) {
            float x = 214 + (i*15 - current)*1.8f;
            if (i % 3 == 0) {
                if (x < 119 || x > 309) continue;
                text(c, CARDINALS[(i / 3 + 16) % 8], x, 228, 18, foreground, Paint.Align.CENTER);
            } else {
                stroke(muted, 2);
                c.drawLine(x,218,x,225,ink);
            }
        }
        stroke(accent, 3);
        c.drawLine(209,201,214,206,ink);
        c.drawLine(214,206,219,201,ink);
        c.restore();
    }

    private void footer(Canvas c, int mode) {
        stroke(muted, 2);
        for (int i = 0; i < 4; i++) {
            float x = 16 + 9*i, y = 210 - (i%2)*4;
            c.drawLine(x, y, x, y+19, ink);
            if (i < 3) {
                float next = 206 + (i%2)*4;
                c.drawLine(x,y,x+9,next,ink);
                c.drawLine(x,y+19,x+9,next+19,ink);
            }
        }
        if (mode == 0 && heading >= 0) {
            drawNorth(c, 159, 217, 1);
            text(c, bearing(), 188, 226, 24, foreground, Paint.Align.LEFT);
        } else if (mode == 1 && heading >= 0) ribbon(c);
        else center(c, bearing(), 227, 26, accent);
        stroke(muted, 2.5f);
        for (int i = 0; i < 3; i++) c.drawLine(387,210+i*8,411,210+i*8,ink);
    }

    private void dial(Canvas c, float speed, boolean analog, float reveal) {
        stroke(track, 7);
        c.drawArc(arc, 180, 180 * reveal, false, ink);
        float sweep = Math.min(180, speed * 1.5f);
        if (sweep > 0) {
            stroke(accent, 7);
            c.drawArc(arc, 180, sweep, false, ink);
        }
        for (int i = 0; i <= 24 * reveal; i++) {
            double theta = Math.PI * i / 24;
            float dx = -(float)Math.cos(theta), dy = -(float)Math.sin(theta);
            boolean major = i % 4 == 0;
            float r = major ? 111 : 119;
            stroke(major ? accent : muted, major ? 3 : 1.5f);
            c.drawLine(214+dx*r, 175+dy*r, 214+dx*124, 175+dy*124, ink);
            if (analog && major) {
                text(c, Integer.toString(i*5), 214+dx*95, 181+dy*95, 17, foreground, Paint.Align.CENTER);
            }
        }
        if (analog && speed >= 0) {
            c.save();
            c.translate(214, 175);
            c.rotate(sweep - 90);
            ink.setStyle(Paint.Style.FILL);
            ink.setColor(accent);
            c.drawPath(needle, ink);
            c.drawCircle(0, 0, 8, ink);
            ink.setColor(background);
            c.drawCircle(0, 0, 3, ink);
            c.restore();
        }
    }

    boolean live(Canvas c, String time, int level, Location position, String gpsState,
                 int compassStyle, int style, float reveal) {
        String status = position == null ? gpsState : "GPS";
        if (position != null && position.hasAltitude()) status += "   " + Math.round(position.getAltitude()) + " m";
        float speed = measured(position) ? position.getSpeed() * 3.6f : -1;
        float progress = ease(velocityAt, 240);
        float needleSpeed = speed < 0 ? -1 : fromSpeed + (speed - fromSpeed) * progress;
        boolean analog = style == 2 && speed <= 120;
        if (analog && speed >= 0) status += "   km/h";
        header(c, time, level, status, position != null);
        if (style != 1) dial(c, needleSpeed, analog, reveal);
        if (analog) {
            if (speed < 0) center(c, "km/h", 145, 24, muted);
        } else {
            int size = style == 1 ? 142 : 91;
            if (speed >= 0) center(c, Integer.toString(Math.round(speed)), 153, size, foreground);
            else {
                float width = style == 1 ? 54 : 37;
                stroke(foreground, style == 1 ? 15 : 11);
                c.drawLine(199-width, 115, 199, 115, ink);
                c.drawLine(229, 115, 229+width, 115, ink);
            }
            center(c, "km/h", 184, 23, muted);
        }
        footer(c, compassStyle);
        return (style != 1 && speed >= 0 && progress < 1) || ease(turnAt, 180) < 1;
    }

    void picker(Canvas c, String[] names, int cursor, int current) {
        text(c, "Maps", 16, 25, 24, foreground, Paint.Align.LEFT);
        int first = Math.max(0, Math.min(cursor - 2, names.length - 5));
        for (int i = first; i < Math.min(first + 5, names.length); i++) {
            int top = 33 + (i - first) * 33;
            boolean selected = i == cursor;
            ink.setStyle(Paint.Style.FILL);
            if (selected) {
                ink.setColor(accent);
                c.drawRect(8, top, 420, top + 31, ink);
            }
            if (i == current) {
                ink.setColor(selected ? background : accent);
                c.drawCircle(26, top + 16, 5, ink);
            }
            text(c, shortTitle(names[i], 23, 360), 44, top + 23, 23,
                    selected ? background : foreground, Paint.Align.LEFT);
        }
        center(c, "OpenSkiMap.org  © OpenStreetMap contributors (ODbL)", 209, 12, muted);
        center(c, "Skimap.org   Who's On First   © Mapterhorn", 222, 12, muted);
        center(c, "openstreetmap.org/copyright", 236, 12, muted);
    }

    private String shortTitle(String name, int size, int width) {
        ink.setTextSize(size);
        ink.setTypeface(DISPLAY);
        return TextUtils.ellipsize(name, ink, width, TextUtils.TruncateAt.END).toString();
    }

    boolean menu(Canvas c, int choice, int style, int compass, int theme, boolean motion, String resort) {
        text(c, "Display", 16, 27, 24, foreground, Paint.Align.LEFT);
        float progress = motion ? ease(selectionAt, 135) : 1;
        float top = 36 + (fromRow + (choice - fromRow) * progress) * 33;
        ink.setColor(accent);
        c.drawRect(8, top, 420, top + 31, ink);
        for (int i = 0; i < ROWS.length; i++) {
            int y = 59 + i * 33;
            boolean selected = y - 8 >= top && y - 8 < top + 31;
            text(c, ROWS[i], 20, y, 23, selected ? background : foreground, Paint.Align.LEFT);
            String value = i == 0 ? shortTitle(resort, 23, 310) : i == 1 ? STYLES[style] : i == 2 ? COMPASS[compass] :
                    i == 3 ? THEMES[theme] : i == 4 ? (motion ? "On" : "Off") : "";
            text(c, value, 405, y, 23, selected ? background : accent, Paint.Align.RIGHT);
        }
        return progress < 1;
    }

    void unavailable(Canvas c) {
        center(c, "Map unavailable", 112, 30, foreground);
        center(c, "Left to return to speed", 152, 21, muted);
    }
}
