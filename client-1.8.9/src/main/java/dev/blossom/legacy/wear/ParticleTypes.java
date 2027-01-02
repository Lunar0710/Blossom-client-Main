package dev.blossom.legacy.wear;

import net.minecraft.client.particle.ParticleType;

/** The newer game's particles, each as the one of 1.8.9 that comes closest. */
final class ParticleTypes {
    private ParticleTypes() { }

    static final ParticleOptions HEART = new ParticleOptions(ParticleType.HEART), ANGRY_VILLAGER = new ParticleOptions(ParticleType.ANGRY_VILLAGER),
            HAPPY_VILLAGER = new ParticleOptions(ParticleType.HAPPY_VILLAGER), NOTE = new ParticleOptions(ParticleType.NOTE),
            CRIT = new ParticleOptions(ParticleType.CRIT), PORTAL = new ParticleOptions(ParticleType.NETHER_PORTAL), SWEEP_ATTACK = new ParticleOptions(ParticleType.CRIT_MAGIC),
            SMOKE = new ParticleOptions(ParticleType.SMOKE), FLAME = new ParticleOptions(ParticleType.FIRE), SOUL_FIRE_FLAME = FLAME,
            // White puffs all of them; CLOUD of 1.8.9 sinks down onto the player.
            POOF = new ParticleOptions(ParticleType.EXPLOSION), WHITE_SMOKE = POOF, CAMPFIRE_COSY_SMOKE = POOF, CLOUD = POOF,
            FIREWORK = new ParticleOptions(ParticleType.FIREWORK_SPARK), END_ROD = FIREWORK, ELECTRIC_SPARK = FIREWORK, TOTEM_OF_UNDYING = FIREWORK,
            SPLASH = new ParticleOptions(ParticleType.WATER), FALLING_WATER = new ParticleOptions(ParticleType.WATER_DRIP),
            // Bubbles of 1.8.9 burst at once outside of water.
            BUBBLE_POP = new ParticleOptions(ParticleType.INSTANT_SPELL),
            SNOWFLAKE = new ParticleOptions(ParticleType.SNOW_SHOVEL), ITEM_SNOWBALL = new ParticleOptions(ParticleType.SNOWBALL),
            WITCH = new ParticleOptions(ParticleType.WITCH_SPELL), CHERRY_LEAVES = new ParticleOptions(ParticleType.REDSTONE, 1.0, 0.55, 0.78);
}
