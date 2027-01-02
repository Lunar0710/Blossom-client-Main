package dev.crystal.client.util;

/**
 * Frame times for the steady frame rate bench (SmokeTest, -Dcrystal.smoke.bench=steady).
 * Kept apart from SmokeTest so the per-frame check in CrystalHUD only
 * loads this small class: outside the bench {@link #ON} is a constant false
 * and the JIT drops the call.
 */
public final class BenchClock {

    public static final boolean ON = "steady".equals(System.getProperty("crystal.smoke.bench"));

    /** Also counts in the smoke test, which waits with a picture until its screen has been drawn. */
    public static final boolean COUNT = ON || System.getProperty("crystal.smoke.screenshot") != null;
    public static int drawn;

    private static final long[] frames = ON ? new long[Integer.getInteger("crystal.smoke.bench.seconds", 60) * 8000] : null;
    private static final byte[] kinds = ON ? new byte[frames.length] : null;
    private static byte kind;
    private static int count = 0;
    private static long last = 0;
    private static volatile boolean running = false;

    /** -Dcrystal.smoke.ab=name: that one speed-up (or "all") is off for every other two seconds, so both ways are measured in one run. */
    private static final String AB = ON ? System.getProperty("crystal.smoke.ab") : null;
    private static boolean without;

    private BenchClock() {}

    /** Whether this frame does without the speed-up of this name. */
    public static boolean without(String name) { return AB != null && without && (AB.equals("all") || AB.equals(name)); }

    /** Called at the start of every frame. */
    public static void frame() {
        drawn++;
        if (!ON) return;
        long now = System.nanoTime();
        if (running && last != 0 && count < frames.length) {
            kinds[count] = kind;
            frames[count++] = now - last;
        }
        last = now;
        if (AB != null) {
            without = now / 2_000_000_000L % 2 == 0;
            kind = (byte) (without ? 0 : 1);
        }
    }

    /** What the frame that just began leaves out (DirectScreen): 1 the copy, 2 the way to the window, 3 both. */
    public static void kind(int now) { if (AB == null) kind = (byte) now; }

    /** Four seconds out of eight: most frames stay out of the window. */
    public static boolean dropping() { return ON && System.nanoTime() / 4_000_000_000L % 2 == 0; }

    /** What a frame costs each way: from the same seconds of the same run, without the slowest 5 %. */
    public static String hudCosts() {
        if (AB != null) return "AB " + AB + ": without " + cost(0) + ", with " + cost(1);
        return "as always " + cost(0) + ", straight to the screen " + cost(1) + ", unseen dropped " + cost(2) + ", both " + cost(3);
    }

    private static String cost(int which) {
        long[] times = java.util.stream.IntStream.range(0, count).filter(i -> kinds[i] == which).mapToLong(i -> frames[i]).sorted().toArray();
        double ms = java.util.Arrays.stream(times, 0, times.length * 95 / 100).average().orElse(0) / 1e6;
        return String.format(java.util.Locale.ROOT, "%.3f ms (%d frames)", ms, times.length);
    }

    /** Every other two seconds: straight to the screen (DirectScreen). */
    public static boolean quarter() { return ON && System.nanoTime() / 2_000_000_000L % 2 == 0; }

    private static long startedAt;
    /** Measured so far. */
    public static long seconds() { return running ? (System.nanoTime() - startedAt) / 1_000_000_000L : 0; }

    public static void start() {
        last = 0;
        count = 0;
        startedAt = System.nanoTime();
        running = true;
    }

    /** Stops timing and returns the frame times recorded since {@link #start()}, in nanoseconds. */
    public static long[] stop() {
        running = false;
        return java.util.Arrays.copyOf(frames, count);
    }
}
