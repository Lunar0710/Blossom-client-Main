package dev.crystal.client.module.player;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Totem pops: how many totems each player has used up since their last
 * death, for crystal PvP. Shown after the name in their nametag and as a
 * chat line when it happens. The game tells every client about a used totem
 * (entity event 35) and a death (event 3); MixinLivingEntityEvents passes
 * both here.
 *
 * Also the pop itself, small: the totem flying at the screen
 * (MixinTotemAnimation) and its particles (MixinParticleEngine) hide less of
 * the fight.
 */
public class TotemPops extends Module {

    private static final Map<UUID, Integer> POPS = new HashMap<>();

    private boolean inNametag = true;
    private boolean inChat = true;
    private boolean selfAlert = true;

    private static final String MIDDLE = "Mitte", LOWER = "Unter dem Fadenkreuz", BOTTOM = "Ganz unten";
    private boolean small = true;
    private float size = 35f;
    private String place = MIDDLE;
    private float particles = 40f, particleSize = 60f;

    public TotemPops() {
        super("TotemPops", "Zählt die Totems jedes Spielers seit seinem letzten Tod und macht den Totem-Effekt klein", ModuleCategory.PLAYER);
    }

    private static TotemPops active() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(TotemPops.class);
    }

    private static TotemPops small() {
        TotemPops module = active();
        return module != null && module.small ? module : null;
    }

    /** How big the totem on the screen is drawn: 1 as the game has it, 0 not at all. */
    public static float animationSize() {
        TotemPops module = small();
        return module == null ? 1f : module.size / 100f;
    }

    /** How far below the middle it is: 0 in the middle, 1 at the bottom edge. */
    public static float animationDrop() {
        TotemPops module = small();
        return module == null ? 0f : module.drop();
    }

    /** Whether it comes along the middle of the screen instead of from a random side. */
    public static boolean fliesStraight() { return small() != null; }

    private float drop() { return switch (place) { case LOWER -> 0.35f; case BOTTOM -> 0.62f; default -> 0f; }; }

    /** Whether this one of a totem's particles is left out. */
    public static boolean skipsParticle() {
        TotemPops module = small();
        return module != null && java.util.concurrent.ThreadLocalRandom.current().nextFloat() * 100f >= module.particles;
    }

    public static float particleScale() {
        TotemPops module = small();
        return module == null ? 1f : module.particleSize / 100f;
    }

    /** The menu's preview: the totem where and as big as it comes, around a crosshair. */
    public void drawSample(net.minecraft.client.gui.GuiGraphics ctx, int x1, int y1, int x2, int y2) {
        int cx = (x1 + x2) / 2, cy = (y1 + y2) / 2, h = y2 - y1;
        float t = System.currentTimeMillis() % 2200 / 1400f, grow = t >= 1f ? 0f : (float) Math.sin(t * Math.PI);
        float scale = h * 0.55f * (small ? size / 100f : 1f) * grow / 16f;
        java.util.Random random = new java.util.Random(7);
        for (int i = 0; i < 60 && t < 1.4f; i++) {
            double angle = random.nextDouble() * Math.PI * 2, far = (0.1 + random.nextDouble() * 0.5) * h * Math.min(1f, t * 1.3f);
            boolean gone = small && random.nextFloat() * 100f >= particles;
            if (gone) continue;
            int px = cx + (int) (Math.cos(angle) * far * 1.6), py = cy + (int) (Math.sin(angle) * far + t * t * h * 0.12);
            int s = Math.max(1, Math.round(4 * (small ? particleSize / 100f : 1f)));
            ctx.fill(px, py, px + s, py + s, i % 3 == 0 ? 0xFFF2E15A : 0xFF6FCB4A);
        }
        if (scale > 0.02f) {
            ctx.pose().pushMatrix();
            ctx.pose().translate(cx, cy + (small ? drop() : 0f) * h / 2f);
            ctx.pose().scale(scale, scale);
            ctx.renderItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), -8, -8);
            ctx.pose().popMatrix();
        }
        ctx.fill(cx - 4, cy, cx + 5, cy + 1, 0xFFFFFFFF);
        ctx.fill(cx, cy - 4, cx + 1, cy + 5, 0xFFFFFFFF);
    }

    /** From the entity event: a totem was used (35) or the entity died (3). */
    public static void onEntityEvent(LivingEntity entity, byte id) {
        if (!(entity instanceof Player player) || (id != 35 && id != 3)) return;
        TotemPops module = active();
        UUID uuid = player.getUUID();
        if (id == 35) {
            int pops = POPS.merge(uuid, 1, Integer::sum);
            // Your own totem: how many are left is the number that matters now.
            Minecraft mc = Minecraft.getInstance();
            if (module != null && module.selfAlert && player == mc.player) {
                int left = 0;
                var inventory = mc.player.getInventory();
                for (int i = 0; i < inventory.getContainerSize(); i++) {
                    var stack = inventory.getItem(i);
                    if (stack.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) left += stack.getCount();
                }
                mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal("Totem! Noch " + left + " übrig").withStyle(left <= 1 ? ChatFormatting.RED : ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            }
            if (module != null && module.inChat) module.say(player.getName().getString() + " hat "
                    + (pops == 1 ? "ein Totem" : pops + " Totems") + " verloren", ChatFormatting.GOLD);
        } else {
            Integer pops = POPS.remove(uuid);
            if (module != null && module.inChat && pops != null && pops > 0) {
                module.say(player.getName().getString() + " ist nach " + (pops == 1 ? "einem Totem" : pops + " Totems") + " gestorben", ChatFormatting.RED);
            }
        }
    }

    private void say(String text, ChatFormatting color) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal(text).withStyle(color), false);
    }

    /** The player's name with " -3" after it once they have popped a totem. */
    public static Component decorate(Component name, Player player) {
        TotemPops module = active();
        Integer pops = POPS.get(player.getUUID());
        if (module == null || !module.inNametag || pops == null || pops == 0) return name;
        MutableComponent text = name.copy();
        text.append(dev.crystal.client.util.Lang.literal(" -" + pops).withStyle(ChatFormatting.GOLD));
        return text;
    }

    /** A new world or server starts counting from zero. */
    public static void reset() {
        POPS.clear();
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Kleine Totem-Pops", () -> small, v -> small = v, true),
                new SliderSetting("Größe auf dem Bildschirm", () -> size, v -> size = v, 0f, 100f, 5f, 0),
                new EnumSetting("Position", () -> place, v -> place = v, List.of(MIDDLE, LOWER, BOTTOM)),
                new SliderSetting("Partikelmenge", () -> particles, v -> particles = v, 0f, 100f, 5f, 0),
                new SliderSetting("Partikelgröße", () -> particleSize, v -> particleSize = v, 20f, 100f, 5f, 0),
                new BooleanSetting("Im Namensschild", () -> inNametag, v -> inNametag = v, true),
                new BooleanSetting("Im Chat melden", () -> inChat, v -> inChat = v, true),
                new BooleanSetting("Eigene Totems warnen", () -> selfAlert, v -> selfAlert = v, true));
    }
}
