package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.EntityHitResult;

import java.util.List;
import java.util.Locale;

/** How good the horse is that you look at or ride. */
public class HorseStats extends HudModule {

    private boolean speed = true, jump = true, hearts = true, grade = true;

    public HorseStats() {
        super("Pferde-Werte", "Tempo, Sprunghöhe und Herzen vom Pferd, das du ansiehst oder reitest", 150, 212);
    }

    private static LivingEntity horse() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        if (isHorse(mc.player.getVehicle())) return (LivingEntity) mc.player.getVehicle();
        return mc.hitResult instanceof EntityHitResult hit && isHorse(hit.getEntity()) ? (LivingEntity) hit.getEntity() : null;
    }

    private static boolean isHorse(Entity entity) {
        if (!(entity instanceof LivingEntity)) return false;
        var type = entity.getType();
        return type == net.minecraft.world.entity.EntityType.HORSE || type == net.minecraft.world.entity.EntityType.DONKEY || type == net.minecraft.world.entity.EntityType.MULE
                || type == net.minecraft.world.entity.EntityType.SKELETON_HORSE || type == net.minecraft.world.entity.EntityType.ZOMBIE_HORSE;
    }

    private static double part(double value, double least, double most) { return Math.max(0, Math.min(1, (value - least) / (most - least))); }

    @Override
    public String getText() {
        LivingEntity horse = horse();
        if (horse == null) return "";
        double s = horse.getAttributeValue(Attributes.MOVEMENT_SPEED), j = horse.getAttributeValue(Attributes.JUMP_STRENGTH), h = horse.getMaxHealth();
        StringBuilder out = new StringBuilder();
        if (speed) out.append(String.format(Locale.ROOT, "Tempo: %.1f/s  ", s * 42.16));
        // The height a full jump reaches, fitted to the game's own falling.
        if (jump) out.append(String.format(Locale.ROOT, "Sprung: %.1f  ", Math.max(0, -0.1817584952 * j * j * j + 3.689713992 * j * j + 2.128599134 * j - 0.343930367)));
        if (hearts) out.append("Herzen: ").append(Math.round(h / 2)).append("  ");
        // Between the worst and the best horse the game makes.
        if (grade && horse.getType() == net.minecraft.world.entity.EntityType.HORSE)
            out.append("Güte: ").append(Math.round(100 * (part(s, 0.1125, 0.3375) + part(j, 0.4, 1.0) + part(h, 15, 30)) / 3)).append('%');
        return out.toString().trim();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Tempo (Blöcke pro Sekunde)", () -> speed, v -> speed = v, true),
                new BooleanSetting("Sprunghöhe (Blöcke)", () -> jump, v -> jump = v, true),
                new BooleanSetting("Herzen", () -> hearts, v -> hearts = v, true),
                new BooleanSetting("Güte in Prozent", () -> grade, v -> grade = v, true));
    }
}
