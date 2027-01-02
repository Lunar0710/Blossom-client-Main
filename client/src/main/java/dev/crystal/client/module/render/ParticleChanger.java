package dev.crystal.client.module.render;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.DustParticleOptions;
import dev.crystal.client.util.ColorUtil;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * More hit particles when you hit something: extra critical-hit stars and,
 * optionally, the blue "sharpness" sparkles on every hit. Only changes what
 * you see; damage and hits are untouched. Triggered from
 * MixinClientPlayerInteractionManager.
 *
 * Explosions can be left out or drawn in another size, and so can everything
 * else (MixinParticleEngine).
 */
public class ParticleChanger extends Module {

    private static final String NONE = "Keine", PETALS = "Kirschblüten", HEARTS = "Herzen", FLAMES = "Flammen",
            SOULS = "Seelen", STARS = "Sterne", SPARKS = "Funken", RAINBOW = "Regenbogen";

    private String extra = PETALS;
    private float extraAmount = 8f;
    private float critMultiplier = 2f;
    private boolean alwaysCrits = false;
    private boolean alwaysSharpness = false;
    private boolean noExplosions = false;
    private float explosionSize = 100f, size = 100f;

    public ParticleChanger() {
        super("ParticleChanger", "Eigene Partikel bei jedem Schlag, Größe aller Partikel und Explosionen kleiner oder aus", ModuleCategory.RENDER);
    }

    public static ParticleChanger active() {
        var client = dev.crystal.client.CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(ParticleChanger.class);
    }

    public boolean hides(ParticleType<?> type) { return noExplosions && PerformanceMode.explosion(type); }

    /** How big particles of this kind are drawn; 1 is the game's own size. */
    public float scale(ParticleType<?> type) { return (PerformanceMode.explosion(type) ? explosionSize : size) / 100f; }

    public void onAttack(Entity target) {
        if (!(target instanceof LivingEntity)) return;
        Minecraft mc = Minecraft.getInstance();
        // Vanilla already emits one set on a real crit; this adds the extra ones.
        int crits = Math.round(critMultiplier) - 1 + (alwaysCrits ? 1 : 0);
        for (int i = 0; i < crits; i++) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
        var random = target.level().getRandom();
        for (int i = 0; i < (NONE.equals(extra) ? 0 : Math.round(extraAmount)); i++) {
            // All over the body, drifting off it.
            double a = random.nextDouble() * Math.PI * 2, r = target.getBbWidth() * 0.6;
            dev.crystal.client.util.OwnParticles.add(extraParticle(random.nextFloat()), target.getX() + Math.cos(a) * r,
                    target.getY() + target.getBbHeight() * (0.25 + random.nextDouble() * 0.7), target.getZ() + Math.sin(a) * r,
                    Math.cos(a) * 0.06, 0.05 + random.nextDouble() * 0.06, Math.sin(a) * 0.06);
        }
        if (alwaysSharpness) {
            for (int i = 0; i < Math.max(1, Math.round(critMultiplier)); i++) {
                mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
            }
        }
    }

    private ParticleOptions extraParticle(float hue) {
        return switch (extra) {
            case HEARTS -> ParticleTypes.HEART;
            case FLAMES -> ParticleTypes.FLAME;
            case SOULS -> ParticleTypes.SOUL_FIRE_FLAME;
            case STARS -> ParticleTypes.END_ROD;
            case SPARKS -> ParticleTypes.FIREWORK;
            case RAINBOW -> new DustParticleOptions(ColorUtil.hsbToRgb(hue, 0.75f, 1f), 1f);
            default -> ParticleTypes.CHERRY_LEAVES;
        };
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Explosionen aus", () -> noExplosions, v -> noExplosions = v, false),
                new SliderSetting("Explosionsgröße", () -> explosionSize, v -> explosionSize = v, 10f, 200f, 5f, 0),
                new SliderSetting("Partikelgröße", () -> size, v -> size = v, 20f, 300f, 5f, 0),
                new EnumSetting("Eigene Partikel", () -> extra, v -> extra = v, List.of(PETALS, HEARTS, FLAMES, SOULS, STARS, SPARKS, RAINBOW, NONE)),
                new SliderSetting("Menge", () -> extraAmount, v -> extraAmount = v, 2f, 30f, 2f, 0),
                new SliderSetting("Multiplier", () -> critMultiplier, v -> critMultiplier = v, 1f, 5f, 1f, 0),
                new BooleanSetting("Crits On Every Hit", () -> alwaysCrits, v -> alwaysCrits = v, false),
                new BooleanSetting("Sharpness On Every Hit", () -> alwaysSharpness, v -> alwaysSharpness = v, false));
    }
}
