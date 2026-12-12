package com.majkeylab.airwavewire;

import java.io.*;
import java.security.*;
import java.util.UUID;

/** One authenticated Bluetooth connection carries one user-selected DAY file. */
public final class TripTransfer {
    public static final UUID TRIPS = UUID.fromString("4196f732-7180-4b77-8a8c-2cb2b9516ce3");
    public static final UUID MUSIC = UUID.fromString("6a7c3607-2e6e-4e51-95bd-07bc87914923");
    public static final int LIMIT = 2 * 1024 * 1024;
    private static final int MAGIC = 0x41575201;
    public static final int SAVED = 0x06;
    public static final int THEME_REQUEST = 'T';
    public static final int THEME_BASE = 0x30;
    public static final int IDLE_MS = 120000;
    private static final int CHUNK = 4096;

    public interface Progress {
        void moved(int percent);
    }

    private TripTransfer() {}

    public static byte[] hash(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static void validateLength(int length) throws IOException {
        if (length < 49 || length > LIMIT || (length - 9) % 20 != 0)
            throw new IOException("Incomplete or oversized DAY file");
    }

    public static void send(OutputStream stream, byte[] bytes, Progress progress) throws IOException {
        validateLength(bytes.length);
        DataOutputStream out = new DataOutputStream(stream);
        out.writeInt(MAGIC);
        out.writeInt(bytes.length);
        out.write(hash(bytes));
        for (int i = 0; i < bytes.length; i += CHUNK) {
            progress.moved(i * 100 / bytes.length);
            out.write(bytes, i, Math.min(CHUNK, bytes.length-i));
        }
        out.flush();
        progress.moved(100);
    }

    public static byte[] receive(InputStream stream, Progress progress) throws IOException {
        DataInputStream in = new DataInputStream(stream);
        if (in.readInt() != MAGIC) throw new IOException("Unsupported transfer");
        int length = in.readInt();
        validateLength(length);
        byte[] expected = new byte[32], bytes = new byte[length];
        in.readFully(expected);
        for (int i = 0; i < length; i += CHUNK) {
            progress.moved(i * 100 / length);
            in.readFully(bytes, i, Math.min(CHUNK, length-i));
        }
        if (!MessageDigest.isEqual(expected, hash(bytes))) throw new IOException("Transfer mismatch");
        progress.moved(100);
        return bytes;
    }
}
