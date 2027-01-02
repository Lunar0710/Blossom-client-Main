package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Particles behind you as you walk, and a ring where you land. Only on your own screen; nothing is sent. */
public class Trail extends Module {

    private static final String PETALS = "Kirschblüten", RAINBOW = "Regenbogen", OWN = "Eigene Farbe";
    private static final List<String> STYLES = List.of(PETALS, RAINBOW, OWN, "Herzen", "Flammen", "Seelen", "Sterne", "Noten");
    private static final String ALWAYS = "Immer", SPRINT = "Nur beim Sprinten", AIR = "Nur in der Luft";

    private final Consumer<TickEvent> tickListener = e -> tick();

    private String style = PETALS, when = ALWAYS;
    private int color = 0xFFFF4FAB;
    private float amount = 3f, size = 1f, ringSize = 1.2f;
    private boolean ring = true;

    private double lastX, lastY, lastZ, highest;
    private boolean known, wasOnGround = true;
    private int ticks, shown;

    /** For the smoke test: how many particles the trail has left so far. */
    public int shown() { return shown; }

    public Trail() {
        super("Trail", "Partikel hinter dir beim Laufen und ein Ring, wo du landest. Nur du siehst sie", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() {
        known = false;
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() { CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener); }

    private ParticleOptions particle(double part) {
        return switch (style) {
            case RAINBOW -> new DustParticleOptions(ColorUtil.hsbToRgb((float) (part - Math.floor(part)), 0.75f, 1f), size);
            case OWN -> new DustParticleOptions(color & 0xFFFFFF, size);
            case "Herzen" -> ParticleTypes.HEART;
            case "Flammen" -> ParticleTypes.FLAME;
            case "Seelen" -> ParticleTypes.SOUL_FIRE_FLAME;
            case "Sterne" -> ParticleTypes.END_ROD;
            case "Noten" -> ParticleTypes.NOTE;
            default -> ParticleTypes.CHERRY_LEAVES;
        };
    }

    private void tick() {
        var player = mc.player;
        if (player == null || mc.level == null || player.isSpectator()) { known = false; return; }
        double x = player.getX(), y = player.getY(), z = player.getZ(), dx = x - lastX, dy = y - lastY, dz = z - lastZ, way = dx * dx + dy * dy + dz * dz;
        boolean ground = player.onGround();
        // A first look, or a teleport: nothing to draw a line along.
        if (known && way < 100) {
            ticks++;
            boolean wanted = SPRINT.equals(when) ? player.isSprinting() : !AIR.equals(when) || !ground;
            if (wanted && way > 0.006 && !player.isInvisible()) {
                var random = mc.level.getRandom();
                int count = Math.round(amount);
                for (int i = 0; i < count; i++) {
                    double back = (i + random.nextDouble()) / count;
                    // Petals are gone once they touch the ground: they start higher and sail down.
                    double up = PETALS.equals(style) ? 0.5 + random.nextDouble() * 0.9 : 0.12 + random.nextDouble() * 0.2;
                    // Always: you asked for it, also with the game's particles on "minimal" as in Lite.
                    dev.crystal.client.util.OwnParticles.add(particle(ticks / 40.0 + back * 0.02), x - dx * back + (random.nextDouble() - 0.5) * 0.35, y - dy * back + up,
                            z - dz * back + (random.nextDouble() - 0.5) * 0.35, 0, 0.01, 0);
                    shown++;
                }
            }
            if (ring && ground && !wasOnGround && highest - y > 0.9) land(x, y, z, Math.min(2.2, 0.8 + (highest - y) * 0.15));
        }
        highest = ground ? y : Math.max(known ? highest : y, y);
        wasOnGround = ground;
        lastX = x;
        lastY = y;
        lastZ = z;
        known = true;
    }

    private void land(double x, double y, double z, double power) {
        int dots = Math.round(18 * ringSize);
        for (int i = 0; i < dots; i++) {
            double part = i / (double) dots, a = part * Math.PI * 2, r = 0.45 * ringSize;
            dev.crystal.client.util.OwnParticles.add(particle(part), x + Math.cos(a) * r, y + (PETALS.equals(style) ? 0.5 : 0.08), z + Math.sin(a) * r, Math.cos(a) * 0.09 * power, 0.01, Math.sin(a) * 0.09 * power);
        }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Stil", () -> style, v -> style = STYLES.contains(v) ? v : PETALS, STYLES),
                new ColorSetting("Eigene Farbe", () -> color, v -> color = v, 0xFFFF4FAB),
                new EnumSetting("Wann", () -> when, v -> when = v, List.of(ALWAYS, SPRINT, AIR)),
                new SliderSetting("Menge", () -> amount, v -> amount = v, 1f, 8f, 1f, 0),
                new SliderSetting("Größe (Farben)", () -> size, v -> size = v, 0.5f, 2.5f, 0.1f, 1),
                new BooleanSetting("Ring beim Landen", () -> ring, v -> ring = v, true),
                new SliderSetting("Größe des Rings", () -> ringSize, v -> ringSize = v, 0.6f, 2.5f, 0.1f, 1));
    }
}
