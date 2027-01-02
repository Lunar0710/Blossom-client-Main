package dev.crystal.client.module.hud;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.misc.StreamerUtils;
import dev.crystal.client.util.CombatTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Locale;

/**
 * An axe disabled a shield: how long until it can block again. The server says so to everyone near
 * it with the sound, which is all this listens to.
 */
public class ShieldBreak extends HudModule {

    /** How long an axe disables a shield. */
    private static final long DISABLED_MS = 5000;

    private boolean onlyOpponent = false, own = true, sound = true, name = true;
    private LivingEntity of;
    private long since;

    public ShieldBreak() {
        super("Schild-Bruch", "Zeigt, wessen Schild gerade von einer Axt ausgeschaltet wurde und wie lange noch", 265, 204);
    }

    /** From the packet listener: the sound of a disabled shield at this point. */
    public static void heard(double x, double y, double z) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Entity nearest = null;
        for (var near : level.getEntities((Entity) null, new AABB(x - 1.5, y - 1.5, z - 1.5, x + 1.5, y + 1.5, z + 1.5),
                e -> e instanceof Player || CombatTracker.countMobs && e instanceof LivingEntity))
            if (nearest == null || near.distanceToSqr(x, y, z) < nearest.distanceToSqr(x, y, z)) nearest = near;
        if (nearest instanceof LivingEntity living) disabled(living);
    }

    public static void disabled(LivingEntity living) {
        var client = CrystalClient.getInstance();
        var module = client == null ? null : client.getModuleManager().getEnabled(ShieldBreak.class);
        if (module != null) module.start(living);
    }

    private void start(LivingEntity living) {
        var mc = Minecraft.getInstance();
        boolean mine = living == mc.player, fought = living == CombatTracker.opponent();
        if (mine ? !own : onlyOpponent && !fought) return;
        // Somebody else's shield does not push away the one that matters.
        if (!mine && !fought && left() > 0 && (of == mc.player || of == CombatTracker.opponent())) return;
        of = living;
        since = System.currentTimeMillis();
        if (sound) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), mine ? 0.6f : 1.8f, 0.5f));
    }

    private long left() { return of == null || !of.isAlive() ? 0 : DISABLED_MS - (System.currentTimeMillis() - since); }

    /** Your own is a warning; the other's is green while there is time to hit, yellow when it is nearly back. */
    @Override
    public Integer valueColor() { return of == Minecraft.getInstance().player ? 0xFFE5484D : left() > 1500 ? 0xFF3DBE7A : 0xFFE8C547; }

    @Override
    public float share() { return left() > 0 ? left() / (float) DISABLED_MS : -1f; }

    @Override
    public String getText() {
        long left = left();
        if (left <= 0) { of = null; return ""; }
        String time = String.format(Locale.ROOT, "%.1f s", left / 1000f);
        if (of == Minecraft.getInstance().player) return "Dein Schild: " + time;
        return "Schild weg: " + time + (name ? "  " + StreamerUtils.censor(of.getName().getString()) : "");
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Nur mein Gegner", () -> onlyOpponent, v -> onlyOpponent = v, false),
                new BooleanSetting("Auch mein eigener Schild", () -> own, v -> own = v, true),
                new BooleanSetting("Name des Gegners", () -> name, v -> name = v, true),
                new BooleanSetting("Ton", () -> sound, v -> sound = v, true));
    }
}
