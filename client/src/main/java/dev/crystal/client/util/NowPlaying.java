package dev.crystal.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.TextureCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * What is playing on this PC right now, in whichever player, and the song's
 * lyrics with their times, for the media player in the HUD (the lyrics are in {@link Lyrics}).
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

    private static volatile Track current;
    private static volatile long lastReport;
    private static volatile long lastAsked;
    private static Thread worker;

    private static volatile String lyricsFor = null;
    private static volatile Lyrics.Found lyrics = Lyrics.Found.NONE;

    /** The song playing now, or null when nothing is. */
    public static Track current() {
        lastAsked = System.currentTimeMillis();
        ensureRunning();
        Track t = current;
        return t != null && System.currentTimeMillis() - lastReport < 8000 ? t : null;
    }

    /** Lyrics of the current song, empty while loading or when none were found. */
    public static Lyrics.Found lyrics() {
        Track t = current();
        if (t == null) return Lyrics.Found.NONE;
        if (!t.key().equals(lyricsFor)) loadLyrics(t);
        return lyrics;
    }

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
    private static int coverColor;

    /** The colour that stands out in the cover, bright enough for a dark card; 0 for a grey one. */
    public static int coverColor() { return coverColor; }

    private static int colorOf(NativeImage image) {
        double r = 0, g = 0, b = 0, sum = 0;
        int n = 0;
        for (int y = 0; y < image.getHeight(); y += 3) for (int x = 0; x < image.getWidth(); x += 3, n++) {
            int c = image.getPixel(x, y), cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
            int most = Math.max(cr, Math.max(cg, cb)), least = Math.min(cr, Math.min(cg, cb));
            // Vivid and bright places count, grey ones don't.
            double k = most < 40 ? 0 : Math.pow((most - least) / 255.0, 2);
            r += cr * k; g += cg * k; b += cb * k; sum += k;
        }
        if (sum < n * 0.004) return 0;
        double most = Math.max(r, Math.max(g, b)) / 235;
        return 0xFF000000 | (int) (r / most) << 16 | (int) (g / most) << 8 | (int) (b / most);
    }

    /** For the smoke test: a song that plays, with these lyrics. */
    public static void playForTest(Track track, Lyrics.Found found) {
        current = track;
        lastReport = System.currentTimeMillis();
        lyricsFor = track.key();
        lyrics = found;
    }

    /** The cover of what is playing, or null. On the render thread. */
    public static Identifier cover() {
        String name = coverName;
        if (name.isEmpty()) return null;
        if (!name.equals(coverUploaded)) {
            coverUploaded = name; // a picture that cannot be read is not tried again every frame
            coverReady = false;
            try {
                NativeImage image = NativeImage.read(Files.readAllBytes(FOLDER.resolve("cover.png")));
                coverColor = colorOf(image);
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

    private static void loadLyrics(Track t) {
        String key = t.key();
        lyricsFor = key;
        lyrics = Lyrics.Found.NONE;
        Thread fetch = new Thread(() -> {
            try {
                Lyrics.Found found = Lyrics.find(FOLDER.resolve("lyrics"), t.title(), t.artist(), t.durationMs());
                if (key.equals(lyricsFor)) lyrics = found;
            } catch (Exception e) {
                CrystalClient.LOGGER.debug("[Blossom] Lyrics for {} not loaded: {}", t.title(), e.toString());
            }
        }, "Blossom Lyrics");
        fetch.setDaemon(true);
        fetch.start();
    }
}
