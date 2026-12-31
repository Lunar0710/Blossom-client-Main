package dev.crystal.client.module.hud;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.TextSetting;
import dev.crystal.client.module.misc.StreamerUtils;
import dev.crystal.client.util.CombatTracker;
import dev.crystal.client.util.PingMeter;
import net.minecraft.client.Minecraft;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A line you write yourself; words in braces turn into what they stand for. */
public class OwnText extends HudModule {

    private static final String START = "FPS: {fps}  Ping: {ping}";
    private static final Pattern WORD = Pattern.compile("\\{(\\p{L}+)}");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm"), DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private String text = START;

    public OwnText(String name, int y) {
        super(name, "Deine eigene Zeile. Platzhalter: {fps} {ping} {x} {y} {z} {zeit} {datum} {server} {name} {leben} {combo} {kills} {tode} {item}", 150, y);
    }

    @Override
    public String getText() {
        if (text.indexOf('{') < 0) return text;
        return WORD.matcher(text).replaceAll(m -> Matcher.quoteReplacement(value(m.group(1), m.group())));
    }

    private static String value(String word, String whole) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return "-";
        return switch (word.toLowerCase(java.util.Locale.ROOT)) {
            case "fps" -> String.valueOf(mc.getFps());
            case "ping" -> PingMeter.get() < 0 ? "-" : String.valueOf(PingMeter.get());
            case "x" -> place(player.getX());
            case "y" -> place(player.getY());
            case "z" -> place(player.getZ());
            case "zeit" -> CLOCK.format(LocalDateTime.now());
            case "datum" -> DATE.format(LocalDateTime.now());
            case "server" -> mc.hasSingleplayerServer() ? dev.crystal.client.util.Lang.t("Einzelspieler") : StreamerUtils.hidesAddress() ? dev.crystal.client.util.Lang.t("versteckt") : mc.getCurrentServer() == null ? "-" : mc.getCurrentServer().ip;
            case "name" -> StreamerUtils.censor(mc.getUser().getName());
            case "leben" -> String.valueOf(Math.round(player.getHealth()));
            case "combo" -> String.valueOf(CombatTracker.combo());
            case "kills" -> String.valueOf(CombatTracker.kills());
            case "tode" -> String.valueOf(CombatTracker.deaths());
            case "item" -> player.getMainHandItem().isEmpty() ? "-" : player.getMainHandItem().getHoverName().getString();
            // Not one of ours: it stays as written, so a typo can be seen.
            default -> whole;
        };
    }

    private static String place(double at) { return StreamerUtils.hidesCoordinates() ? "?" : String.valueOf((int) Math.floor(at)); }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new TextSetting("Dein Text", () -> text, v -> text = v, START, 120));
    }
}
