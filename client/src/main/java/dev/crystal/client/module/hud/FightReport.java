package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CombatTracker;
import dev.crystal.client.util.FightLog;
import net.minecraft.client.Minecraft;

import java.util.List;

/** A card after every fight: won or lost, your numbers, and how it stands between you two. Drawn by FightCard. */
public class FightReport extends HudModule {

    private float seconds = 7f;
    private boolean unfinished = false;
    private FightLog.Fight last;
    private long shownAt;

    public FightReport() {
        super("Kampfbericht", "Karte nach jedem Kampf mit Treffern, Quote und Combo, dazu die Liste aller Kämpfe und deine Bilanz", 160, 28);
    }

    /** From CombatTracker, once a fight is over. */
    public void fightOver(CombatTracker.Round round, int result) {
        // A few stray hits and then nothing is no fight worth a card.
        if (result == FightLog.OPEN && (!unfinished || round.hits() < 3)) return;
        show(FightLog.add(round, result));
    }

    public void show(FightLog.Fight fight) {
        last = fight;
        shownAt = System.currentTimeMillis();
    }

    /** The fight to show right now, or null. */
    public FightLog.Fight shown() { return last != null && System.currentTimeMillis() - shownAt < lifeMs() ? last : null; }
    public long age() { return System.currentTimeMillis() - shownAt; }
    public long lifeMs() { return Math.round(seconds * 1000); }

    @Override
    public String getText() { return "Kampfbericht"; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new ButtonSetting("Alle Kämpfe", () -> "Öffnen", () -> Minecraft.getInstance().setScreen(new dev.crystal.client.gui.FightsScreen())),
                new SliderSetting("Zeigen (Sekunden)", () -> seconds, v -> seconds = v, 2f, 20f, 1f, 0),
                new BooleanSetting("Auch abgebrochene Kämpfe", () -> unfinished, v -> unfinished = v, false));
    }

    @Override
    protected boolean isLine() { return false; }
}
