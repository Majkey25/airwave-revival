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

    public static void send(OutputStream stream, byte[] bytes) throws IOException {
        validateLength(bytes.length);
        DataOutputStream out = new DataOutputStream(stream);
        out.writeInt(MAGIC);
        out.writeInt(bytes.length);
        out.write(hash(bytes));
        for (int i = 0; i < bytes.length; i += 4096)
            out.write(bytes, i, Math.min(4096, bytes.length-i));
        out.flush();
    }

    public static byte[] receive(InputStream stream) throws IOException {
        DataInputStream in = new DataInputStream(stream);
        if (in.readInt() != MAGIC) throw new IOException("Unsupported transfer");
        int length = in.readInt();
        validateLength(length);
        byte[] expected = new byte[32], bytes = new byte[length];
        in.readFully(expected);
        in.readFully(bytes);
        if (!MessageDigest.isEqual(expected, hash(bytes))) throw new IOException("Transfer mismatch");
        return bytes;
    }
}
