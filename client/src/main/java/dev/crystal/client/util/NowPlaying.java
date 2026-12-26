package dev.crystal.client.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.TextureCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What is playing on this PC right now, in whichever player, and the song's
 * lyrics with their times, for the media player and Lyrics HUD elements.
 *
 * The launcher reads the player (MediaReader.ts) and writes what is on to
 * nowplaying/state.txt in the Blossom folder; the mod only reads that file and
 * leaves its wishes in nowplaying/ask.txt. It starts no programs itself. Lyrics
 * come from LRCLIB, a free database of time-synced lyrics.
 *
 * Everything runs on one background thread that starts when a HUD element asks
 * and stops by itself a few seconds after nothing asks any more.
 */
public final class NowPlaying {

    private NowPlaying() {}

    /** A song as last reported. {@link #position()} runs the clock on while it plays. */
    public record Track(String title, String artist, boolean playing, long positionMs, long durationMs, long sampledAt, String source) {
        public long position() {
            long p = playing ? positionMs + (System.currentTimeMillis() - sampledAt) : positionMs;
            return durationMs > 0 ? Math.max(0, Math.min(durationMs, p)) : Math.max(0, p);
        }
        String key() { return title + "\u0000" + artist; }
    }

    /** One line of synced lyrics. */
    public record Line(long timeMs, String text) {}

    private static volatile Track current;
    private static volatile long lastReport;
    private static volatile long lastAsked;
    private static Thread worker;

    private static volatile String lyricsFor = null;
    private static volatile List<Line> lyrics = List.of();
    private static volatile boolean lyricsLoading = false;

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    /** The song playing now, or null when nothing is. */
    public static Track current() {
        lastAsked = System.currentTimeMillis();
        ensureRunning();
        Track t = current;
        return t != null && System.currentTimeMillis() - lastReport < 8000 ? t : null;
    }

    /** Lyrics of the current song, empty while loading or when none were found. */
    public static List<Line> lyrics() {
        Track t = current();
        if (t == null) return List.of();
        if (!t.key().equals(lyricsFor)) loadLyrics(t);
        return lyrics;
    }

    public static boolean lyricsLoading() { return lyricsLoading; }

    // ------------------------------------------------------------ reading the player

    private static synchronized void ensureRunning() {
        if (worker != null && worker.isAlive()) return;
        worker = new Thread(NowPlaying::run, "Blossom NowPlaying");
        worker.setDaemon(true);
        worker.start();
    }

    // Half a minute before stopping: a menu or F1 hiding the HUD for a moment
    // shouldn't start everything again each time.
    private static boolean idle() {
        return System.currentTimeMillis() - lastAsked > 30000;
    }

    // ------------------------------------------------------------ the cover

    private static final Identifier COVER_ID = Identifier.fromNamespaceAndPath("crystal", "nowplaying_cover");
    /** Changes with the picture nowplaying/cover.png; empty when there is none. */
    private static volatile String coverName = "";
    private static String coverUploaded = "";
    private static boolean coverReady;

    /** The cover of what is playing, or null. On the render thread. */
    public static Identifier cover() {
        String name = coverName;
        if (name.isEmpty()) return null;
        if (!name.equals(coverUploaded)) {
            coverUploaded = name; // a picture that cannot be read is not tried again every frame
            coverReady = false;
            try {
                NativeImage image = NativeImage.read(Files.readAllBytes(FOLDER.resolve("cover.png")));
                // Replaces (and frees) the last one.
                Minecraft.getInstance().getTextureManager().register(COVER_ID, TextureCompat.create(COVER_ID::toString, image));
                coverReady = true;
            } catch (Exception e) {
                CrystalClient.LOGGER.debug("[Blossom] Cover not read: {}", e.toString());
            }
        }
        return coverReady ? COVER_ID : null;
    }

    /** "Spotify" for "Spotify.exe" or "SpotifyAB.SpotifyMusic_zpdnekdrzrea0!Spotify"; empty for one it cannot name. */
    static String sourceName(String app) {
        String a = app.toLowerCase(Locale.ROOT);
        String[][] known = {{"spotify", "Spotify"}, {"soundcloud", "SoundCloud"}, {"youtube", "YouTube"}, {"tidal", "TIDAL"}, {"deezer", "Deezer"},
                {"applemusic", "Apple Music"}, {"itunes", "iTunes"}, {"liner", "Liner"}, {"vlc", "VLC"}, {"zunemusic", "Media Player"}, {"foobar", "foobar2000"},
                {"opera", "Opera"}, {"msedge", "Edge"}, {"microsoftedge", "Edge"}, {"brave", "Brave"}, {"vivaldi", "Vivaldi"}, {"zen", "Zen"},
                {"firefox", "Firefox"}, {"308046b0af4a39cb", "Firefox"}, {"chrom", "Chrome"}};
        for (String[] k : known) if (a.contains(k[0])) return k[1];
        return "";
    }

    private static final Path FOLDER = CrystalPaths.root().resolve("nowplaying");
    private static int asked;
    private static volatile String wish = "";

    private static void run() {
        try {
            for (int i = 0; !idle(); i++) {
                if (i % 5 == 0) ask();
                read();
                sleep(1000);
            }
        } catch (InterruptedException ignored) {
        } finally {
            current = null;
        }
    }

    /** Tells the launcher that the player is wanted, and the last button pressed: "3 NEXT". */
    private static synchronized void ask() {
        try {
            Files.createDirectories(FOLDER);
            Files.writeString(FOLDER.resolve("ask.txt"), wish);
        } catch (IOException e) {
            CrystalClient.LOGGER.debug("[Blossom] Media player not asked for: {}", e.toString());
        }
    }

    /** One line from the launcher: "none", or "np", status, title, artist, position, length, updated at, player, cover. */
    private static void read() {
        Path file = FOLDER.resolve("state.txt");
        try {
            if (System.currentTimeMillis() - Files.getLastModifiedTime(file).toMillis() > 8000) { current = null; return; }
            String[] p = Files.readString(file).trim().split("\t", -1);
            if (p.length == 1 && p[0].equals("none")) { current = null; lastReport = System.currentTimeMillis(); }
            if (p.length < 8 || !p[0].equals("np")) return;
            coverName = p.length > 8 ? p[8].trim() : "";
            report(p[2], p[3], "Playing".equalsIgnoreCase(p[1]), parse(p[4]), parse(p[5]), parse(p[6]), sourceName(p[7]));
        } catch (IOException e) {
            current = null; // no launcher running, or it is just writing the file
        }
    }

    private static void report(String title, String artist, boolean playing, long pos, long dur, long at, String source) {
        if (title == null || title.isBlank()) { current = null; lastReport = System.currentTimeMillis(); return; }
        current = new Track(title.trim(), artist == null ? "" : artist.trim(), playing, pos, dur, at > 0 ? at : System.currentTimeMillis(), source);
        lastReport = System.currentTimeMillis();
    }

    private static long parse(String s) {
        try { return Math.round(Double.parseDouble(s.trim().replace(',', '.'))); } catch (Exception e) { return 0; }
    }

    private static void sleep(long ms) throws InterruptedException { Thread.sleep(ms); }

    // ------------------------------------------------------------ controls

    public enum Control { PLAY_PAUSE, NEXT, PREVIOUS }

    /** Play/pause, next or previous in the player that is shown, without leaving the game. The launcher does it. */
    public static void control(Control action) {
        wish = ++asked + " " + action.name();
        Thread t = new Thread(NowPlaying::ask, "Blossom media control");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------ lyrics

    private static final Pattern LRC = Pattern.compile("\\[(\\d+):(\\d+(?:[.:]\\d+)?)]");

    private static void loadLyrics(Track t) {
        lyricsFor = t.key();
        lyrics = List.of();
        lyricsLoading = true;
        String key = t.key();
        Thread fetch = new Thread(() -> {
            List<Line> found = List.of();
            try {
                found = fetchLyrics(t);
            } catch (Exception e) {
                CrystalClient.LOGGER.debug("[Blossom] Lyrics for {} not loaded: {}", t.title(), e.toString());
            }
            if (key.equals(lyricsFor)) { lyrics = found; lyricsLoading = false; }
        }, "Blossom Lyrics");
        fetch.setDaemon(true);
        fetch.start();
    }

    private static List<Line> fetchLyrics(Track t) throws Exception {
        String q = "track_name=" + enc(t.title()) + "&artist_name=" + enc(t.artist());
        String exact = get("https://lrclib.net/api/get?" + q + (t.durationMs() > 0 ? "&duration=" + Math.round(t.durationMs() / 1000.0) : ""));
        if (exact != null) {
            List<Line> lines = parseLrc(JsonParser.parseString(exact).getAsJsonObject());
            if (!lines.isEmpty()) return lines;
        }
        // No exact match (a different album cut, a remaster): take the first search hit with synced lyrics.
        List<Line> found = firstSynced(get("https://lrclib.net/api/search?" + q), -1);
        if (!found.isEmpty()) return found;
        // Titles often carry extras the database doesn't: "(feat. X)", "- Remastered 2011",
        // "(Official Video)", "cover", "[Live]". Search again without them, by
        // title and artist together, and only take a hit about as long as the song.
        String clean = cleanTitle(t.title());
        if (clean.isEmpty()) return List.of();
        long seconds = t.durationMs() > 0 ? Math.round(t.durationMs() / 1000.0) : -1;
        found = firstSynced(get("https://lrclib.net/api/search?track_name=" + enc(clean) + "&artist_name=" + enc(t.artist())), seconds);
        if (!found.isEmpty()) return found;
        return firstSynced(get("https://lrclib.net/api/search?q=" + enc(clean)), seconds);
    }

    private static final Pattern EXTRAS = Pattern.compile(
            "(?i)\\s*([(\\[][^)\\]]*(feat|ft\\.|remaster|version|live|official|video|audio|lyrics|edit|mix|cover)[^)\\]]*[)\\]]|\\s-\\s.*(remaster|version|live|edit|mix).*$|\\bcover\\b|\\bfeat\\..*$|\\bft\\..*$)");

    static String cleanTitle(String title) {
        return EXTRAS.matcher(title).replaceAll(" ").replaceAll("\\s+", " ").trim();
    }

    /** Lyrics of the first search hit that has synced ones and, if {@code seconds} >= 0, is within 10 s of that length. */
    private static List<Line> firstSynced(String json, long seconds) {
        if (json == null) return List.of();
        JsonArray hits = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement hit : hits) {
            JsonObject o = hit.getAsJsonObject();
            if (seconds >= 0 && o.has("duration") && !o.get("duration").isJsonNull()
                    && Math.abs(o.get("duration").getAsDouble() - seconds) > 10) continue;
            List<Line> lines = parseLrc(o);
            if (!lines.isEmpty()) return lines;
        }
        return List.of();
    }

    private static List<Line> parseLrc(JsonObject o) {
        if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) return List.of();
        List<Line> lines = new ArrayList<>();
        for (String raw : o.get("syncedLyrics").getAsString().split("\n")) {
            Matcher m = LRC.matcher(raw);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                times.add(Long.parseLong(m.group(1)) * 60000 + Math.round(Double.parseDouble(m.group(2).replace(':', '.')) * 1000));
                end = m.end();
            }
            String text = raw.substring(end).trim();
            for (long time : times) lines.add(new Line(time, text));
        }
        lines.sort((a, b) -> Long.compare(a.timeMs(), b.timeMs()));
        return lines;
    }

    private static String get(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Blossom Client (https://github.com/Lunar0710/Blossom-client-Main)").GET().build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return response.statusCode() == 200 ? response.body() : null;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
