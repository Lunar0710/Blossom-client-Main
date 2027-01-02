package dev.crystal.client.emote;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.player.Emotes;
import dev.crystal.client.net.CrystalNet;
import dev.crystal.client.net.PeerRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.phys.Vec3;

/**
 * The emote the local player is doing right now, and the ones other Blossom
 * players do (told by the Blossom server, see CrystalNet).
 *
 * An emote ends by itself, or as soon as the player walks, jumps or opens the
 * wheel again; moving is never blocked by an emote. Those made for moving
 * ({@link Emote#moves}) go on until the player fights, swims, flies or rides.
 */
public final class EmotePlayer {

    /** Walking further than this (blocks) from where the emote started ends it. */
    private static final double MOVE_LIMIT = 0.15;

    private static Emote current = null;
    private static long startedAt = 0;
    private static Vec3 startPos = null;
    /** The camera from before the emote, when Blossom switched it; null when untouched. */
    private static CameraType cameraBefore = null;

    /** What the figure in the cosmetics menu shows; only seen there, nobody else is told. */
    private static Emote preview = null;
    private static long previewAt = 0;

    private EmotePlayer() {}

    /** The emote under the mouse in the cosmetics menu, or null. */
    public static void preview(Emote emote) {
        if (emote == preview) return;
        preview = emote;
        previewAt = System.currentTimeMillis();
        held = -1f;
    }

    /** The moment the previewed emote stands still at, in seconds; below 0 it moves (photo mode). */
    private static float held = -1f;
    public static void holdPreview(float seconds) { held = seconds; }

    public static void play(Emote emote, boolean turnCamera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        stop();
        current = emote;
        startedAt = System.currentTimeMillis();
        startPos = mc.player.position();
        if (turnCamera && mc.options.getCameraType().isFirstPerson()) {
            cameraBefore = mc.options.getCameraType();
            mc.options.setCameraType(emote.moves() ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
        }
        CrystalNet.sendEmote(emote.name());
    }

    public static void stop() {
        if (current != null) CrystalNet.sendEmote(null);
        current = null;
        startPos = null;
        if (cameraBefore != null) {
            Minecraft.getInstance().options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
    }

    public static boolean isPlaying() {
        return current != null;
    }

    private static float elapsed() {
        return (System.currentTimeMillis() - startedAt) / 1000f;
    }

    /** Once per tick: ends the emote when it is over or the player moved. */
    public static void tick(Minecraft mc) {
        if (mc.level == null) EmoteSounds.clear();
        if (mc.level != null && mc.player != null && !mc.isPaused()) {
            for (var player : mc.level.players()) {
                if (player.distanceToSqr(mc.player) > 48 * 48) continue;
                long since = player == mc.player ? startedAt : peerStart(player.getId());
                Emote emote = player == mc.player ? current : showing(player.getId());
                if (emote == null) continue;
                EmoteSounds.tick(emote, player, since, player == mc.player);
                if (Emotes.particles() && !(player == mc.player && mc.options.getCameraType().isFirstPerson())) EmoteParticles.tick(emote, player, (System.currentTimeMillis() - since) / 1000f);
            }
        }
        if (current == null) return;
        if (mc.player == null || !moduleOn()) {
            stop();
            return;
        }
        Vec3 pos = mc.player.position();
        double dx = pos.x - startPos.x, dz = pos.z - startPos.z;
        boolean moved = dx * dx + dz * dz > MOVE_LIMIT * MOVE_LIMIT || Math.abs(pos.y - startPos.y) > 0.3;
        if (current.moves()) moved = mc.player.swinging || mc.player.hurtTime > 0 || mc.player.isSwimming() || mc.player.isFallFlying() || mc.player.isPassenger() || mc.player.isSleeping();
        if (moved || current.isOver(elapsed())) stop();
    }

    /**
     * Called at the end of the player model's own posing. Only the local
     * player, and not in first person, where the same model draws your hands.
     */
    public static void applyTo(PlayerModel model, int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (entityId == mc.player.getId()) {
            if (preview != null) {
                float t = held >= 0f ? held : (System.currentTimeMillis() - previewAt) / 1000f;
                preview.apply(model, preview.isLooping() ? t : t % (preview.duration() + 0.6f));
                return;
            }
            if (current == null || mc.options.getCameraType().isFirstPerson() || !moduleOn()) return;
            current.apply(model, elapsed());
            return;
        }
        // Another Blossom player. Their own client decides when it ends; a
        // one-off emote also stops here once its time is up, in case the
        // "ended" message got lost.
        PeerRegistry.Peer peer = PeerRegistry.forEntity(entityId);
        if (peer == null || peer.emote() == null) return;
        Emote emote = Emote.byName(peer.emote());
        if (emote == null) return;
        float t = (System.currentTimeMillis() - peer.emoteStartedAt()) / 1000f;
        if (!emote.isOver(t)) emote.apply(model, t);
    }

    private static long peerStart(int entityId) {
        PeerRegistry.Peer peer = PeerRegistry.forEntity(entityId);
        return peer == null ? 0 : peer.emoteStartedAt();
    }

    /** The emote this player's model is doing now, with the preview for your own, or null. */
    public static Emote showing(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        if (entityId == mc.player.getId()) return preview != null ? preview : current;
        PeerRegistry.Peer peer = PeerRegistry.forEntity(entityId);
        if (peer == null || peer.emote() == null) return null;
        Emote emote = Emote.byName(peer.emote());
        return emote == null || emote.isOver((System.currentTimeMillis() - peer.emoteStartedAt()) / 1000f) ? null : emote;
    }

    /** Whether the emote this player does has something of its own in the hands or in the air. */
    public static boolean holdsSomething(int entityId) {
        Emote emote = showing(entityId);
        if (emote == null) return false;
        Emote.Props held = emote.held(seconds(entityId));
        return !(held.right.isEmpty() && held.left.isEmpty() && held.ground.isEmpty());
    }

    /** How far this player is into the emote {@link #showing} names, in seconds. */
    public static float seconds(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || entityId != mc.player.getId()) return (System.currentTimeMillis() - peerStart(entityId)) / 1000f;
        if (preview == null) return elapsed();
        float t = held >= 0f ? held : (System.currentTimeMillis() - previewAt) / 1000f;
        return preview.isLooping() ? t : t % (preview.duration() + 0.6f);
    }

    private static boolean moduleOn() {
        CrystalClient client = CrystalClient.getInstance();
        return client != null && client.getModuleManager().getEnabled(Emotes.class) != null;
    }
}
