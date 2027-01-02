package dev.blossom.legacy;

import java.util.ArrayDeque;

/** Clicks of the last second, per mouse button. */
public final class Clicks {
    public static final Clicks LEFT = new Clicks(), RIGHT = new Clicks();
    private final ArrayDeque<Long> times = new ArrayDeque<Long>();

    public void add() { times.add(System.currentTimeMillis()); }

    public int perSecond() {
        long limit = System.currentTimeMillis() - 1000;
        while (!times.isEmpty() && times.peek() < limit) times.poll();
        return times.size();
    }
}
