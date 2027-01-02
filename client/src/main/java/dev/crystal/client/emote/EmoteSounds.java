package dev.crystal.client.emote;

import dev.crystal.client.module.player.Emotes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What emotes sound like. Everything is made of the game's own sounds, the little tunes of note blocks,
 * so nothing has to be shipped or asked for. By name rather than by constant: a sound another version
 * of the game doesn't have is then simply not heard.
 *
 * Heard from where the player stands, for your own emotes and those of other Blossom players.
 */
public final class EmoteSounds {

    /** Further away than this (blocks) nothing is played. */
    private static final double REACH = 24;

    private record Cue(float at, String sound, float pitch, float volume) {}
    private record Track(float length, Cue[] cues) {}
    /** Which emote this player was doing since when, and how far its sounds got. */
    private record Heard(Emote emote, long since, float until) {}

    private static final Map<Emote, Track> TRACKS = new EnumMap<>(Emote.class);
    private static final Map<Integer, Heard> HEARD = new HashMap<>();

    private EmoteSounds() {}

    private static Cue cue(float at, String sound, float pitch, float volume) { return new Cue(at, sound, pitch, volume); }

    /** A note block: 0 to 24 as in the game, 12 in the middle. */
    private static Cue note(float at, String instrument, int key, float volume) {
        return new Cue(at, "block.note_block." + instrument, (float) Math.pow(2, (key - 12) / 12.0), volume);
    }

    /** The same again and again, {@code bend} keys higher at the end than at the start. */
    private static Cue[] run(float from, float to, float step, String sound, float pitch, float end, float volume) {
        List<Cue> all = new ArrayList<>();
        for (float t = from; t < to; t += step) all.add(new Cue(t, sound, pitch + (end - pitch) * (t - from) / (to - from), volume));
        return all.toArray(new Cue[0]);
    }

    private static Cue[] join(Object... parts) {
        List<Cue> all = new ArrayList<>();
        for (Object part : parts) {
            if (part instanceof Cue one) all.add(one);
            else all.addAll(List.of((Cue[]) part));
        }
        return all.toArray(new Cue[0]);
    }

    /** The sounds of an emote; they start over every {@code length} seconds. */
    private static void on(Emote emote, float length, Object... parts) { TRACKS.put(emote, new Track(length, join(parts))); }

    static {
        // The last note shakes and slides down.
        on(Emote.TROMBONE, 99f, note(0.55f, "didgeridoo", 20, 1f), note(1.05f, "didgeridoo", 19, 1f), note(1.5f, "didgeridoo", 18, 1f), run(1.95f, 3.5f, 0.11f, "block.note_block.didgeridoo", 1.33f, 1.02f, 0.9f));
        on(Emote.AIRHORN, 3.4f, horn(0.5f), horn(0.75f), horn(1f), horn(1.25f), horn(1.45f), horn(1.65f), horn(1.85f), horn(2.05f));
        on(Emote.FART, 99f, run(1.45f, 2.15f, 0.07f, "block.note_block.didgeridoo", 0.62f, 0.5f, 0.9f), cue(1.45f, "entity.player.burp", 0.5f, 1f), cue(2.1f, "entity.slime.squish", 0.6f, 0.6f));
        on(Emote.BURP, 99f, cue(0.4f, "entity.generic.drink", 1f, 0.7f), cue(0.7f, "entity.generic.drink", 1f, 0.7f), cue(1f, "entity.generic.drink", 0.95f, 0.7f), cue(1.3f, "entity.generic.drink", 0.9f, 0.7f), cue(2.2f, "entity.player.burp", 0.65f, 1f), cue(2.45f, "entity.player.burp", 0.55f, 0.8f));
        on(Emote.GOAT, 4f, cue(0.5f, "entity.horse.eat", 1f, 0.4f), cue(1.5f, "entity.goat.screaming.ambient", 1f, 1f));
        on(Emote.VILLAGER, 4f, cue(0.6f, "entity.villager.ambient", 1f, 1f), cue(2f, "entity.villager.no", 1f, 1f));
        on(Emote.CREEPER, 99f, cue(0.4f, "block.grass.step", 1f, 0.5f), cue(0.85f, "block.grass.step", 1f, 0.5f), cue(1.3f, "block.grass.step", 1f, 0.5f), cue(1.65f, "entity.creeper.primed", 1f, 1f), cue(3.2f, "entity.generic.explode", 1f, 0.7f));
        on(Emote.BRUH, 99f, note(1.5f, "didgeridoo", 3, 1f), note(1.5f, "bass", 3, 1f));
        on(Emote.CRICKETS, 8f, chirp(0.3f), chirp(1.5f), chirp(2.7f), chirp(3.9f), chirp(5.1f), chirp(7.1f), cue(6.3f, "entity.villager.hurt", 1.3f, 0.25f));
        on(Emote.RIMSHOT, 99f, note(0.53f, "snare", 12, 1f), note(0.53f, "basedrum", 10, 0.8f), note(0.75f, "basedrum", 14, 1f), note(1.15f, "snare", 20, 0.7f), run(1.15f, 1.75f, 0.09f, "block.note_block.hat", 1.5f, 1.9f, 0.45f));
        on(Emote.JUMPSCARE, 99f, note(0.9f, "bass", 0, 0.6f), note(1.35f, "bass", 1, 0.6f), cue(1.9f, "entity.ghast.scream", 0.8f, 1f), cue(1.9f, "entity.enderman.scream", 0.7f, 0.8f), cue(3.6f, "entity.witch.ambient", 1.2f, 0.6f));
        on(Emote.SUS, 6f, note(1f, "bass", 6, 0.8f), note(1.4f, "bass", 9, 0.8f), note(1.8f, "bass", 12, 0.8f), note(2.2f, "bass", 9, 0.8f), note(3.3f, "pling", 6, 0.8f), note(3.3f, "pling", 12, 0.8f));
        on(Emote.GRASS, 99f, cue(2.2f, "block.grass.place", 1f, 0.7f), cue(2.8f, "block.grass.step", 1.1f, 0.7f), cue(3.4f, "block.grass.place", 1.1f, 0.7f), cue(4f, "block.grass.step", 1.2f, 0.7f), note(4.9f, "chime", 12, 0.8f), note(5.05f, "chime", 16, 0.8f), note(5.2f, "chime", 19, 0.8f), note(5.35f, "chime", 24, 0.8f));
        on(Emote.CLOWN, 4f, honk(0.85f), honk(1.25f), note(1.9f, "xylophone", 12, 0.6f), note(2.1f, "xylophone", 12, 0.6f), note(2.3f, "xylophone", 16, 0.6f), note(2.5f, "xylophone", 19, 0.6f), note(2.7f, "xylophone", 16, 0.6f), note(2.9f, "xylophone", 14, 0.6f), note(3.1f, "xylophone", 11, 0.6f), note(3.3f, "xylophone", 7, 0.6f), note(3.6f, "xylophone", 12, 0.6f));
        on(Emote.LAG, 4f, run(2.2f, 3.3f, 0.07f, "block.note_block.bit", 0.9f, 0.9f, 0.35f), cue(3.35f, "entity.enderman.teleport", 1.4f, 0.5f));
        on(Emote.NPC, 6f, cue(0.4f, "entity.experience_orb.pickup", 0.9f, 0.5f), run(2.75f, 4.3f, 0.09f, "block.note_block.bit", 1.3f, 1.15f, 0.3f), note(4.7f, "bell", 19, 0.5f));
        on(Emote.BRAIN, 99f, note(0.8f, "harp", 7, 0.9f), note(0.8f, "harp", 12, 0.9f), note(1.7f, "harp", 11, 0.9f), note(1.7f, "harp", 16, 0.9f), note(2.6f, "harp", 14, 0.9f), note(2.6f, "harp", 19, 0.9f), cue(3.5f, "block.beacon.activate", 1.4f, 0.9f), note(3.7f, "chime", 24, 0.8f));
        on(Emote.STONKS, 99f, note(0.7f, "pling", 7, 0.6f), note(1.15f, "pling", 5, 0.6f), note(1.6f, "pling", 10, 0.6f), note(2.05f, "pling", 8, 0.6f), run(2.5f, 3f, 0.07f, "block.note_block.pling", 1.1f, 2f, 0.6f), cue(3.4f, "entity.player.levelup", 1f, 0.7f));
        on(Emote.DUCK, 4f, squeak(0.62f), squeak(1.12f), squeak(2.42f), squeak(2.67f), squeak(2.92f));
        on(Emote.BANANA, 99f, note(0.2f, "flute", 12, 0.5f), note(0.45f, "flute", 16, 0.5f), note(0.7f, "flute", 19, 0.5f), note(0.95f, "flute", 16, 0.5f), run(1.45f, 2f, 0.05f, "block.note_block.flute", 2f, 0.7f, 0.7f), cue(2.05f, "entity.player.big_fall", 0.9f, 1f), note(2.5f, "bell", 20, 0.4f), note(2.8f, "bell", 24, 0.4f), note(3.1f, "bell", 20, 0.4f), note(3.4f, "bell", 24, 0.4f));
        on(Emote.TOILET, 9f, cue(1f, "item.book.page_turn", 1f, 1f), cue(2.4f, "item.book.page_turn", 1.1f, 1f), cue(3.3f, "entity.villager.hurt", 0.6f, 0.4f), cue(5.05f, "entity.generic.splash", 1.4f, 0.35f), cue(5.4f, "entity.villager.yes", 0.9f, 0.6f), cue(7f, "block.chain.place", 0.8f, 0.8f), cue(7.15f, "item.bucket.empty", 0.6f, 1f), cue(7.6f, "block.bubble_column.whirlpool_inside", 1f, 0.8f));
        on(Emote.MEWING, 99f, cue(0.35f, "entity.cat.hiss", 1.8f, 0.3f), note(2f, "bass", 5, 0.9f), note(2.3f, "bass", 5, 0.9f), note(2.45f, "bass", 8, 0.9f), note(2.9f, "bass", 3, 0.9f), note(3.4f, "bell", 24, 0.7f), note(3.4f, "basedrum", 6, 0.9f), note(4.3f, "bell", 24, 0.5f));
        on(Emote.CAT_VIBE, 4f, note(0f, "basedrum", 8, 0.7f), note(0.5f, "hat", 14, 0.4f), note(1f, "basedrum", 8, 0.7f), note(1.5f, "hat", 14, 0.4f), note(2f, "basedrum", 8, 0.7f), note(2.5f, "hat", 14, 0.4f), note(3f, "basedrum", 8, 0.7f), note(3.5f, "hat", 14, 0.4f),
                note(0f, "banjo", 7, 0.5f), note(0.75f, "banjo", 10, 0.5f), note(1f, "banjo", 12, 0.5f), note(1.5f, "banjo", 10, 0.5f), note(2f, "banjo", 14, 0.5f), note(2.75f, "banjo", 12, 0.5f), note(3f, "banjo", 10, 0.5f), cue(3.5f, "entity.cat.ambient", 1.3f, 0.4f));
        on(Emote.BONK, 99f, cue(0.95f, "entity.player.attack.sweep", 0.7f, 0.6f), cue(1.22f, "block.wood.hit", 0.6f, 1f), note(1.22f, "xylophone", 14, 1f), note(1.22f, "cow_bell", 9, 1f), cue(1.5f, "entity.slime.jump", 1.5f, 0.4f));
        on(Emote.TABLE_FLIP, 99f, run(0.6f, 1.4f, 0.13f, "block.note_block.snare", 0.6f, 1.1f, 0.4f), cue(1.5f, "entity.ravager.roar", 1.4f, 0.5f), cue(2f, "block.glass.break", 1.1f, 0.8f), cue(2.55f, "entity.zombie.break_wooden_door", 1.1f, 0.5f), cue(2.7f, "block.glass.break", 0.9f, 0.8f));
        on(Emote.DRAMA, 99f, chord(0.4f, 9), chord(1.05f, 6), chord(1.7f, 0), cue(1.7f, "entity.lightning_bolt.thunder", 1.2f, 0.25f), cue(3.1f, "entity.villager.no", 1.4f, 0.5f));
        on(Emote.GHOST, 5f, note(0.3f, "flute", 6, 0.35f), note(0.8f, "flute", 9, 0.35f), note(1.3f, "flute", 12, 0.35f), note(1.8f, "flute", 9, 0.35f), cue(2.6f, "entity.ghast.warn", 1.3f, 0.6f));
        on(Emote.ASCEND, 6.4f, choir(0.5f, 7), choir(2.1f, 12), choir(3.7f, 9), choir(5.3f, 14));
        on(Emote.POTATO, 99f, cue(0.4f, "item.armor.equip_leather", 1f, 0.7f), note(1.1f, "bell", 7, 0.7f), note(1.25f, "bell", 12, 0.7f), note(1.4f, "bell", 16, 0.7f), note(1.55f, "bell", 19, 0.7f), note(1.75f, "bell", 24, 0.8f), choir(1.75f, 12), cue(4.9f, "entity.villager.yes", 1.3f, 0.5f));
        on(Emote.WORM, 1.676f, note(0f, "basedrum", 8, 0.8f), note(0.42f, "snare", 12, 0.6f), note(0.84f, "basedrum", 8, 0.8f), note(1.05f, "basedrum", 8, 0.6f), note(1.26f, "snare", 12, 0.6f), note(0f, "bass", 5, 0.7f), note(0.63f, "bass", 8, 0.7f), note(1.05f, "bass", 3, 0.7f));
        on(Emote.SPEEN, 9f, run(0.4f, 2.4f, 0.4f, "entity.player.attack.sweep", 0.6f, 0.9f, 0.35f), run(2.4f, 6.9f, 0.16f, "entity.player.attack.sweep", 0.9f, 2f, 0.35f), run(7f, 7.8f, 0.07f, "block.note_block.flute", 1.9f, 0.6f, 0.4f), note(8f, "bell", 24, 0.4f), note(8.3f, "bell", 21, 0.4f));
        on(Emote.RAINCLOUD, 7f, run(0.1f, 6.9f, 0.55f, "weather.rain", 1f, 1f, 0.25f), cue(1.7f, "entity.villager.hurt", 0.8f, 0.3f), cue(4.6f, "entity.lightning_bolt.impact", 1.2f, 0.6f), cue(4.65f, "entity.player.hurt", 1f, 0.5f), cue(4.8f, "entity.lightning_bolt.thunder", 1f, 0.3f));
        on(Emote.COPIUM, 3f, run(0.05f, 1.1f, 0.12f, "block.fire.extinguish", 1.4f, 2f, 0.1f), cue(1.45f, "entity.player.breath", 0.8f, 1f));
        on(Emote.SALT, 99f, run(0.95f, 3.9f, 0.13f, "block.sand.step", 1.7f, 1.9f, 0.3f), note(0.9f, "guitar", 7, 0.6f), note(1.5f, "guitar", 10, 0.6f), note(2.1f, "guitar", 14, 0.6f), note(2.7f, "guitar", 10, 0.6f), note(3.3f, "guitar", 7, 0.6f), cue(3f, "block.fire.extinguish", 1.5f, 0.15f), note(4.5f, "bell", 19, 0.6f));
        on(Emote.CART, 2f, run(0f, 2f, 0.17f, "block.chain.step", 1.1f, 1.5f, 0.45f), cue(0.9f, "entity.minecart.riding", 1.5f, 0.12f));
        on(Emote.ROOMBA, 4f, run(0f, 2f, 0.1f, "block.note_block.didgeridoo", 0.72f, 0.72f, 0.22f), cue(2f, "block.wood.hit", 0.9f, 0.8f), note(2.1f, "bit", 12, 0.4f), note(2.25f, "bit", 7, 0.4f), run(2.5f, 4f, 0.1f, "block.note_block.didgeridoo", 0.72f, 0.72f, 0.22f));
        on(Emote.CACTUS, 99f, note(0.3f, "harp", 12, 0.6f), note(0.5f, "harp", 16, 0.6f), note(0.7f, "harp", 19, 0.6f), cue(1.25f, "block.wool.place", 1f, 0.8f), cue(2f, "entity.player.hurt", 1.1f, 1f), cue(2f, "entity.goat.screaming.hurt", 1.3f, 0.6f), cue(4f, "entity.item.pickup", 0.8f, 0.5f), cue(4.4f, "entity.item.pickup", 0.9f, 0.5f), cue(4.8f, "entity.item.pickup", 1f, 0.5f));
        on(Emote.MICROWAVE, 9f, cue(0.5f, "block.iron_door.close", 1.5f, 0.6f), run(0.7f, 6.9f, 0.1f, "block.note_block.didgeridoo", 0.9f, 0.9f, 0.18f), note(7.05f, "bell", 24, 1f), note(7.45f, "bell", 24, 1f), note(7.85f, "bell", 24, 1f));
        on(Emote.ALARM, 7f, cue(0.8f, "entity.player.breath", 0.5f, 0.5f), run(2.6f, 4.15f, 0.08f, "block.note_block.bell", 1.7f, 1.7f, 0.6f), cue(4.17f, "block.anvil.land", 1.7f, 0.35f), cue(4.17f, "entity.player.attack.strong", 0.8f, 0.9f), cue(5.6f, "entity.player.breath", 0.5f, 0.5f));
        on(Emote.GOOSE, 4f, goose(1.45f), goose(1.9f), goose(3.25f), cue(0.4f, "entity.chicken.step", 0.7f, 0.5f), cue(0.8f, "entity.chicken.step", 0.7f, 0.5f), cue(2.4f, "entity.chicken.step", 0.7f, 0.5f), cue(2.8f, "entity.chicken.step", 0.7f, 0.5f));
        on(Emote.GG, 99f, note(0.35f, "pling", 12, 0.8f), note(0.5f, "pling", 16, 0.8f), note(0.65f, "pling", 19, 0.8f), note(0.85f, "pling", 24, 1f), cue(0.4f, "entity.firework_rocket.blast", 1.1f, 0.6f), cue(2f, "entity.firework_rocket.blast", 1.2f, 0.6f), cue(3.6f, "entity.firework_rocket.twinkle", 1f, 0.7f));
        on(Emote.UFO, 99f, run(0.1f, 1.3f, 0.08f, "block.note_block.flute", 2f, 1.2f, 0.4f), run(1.5f, 6f, 0.15f, "block.note_block.bit", 0.7f, 1.5f, 0.25f), cue(1.45f, "block.beacon.activate", 1.5f, 0.8f), cue(6f, "block.beacon.deactivate", 1.5f, 0.8f), cue(6.4f, "entity.player.big_fall", 1f, 0.7f), run(6.7f, 7.5f, 0.07f, "block.note_block.flute", 1.2f, 2f, 0.4f));
        on(Emote.MIME, 6f, run(0.3f, 3.5f, 0.6f, "block.glass.hit", 1.3f, 1.3f, 0.5f), run(3.9f, 5.2f, 0.2f, "block.glass.step", 0.7f, 0.9f, 0.4f));
        on(Emote.STAIRS, 7f, run(0.7f, 3.3f, 0.45f, "block.wood.step", 1.1f, 0.8f, 0.7f), note(4.3f, "bell", 19, 0.6f), note(4.9f, "harp", 12, 0.35f), note(5.1f, "harp", 16, 0.35f), note(5.3f, "harp", 19, 0.35f), note(5.5f, "harp", 16, 0.35f), note(6.3f, "bell", 24, 0.6f));
        on(Emote.CANNON, 99f, cue(0.85f, "item.flintandsteel.use", 1f, 0.8f), run(0.95f, 2.5f, 0.14f, "block.fire.ambient", 1.6f, 2f, 0.4f), run(1.4f, 2.5f, 0.12f, "block.note_block.snare", 0.8f, 1.3f, 0.3f), cue(2.6f, "entity.generic.explode", 1.2f, 0.9f), run(2.7f, 4.2f, 0.07f, "block.note_block.flute", 1.9f, 0.7f, 0.4f), cue(4.3f, "entity.player.big_fall", 1f, 0.9f), note(4.9f, "pling", 19, 0.7f), note(5.05f, "pling", 24, 0.7f));
        on(Emote.TRAIN, 4f, run(0f, 4f, 0.25f, "block.fire.extinguish", 1.7f, 1.7f, 0.12f), run(0f, 4f, 0.5f, "block.note_block.snare", 0.6f, 0.6f, 0.3f), whistle(2.7f, 0.25f), whistle(3.05f, 0.5f));
        on(Emote.JETPACK, 2f, run(0f, 2f, 0.2f, "entity.blaze.shoot", 0.5f, 0.5f, 0.1f), run(0.1f, 2f, 0.25f, "block.fire.ambient", 0.8f, 0.8f, 0.5f));
        on(Emote.LOOTBOX, 99f, run(0.3f, 1.5f, 0.2f, "block.note_block.hat", 1f, 1.3f, 0.6f), run(1.5f, 2.7f, 0.09f, "block.note_block.hat", 1.3f, 2f, 0.6f), cue(2.8f, "block.chest.open", 1.2f, 0.8f), cue(2.9f, "ui.toast.challenge_complete", 1.2f, 0.6f), cue(4.4f, "entity.player.levelup", 1.2f, 0.5f));
        on(Emote.PUPPET, 2.2222f, note(0f, "xylophone", 7, 0.5f), note(0.28f, "xylophone", 12, 0.5f), note(0.56f, "xylophone", 14, 0.5f), note(0.83f, "xylophone", 12, 0.5f), note(1.11f, "xylophone", 15, 0.5f), note(1.39f, "xylophone", 14, 0.5f), note(1.67f, "xylophone", 12, 0.5f), note(1.94f, "xylophone", 9, 0.5f), cue(0f, "block.wood.hit", 1.6f, 0.3f), cue(0.56f, "block.wood.hit", 1.8f, 0.3f), cue(1.11f, "block.wood.hit", 1.6f, 0.3f), cue(1.67f, "block.wood.hit", 1.8f, 0.3f));
        on(Emote.PEARL, 2.5f, cue(0.55f, "entity.ender_pearl.throw", 0.5f, 0.7f), cue(1.35f, "entity.enderman.teleport", 1f, 0.8f));
        on(Emote.SLIME, 6f, run(0f, 5.9f, 1.2f, "block.slime_block.fall", 1f, 1f, 0.8f), run(0.1f, 5.9f, 1.2f, "entity.slime.jump", 1.2f, 1.4f, 0.4f), cue(5.1f, "entity.player.attack.sweep", 1.5f, 0.4f));
        on(Emote.PHOENIX, 99f, cue(0.3f, "item.firecharge.use", 0.8f, 0.7f), run(0.5f, 2f, 0.2f, "block.fire.ambient", 1f, 1f, 0.8f), cue(2f, "block.fire.extinguish", 0.8f, 0.4f), run(2.4f, 3.1f, 0.12f, "block.note_block.bell", 0.8f, 1.4f, 0.4f), cue(3.2f, "entity.blaze.shoot", 0.7f, 0.8f), cue(3.3f, "entity.ender_dragon.flap", 1.3f, 0.5f), choir(3.4f, 12), cue(4.5f, "entity.ender_dragon.flap", 1.3f, 0.35f), cue(5.7f, "entity.ender_dragon.flap", 1.3f, 0.35f));
        on(Emote.ANGEL, 8f, run(0.5f, 2.4f, 0.22f, "block.note_block.didgeridoo", 1.1f, 1.5f, 0.4f), cue(0.5f, "entity.blaze.ambient", 1.6f, 0.2f), note(2.9f, "chime", 12, 0.6f), note(3.1f, "chime", 16, 0.6f), note(3.3f, "chime", 19, 0.6f), note(3.7f, "chime", 24, 0.6f), note(4.2f, "chime", 19, 0.5f), run(5.3f, 7.3f, 0.3f, "entity.villager.ambient", 1.7f, 2f, 0.3f));
        on(Emote.VENDING, 99f, note(0.85f, "bit", 12, 0.5f), note(1.35f, "bit", 16, 0.5f), run(1.6f, 3.1f, 0.5f, "block.note_block.hat", 0.7f, 0.7f, 0.4f), cue(3.5f, "entity.zombie.attack_iron_door", 1.4f, 0.4f), cue(4.2f, "entity.zombie.attack_iron_door", 1.2f, 0.5f), cue(4.6f, "block.chain.fall", 0.8f, 1f), cue(6f, "block.fire.extinguish", 1.9f, 0.3f), run(6.9f, 8.2f, 0.25f, "entity.generic.drink", 1f, 1f, 0.6f), cue(8.5f, "entity.player.burp", 1f, 0.8f));
        on(Emote.TREASURE, 99f, run(1.3f, 2.4f, 0.15f, "block.chest.locked", 0.8f, 1.2f, 0.4f), cue(2.4f, "block.chest.open", 0.8f, 0.9f), choir(2.5f, 12), cue(4f, "ui.toast.challenge_complete", 1f, 0.5f), run(2.7f, 4.2f, 0.12f, "entity.experience_orb.pickup", 0.9f, 1.8f, 0.25f));
        on(Emote.SNOWMAN, 99f, run(0.2f, 1.9f, 0.2f, "block.snow.step", 0.8f, 1f, 0.8f), cue(2.95f, "block.snow.place", 0.8f, 1f), cue(4.05f, "block.snow.place", 1f, 1f), cue(5f, "item.armor.equip_leather", 1.1f, 0.8f), cue(5.75f, "entity.item.pickup", 1.4f, 0.5f), note(6.5f, "bell", 16, 0.6f), note(6.7f, "bell", 16, 0.6f), note(6.9f, "bell", 16, 0.7f), note(7.3f, "bell", 16, 0.6f), note(7.5f, "bell", 16, 0.6f), note(7.7f, "bell", 16, 0.7f));
        on(Emote.REVERSE, 99f, cue(0.3f, "entity.player.attack.strong", 0.9f, 0.9f), cue(1.6f, "entity.player.attack.sweep", 1.4f, 0.7f), cue(1.7f, "block.amethyst_block.chime", 1f, 1f), note(1.8f, "pling", 12, 0.7f), note(1.95f, "pling", 19, 0.7f), note(2.1f, "pling", 24, 0.8f), cue(2.5f, "entity.firework_rocket.launch", 1.4f, 0.8f), cue(3.1f, "entity.generic.explode", 1.5f, 0.35f));
        on(Emote.BLACK_HOLE, 99f, cue(0.6f, "block.portal.trigger", 1.6f, 0.15f), run(1.2f, 5.9f, 0.2f, "block.note_block.didgeridoo", 0.5f, 0.9f, 0.4f), cue(3.5f, "entity.sheep.ambient", 1f, 0.9f), cue(4.3f, "entity.sheep.ambient", 1.4f, 0.7f), cue(5f, "entity.sheep.ambient", 1.9f, 0.5f), cue(6.05f, "entity.generic.explode", 0.7f, 0.7f), cue(6.3f, "entity.player.big_fall", 1f, 0.8f));
        on(Emote.SHARK, 8f, note(0.4f, "bass", 4, 0.9f), note(0.75f, "bass", 5, 0.9f), note(1.9f, "bass", 4, 0.9f), note(2.2f, "bass", 5, 0.9f), note(3f, "bass", 4, 1f), note(3.25f, "bass", 5, 1f), note(3.5f, "bass", 4, 1f), note(3.75f, "bass", 5, 1f), note(4f, "bass", 4, 1f), note(4.2f, "bass", 5, 1f), note(4.4f, "bass", 4, 1f), note(4.6f, "bass", 5, 1f), cue(5.3f, "entity.generic.splash", 0.8f, 0.9f), cue(6f, "entity.evoker_fangs.attack", 1.1f, 0.6f), cue(6.8f, "entity.generic.splash", 0.9f, 0.9f));
        on(Emote.TORNADO, 7f, run(0.6f, 5.8f, 0.3f, "entity.player.attack.sweep", 0.6f, 0.9f, 0.5f), cue(0.5f, "item.elytra.flying", 1.3f, 0.12f), run(6f, 6.8f, 0.13f, "entity.parrot.ambient", 1.6f, 1.9f, 0.4f));

        // Some of the older ones have been silent for too long.
        on(Emote.TNT, 99f, cue(1.5f, "entity.tnt.primed", 1f, 0.9f), cue(3f, "entity.generic.explode", 1f, 0.8f), cue(4.4f, "entity.villager.hurt", 1.1f, 0.3f));
        on(Emote.FIREWORK, 99f, cue(1f, "item.flintandsteel.use", 1f, 0.8f), cue(2.6f, "entity.firework_rocket.launch", 1f, 1f), cue(3.7f, "entity.firework_rocket.large_blast", 1f, 1f), cue(4.4f, "entity.firework_rocket.blast", 1.1f, 1f), cue(5.2f, "entity.firework_rocket.twinkle", 1f, 1f));
        on(Emote.TOTEM, 99f, cue(0.05f, "entity.player.hurt", 1f, 0.8f), cue(1.15f, "item.totem.use", 1f, 0.6f));
        on(Emote.BONES, 99f, run(1.25f, 4.6f, 0.17f, "block.bone_block.place", 1.1f, 1.4f, 0.4f), cue(4.8f, "entity.skeleton.ambient", 1.3f, 0.4f));
        on(Emote.CRYSTAL, 99f, cue(0.4f, "block.amethyst_block.chime", 1f, 1f), cue(1.2f, "block.amethyst_block.resonate", 1f, 0.8f), cue(3.45f, "block.beacon.activate", 1.6f, 0.7f));
        on(Emote.BOX, 8f, cue(0.05f, "block.wood.place", 1.4f, 0.4f), cue(5.45f, "block.wood.place", 1.5f, 0.5f), note(5.75f, "pling", 24, 0.8f), note(5.75f, "pling", 18, 0.8f));
        on(Emote.CLAP, 0.3846f, cue(0.1f, "block.wood.hit", 1.9f, 0.5f));
        on(Emote.HIMEDERE, 99f, cue(1f, "entity.witch.celebrate", 1.5f, 0.5f), cue(3.1f, "entity.player.attack.sweep", 1.4f, 0.5f));
    }

    private static Cue[] horn(float at) { return new Cue[]{note(at, "bit", 18, 0.7f), note(at, "bit", 22, 0.7f), note(at, "didgeridoo", 24, 1f)}; }
    private static Cue[] whistle(float at, float length) { return join(run(at, at + length, 0.07f, "block.note_block.flute", 1.5f, 1.55f, 0.6f), run(at, at + length, 0.07f, "block.note_block.flute", 1.19f, 1.22f, 0.5f)); }
    private static Cue[] chirp(float at) { return new Cue[]{note(at, "bit", 24, 0.12f), note(at + 0.1f, "bit", 24, 0.12f), note(at + 0.2f, "bit", 24, 0.12f)}; }
    private static Cue[] honk(float at) { return new Cue[]{note(at, "didgeridoo", 24, 1f), note(at, "bit", 12, 0.3f), note(at + 0.1f, "didgeridoo", 17, 0.8f)}; }
    private static Cue[] goose(float at) { return new Cue[]{note(at, "didgeridoo", 21, 1f), note(at + 0.05f, "didgeridoo", 24, 1f), note(at + 0.15f, "didgeridoo", 19, 0.8f)}; }
    private static Cue[] squeak(float at) { return new Cue[]{note(at, "flute", 20, 0.8f), note(at + 0.05f, "flute", 24, 0.8f), note(at + 0.15f, "flute", 18, 0.5f)}; }
    private static Cue[] chord(float at, int key) { return new Cue[]{note(at, "bass", key, 1f), note(at, "didgeridoo", key, 1f), note(at, "harp", key + 3, 1f), note(at, "basedrum", 4, 1f)}; }
    private static Cue[] choir(float at, int key) { return new Cue[]{note(at, "flute", key, 0.5f), note(at + 0.05f, "flute", key + 4, 0.5f), note(at + 0.1f, "flute", key + 7, 0.5f), note(at + 0.15f, "chime", key + 10, 0.5f)}; }

    public static boolean has(Emote emote) { return TRACKS.containsKey(emote); }

    /** Once per tick for everyone who is doing an emote: plays what lies between the last time and now. */
    static void tick(Emote emote, Player player, long since, boolean own) {
        Track track = TRACKS.get(emote);
        if (track == null) return;
        float t = (System.currentTimeMillis() - since) / 1000f;
        Heard heard = HEARD.get(player.getId());
        // Someone in the middle of it who just came into view is joined from here on.
        float last = heard != null && heard.emote == emote && heard.since == since ? heard.until : t < 0.6f ? -0.01f : t;
        HEARD.put(player.getId(), new Heard(emote, since, t));
        float volume = Emotes.volume(own);
        Minecraft mc = Minecraft.getInstance();
        if (volume <= 0f || t <= last || mc.player == null || mc.level == null || player.distanceToSqr(mc.player) > REACH * REACH) return;
        for (Cue cue : track.cues) {
            if (t < cue.at || Math.floor((t - cue.at) / track.length) <= Math.floor((last - cue.at) / track.length)) continue;
            mc.level.playLocalSound(player.getX(), player.getY() + 1, player.getZ(), SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(cue.sound)),
                    SoundSource.PLAYERS, cue.volume * volume, Math.max(0.5f, Math.min(2f, cue.pitch)), false);
        }
    }

    /** Forgets everyone; called when the world is left. */
    static void clear() { HEARD.clear(); }

    /** Names this version of the game doesn't know, for the smoke test. */
    public static List<String> unknown() {
        List<String> missing = new ArrayList<>();
        for (Track track : TRACKS.values()) for (Cue cue : track.cues) {
            if (!missing.contains(cue.sound) && Minecraft.getInstance().getSoundManager().getSoundEvent(Identifier.withDefaultNamespace(cue.sound)) == null) missing.add(cue.sound);
        }
        return missing;
    }

    public static int count() { return TRACKS.size(); }
}
