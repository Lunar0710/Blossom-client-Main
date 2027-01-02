package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * A glowing figure that rises where a player used up a totem or died. Only on your own screen.
 * Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}.
 */
public class PopGhost extends Module {

    private static final String BOTH = "Fläche und Linien", FILL = "Nur Fläche", LINES = "Nur Linien";

    /** The figure's boxes in model pixels, 32 high: x, y, z of the lower corner, then width, height, depth. */
    public static final float[][] PARTS = {
            {-4, 24, -4, 8, 8, 8}, {-4, 12, -2, 8, 12, 4},
            {-8, 12, -2, 4, 12, 4}, {4, 12, -2, 4, 12, 4},
            {-4, 0, -2, 4, 12, 4}, {0, 0, -2, 4, 12, 4}};

    public record Ghost(double x, double y, double z, float yaw, float height, boolean death, long born) {}

    private final List<Ghost> ghosts = new ArrayList<>();

    private String style = BOTH;
    private int color = 0xFFFF4FAB, deathColor = 0xFFE5484D;
    private boolean rainbow = false, self = false, onDeath = true;
    private float seconds = 1.5f, rise = 1.2f, fill = 35f, width = 2f, grow = 0f;

    public PopGhost() {
        super("Totem-Geist", "Wo jemand ein Totem verliert oder stirbt, steigt eine leuchtende Figur auf. Nur du siehst sie", ModuleCategory.RENDER);
    }

    @Override
    public void onDisable() { ghosts.clear(); }

    /** From the entity event: a totem was used (35) or the entity died (3). */
    public static void onEntityEvent(LivingEntity entity, byte id) {
        CrystalClient client = CrystalClient.getInstance();
        PopGhost module = client == null ? null : client.getModuleManager().getEnabled(PopGhost.class);
        if (module == null || !(entity instanceof Player) || id != 35 && (id != 3 || !module.onDeath)) return;
        if (entity == net.minecraft.client.Minecraft.getInstance().player && !module.self) return;
        module.add(entity, id == 3);
    }

    public void add(LivingEntity entity, boolean death) {
        ghosts.add(new Ghost(entity.getX(), entity.getY(), entity.getZ(), entity.yBodyRot, entity.getBbHeight(), death, System.currentTimeMillis()));
        if (ghosts.size() > 24) ghosts.removeFirst();
    }

    /** Those still to be seen. */
    public List<Ghost> ghosts() {
        long now = System.currentTimeMillis();
        ghosts.removeIf(g -> now - g.born > lifeMs());
        return ghosts;
    }

    public float lifeMs() { return seconds * 1000f; }
    public float getRise() { return rise; }
    public float getGrow() { return grow / 100f; }
    public float getWidth() { return width; }
    public float getFill() { return LINES.equals(style) ? 0f : fill / 100f; }
    public boolean hasLines() { return !FILL.equals(style); }

    /** {@code up}: 0 at the feet, 1 at the head. */
    public int colorAt(boolean death, float up) {
        if (rainbow) return 0xFF000000 | ColorUtil.hsbToRgb((up * 0.4f + System.currentTimeMillis() % 3000 / 3000f) % 1f, 0.7f, 1f);
        return 0xFF000000 | (death ? deathColor : color);
    }

    /** For the menu: the figure from the front, rising and fading. */
    public void drawSample(GuiGraphics ctx, int cx, int cy) {
        float age = System.currentTimeMillis() % (long) (lifeMs() + 500) / lifeMs();
        if (age >= 1f) return;
        float px = 1.7f * (1f + getGrow() * age), left = 1f - age;
        int foot = cy + 26 - Math.round(age * rise * 14);
        for (float[] p : PARTS) {
            int x1 = cx + Math.round(p[0] * px), x2 = cx + Math.round((p[0] + p[3]) * px), y1 = foot - Math.round((p[1] + p[4]) * px), y2 = foot - Math.round(p[1] * px);
            int c = colorAt(false, p[1] / 32f);
            if (getFill() > 0f) ctx.fill(x1, y1, x2, y2, ColorUtil.scaleAlpha(c, getFill() * left));
            if (!hasLines()) continue;
            int line = ColorUtil.scaleAlpha(c, left);
            ctx.fill(x1, y1, x2, y1 + 1, line);
            ctx.fill(x1, y2 - 1, x2, y2, line);
            ctx.fill(x1, y1, x1 + 1, y2, line);
            ctx.fill(x2 - 1, y1, x2, y2, line);
        }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Stil", () -> style, v -> style = v, List.of(BOTH, FILL, LINES)),
                new ColorSetting("Farbe", () -> color, v -> color = v, 0xFFFF4FAB),
                new ColorSetting("Farbe beim Tod", () -> deathColor, v -> deathColor = v, 0xFFE5484D),
                new BooleanSetting("Regenbogen", () -> rainbow, v -> rainbow = v, false),
                new BooleanSetting("Auch beim Tod", () -> onDeath, v -> onDeath = v, true),
                new BooleanSetting("Auch bei dir", () -> self, v -> self = v, false),
                new SliderSetting("Dauer (s)", () -> seconds, v -> seconds = v, 0.5f, 5f, 0.1f, 1),
                new SliderSetting("Steigt (Blöcke)", () -> rise, v -> rise = v, 0f, 4f, 0.1f, 1),
                new SliderSetting("Wächst (%)", () -> grow, v -> grow = v, 0f, 100f, 5f, 0),
                new SliderSetting("Füllung (%)", () -> fill, v -> fill = v, 5f, 100f, 5f, 0),
                new SliderSetting("Liniendicke", () -> width, v -> width = v, 1f, 6f, 0.5f, 1));
    }
}
