package dev.crystal.client.module.player;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/**
 * A sound of your own for every hit that counted: it plays once the target flashes, so
 * swings the server refuses (or that fall into its hurt cooldown) stay silent.
 */
public class HitSound extends Module {

    private static final String SOUND_BOW = "Bow Hit";
    private static final String SOUND_ANVIL = "Anvil";
    private static final String SOUND_EXP = "Experience";
    private static final String SOUND_KNOCKBACK = "Knockback";
    private static final String SOUND_BELL = "Bell";
    private static final String SOUND_CRYSTAL = "Kristall";
    private static final String SOUND_CRIT = "Krit";

    private String sound = SOUND_KNOCKBACK;
    private float volume = 40f;
    private float pitch = 1.6f;
    private boolean climb = true, killSound = true;
    private long killHeard = System.currentTimeMillis();
    private boolean wasAttackPressed = false;
    private LivingEntity target;
    private int hurtBefore, ticksLeft;
    private final Consumer<TickEvent> tickListener = this::onTick;

    public HitSound() {
        super("HitSound", "Eigener Ton bei jedem Treffer", ModuleCategory.PLAYER);
    }

    @Override
    public void onEnable() {
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
    }

    private void onTick(TickEvent event) {
        Minecraft mc = event.getClient();
        if (mc.player == null) return;

        // A kill gets its own sound, right after the last hit.
        long kill = dev.crystal.client.util.CombatTracker.lastKillAt();
        if (kill > killHeard) {
            killHeard = kill;
            if (killSound) mc.player.playSound(SoundEvents.PLAYER_LEVELUP, volume / 100f, 1.5f);
        }
        boolean pressed = mc.options.keyAttack.isDown();
        boolean justPressed = pressed && !wasAttackPressed;
        wasAttackPressed = pressed;

        if (target != null) {
            // The flash only counts down, so a jump up is a fresh hit.
            if (target.hurtTime > hurtBefore) {
                // Higher with every hit of a combo, up to the eighth.
                float up = climb ? Math.min(7, Math.max(0, dev.crystal.client.util.CombatTracker.combo() - 1)) * 0.06f : 0f;
                mc.player.playSound(selectedSound(), volume / 100f, Math.min(2f, pitch + up));
                target = null;
            } else {
                hurtBefore = target.hurtTime;
                if (--ticksLeft <= 0) target = null;
            }
        }
        if (justPressed && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
            target = living;
            hurtBefore = living.hurtTime;
            ticksLeft = 30;
        }
    }

    private net.minecraft.sounds.SoundEvent selectedSound() {
        return switch (sound) {
            case SOUND_BOW -> SoundEvents.ARROW_HIT_PLAYER;
            case SOUND_ANVIL -> SoundEvents.ANVIL_LAND;
            case SOUND_BELL -> SoundEvents.BELL_BLOCK;
            case SOUND_CRYSTAL -> SoundEvents.AMETHYST_BLOCK_HIT;
            case "Tropfen" -> SoundEvents.POINTED_DRIPSTONE_DRIP_WATER;
            case "Blase" -> SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
            case "Ei" -> SoundEvents.CHICKEN_EGG;
            case SOUND_CRIT -> SoundEvents.PLAYER_ATTACK_CRIT;
            case SOUND_EXP -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            default -> SoundEvents.PLAYER_ATTACK_KNOCKBACK;
        };
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Sound", () -> sound, v -> sound = v, List.of(SOUND_KNOCKBACK, SOUND_BOW, SOUND_ANVIL, SOUND_EXP, SOUND_BELL, SOUND_CRYSTAL, SOUND_CRIT, "Tropfen", "Blase", "Ei")),
                new SliderSetting("Volume", () -> volume, v -> volume = v, 5f, 100f, 5f, 0),
                new SliderSetting("Pitch", () -> pitch, v -> pitch = v, 0.5f, 2f, 0.1f, 1),
                new BooleanSetting("Höher bei Combos", () -> climb, v -> climb = v, true),
                new BooleanSetting("Eigener Ton beim Kill", () -> killSound, v -> killSound = v, true)
        );
    }
}
