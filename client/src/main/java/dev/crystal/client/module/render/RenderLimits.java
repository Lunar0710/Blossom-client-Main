package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Render limits: things that pile up by the hundred on farms and in PvP
 * (dropped items, experience orbs, frames, armour stands, signs) are not drawn
 * beyond a distance per kind. Far away they are a few pixels at most, but
 * each still costs its share of every frame. In a crowd only the nearest items
 * and mobs are drawn, as many as set. Players, bosses and named mobs always are.
 * Hooked in MixinRenderLimits and MixinBlockEntityCulling.
 */
public class RenderLimits extends Module {

    protected float items = 48f;
    protected float orbs = 32f;
    protected float decorations = 64f;
    protected float signs = 48f;
    /** Floating texts, items and blocks that servers build lobbies out of; UNLIMITED: all of them. */
    protected float displays = UNLIMITED;
    /** The most items and mobs drawn at once; UNLIMITED: all of them. */
    protected float maxItems = UNLIMITED;
    protected float maxMobs = UNLIMITED;
    protected static final float UNLIMITED = 300f;

    /** Never nearer than this, squared: what can reach the player stays visible. */
    static final double CLOSE = 12 * 12;

    /** The enabled one, read for every entity in every frame. */
    private static RenderLimits active;
    public static RenderLimits active() { return active; }

    private final Consumer<TickEvent> tick = e -> measure(e.getClient());
    private double itemReach = Double.MAX_VALUE, mobReach = Double.MAX_VALUE;
    /** Nothing at all is left out nearer than this, squared: most entities end their question here. */
    private double near;
    private int ticks;
    private double[] distances = new double[256];

    public RenderLimits() {
        this("RenderLimits", "Zeichnet Items, Erfahrung, Rahmen und Schilder nur bis zu einer Entfernung");
    }

    protected RenderLimits(String name, String description) {
        super(name, description, ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() {
        // In Blossom Lite its tighter limits win when both are on.
        if (!(active instanceof LiteBoost)) active = this;
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tick);
    }

    @Override
    public void onDisable() {
        if (active == this) active = null;
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tick);
    }

    /** How far away the last item and the last mob are that still get drawn. */
    private void measure(net.minecraft.client.Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        // Four times a second is enough: nobody notices a mob at the edge a moment earlier or later.
        if (++ticks % 5 != 0) return;
        itemReach = reach(mc, false, maxItems, itemReach);
        mobReach = reach(mc, true, maxMobs, mobReach);
        float nearest = Math.min(Math.min(items, orbs), Math.min(decorations, displays));
        near = Math.min(nearest * nearest, Math.min(itemReach, mobReach));
    }

    private double reach(net.minecraft.client.Minecraft mc, boolean mobs, float most, double before) {
        if (most >= UNLIMITED) return Double.MAX_VALUE;
        int n = 0, keep = Math.round(most);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (mobs ? !isPlainMob(entity) : entity.getType() != net.minecraft.world.entity.EntityType.ITEM) continue;
            if (n == distances.length) distances = Arrays.copyOf(distances, n * 2);
            distances[n++] = entity.distanceToSqr(mc.player);
        }
        if (n <= keep) return Double.MAX_VALUE;
        Arrays.sort(distances, 0, n);
        double now = Math.max(CLOSE, distances[keep]);
        // A little slack, or the ones at the edge would flicker while they walk.
        return now < before && now > before * 0.8 ? before : now;
    }

    static boolean isThing(Entity entity) {
        EntityType<?> type = entity.getType();
        return type == net.minecraft.world.entity.EntityType.ITEM || type == net.minecraft.world.entity.EntityType.EXPERIENCE_ORB || isDecoration(type);
    }

    private static boolean isDecoration(EntityType<?> type) {
        return type == net.minecraft.world.entity.EntityType.ARMOR_STAND || type == net.minecraft.world.entity.EntityType.ITEM_FRAME
                || type == net.minecraft.world.entity.EntityType.GLOW_ITEM_FRAME || type == net.minecraft.world.entity.EntityType.PAINTING;
    }

    static boolean isPlainMob(Entity entity) {
        return entity instanceof net.minecraft.world.entity.Mob && !entity.hasCustomName()
                && entity.getType() != net.minecraft.world.entity.EntityType.ENDER_DRAGON && entity.getType() != net.minecraft.world.entity.EntityType.WITHER;
    }

    /** Whether an entity this far away (squared blocks) is left out. */
    public boolean hides(Entity entity, double distanceSq) {
        if (distanceSq <= near) return false;
        EntityType<?> type = entity.getType();
        float limit;
        if (type == net.minecraft.world.entity.EntityType.ITEM) {
            if (distanceSq > itemReach) return true;
            limit = items;
        }
        else if (type == net.minecraft.world.entity.EntityType.EXPERIENCE_ORB) limit = orbs;
        else if (isDecoration(type)) limit = decorations;
        else if (entity instanceof net.minecraft.world.entity.Display) {
            if (displays >= UNLIMITED) return false;
            limit = displays;
        }
        else return distanceSq > mobReach && isPlainMob(entity);
        return distanceSq > limit * limit;
    }

    /** Whether a sign, banner or head this far away (squared blocks) is left out. */
    public boolean hides(BlockEntity blockEntity, double distanceSq) { return isSign(blockEntity) && distanceSq > signs * signs; }

    static boolean isSign(BlockEntity blockEntity) {
        BlockEntityType<?> type = blockEntity.getType();
        return type == net.minecraft.world.level.block.entity.BlockEntityType.SIGN || type == net.minecraft.world.level.block.entity.BlockEntityType.HANGING_SIGN
                || type == net.minecraft.world.level.block.entity.BlockEntityType.BANNER || type == net.minecraft.world.level.block.entity.BlockEntityType.SKULL;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Items bis", () -> items, v -> items = v, 8f, 128f, 4f, 0),
                new SliderSetting("Erfahrung bis", () -> orbs, v -> orbs = v, 8f, 128f, 4f, 0),
                new SliderSetting("Rahmen, Bilder, Ständer bis", () -> decorations, v -> decorations = v, 16f, 128f, 4f, 0),
                new SliderSetting("Schilder, Banner, Köpfe bis", () -> signs, v -> signs = v, 16f, 128f, 4f, 0),
                new SliderSetting("Schwebende Texte und Deko bis (300 = alle)", () -> displays, v -> displays = v, 16f, UNLIMITED, 4f, 0),
                new SliderSetting("Höchstens Items (300 = alle)", () -> maxItems, v -> maxItems = v, 20f, UNLIMITED, 10f, 0),
                new SliderSetting("Höchstens Mobs (300 = alle)", () -> maxMobs, v -> maxMobs = v, 10f, UNLIMITED, 10f, 0));
    }
}
