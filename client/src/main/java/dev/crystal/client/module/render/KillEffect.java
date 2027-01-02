package dev.crystal.client.module.render;

import java.util.function.Consumer;
import java.util.ArrayList;
import net.minecraft.core.particles.DustParticleOptions;
import dev.crystal.client.util.ColorUtil;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Kill effect: a burst where an opponent you were fighting falls
 * (CombatTracker decides that). Only you see it; nothing is sent anywhere.
 */
public class KillEffect extends Module {

    private static final String PETALS = "Kirschblüten", RAINBOW = "Regenbogen";
    private static final List<String> STYLES = List.of("Totem", PETALS, RAINBOW, "Funken", "Seelen", "Herzen", "Flammen", "Sterne");
    private static final String BURST = "Explosion", HELIX = "Spirale", WAVE = "Welle", FOUNTAIN = "Fontäne", BLOOM = "Blüte";

    /** One that is still playing: where, how tall the opponent was and how many ticks it has run. */
    private static final class Show {
        final double x, y, z, height;
        int age;
        Show(LivingEntity of) { x = of.getX(); y = of.getY(); z = of.getZ(); height = of.getBbHeight(); }
    }

    private final List<Show> playing = new ArrayList<>();
    private final Consumer<TickEvent> tickListener = e -> tick();

    private String style = "Totem", form = BURST;
    private boolean sound = true;
    private float amount = 60f;

    public KillEffect() {
        super("KillEffect", "Partikel an der Stelle, an der dein Gegner stirbt, in fünf Formen", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() { CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener); }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        playing.clear();
    }

    /** {@code part}: where in the figure it sits (0 to 1), which the rainbow takes its hue from. */
    private ParticleOptions particle(double part) {
        return switch (style) {
            case "Funken" -> ParticleTypes.FIREWORK;
            case "Seelen" -> ParticleTypes.SOUL_FIRE_FLAME;
            case "Flammen" -> ParticleTypes.FLAME;
            case "Sterne" -> ParticleTypes.END_ROD;
            case "Herzen" -> ParticleTypes.HEART;
            case PETALS -> ParticleTypes.CHERRY_LEAVES;
            case RAINBOW -> new DustParticleOptions(ColorUtil.hsbToRgb((float) part, 0.75f, 1f), 1.3f);
            default -> ParticleTypes.TOTEM_OF_UNDYING;
        };
    }

    /** From CombatTracker when a fight ends with the opponent dead. */
    public void play(LivingEntity opponent) {
        if (mc.level == null) return;
        Show show = new Show(opponent);
        if (sound) mc.level.playLocalSound(show.x, show.y, show.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8f, 1.2f, false);
        if (!BURST.equals(form)) { playing.add(show); return; }
        var random = mc.level.getRandom();
        int count = Math.round(amount);
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2, up = random.nextDouble() * 0.6;
            put(i / (double) count, show.x, show.y + show.height / 2, show.z, Math.cos(a) * 0.35, 0.1 + up, Math.sin(a) * 0.35);
        }
    }

    private void tick() {
        if (playing.isEmpty()) return;
        if (mc.level == null) { playing.clear(); return; }
        int ticks = WAVE.equals(form) ? 10 : BLOOM.equals(form) ? 16 : 24, each = Math.max(2, Math.round(amount / ticks * 2));
        var random = mc.level.getRandom();
        for (Show s : playing) {
            double done = s.age / (double) ticks;
            for (int i = 0; i < each; i++) {
                double part = i / (double) each;
                if (WAVE.equals(form)) {
                    // A ring on the ground, running outwards.
                    double a = (part + random.nextDouble() / each) * Math.PI * 2, r = 0.4 + done * 3.2;
                    put(part, s.x + Math.cos(a) * r, s.y + 0.15, s.z + Math.sin(a) * r, Math.cos(a) * 0.08, 0.03, Math.sin(a) * 0.08);
                } else if (BLOOM.equals(form)) {
                    // Five petals on the ground that open outwards, and the loose ones rising from the middle.
                    double a = (part + random.nextDouble() / each) * Math.PI * 2, r = (0.35 + done * 2.6) * (0.25 + 0.75 * Math.abs(Math.cos(a * 2.5)));
                    if (i % 4 != 0) put(part, s.x + Math.cos(a) * r, s.y + 0.12 + done * 0.25, s.z + Math.sin(a) * r, Math.cos(a) * 0.02, 0.015, Math.sin(a) * 0.02);
                    else put(part, s.x + random.nextGaussian() * 0.25, s.y + 0.3 + done * s.height, s.z + random.nextGaussian() * 0.25, Math.cos(a) * 0.05, 0.12, Math.sin(a) * 0.05);
                } else if (FOUNTAIN.equals(form)) {
                    double a = random.nextDouble() * Math.PI * 2, out = 0.05 + random.nextDouble() * 0.1;
                    put((done + part * 0.3) % 1, s.x, s.y + 0.2, s.z, Math.cos(a) * out, 0.35 + random.nextDouble() * 0.25, Math.sin(a) * out);
                } else {
                    // Two strands winding up around where the opponent stood.
                    double at = done + part / ticks, a = at * Math.PI * 5 + (i % 2) * Math.PI, r = 0.9 - at * 0.45;
                    put(at % 1, s.x + Math.cos(a) * r, s.y + at * (s.height + 0.9), s.z + Math.sin(a) * r, 0, 0.02, 0);
                }
            }
            s.age++;
        }
        playing.removeIf(s -> s.age >= ticks);
    }

    private void put(double part, double x, double y, double z, double vx, double vy, double vz) {
        dev.crystal.client.util.OwnParticles.add(particle(part), x, y, z, vx, vy, vz);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Stil", () -> style, v -> style = STYLES.contains(v) ? v : "Totem", STYLES),
                new EnumSetting("Form", () -> form, v -> form = v, List.of(BURST, HELIX, WAVE, FOUNTAIN, BLOOM)),
                new SliderSetting("Menge", () -> amount, v -> amount = v, 20f, 200f, 10f, 0),
                new BooleanSetting("Ton", () -> sound, v -> sound = v, true));
    }
}
