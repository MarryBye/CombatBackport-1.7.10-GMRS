package com.marrybye.combatbackport.combat;

/**
 * Turns real time into combat ticks on the server.
 *
 * <p>
 * Clients charge their attack at 20 ticks per second no matter how slow the server runs. Counting plain server ticks on
 * an overloaded server therefore left the server far behind the attack indicator, so a full charge dealt almost no
 * damage. The clock belongs to the server, so a client still cannot speed its timers up with extra packets.
 */
public final class ServerClock {

    private static final long TICK_NANOS = 50_000_000L;

    private static long lastTick;
    private static long debt;
    private static int lagTicks;
    private static volatile boolean restart = true;

    private ServerClock() {}

    /** Forgets the time since the last tick. Used while singleplayer is paused. */
    public static void restart() {
        restart = true;
    }

    /**
     * Called once per server tick.
     *
     * @return combat ticks that passed: 1 at normal speed, more after a slow tick, 0 while the server catches up
     */
    public static int advance() {
        return advance(System.nanoTime());
    }

    static int advance(long now) {
        if (restart) {
            restart = false;
            debt = 0L;
        } else {
            debt += now - lastTick - TICK_NANOS;
        }
        lastTick = now;
        // Whole ticks only, so ordinary jitter around 50 ms never changes the result.
        int extra = (int) Math.max(-1L, Math.min(debt / TICK_NANOS, 1_000_000L));
        debt -= extra * TICK_NANOS;
        lagTicks += extra;
        return 1 + extra;
    }

    /** Combat ticks the server has missed so far. Only the difference between two calls is meaningful. */
    public static int getLagTicks() {
        return lagTicks;
    }
}
