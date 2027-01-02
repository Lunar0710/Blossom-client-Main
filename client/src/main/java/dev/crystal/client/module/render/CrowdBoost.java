package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.Lite;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Full lobbies: only the nearest players are drawn with everything they wear and hold. The ones behind
 * them stay, every one with skin and armour, but without cape, cosmetics, second skin layer, held items and shadow,
 * which cost more than the player and are a few pixels at that distance. While you zoom in, all of them are whole.
 *
 * Hooked in MixinEntityRenderer (names), MixinCrowdPlayer, MixinCrowdHands and MixinCrowdShadow.
 */
public class CrowdBoost extends Module {

    /** This many: no limit. */
    private static final float ALL = 100f;

    private static CrowdBoost active;

    private float whole = 10f, always = 12f, names = 30f;
    private boolean noCosmetics = true, noLayer = true, noItems = true, noShadow = true, noArmor = false;

    private final Consumer<TickEvent> tick = e -> measure(e.getClient());
    /** Squared: players further away than this are drawn simpler, names further away than that not at all. */
    private double reach = Double.MAX_VALUE, nameReach = Double.MAX_VALUE;
    private int ticks;
    private double[] distances = new double[128];

    public CrowdBoost() {
        super("CrowdBoost", "Mehr FPS in vollen Lobbys: nur die nächsten Spieler haben alle Details, alle anderen bleiben einfacher zu sehen", ModuleCategory.RENDER);
        if (Lite.ON) setEnabled(true);
    }

    @Override
    public void onEnable() {
        active = this;
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tick);
    }

    @Override
    public void onDisable() {
        if (active == this) active = null;
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tick);
        reach = nameReach = Double.MAX_VALUE;
    }

    private void measure(Minecraft mc) {
        if (mc.level == null || mc.player == null || ++ticks % 5 != 0) return;
        Zoom zoom = CrystalClient.getInstance().getModuleManager().getEnabled(Zoom.class);
        if (zoom != null && zoom.isZooming() || mc.player.isScoping()) {
            reach = nameReach = Double.MAX_VALUE;
            return;
        }
        measure(mc.level.players(), mc.getCameraEntity() == null ? mc.player : mc.getCameraEntity());
    }

    private void measure(List<? extends Player> players, Entity eye) {
        int n = 0;
        for (Player player : players) {
            if (player == eye) continue;
            if (n == distances.length) distances = Arrays.copyOf(distances, n * 2);
            distances[n++] = player.distanceToSqr(eye);
        }
        Arrays.sort(distances, 0, n);
        reach = reach(n, whole, reach);
        nameReach = reach(n, names, nameReach);
    }

    private double reach(int n, float most, double before) {
        int keep = Math.round(most);
        if (most >= ALL || n <= keep) return Double.MAX_VALUE;
        double now = Math.max(always * always, (distances[keep - 1] + distances[keep]) / 2);
        // A little slack, or the ones at the edge would flicker while they walk.
        return now < before && now > before * 0.8 ? before : now;
    }

    /** The one that is on when a player this far from the camera (squared blocks) is drawn simpler, or null. */
    private static CrowdBoost at(double distanceSq) { return active != null && distanceSq > active.reach ? active : null; }

    public static boolean hidesName(double distanceSq) { return active != null && distanceSq > active.nameReach; }

    public static boolean hidesCosmetics(double distanceSq) {
        CrowdBoost boost = at(distanceSq);
        return boost != null && boost.noCosmetics;
    }

    public static boolean hidesLayer(double distanceSq) {
        CrowdBoost boost = at(distanceSq);
        return boost != null && boost.noLayer;
    }

    public static boolean hidesItems(double distanceSq) {
        CrowdBoost boost = at(distanceSq);
        return boost != null && boost.noItems;
    }

    public static boolean hidesShadow(double distanceSq) {
        CrowdBoost boost = at(distanceSq);
        return boost != null && boost.noShadow;
    }

    /** Takes off what a player this far away goes without. */
    public static void simplify(AvatarRenderState state) {
        CrowdBoost boost = at(state.distanceToCameraSq);
        if (boost == null) return;
        if (boost.noCosmetics) {
            state.showCape = false;
            state.parrotOnLeftShoulder = null;
            state.parrotOnRightShoulder = null;
            state.arrowCount = 0;
            state.stingerCount = 0;
        }
        if (boost.noLayer) {
            state.showHat = state.showJacket = false;
            state.showLeftPants = state.showRightPants = false;
            state.showLeftSleeve = state.showRightSleeve = false;
        }
        if (boost.noItems) {
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
        }
        if (boost.noArmor) {
            state.headEquipment = state.chestEquipment = net.minecraft.world.item.ItemStack.EMPTY;
            state.legsEquipment = state.feetEquipment = net.minecraft.world.item.ItemStack.EMPTY;
        }
    }

    /** For the world test: as if these were all the players there are; null when the right ones are whole. */
    public String selfTest(List<? extends Player> players, Entity eye) {
        measure(players, eye);
        double first = distances[0], last = distances[players.size() - 1];
        if (hidesItems(first) || hidesName(first)) return "the nearest is not whole";
        if (players.size() > whole && (!hidesItems(last) || !hidesCosmetics(last))) return "the furthest is whole";
        if (players.size() > names && !hidesName(last)) return "the furthest has a name";
        return null;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Volle Details für die nächsten Spieler (100 = alle)", () -> whole, v -> whole = v, 1f, ALL, 1f, 0),
                new SliderSetting("Immer volle Details bis (Blöcke)", () -> always, v -> always = v, 4f, 64f, 1f, 0),
                new SliderSetting("Höchstens Namen (100 = alle)", () -> names, v -> names = v, 1f, ALL, 1f, 0),
                new BooleanSetting("Ferne ohne Umhang und Cosmetics", () -> noCosmetics, v -> noCosmetics = v, true),
                new BooleanSetting("Ferne ohne zweite Skin-Schicht", () -> noLayer, v -> noLayer = v, true),
                new BooleanSetting("Ferne ohne Items in der Hand", () -> noItems, v -> noItems = v, true),
                new BooleanSetting("Ferne ohne Schatten", () -> noShadow, v -> noShadow = v, true),
                new BooleanSetting("Ferne ohne Rüstung", () -> noArmor, v -> noArmor = v, false));
    }
}
