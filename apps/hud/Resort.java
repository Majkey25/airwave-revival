package com.majkeylab.airwave;

import android.content.res.AssetManager;
import android.graphics.*;
import android.location.Location;
import android.util.JsonReader;
import android.view.KeyEvent;
import java.io.*;
import java.util.*;
import org.json.*;

final class Resort {
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Path> pistes = new ArrayList<Path>();
    private final List<Integer> colors = new ArrayList<Integer>();
    private final Path lifts = new Path();
    private final RectF area = new RectF();
    private final Matrix transform = new Matrix();
    private final List<float[]> landmarks = new ArrayList<float[]>();
    private final List<String> symbols = new ArrayList<String>();
    private final String name;
    private final boolean skiData;
    private final double west, north, aspect;
    private int zoom;
    private float shiftX, shiftY, lastScale, lastX, lastY, initialScale, initialX, initialY;
    static final int CREDIT_MS = 5000;
    private long started, creditUntil;

    static String title(AssetManager assets, String file) {
        // The map tools put the title first. Read only the header for the picker.
        try (JsonReader reader = new JsonReader(new InputStreamReader(
                assets.open("resorts/" + file), "UTF-8"))) {
            reader.beginObject();
            while (reader.hasNext()) {
                if (reader.nextName().equals("name")) return reader.nextString();
                reader.skipValue();
            }
        } catch (IOException | IllegalStateException ignored) {}
        return "Unavailable";
    }

    Resort(AssetManager assets, String file) throws IOException, JSONException {
        InputStream input = assets.open("resorts/" + file);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[4096];
            int len;
            while ((len = input.read(buf)) != -1) bytes.write(buf, 0, len);
        } finally { input.close(); }
        JSONObject data = new JSONObject(bytes.toString("UTF-8"));
        name = data.getString("name");
        skiData = data.optString("source").contains("OpenSkiData");
        JSONArray ways = data.getJSONArray("lines");
        JSONArray origin = ways.getJSONArray(0).getJSONArray(2).getJSONArray(0);
        west = origin.getDouble(0);
        north = origin.getDouble(1);
        aspect = Math.cos(Math.toRadians(north));
        for (int i = 0; i < ways.length(); i++) {
            JSONArray way = ways.getJSONArray(i);
            JSONArray nodes = way.getJSONArray(2);
            boolean lift = way.getString(0).equals("lift");
            Path path = lift ? lifts : new Path();
            for (int j = 0; j < nodes.length(); j++) {
                JSONArray p = nodes.getJSONArray(j);
                float x = x(p.getDouble(0)), y = y(p.getDouble(1));
                area.union(x,y);
                if (j == 0) path.moveTo(x,y); else path.lineTo(x,y);
            }
            if (!lift) {
                pistes.add(path);
                String grade = way.getString(1);
                colors.add(grade.equals("easy") ? 0 : grade.equals("novice") ? 1 :
                    grade.equals("intermediate") ? 2 : grade.equals("advanced") || grade.equals("expert") ?
                    3 : 4);
            }
        }
        if (area.isEmpty()) throw new JSONException("Empty map bounds");
        JSONArray points = data.getJSONArray("points");
        for (int i = 0; i < points.length(); i++) {
            JSONArray p = points.getJSONArray(i);
            String kind = p.getString(0);
            JSONArray xy = p.getJSONArray(2);
            landmarks.add(new float[]{x(xy.getDouble(0)), y(xy.getDouble(1))});
            symbols.add(kind.equals("station") ? p.getString(1) : kind.equals("peak") ? "▲ " + p.getString(1) : kind.equals("parking") ? "P" :
                kind.equals("toilets") ? "WC" : kind.equals("shelter") ? "S" : "R");
        }
    }

    private float x(double longitude) { return (float)((longitude - west) * aspect * 111320); }
    private float y(double latitude) { return (float)((north - latitude) * 111320); }
    void showCredits() { creditUntil = android.os.SystemClock.uptimeMillis() + CREDIT_MS; }

    private void beginMove(boolean motion) {
        creditUntil = 0;
        started = motion && lastScale > 0 ? android.os.SystemClock.uptimeMillis() : 0;
        initialScale = lastScale;
        initialX = lastX;
        initialY = lastY;
    }

    void zoom(boolean motion) {
        beginMove(motion);
        zoom = (zoom + 1) % 4;
        if (zoom == 0) shiftX = shiftY = 0;
        else { shiftX *= 2; shiftY *= 2; }
    }

    boolean zoomed() { return zoom != 0; }

    void overview(boolean motion) {
        beginMove(motion);
        zoom = 0;
        shiftX = shiftY = 0;
    }

    void pan(int code, boolean motion) {
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT: shiftX -= 130; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: shiftX += 130; break;
            case KeyEvent.KEYCODE_DPAD_UP: shiftY -= 75; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: shiftY += 75; break;
            default: return;
        }
        beginMove(motion);
    }

    private static final int[] NIGHT = {0xff63ed7c, 0xffb7ff99, 0xffff6666, Color.WHITE, 0xffb5b5b5};
    private static final int[] DAY = {0xff007430, 0xff537000, 0xffc91b1b, Color.BLACK, 0xff626262};

    private void viewport(Canvas c, Panel panel) {
        // Project the visible part of the resort into the small north-up locator.
        float sx = 46 / (area.width() * lastScale), sy = 21 / (area.height() * lastScale);
        float x = 181 - (area.left * lastScale + lastX) * sx;
        float y = 5 - (area.top * lastScale + lastY) * sy;
        brush.setColor(panel.muted);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(1.5f);
        c.drawRect(181, 5, 227, 26, brush);
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(panel.accent);
        c.drawRect(Math.max(181, x), Math.max(5, y + 32*sy),
                Math.min(227, x + 428*sx), Math.min(26, y + 240*sy), brush);
    }

    boolean draw(Canvas c, Location pos, Panel panel, String gpsState) {
        float factor = Math.min(405 / area.width(), 188 / area.height()) * (1 << zoom);
        float px = pos == null ? 0 : x(pos.getLongitude());
        float py = pos == null ? 0 : y(pos.getLatitude());
        boolean here = pos != null && area.contains(px,py);
        float cx = zoom > 0 && here ? px : area.centerX();
        float cy = zoom > 0 && here ? py : area.centerY();
        shiftX = Math.max((area.left-cx)*factor,Math.min((area.right-cx)*factor,shiftX));
        shiftY = Math.max((area.top-cy)*factor,Math.min((area.bottom-cy)*factor,shiftY));
        float progress = Panel.ease(started, 215);
        float tx = 214-shiftX-cx*factor, ty = 136-shiftY-cy*factor;
        lastX = initialX + (tx-initialX)*progress;
        lastY = initialY + (ty-initialY)*progress;
        lastScale = initialScale + (factor-initialScale)*progress;
        factor = lastScale;
        transform.setScale(factor,factor);
        transform.postTranslate(lastX,lastY);
        c.save();
        c.clipRect(0,32,428,240);
        c.concat(transform);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeJoin(Paint.Join.ROUND);
        boolean dark = panel.background == Color.BLACK;
        int[] palette = dark ? NIGHT : DAY;
        brush.setStrokeWidth((zoom == 0 ? 2.2f : 3.2f) / factor);
        for (int i = 0; i < pistes.size(); i++) {
            brush.setColor(palette[colors.get(i)]);
            c.drawPath(pistes.get(i),brush);
        }
        brush.setColor(dark ? 0xffffd253 : 0xff9d5900);
        brush.setStrokeWidth(1.7f / factor);
        c.drawPath(lifts,brush);
        brush.setStyle(Paint.Style.FILL);
        brush.setTextSize(15 / factor);
        List<RectF> used = new ArrayList<RectF>();
        for (int i = 0; i < landmarks.size(); i++) {
            String symbol = symbols.get(i);
            if (zoom < 2 && !symbol.startsWith("▲")) continue;
            float[] pt = landmarks.get(i);
            RectF bounds = new RectF(pt[0],pt[1]-16/factor,pt[0]+brush.measureText(symbol)+3/factor,pt[1]+4/factor);
            if (!c.getClipBounds().contains((int)bounds.left,(int)bounds.top,(int)bounds.right,(int)bounds.bottom)) continue;
            boolean collision = false;
            for (RectF other : used) if (RectF.intersects(other,bounds)) { collision = true; break; }
            if (collision) continue;
            used.add(bounds);
            brush.setColor(panel.background);
            c.drawRect(bounds,brush);
            brush.setColor(panel.foreground);
            c.drawText(symbol,pt[0],pt[1],brush);
        }
        if (here) {
            brush.setColor(panel.background);
            c.drawCircle(px,py,8/factor,brush);
            brush.setColor(panel.accent);
            c.drawCircle(px,py,5/factor,brush);
        }
        c.restore();
        if (zoomed()) viewport(c, panel);
        brush.setColor(panel.foreground);
        brush.setTextSize(20);
        int titleWidth = zoomed() ? 164 : 226;
        if (panel.charging) {
            titleWidth -= 24;
            panel.drawBolt(c, titleWidth + 21, 16);
        }
        while (brush.measureText(name)>titleWidth && brush.getTextSize()>12) brush.setTextSize(brush.getTextSize()-1);
        c.save();
        c.clipRect(0,0,titleWidth+10,31);
        c.drawText(name,10,23,brush);
        c.restore();
        brush.setTextSize(18);
        panel.drawNorth(c,249,16,.76f);
        brush.setColor(panel.accent);
        brush.setTextAlign(Paint.Align.RIGHT);
        String status = gpsState.length() <= 9 ? gpsState : "No fix";
        if (pos != null) status = here ? panel.bearing() : "Outside";
        c.drawText(status,366,23,brush);
        brush.setColor(panel.foreground);
        c.drawText((1<<zoom)+"×",416,23,brush);
        brush.setTextAlign(Paint.Align.LEFT);
        if (android.os.SystemClock.uptimeMillis() >= creditUntil) return progress < 1;
        brush.setColor(panel.background);
        c.drawRect(0,214,428,240,brush);
        brush.setTextAlign(Paint.Align.CENTER);
        brush.setColor(panel.muted);
        if (skiData) {
            brush.setTextSize(11);
            c.drawText("OpenSkiMap.org  © OpenStreetMap contributors (ODbL)",214,225,brush);
            c.drawText("Skimap.org   Who's On First   © Mapterhorn",214,237,brush);
        } else {
            brush.setTextSize(14);
            c.drawText("© OpenStreetMap contributors",214,233,brush);
        }
        brush.setTextAlign(Paint.Align.LEFT);
        return progress < 1;
    }
}
