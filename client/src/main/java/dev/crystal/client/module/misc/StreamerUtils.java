package dev.crystal.client.module.misc;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.HiddenTextSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** One switch for what a stream shouldn't show: where you are, which server, your name, private messages. */
public class StreamerUtils extends Module {

    private boolean coordinates = true, address = true, name = true, messages = true, leaks = true;
    private String alias = "Streamer";
    /** True while we hold Minecraft's "reduced debug info" on, which takes the coordinates off F3. */
    private boolean holding;
    /** The player's own value from before, "" while we don't hold it. In the config, because options.txt keeps ours. */
    private String reducedBefore = "";
    private boolean ticked;

    /** Lines that are a private message, on vanilla servers and the usual server plugins. */
    private static final Pattern PRIVATE = Pattern.compile(
            "(?i)whispers? to you|^you whisper to |flüstert dir|^du flüsterst|-> ?\\[?(you|me|dir|mir|ich)\\]?[\\]: ]|^\\[?(me|ich|du) ?->|^\\[?(from|to|von|an) \\[?[\\w+ \\]\\[]{0,20}\\w{3,16}:|^\\[(msg|pm)\\]");

    public StreamerUtils() {
        super("StreamerUtils", "Für Streams: versteckt Koordinaten, Serveradresse, deinen Namen und private Nachrichten", ModuleCategory.MISC);
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, e -> {
            debugInfo();
            watch();
        });
    }

    private static StreamerUtils active() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(StreamerUtils.class);
    }

    public static boolean hidesCoordinates() {
        StreamerUtils s = active();
        return s != null && s.coordinates;
    }

    public static boolean hidesAddress() {
        StreamerUtils s = active();
        return s != null && s.address;
    }

    /** The name to show instead of your own, or null. */
    public static String alias() {
        StreamerUtils s = active();
        return s == null || !s.name ? null : s.alias.isBlank() ? "Streamer" : s.alias;
    }

    private static final Pattern ADDRESSES = Pattern.compile(
            "(?i)\\b(?:\\d{1,3}\\.){3}\\d{1,3}(?::\\d+)?\\b|\\b[\\w-]+(?:\\.[\\w-]+)*\\.(?:net|com|org|gg|de|io|me|eu|fun|xyz|us|uk|fr|pl|pro|club|live|world|minehut|rip)\\b(?::\\d+)?");
    private static final Pattern POSITION = Pattern.compile("(?<![\\w.])-?\\d{1,8}(?:[ ,/]+)-?\\d{1,3}(?:[ ,/]+)-?\\d{1,8}(?![\\w.])");

    /** The words of the current server that give it away, rebuilt twice a second. */
    private static volatile Pattern server;
    private static volatile String own = "";
    private static volatile StreamerUtils leaking;

    /** Any text about to be drawn, with everything taken out that could say where or who you are. */
    public static String censor(String text) {
        StreamerUtils s = leaking;
        if (s == null || text.length() < 3) return text;
        String out = text;
        if (s.name && !own.isEmpty()) out = replace(out, own, s.alias.isBlank() ? "Streamer" : s.alias);
        if (s.address) {
            Pattern here = server;
            if (here != null) out = here.matcher(out).replaceAll("***");
            if (out.indexOf('.') >= 0) out = ADDRESSES.matcher(out).replaceAll("***");
        }
        if (s.coordinates) out = POSITION.matcher(out).replaceAll("***");
        return out;
    }

    private static String replace(String text, String what, String with) {
        for (int i = 0; i + what.length() <= text.length(); i++) {
            if (text.regionMatches(true, i, what, 0, what.length())) {
                return text.substring(0, i) + with + replace(text.substring(i + what.length()), what, with);
            }
        }
        return text;
    }

    private int ticks;

    private void watch() {
        leaking = isEnabled() && leaks ? this : null;
        if (leaking == null || ticks++ % 10 != 0) return;
        Minecraft mc = Minecraft.getInstance();
        own = mc.getUser().getName();
        var entry = mc.getCurrentServer();
        if (entry == null) {
            server = null;
            return;
        }
        // "play.example.net:25565": the address, the site behind it, and its name on its own.
        String host = entry.ip.split(":")[0].toLowerCase(java.util.Locale.ROOT);
        String[] parts = host.split("\\.");
        StringBuilder words = new StringBuilder(Pattern.quote(host));
        if (parts.length >= 2 && !host.matches("[\\d.]+") && parts[parts.length - 2].length() >= 4) {
            words.append('|').append(Pattern.quote(parts[parts.length - 2]));
        }
        server = Pattern.compile("(?i)" + words);
    }

    public static boolean hidesMessage(String line) {
        StreamerUtils s = active();
        return s != null && s.messages && PRIVATE.matcher(line).find();
    }

    /** A chat line with your own name swapped out; colours stay. */
    public static Component cover(Component line) {
        String alias = alias();
        String own = Minecraft.getInstance().getUser().getName();
        if (alias == null || !line.getString().contains(own)) return line;
        MutableComponent out = Component.empty();
        line.visit((style, text) -> {
            out.append(Component.literal(text.replace(own, alias)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    private void debugInfo() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) return;
        boolean want = isEnabled() && coordinates;
        boolean first = !ticked;
        ticked = true;
        if (want == holding && !want) return;
        // Held since an earlier session without a note of it: then it was ours, not the player's.
        if (want && reducedBefore.isEmpty()) reducedBefore = String.valueOf(!first && mc.options.reducedDebugInfo().get());
        boolean value = want || reducedBefore.equals("true");
        if (mc.options.reducedDebugInfo().get() != value) mc.options.reducedDebugInfo().set(value);
        if (!want) reducedBefore = "";
        holding = want;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Koordinaten verstecken", () -> coordinates, v -> coordinates = v, true),
                new BooleanSetting("Serveradresse verstecken", () -> address, v -> address = v, true),
                new BooleanSetting("Eigenen Namen verstecken", () -> name, v -> name = v, true),
                new TextSetting("Name im Stream", () -> alias, v -> alias = v, "Streamer", 16),
                new BooleanSetting("Private Nachrichten verstecken", () -> messages, v -> messages = v, true),
                new BooleanSetting("Anti-Leak (alle Texte)", () -> leaks, v -> leaks = v, true),
                new HiddenTextSetting("Vorher", () -> reducedBefore, v -> reducedBefore = v));
    }
}
