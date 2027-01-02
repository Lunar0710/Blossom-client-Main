package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Blossom's language. The texts in the code are German; in English each one is looked up where it is
 * drawn, in lang_text/en.txt ("German, tab, English", with {} for whatever stands in between). Names
 * of settings and modules stay as they are in the code, because the configs are stored under them.
 */
public final class Lang {

    public static final String LAUNCHER = "Launcher", ENGLISH = "English", GERMAN = "Deutsch";
    /** The launcher's language (its settings), English for a game started without it. */
    private static final boolean LAUNCHER_GERMAN = "de".equals(System.getProperty("blossom.language"));

    private static volatile String choice = LAUNCHER;
    private static volatile boolean german = LAUNCHER_GERMAN;

    /** {@code english} pieces go around the groups; {@code strict}: only short things fit in, the pattern says too little. */
    private record Template(Pattern pattern, String[] english, boolean strict, int letters) {}

    private static final Pattern GAP = Pattern.compile(" {2,}");
    private static final Map<String, String> WORDS = new HashMap<>();
    private static final List<Template> TEMPLATES = new ArrayList<>();
    /** The last texts and what became of them; drawing asks for the same ones every frame. */
    private static final Map<String, String> SEEN = new LinkedHashMap<>(512, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) { return size() > 3000; }
    };

    static {
        try (var in = Lang.class.getResourceAsStream("/assets/crystal/lang_text/en.txt");
             var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                String from = line.substring(0, tab), to = line.substring(tab + 1);
                if (!from.contains("{}")) { WORDS.put(from, to); continue; }
                StringBuilder regex = new StringBuilder();
                String[] pieces = from.split("\\{}", -1);
                int letters = 0;
                for (int i = 0; i < pieces.length; i++) {
                    if (i > 0) regex.append("(.+?)");
                    regex.append(Pattern.quote(pieces[i]));
                    letters += (int) pieces[i].chars().filter(Character::isLetter).count();
                }
                TEMPLATES.add(new Template(Pattern.compile(regex.toString(), Pattern.DOTALL), to.split("\\{}", -1), letters < 6, letters));
            }
            TEMPLATES.sort(Comparator.comparingInt(Template::letters).reversed());
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] The English texts could not be read", e);
        }
    }

    private Lang() {}

    public static boolean german() { return german; }

    public static String choice() { return choice; }

    public static void choose(String value) {
        choice = ENGLISH.equals(value) || GERMAN.equals(value) ? value : LAUNCHER;
        german = LAUNCHER.equals(choice) ? LAUNCHER_GERMAN : GERMAN.equals(choice);
    }

    /** How many texts there are in English; for the test. */
    public static int size() { return WORDS.size() + TEMPLATES.size(); }

    /** The text in the chosen language; what is not known (names, numbers, chat) comes back as it is. */
    public static String t(String text) {
        if (german || text == null || text.length() < 2) return text;
        synchronized (SEEN) {
            String known = SEEN.get(text);
            if (known == null) SEEN.put(text, known = english(text, 0));
            return known;
        }
    }

    public static MutableComponent literal(String text) {
        return Component.literal(t(text));
    }

    private static String english(String text, int depth) {
        String word = WORDS.get(text);
        if (word != null) return word;
        String bare = text.strip();
        if (bare.isEmpty() || depth > 6) return text;
        if (bare.length() != text.length()) return text.replace(bare, english(bare, depth + 1));
        if (text.startsWith("[Blossom] ")) return "[Blossom] " + english(text.substring(10), depth + 1);
        // Several values in one line of the HUD: each on its own.
        if (text.contains("  ")) {
            StringBuilder out = new StringBuilder();
            Matcher gap = GAP.matcher(text);
            int at = 0;
            while (gap.find()) {
                out.append(english(text.substring(at, gap.start()), depth + 1)).append(gap.group());
                at = gap.end();
            }
            out.append(english(text.substring(at), depth + 1));
            if (!out.toString().equals(text)) return out.toString();
        }
        for (Template template : TEMPLATES) {
            Matcher m = template.pattern.matcher(text);
            if (!m.matches()) continue;
            boolean fits = true;
            StringBuilder out = new StringBuilder(template.english[0]);
            for (int i = 1; i <= m.groupCount() && fits; i++) {
                String inside = m.group(i);
                if (template.strict && (inside.length() > 24 || inside.chars().filter(c -> c == ' ').count() > 2)) fits = false;
                else out.append(english(inside, depth + 1)).append(template.english[i]);
            }
            if (fits) return out.toString();
        }
        // "3 übrig · 1 passen nicht": each part on its own.
        if (text.contains(" · ")) {
            StringBuilder out = new StringBuilder();
            for (String part : text.split(" · ", -1)) {
                if (!out.isEmpty()) out.append(" · ");
                out.append(english(part, depth + 1));
            }
            return out.toString();
        }
        // "Schild tiefer: 30 %": the name of a setting and its value.
        int colon = text.indexOf(": ");
        if (colon > 0) {
            String name = WORDS.get(text.substring(0, colon));
            if (name != null) return name + ": " + english(text.substring(colon + 2), depth + 1);
        }
        return text;
    }

    /** Null if everything is as it should be; for the smoke test. */
    public static String check() {
        if (size() < 900) return "only " + size() + " texts";
        String[][] pairs = {{"Zurücksetzen", "Reset"}, {"Schild tiefer: 30 %", "Lower shield: 30 %"}, {"Kampf: frei", "Combat: free"},
                {"Pots: 3  Totems: 2  Perlen: 5", "Pots: 3  Totems: 2  Pearls: 5"}, {"Steve möchte dein Freund sein. Nimm die Anfrage im Blossom-Launcher an.", "Steve wants to be your friend. Accept the request in the Blossom Launcher."},
                {"3 von 20", "3 of 20"}, {"Schicht Y=-60 · 2 übrig · 1 warten auf Nachbarblock", "Layer Y=-60 · 2 left · 1 waiting for a neighbour block"},
                {"Biome: Plains (Oberwelt)", "Biome: Plains (Overworld)"}, {"1%-Tief 11    0,1%-Tief 9", "1% low 11    0.1% low 9"}, {"Mausrad: Seite 1 von 6", "Mouse wheel: page 1 of 6"}, {"BlossomTester", "BlossomTester"}};
        for (String[] pair : pairs) {
            String got = english(pair[0], 0);
            if (!got.equals(pair[1])) return "\"" + pair[0] + "\" became \"" + got + "\"";
        }
        return null;
    }
}
