package dev.crystal.client.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crystal.client.CrystalClient;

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
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A song's lyrics from LRCLIB, a free database: with a time for every word where someone made one,
 * otherwise for every line, otherwise just the text. Found ones are kept in nowplaying/lyrics, so the
 * same song needs no internet the next time.
 */
public final class Lyrics {

    public record Word(long from, long to, String text) {}
    /** {@code words} is empty when only the line has a time. */
    public record Line(long from, String text, List<Word> words) {}
    /** {@code timed} is false for a text without times: its lines are spread over the song, so they are only about right. */
    public record Found(List<Line> lines, boolean timed) {
        public static final Found NONE = new Found(List.of(), false);

        /** Index of the line being sung, or -1 before the first. */
        public int at(long position) {
            int found = -1;
            for (int i = 0; i < lines.size() && lines.get(i).from <= position; i++) found = i;
            return found;
        }
    }

    private static final int KEPT = 200;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    private Lyrics() {}

    // ------------------------------------------------------------ finding them

    /** Blocks; for a background thread. */
    static Found find(Path folder, String title, String artist, long durationMs) throws Exception {
        Path kept = folder.resolve(java.util.UUID.nameUUIDFromBytes((title + "\u0000" + artist).getBytes(StandardCharsets.UTF_8)) + ".json");
        if (Files.exists(kept)) {
            try {
                return read(JsonParser.parseString(Files.readString(kept)).getAsJsonObject(), durationMs);
            } catch (RuntimeException broken) { Files.deleteIfExists(kept); }
        }
        JsonObject hit = search(title, artist, durationMs);
        if (hit == null) return Found.NONE;
        // The words' times are not in every answer of the search.
        if (hit.has("hasWordSync") && hit.get("hasWordSync").getAsBoolean() && text(hit, "lyricsfile").isEmpty()) {
            String whole = get("https://lrclib.net/api/get/" + hit.get("id").getAsLong());
            if (whole != null) hit = JsonParser.parseString(whole).getAsJsonObject();
        }
        Found found = read(hit, durationMs);
        if (!found.lines.isEmpty()) keep(kept, hit.toString());
        return found;
    }

    private static void keep(Path file, String json) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, json);
            try (var all = Files.list(file.getParent())) {
                List<Path> old = all.sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed()).skip(KEPT).toList();
                for (Path p : old) Files.deleteIfExists(p);
            }
        } catch (IOException e) {
            CrystalClient.LOGGER.debug("[Blossom] Lyrics not kept: {}", e.toString());
        }
    }

    private static final Pattern EXTRAS = Pattern.compile(
            "(?i)\\s*[(\\[][^)\\]]*(feat|ft\\.|remaster|version|live|official|offiziell|video|audio|lyric|edit|mix|cover|prod|visuali[sz]er|slowed|reverb|sped up|hd|4k|explicit)[^)\\]]*[)\\]]");
    /** The same after a dash; looked for only once the brackets are gone, or "Artist - Title (Video)" would lose its title. */
    private static final Pattern TAIL = Pattern.compile("(?i)(\\s[-|]\\s[^-|]*(remaster|version|live|edit|mix|official|lyric|video).*$|\\bcover\\b|\\bfeat\\..*$|\\bft\\..*$)");
    /** What a video channel's name has beside the artist's. */
    private static final Pattern CHANNEL = Pattern.compile("(?i)(\\s+-\\s+topic|\\s*vevo|\\s+official(\\s+\\w+)?|\\s+music)$");

    static String cleanTitle(String title) { return TAIL.matcher(EXTRAS.matcher(title).replaceAll(" ")).replaceAll(" ").replaceAll("\\s+", " ").trim(); }

    static String cleanArtist(String artist) {
        String one = CHANNEL.matcher(artist.trim()).replaceAll("");
        // Only the first of several: "A, B & C".
        return one.split("\\s*(,|;|\\s&\\s|\\sx\\s|\\sfeat\\.?\\s|\\sft\\.?\\s)\\s*")[0].trim();
    }

    /** Title and artist in the ways the database may know them: a video is often called "Artist - Title". */
    static List<String[]> guesses(String title, String artist) {
        List<String[]> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        String clean = cleanTitle(title), who = cleanArtist(artist);
        List<String[]> all = new ArrayList<>();
        all.add(new String[]{title, artist});
        String[] parts = clean.split("\\s+[-\u2013\u2014|]\\s+", 2);
        if (parts.length == 2) all.add(new String[]{cleanTitle(parts[1]), cleanArtist(parts[0])});
        all.add(new String[]{clean, who});
        if (parts.length == 2) all.add(new String[]{cleanTitle(parts[0]), cleanArtist(parts[1])});
        for (String[] g : all) if (!g[0].isBlank() && seen.add((g[0] + "\u0000" + g[1]).toLowerCase(Locale.ROOT))) out.add(g);
        return out;
    }

    private static JsonObject search(String title, String artist, long durationMs) throws Exception {
        long seconds = durationMs > 0 ? Math.round(durationMs / 1000.0) : -1;
        JsonObject best = null;
        double most = 0;
        List<String[]> guesses = guesses(title, artist);
        for (String[] g : guesses) {
            // The exact entry is the likeliest one to have the words' times; the search does not always list it.
            String exact = seconds < 0 || g[1].isEmpty() ? null : get("https://lrclib.net/api/get?track_name=" + enc(g[0]) + "&artist_name=" + enc(g[1]) + "&duration=" + seconds);
            JsonObject one = exact == null ? null : JsonParser.parseString(exact).getAsJsonObject();
            if (one != null && worth(one, title, seconds) > most) { best = one; most = worth(one, title, seconds); }
            if (most > 4) return best;
            String answer = get("https://lrclib.net/api/search?track_name=" + enc(g[0]) + (g[1].isEmpty() ? "" : "&artist_name=" + enc(g[1])));
            JsonObject hit = best(answer, title, seconds);
            double worth = hit == null ? 0 : worth(hit, title, seconds);
            if (worth > most) { best = hit; most = worth; }
            if (most >= 2) return best;
        }
        // Everything in one, for artists written another way; the title has to fit then.
        JsonObject hit = best(get("https://lrclib.net/api/search?q=" + enc(cleanTitle(title) + " " + cleanArtist(artist))), title, seconds);
        return hit != null && worth(hit, title, seconds) > most ? hit : best;
    }

    private static JsonObject best(String json, String title, long seconds) {
        if (json == null) return null;
        JsonObject best = null;
        double most = 0;
        for (JsonElement e : JsonParser.parseString(json).getAsJsonArray()) {
            double worth = worth(e.getAsJsonObject(), title, seconds);
            if (worth > most) { best = e.getAsJsonObject(); most = worth; }
        }
        return best;
    }

    /** How good a hit is: words above lines above plain text, and as long as the song. 0 for another song. */
    static double worth(JsonObject hit, String title, long seconds) {
        String a = plain(text(hit, "trackName")), b = plain(title);
        if (a.isEmpty() || !b.contains(a) && !a.contains(plain(cleanTitle(title)))) return 0;
        double off = seconds < 0 || !hit.has("duration") || hit.get("duration").isJsonNull() ? 3 : Math.abs(hit.get("duration").getAsDouble() - seconds);
        // Another cut of the song sings at other times.
        if (off > 12) return 0;
        boolean words = hit.has("hasWordSync") && hit.get("hasWordSync").getAsBoolean();
        double kind = words ? 5 : !text(hit, "syncedLyrics").isEmpty() ? 4 : !text(hit, "plainLyrics").isEmpty() ? 1.5 : 0;
        return kind == 0 ? 0 : Math.max(0.1, kind - off * 0.25);
    }

    private static String plain(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", ""); }

    private static String text(JsonObject o, String key) {
        return !o.has(key) || o.get(key).isJsonNull() || !o.get(key).isJsonPrimitive() ? "" : o.get(key).getAsString();
    }

    private static String get(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Blossom Client (https://github.com/Lunar0710/Blossom-client-Main)").GET().build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return response.statusCode() == 200 ? response.body() : null;
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    // ------------------------------------------------------------ reading them

    static Found read(JsonObject o, long durationMs) {
        List<Line> lines = synced(text(o, "syncedLyrics")), words = words(text(o, "lyricsfile"));
        if (words.size() >= Math.max(1, lines.size() / 2)) return new Found(words, true);
        if (!lines.isEmpty()) return new Found(lines, true);
        return new Found(spread(text(o, "plainLyrics"), durationMs), false);
    }

    private static final Pattern LRC = Pattern.compile("\\[(\\d+):(\\d+(?:[.:]\\d+)?)]");

    private static List<Line> synced(String lrc) {
        List<Line> lines = new ArrayList<>();
        for (String raw : lrc.split("\n")) {
            Matcher m = LRC.matcher(raw);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                times.add(Long.parseLong(m.group(1)) * 60000 + Math.round(Double.parseDouble(m.group(2).replace(':', '.')) * 1000));
                end = m.end();
            }
            for (long time : times) lines.add(new Line(time, raw.substring(end).trim(), List.of()));
        }
        lines.sort(Comparator.comparingLong(Line::from));
        return lines;
    }

    private static final Pattern ENTRY = Pattern.compile("^(\\s*)- text: ?(.*)$"), START = Pattern.compile("^\\s+start_ms: (\\d+)\\s*$"), END = Pattern.compile("^\\s+end_ms: (\\d+)\\s*$");

    /** The database's file with the words' times: a list of lines, each with its list of words. */
    private static List<Line> words(String file) {
        List<Line> lines = new ArrayList<>();
        String line = null, word = null;
        long lineFrom = 0, from = 0;
        List<Word> words = new ArrayList<>();
        for (String raw : file.split("\r?\n")) {
            Matcher m = ENTRY.matcher(raw);
            if (m.matches()) {
                if (m.group(1).isEmpty()) {
                    if (line != null) lines.add(new Line(lineFrom, line, List.copyOf(words)));
                    line = unquoted(m.group(2)).trim();
                    word = null;
                    words.clear();
                } else word = unquoted(m.group(2));
                continue;
            }
            m = START.matcher(raw);
            if (m.matches()) {
                from = Long.parseLong(m.group(1));
                if (word == null) lineFrom = from;
                continue;
            }
            m = END.matcher(raw);
            if (m.matches() && word != null && line != null) words.add(new Word(from, Long.parseLong(m.group(1)), word));
            else if (!raw.isEmpty() && raw.charAt(0) != ' ' && raw.charAt(0) != '-' && !raw.startsWith("lines:") && line != null) break;
        }
        if (line != null) lines.add(new Line(lineFrom, line, List.copyOf(words)));
        return lines;
    }

    private static String unquoted(String s) {
        try {
            if (s.startsWith("\"")) return JsonParser.parseString(s).getAsString();
        } catch (RuntimeException ignored) { }
        return s.length() > 1 && s.startsWith("'") && s.endsWith("'") ? s.substring(1, s.length() - 1).replace("''", "'") : s.replace("\"", "");
    }

    /** A text without times, evenly over the song, with a little room for its beginning and end. */
    private static List<Line> spread(String text, long durationMs) {
        List<String> all = text.lines().map(String::trim).filter(l -> !l.isEmpty()).toList();
        if (all.isEmpty() || durationMs < 20_000) return List.of();
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) lines.add(new Line(Math.round(durationMs * (0.07 + 0.85 * i / all.size())), all.get(i), List.of()));
        return lines;
    }

    /** For the smoke test, with a made-up song; null when all is well. */
    public static String check() {
        JsonObject o = new JsonObject();
        o.addProperty("trackName", "Blossom Song");
        o.addProperty("duration", 100);
        o.addProperty("plainLyrics", "eins\n\nzwei");
        if (read(o, 100_000).timed || read(o, 100_000).lines.size() != 2) return "plain text";
        double plain = worth(o, "Blossom Song (Official Video)", 101);
        o.addProperty("syncedLyrics", "[00:01.50]eins zwei\n[00:04.00]\n[01:02.25]drei");
        Found lines = read(o, 100_000);
        if (!lines.timed || lines.lines.size() != 3 || lines.lines.get(2).from != 62_250 || lines.at(1000) != -1 || lines.at(4100) != 1) return "lines";
        o.addProperty("lyricsfile", "version: \"1.0\"\nmetadata:\n  title: x\nlines:\n- text: \"eins zwei \"\n  start_ms: 1500\n  end_ms: 3000\n  words:\n  - text: \"eins \"\n    start_ms: 1500\n    end_ms: 2000\n  - text: 'zw''ei'\n    start_ms: 2000\n    end_ms: 3000\n- text: drei\n  start_ms: 62250\n  end_ms: 63000\nplain: x\n");
        List<Line> w = read(o, 100_000).lines;
        if (w.size() != 2 || w.get(0).words.size() != 2 || !w.get(0).words.get(1).text.equals("zw'ei") || w.get(0).words.get(1).to != 3000 || w.get(1).from != 62_250) return "words " + w;
        if (plain <= 0 || worth(o, "Blossom Song", 100) <= plain || worth(o, "Blossom Song", 130) != 0 || worth(o, "Ganz anders", 100) != 0) return "choice";
        List<String[]> g = guesses("Anna B. - Blossom Song (Official Video) [4K]", "AnnaBVEVO");
        if (g.stream().noneMatch(x -> x[0].equals("Blossom Song") && x[1].equals("Anna B."))) return "video title";
        return cleanArtist("Anna B. - Topic").equals("Anna B.") ? null : "channel";
    }
}
