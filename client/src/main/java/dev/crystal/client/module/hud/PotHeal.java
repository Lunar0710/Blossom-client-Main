package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;

/**
 * How well your splash healing potions hit yourself: the hearts the last one gave, and how much of what
 * was possible all of them gave together. What was possible is the potion's full strength, or less when
 * less was missing.
 */
public class PotHeal extends HudModule {

    /** A throw that has not healed yet. */
    private record Throw(long tick, int strength) {}

    /** After this many ticks without healing, the potion missed. */
    private static final int MISSED = 40;

    private final ArrayDeque<Throw> flying = new ArrayDeque<>();
    private Player seen;
    private long tick, shownAt;
    private int lastPots, lastStrength, throwsDone;
    private float lastHealth, last, lastPossible, healed, possible;
    private boolean average = true;
    private float hideAfter = 15f;

    public PotHeal() {
        super("Pot-Treffer", "Wie viel deine geworfenen Heiltränke dir wirklich bringen", 265, 156);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        if (!isEnabled() || mc.player == null) {
            seen = null;
            return;
        }
        // Another life or world: what was in the air before no longer counts.
        if (seen != mc.player) {
            seen = mc.player;
            forget();
            lastPots = pots(mc.player);
            lastHealth = mc.player.getHealth();
        }
        boolean throwing = mc.screen == null && !mc.options.keyDrop.isDown() && (mc.options.keyUse.isDown() || mc.player.swinging);
        step(pots(mc.player), Math.max(strength(mc.player.getMainHandItem()), strength(mc.player.getOffhandItem())), throwing,
                mc.player.getHealth(), mc.player.getMaxHealth());
    }

    /** One tick; on its own so that the test can play a fight through it. */
    public void step(int pots, int strength, boolean throwing, float health, float max) {
        tick++;
        if (throwing && pots == lastPots - 1 && lastStrength > 0) flying.add(new Throw(tick, lastStrength));
        float gain = health - lastHealth, missing = max - lastHealth;
        // Natural healing comes in steps of at most one.
        if (gain > 1.01f && !flying.isEmpty()) count(gain, Math.min(flying.poll().strength, missing));
        else if (!flying.isEmpty() && tick - flying.peek().tick > MISSED) {
            Throw gone = flying.poll();
            // With full health there was nothing to heal, so it didn't miss either.
            if (missing > 1f) count(0, Math.min(gone.strength, missing));
        }
        lastPots = pots;
        lastStrength = strength;
        lastHealth = health;
    }

    private void count(float gain, float could) {
        last = Math.min(gain, could);
        lastPossible = could;
        healed += last;
        possible += could;
        throwsDone++;
        shownAt = System.currentTimeMillis();
    }

    public void forget() {
        flying.clear();
        throwsDone = 0;
        healed = possible = last = lastPossible = 0;
        lastStrength = 0;
    }

    private static int pots(Player player) {
        int n = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (strength(inventory.getItem(i)) > 0) n += inventory.getItem(i).getCount();
        return n;
    }

    /** What a splash potion of healing gives at best, in half hearts; 0 for everything else. */
    private static int strength(ItemStack stack) {
        if (!stack.is(Items.SPLASH_POTION)) return 0;
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return 0;
        return contents.is(Potions.STRONG_HEALING) ? 8 : contents.is(Potions.HEALING) ? 4 : 0;
    }

    /** Green, yellow or red for how good the last one was. */
    @Override
    public Integer valueColor() {
        if (throwsDone == 0 || lastPossible <= 0) return null;
        float good = last / lastPossible;
        return good >= 0.8f ? 0xFF4ADE80 : good >= 0.5f ? 0xFFE8C547 : 0xFFE5484D;
    }

    @Override
    public String getText() {
        if (throwsDone == 0 || hideAfter > 0 && System.currentTimeMillis() - shownAt > hideAfter * 1000) return "";
        String text = last <= 0 ? "Pot: daneben" : "Pot: +" + String.format(Locale.ROOT, "%.1f", last / 2) + " ♥";
        return average && throwsDone > 1 ? text + "  Ø " + Math.round(healed / possible * 100) + "%" : text;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Durchschnitt zeigen", () -> average, v -> average = v, true),
                new SliderSetting("Ausblenden nach (s)", () -> hideAfter, v -> hideAfter = v, 0f, 60f, 1f, 0));
    }
}
