package com.majkeylab.airwavephone;

import com.majkeylab.airwavewire.TripTransfer;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Arrays;

/** The fixed 20-byte records used by the Snow2 DAY log. */
final class Trip {
    private static final byte[] HEADER = {8, (byte)128, (byte)193, (byte)194, 67, 68, 69, 6, 71};
    final double[] latitude, longitude;
    final long[] time;
    final int[] height, speed;
    int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
    long gain, loss;
    final byte[] raw;
    int count, peak;
    double distanceKm;

    Trip(byte[] data) throws IOException {
        if (data.length < 49 || data.length > TripTransfer.LIMIT || (data.length - HEADER.length) % 20 != 0
                || !Arrays.equals(HEADER, Arrays.copyOf(data, HEADER.length)))
            throw new IOException("Unsupported DAY data");
        raw = data;
        int capacity = data.length / 20;
        latitude = new double[capacity];
        longitude = new double[capacity];
        time = new long[capacity];
        height = new int[capacity];
        speed = new int[capacity];
        try {
            decode(null);
        } catch (DateTimeException e) {
            throw new IOException("Invalid DAY timestamp", e);
        }
        if (count == 0) throw new IOException("No timed samples");
    }

    private static double coordinate(DataInputStream in, int limit) throws IOException {
        int degrees = in.readUnsignedByte(), signed = in.readUnsignedByte();
        int minutes = signed & 127, hundredths = in.readUnsignedByte(), fraction = in.readUnsignedByte();
        double v = degrees + (minutes + hundredths / 100.0 + fraction / 10000.0) / 60;
        if (minutes >= 60 || hundredths >= 100 || fraction >= 100 || v > limit)
            throw new IOException("Invalid coordinate");
        return signed >= 128 ? -v : v;
    }

    private double stepKm(int i) {
        double a = Math.toRadians(latitude[i-1]), b = Math.toRadians(latitude[i]);
        double dy = Math.sin((b-a)/2), dx = Math.sin(Math.toRadians(longitude[i]-longitude[i-1])/2);
        double h = dy*dy + Math.cos(a)*Math.cos(b)*dx*dx;
        return 12742.0 * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    boolean startsSegment(int i) { return i == 0 || time[i] - time[i-1] > 2; }

    private static String decimal(double v) {
        return BigDecimal.valueOf(v).setScale(8, RoundingMode.HALF_EVEN).toPlainString();
    }

    private void decode(Writer writer) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw, HEADER.length, raw.length-HEADER.length));
        LocalDate day = null;
        LocalDateTime last = null;
        int i = 0;
        while (in.available() > 0) {
            int hour = in.readUnsignedByte(), minute = in.readUnsignedByte(), second = in.readUnsignedByte();
            if ((hour & 128) != 0) {
                day = LocalDate.of(2000 + (hour & 127), minute, second);
                in.skipBytes(17);
                continue;
            }
            if (day == null) throw new IOException("Missing UTC date");
            LocalDateTime when = day.atTime(hour, minute, second);
            if (last != null && when.isBefore(last)) {
                if (last.getHour() != 23 || hour != 0 || !day.equals(last.toLocalDate()))
                    throw new IOException("Clock moved backwards");
                day = day.plusDays(1);
                when = when.plusDays(1);
            }
            last = when;
            double lat = coordinate(in, 90), lon = coordinate(in, 180);
            int speed = in.readUnsignedShort(), elevation = in.readShort(), pressure = in.readUnsignedShort();
            int temp = in.readUnsignedByte(), quality = in.readUnsignedShort();
            if (writer == null) {
                latitude[i] = lat;
                longitude[i] = lon;
                time[i] = when.toEpochSecond(ZoneOffset.UTC);
                height[i] = elevation;
                this.speed[i] = speed;
                if (elevation != -10000) {
                    high = Math.max(high, elevation);
                    low = Math.min(low, elevation);
                    if (!startsSegment(i) && height[i-1] != -10000) {
                        int delta = elevation - height[i-1];
                        gain += Math.max(0, delta);
                        loss += Math.max(0, -delta);
                    }
                }
                peak = Math.max(peak, speed);
                if (!startsSegment(i)) distanceKm += stepKm(i);
                count++;
            } else {
                if (i != 0 && startsSegment(i)) writer.write("</trkseg><trkseg>");
                writer.write("<trkpt lat=\"" + decimal(lat) + "\" lon=\"" + decimal(lon) + "\">");
                if (elevation != -10000) writer.write("<ele>" + elevation + "</ele>");
                writer.write("<time>" + Instant.ofEpochSecond(time[i]) + "</time>");
                if ((quality >> 10) != 0) writer.write("<sat>" + (quality >> 10) + "</sat>");
                writer.write("<extensions><aw:speedKmh>" + BigDecimal.valueOf(speed,1)
                    + "</aw:speedKmh><aw:accuracyM>" + (quality & 1023) + "</aw:accuracyM>");
                if (pressure != 0) writer.write("<aw:pressureHpa>" + BigDecimal.valueOf(pressure*2,2) + "</aw:pressureHpa>");
                if (temp != 0) writer.write("<aw:temperatureC>" + (temp-40) + "</aw:temperatureC>");
                writer.write("</extensions></trkpt>");
            }
            i++;
        }
    }

    void export(OutputStream destination) throws IOException {
        Writer out = new BufferedWriter(new OutputStreamWriter(destination, StandardCharsets.UTF_8));
        out.write("<?xml version='1.0' encoding='utf-8'?>\n<gpx xmlns=\"http://www.topografix.com/GPX/1/1\" "
            + "xmlns:aw=\"urn:airwave-revival:snow2:1\" version=\"1.1\" creator=\"Airwave Revival\">"
            + "<trk><name>Snow2</name><trkseg>");
        decode(out);
        out.write("</trkseg></trk></gpx>");
        out.flush();
    }
}
