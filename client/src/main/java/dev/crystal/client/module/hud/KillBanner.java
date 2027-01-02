package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/** A blossom that gains a petal with every kill, until you die. Drawn by KillBannerCard. */
public class KillBanner extends HudModule {

    /** While it still stands here it is drawn in the middle, above the hotbar. */
    public static final int START_X = 160, START_Y = 150;
    private static final int PINK = 0xFFFF4FAB;
    /** One step up the scale per kill, the fifth is the octave. */
    private static final float[] NOTES = {0.749f, 0.890f, 1.122f, 1.335f, 1.498f};

    private float seconds = 2.5f, volume = 60f;
    private boolean name = true, themed = true;
    private int color = PINK;
    private String opponent = "";
    private int streak;
    private long shownAt;

    public KillBanner() {
        super("Kill-Banner", "Nach jedem Kill blüht eine Blüte auf, mit einem Blatt mehr für jeden Kill ohne Tod", START_X, START_Y);
    }

    /** From CombatTracker, when an opponent fell. */
    public void show(String opponent, int streak) {
        this.opponent = opponent == null ? "" : opponent;
        this.streak = Math.max(1, streak);
        shownAt = System.currentTimeMillis();
        if (volume > 0) Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), NOTES[Math.min(this.streak, NOTES.length) - 1], volume / 100f));
    }

    public boolean isShown() { return shownAt != 0 && age() < lifeMs(); }
    public long age() { return System.currentTimeMillis() - shownAt; }
    public long lifeMs() { return Math.round(seconds * 1000); }
    public int streak() { return streak; }
    public String opponent() { return name ? opponent : ""; }
    /** The petals' colour, or 0 for the theme's. */
    public int ownColor() { return themed ? 0 : color | 0xFF000000; }

    public static String title(int streak) {
        return switch (streak) {
            case 1 -> "Kill";
            case 2 -> "Doppel-Kill";
            case 3 -> "Dreifach-Kill";
            case 4 -> "Vierfach-Kill";
            case 5 -> "Volle Blüte";
            default -> streak + " Kills in Folge";
        };
    }

    @Override
    public String getText() { return "Kill-Banner"; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new ButtonSetting("Ausprobieren", () -> "Vorführen", () -> show("Steve_PvP", streak % 6 + 1)),
                new SliderSetting("Zeigen (Sekunden)", () -> seconds, v -> seconds = v, 1f, 6f, 0.5f, 1),
                new SliderSetting("Lautstärke (%)", () -> volume, v -> volume = v, 0f, 100f, 5f, 0),
                new BooleanSetting("Name des Gegners", () -> name, v -> name = v, true),
                new BooleanSetting("Farbe vom Design", () -> themed, v -> themed = v, true),
                new ColorSetting("Farbe der Blüte", () -> color, v -> color = v, PINK));
    }

    @Override
    protected boolean isLine() { return false; }
}
