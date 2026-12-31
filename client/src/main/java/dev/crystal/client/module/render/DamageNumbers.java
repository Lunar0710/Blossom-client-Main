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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;

/**
 * How much life a target lost, as a number that rises from it. Taken from the
 * health the server sends for it; servers that hide the health show nothing.
 * Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}.
 */
public class DamageNumbers extends Module {

    private static final String DAMAGE = "Schaden", HEARTS = "Herzen";
    /** How long after your last hit on it a target is still watched, for burning, crystals and poison. */
    private static final long WATCH_MS = 8000;

    /** One number in the air. {@code side}: which way it drifts, -1 to 1. */
    public record Number(double x, double y, double z, double side, String text, boolean heal, float strength, long born) {}

    private static final class Watched {
        final LivingEntity entity;
        float health;
        long until;
        Watched(LivingEntity entity) { this.entity = entity; health = entity.getHealth() + entity.getAbsorptionAmount(); }
    }

    private final Map<Integer, Watched> watched = new HashMap<>();
    private final List<Number> numbers = new ArrayList<>();
    private final Consumer<TickEvent> tickListener = e -> tick();

    private String unit = DAMAGE;
    private int color = 0xFFFFD34D, strong = 0xFFFF4B4B, healColor = 0xFF6FE08A;
    private float scale = 1.2f, seconds = 1f;
    private boolean heals = true, background = false;

    public DamageNumbers() {
        super("DamageNumbers", "Zeigt über deinem Ziel, wie viel Leben es gerade verloren hat", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() { CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener); }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        watched.clear();
        numbers.clear();
    }

    /** From CombatTracker: you swung at it. */
    public void watch(LivingEntity target) {
        watched.computeIfAbsent(target.getId(), id -> new Watched(target)).until = System.currentTimeMillis() + WATCH_MS;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        if (mc.level == null) { watched.clear(); numbers.clear(); return; }
        numbers.removeIf(n -> now - n.born > lifeMs());
        watched.values().removeIf(w -> {
            float health = w.entity.getHealth() + w.entity.getAbsorptionAmount(), lost = w.health - health;
            w.health = health;
            if (lost >= 0.25f || (heals && lost <= -0.5f && lost > -40f)) add(w.entity, lost, now);
            return now > w.until || w.entity.isRemoved() || w.entity.isDeadOrDying();
        });
    }

    private void add(LivingEntity at, float lost, long now) {
        double side = mc.level.getRandom().nextDouble() * 2 - 1;
        numbers.add(new Number(at.getX(), at.getY() + at.getBbHeight() * 0.8, at.getZ(), side, text(lost), lost < 0, Math.min(1f, Math.abs(lost) / 10f), now));
        if (numbers.size() > 24) numbers.removeFirst();
    }

    private String text(float lost) {
        float value = Math.abs(lost) / (HEARTS.equals(unit) ? 2f : 1f);
        String number = value >= 10f || value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
        return (lost < 0 ? "+" : "-") + number + (HEARTS.equals(unit) ? " ♥" : "");
    }

    public List<Number> numbers() { return numbers; }
    public float lifeMs() { return seconds * 1000f; }
    public float scale() { return scale; }
    public int background() { return background ? 0x70000000 : 0; }

    /** From your colour to the one for heavy hits, fading at the end. {@code age}: 0 to 1. */
    public int colorOf(boolean heal, float strength, float age) {
        int rgb = heal ? healColor : ColorUtil.mix(color, strong, strength);
        return ColorUtil.scaleAlpha(0xFF000000 | rgb, Math.max(0.05f, Math.min(1f, (1f - age) * 2.5f)));
    }

    /** The menu's preview: three hits and a heal, one after the other. */
    public void drawSample(net.minecraft.client.gui.GuiGraphics ctx, int cx, int cy) {
        float[] lost = {3.5f, 7f, 12f, -4f};
        long time = System.currentTimeMillis();
        for (int i = 0; i < lost.length; i++) {
            float age = ((time + i * 500L) % 2000) / 1000f;
            if (age >= 1f) continue;
            String text = text(lost[i]);
            ctx.pose().pushMatrix();
            ctx.pose().translate(cx + (i - 1.5f) * 14f * (0.6f + age), cy + 14 - age * 34f);
            ctx.pose().scale(scale * 1.2f, scale * 1.2f);
            ctx.drawString(mc.font, text, -mc.font.width(text) / 2, -4, colorOf(lost[i] < 0, Math.min(1f, Math.abs(lost[i]) / 10f), age), true);
            ctx.pose().popMatrix();
        }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Einheit", () -> unit, v -> unit = v, List.of(DAMAGE, HEARTS)),
                new ColorSetting("Farbe", () -> color, v -> color = v, 0xFFFFD34D),
                new ColorSetting("Farbe bei viel Schaden", () -> strong, v -> strong = v, 0xFFFF4B4B),
                new BooleanSetting("Heilung zeigen", () -> heals, v -> heals = v, true),
                new ColorSetting("Farbe der Heilung", () -> healColor, v -> healColor = v, 0xFF6FE08A),
                new SliderSetting("Größe", () -> scale, v -> scale = v, 0.5f, 3f, 0.1f, 1),
                new SliderSetting("Dauer (s)", () -> seconds, v -> seconds = v, 0.4f, 3f, 0.1f, 1),
                new BooleanSetting("Hintergrund", () -> background, v -> background = v, false));
    }
}
