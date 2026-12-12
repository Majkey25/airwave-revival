package com.majkeylab.airwave;

/** All samples come from the same monotonic clock, including time spent asleep. */
final class Stopwatch {
    private long started = -1;
    private long held;

    boolean running() { return started >= 0; }

    long elapsed(long now) { return held + (running() ? now - started : 0); }

    void toggle(long now) {
        if (running()) {
            held = elapsed(now);
            started = -1;
        } else started = now;
    }

    void reset() {
        if (!running()) held = 0;
    }

    private static String two(long n) { return n < 10 ? "0" + n : Long.toString(n); }

    static String display(long ms) {
        long seconds = ms / 1000;
        String minutes = two(seconds / 60 % 60) + ":" + two(seconds % 60);
        return (seconds >= 3600 ? seconds / 3600 + ":" : "") + minutes + "." + ms / 100 % 10;
    }
}
