package com.majkeylab.airwavephone;

import com.majkeylab.airwavewire.TripTransfer;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import java.util.HexFormat;

public final class CheckTransfer {
    private static void mustReject(byte[] bytes, boolean frame) throws Exception {
        try {
            if (frame) TripTransfer.receive(new ByteArrayInputStream(bytes), percent -> {
                if (percent == 100) throw new AssertionError("Corrupt transfer marked complete");
            });
            else new Trip(bytes);
            throw new AssertionError("Invalid input accepted");
        } catch (IOException expected) {}
    }

    private static Trip roundTrip(byte[] data) throws Exception {
        ByteArrayOutputStream frame = new ByteArrayOutputStream();
        java.util.List<Integer> sent = new java.util.ArrayList<>(), read = new java.util.ArrayList<>();
        TripTransfer.send(frame, data, sent::add);
        byte[] wire = frame.toByteArray();
        byte[] received = TripTransfer.receive(new ByteArrayInputStream(wire), read::add);
        if (!sent.equals(read) || read.get(0) != 0 || read.get(read.size()-1) != 100)
            throw new AssertionError("Missing or inconsistent transfer progress");
        if (data.length > 4096 && read.size() < 3) throw new AssertionError("No intermediate progress");
        if (!Arrays.equals(received,data)) throw new AssertionError();
        mustReject(Arrays.copyOf(wire,wire.length-1),true);
        wire[wire.length-1] ^= 1;
        mustReject(wire,true);
        wire[4] = 127;
        mustReject(wire,true);
        return new Trip(received);
    }

    public static void main(String[] args) throws Exception {
        String head = "0880c1c24344450647" + "9a0c0b" + "00".repeat(17);
        String p = "329e00000f8f00000168fffbbb80232005";
        HexFormat hex = HexFormat.of();
        Trip t = roundTrip(hex.parseHex(head + "173b3b" + p + "000000" + p + "000003" + p));
        String hill = "329e00000f8f00000168000abb80232005";
        StringBuilder day = new StringBuilder(head);
        for (int second=0; second<600; second++)
            day.append(String.format("10%02x%02x",second/60,second%60)).append(p);
        if (roundTrip(hex.parseHex(day.toString())).count != 600) throw new AssertionError();
        String missing = "329e00000f8f00000168d8f0bb80232005";
        Trip heights = roundTrip(hex.parseHex(head + "100000" + p + "100001" + hill + "100002" + p
            + "100003" + missing + "100004" + hill + "100010" + p));
        if (heights.high != 10 || heights.low != -5 || heights.gain != 15 || heights.loss != 15
                || heights.speed[2] != 360 || heights.height[3] != -10000) throw new AssertionError();
        if (t.count != 3 || t.peak != 360 || t.latitude[0] != -50.5 || t.longitude[0] != -15.25
                || t.startsSegment(1) || !t.startsSegment(2) || t.distanceKm != 0) throw new AssertionError();
        ByteArrayOutputStream gpx = new ByteArrayOutputStream();
        t.export(gpx);
        String xml = gpx.toString("UTF-8");
        for (String part : new String[]{"<ele>-5</ele>", "2026-12-12T00:00:00Z", "</trkseg><trkseg>",
                ">960.00<", ">36.0<", "<sat>8</sat>", ">-5</aw:temperatureC>", ">5</aw:accuracyM>"})
            if (!xml.contains(part)) throw new AssertionError(part);
        for (String bad : new String[]{head, head + "180000" + p, head + "100000" + p + "0f0000" + p,
                head + "100000ff" + p.substring(2), head + "100000" + p + "00", head + head.substring(18)})
            mustReject(hex.parseHex(bad), false);
        System.out.println("Transfer and DAY checks passed");
        for (int i=0; i<args.length; i+=2) {
            Trip real = roundTrip(Files.readAllBytes(Path.of(args[i])));
            try (OutputStream out = Files.newOutputStream(Path.of(args[i+1]),StandardOpenOption.CREATE_NEW)) {
                real.export(out);
            }
            System.out.println(real.count + " observations exported");
        }
    }
}
