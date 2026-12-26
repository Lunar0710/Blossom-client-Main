package dev.crystal.client.module.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.Lite;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CrystalPaths;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * A frame rate test: a short countdown, then every single frame is timed for the chosen number of
 * seconds, with the numbers live on the screen, and at the end average, 1% low and 0.1% low next to
 * those of the test before. Results are kept in the launcher's folder, so a test in full Blossom can
 * be compared with one in Lite, or one from before a new processor with one after.
 *
 * Time only passes while you play: menus and a window in the background are left out.
 */
public class FpsBench extends HudModule {

    private static final long COUNTDOWN = 3_000_000_000L;
    private static final int KEPT = 20;

    public enum Phase { IDLE, COUNTDOWN, RUNNING, DONE }

    /** One finished test; the frame rates are per second. */
    public record Result(double avg, double low1, double low01, int seconds, String version, boolean lite) {
        public String label() { return (lite ? "Lite" : "Normal") + " " + version; }
    }

    private Phase phase = Phase.IDLE;
    private float seconds = 30f;
    private int length;
    private long passed, lastFrame;
    private long[] frames = new long[0];
    private int count;
    /** Frames drawn in each second of the running test, for the curve. */
    private int[] perSecond = new int[0];
    private Result result, before;
    private boolean capped;

    public FpsBench() {
        super("FPSBench", "Misst deine FPS live und vergleicht sie mit dem Test davor. Startet beim Einschalten", 265, 60);
    }

    @Override
    public void onEnable() {
        // Still switched on from last time while the game starts: nothing to measure yet.
        if (mc != null && mc.level != null) start();
        else phase = Phase.IDLE;
    }

    @Override
    public void onDisable() {
        phase = Phase.IDLE;
        frames = new long[0];
    }

    public void start() {
        // The world test wants to see the result in its first picture.
        length = System.getProperty("crystal.smoke.screenshot") != null ? 2 : Math.round(seconds);
        passed = 0;
        lastFrame = 0;
        count = 0;
        frames = new long[length * 500];
        perSecond = new int[length];
        capped = false;
        phase = Phase.COUNTDOWN;
    }

    /** Called once per drawn frame, by the HUD or by HudReuse. */
    public void frame() {
        if (phase != Phase.COUNTDOWN && phase != Phase.RUNNING) return;
        long now = System.nanoTime();
        boolean playing = mc.screen == null && mc.isWindowActive();
        long took = playing && lastFrame != 0 ? now - lastFrame : 0;
        lastFrame = playing ? now : 0;
        if (took == 0) return;
        passed += took;
        if (phase == Phase.COUNTDOWN) {
            if (passed < COUNTDOWN) return;
            passed = 0;
            phase = Phase.RUNNING;
            capped = mc.options.enableVsync().get() || mc.options.framerateLimit().get() < 260;
            return;
        }
        if (count == frames.length) frames = Arrays.copyOf(frames, count * 2);
        frames[count++] = took;
        perSecond[(int) Math.min(length - 1, passed / 1_000_000_000L)]++;
        if (passed >= length * 1_000_000_000L) finish();
    }

    private void finish() {
        phase = Phase.DONE;
        double[] s = stats(frames, count);
        String version = FabricLoader.getInstance().getModContainer("minecraft")
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
        result = new Result(s[0], s[1], s[2], length, version, Lite.ON);
        frames = new long[0];
        List<Result> all = load();
        before = all.isEmpty() ? null : all.get(all.size() - 1);
        all.add(result);
        save(all);
        CrystalClient.LOGGER.info("[Blossom] FPS bench: {}", summary());
    }

    /** Average, 1% low and 0.1% low (the frame rate of the slowest 1 and 0.1 percent of frames) from frame times in nanoseconds. */
    public static double[] stats(long[] times, int n) {
        if (n == 0) return new double[3];
        long[] sorted = Arrays.copyOf(times, n);
        Arrays.sort(sorted);
        double sum = 0;
        for (long t : sorted) sum += t;
        return new double[]{1e9 * n / sum, 1e9 / sorted[Math.min(n - 1, (int) (n * 0.99))], 1e9 / sorted[Math.min(n - 1, (int) (n * 0.999))]};
    }

    public Phase phase() { return phase; }
    public Result result() { return result; }
    public Result before() { return before; }
    /** V-Sync or a frame limit was on: the numbers show the limit, not the PC. */
    public boolean capped() { return capped; }
    public int length() { return length; }
    public int[] perSecond() { return perSecond; }
    public int countdown() { return (int) Math.ceil((COUNTDOWN - passed) / 1e9); }
    public double elapsed() { return passed / 1e9; }
    public double liveAverage() { return passed == 0 ? 0 : count * 1e9 / passed; }

    /** "+38 %" from one frame rate to another. */
    public static String change(double from, double to) {
        return from <= 0 ? "" : String.format(Locale.GERMANY, "%+d %%", Math.round((to / from - 1) * 100));
    }

    private String summary() {
        if (result == null) return "";
        String text = String.format(Locale.GERMANY, "FPS-Bench (%s, %d s): Schnitt %d, 1%%-Tief %d, 0,1%%-Tief %d",
                result.label(), result.seconds, Math.round(result.avg), Math.round(result.low1), Math.round(result.low01));
        if (before != null) text += String.format(Locale.GERMANY, " | davor %s: %d (%s)", before.label(), Math.round(before.avg), change(before.avg, result.avg));
        return capped ? text + " | FPS-Grenze war an" : text;
    }

    private static Path file() { return CrystalPaths.root().resolve("fps-bench.json"); }

    private static List<Result> load() {
        List<Result> all = new ArrayList<>();
        try {
            if (Files.exists(file())) for (var e : JsonParser.parseString(Files.readString(file())).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                all.add(new Result(o.get("avg").getAsDouble(), o.get("low1").getAsDouble(), o.get("low01").getAsDouble(),
                        o.get("seconds").getAsInt(), o.get("version").getAsString(), o.get("lite").getAsBoolean()));
            }
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] FPS bench results not readable: {}", e.toString());
        }
        return all;
    }

    private static void save(List<Result> all) {
        JsonArray list = new JsonArray();
        for (Result r : all.subList(Math.max(0, all.size() - KEPT), all.size())) {
            JsonObject o = new JsonObject();
            o.addProperty("avg", r.avg);
            o.addProperty("low1", r.low1);
            o.addProperty("low01", r.low01);
            o.addProperty("seconds", r.seconds);
            o.addProperty("version", r.version);
            o.addProperty("lite", r.lite);
            list.add(o);
        }
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), list.toString());
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] FPS bench results not saved: {}", e.toString());
        }
    }

    @Override
    public String getText() { return "FPS-Bench"; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new ButtonSetting("Test", () -> phase == Phase.IDLE ? "Starten" : "Neu starten", () -> { if (isEnabled()) start(); else setEnabled(true); }),
                new SliderSetting("Dauer in Sekunden", () -> seconds, v -> seconds = v, 10f, 120f, 5f, 0),
                new ButtonSetting("Ergebnis", () -> "Kopieren", () -> { if (result != null) mc.keyboardHandler.setClipboard(summary()); }));
    }

    @Override
    protected boolean isLine() { return false; }
}
