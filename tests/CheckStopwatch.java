package com.majkeylab.airwave;

public final class CheckStopwatch {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        Stopwatch timer = new Stopwatch();
        check(!timer.running() && timer.elapsed(800) == 0);
        timer.toggle(1000);
        timer.reset();
        check(timer.running() && timer.elapsed(1345) == 345);
        timer.toggle(1399);
        check(!timer.running() && timer.elapsed(5000) == 399);
        timer.toggle(5000);
        check(timer.elapsed(5601) == 1000);
        timer.toggle(5601);
        timer.reset();
        check(timer.elapsed(5800) == 0);
        check(Stopwatch.display(0).equals("00:00.0"));
        check(Stopwatch.display(59999).equals("00:59.9"));
        check(Stopwatch.display(60000).equals("01:00.0"));
        check(Stopwatch.display(3599999).equals("59:59.9"));
        check(Stopwatch.display(3600000).equals("1:00:00.0"));
        check(Stopwatch.display(86400100).equals("24:00:00.1"));
        System.out.println("Stopwatch checks passed");
    }
}
