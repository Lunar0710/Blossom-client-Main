package dev.crystal.client.net;

import dev.crystal.client.util.CosmeticLoadout.Item;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Other Blossom players on the same Minecraft server, as the Blossom server
 * last described them. Filled from the network thread, read while rendering.
 */
public final class PeerRegistry {

    /** What another Blossom player wears and is doing. */
    public record Peer(UUID uuid, String name, String capeId, Map<String, Item> items, String emote, long emoteStartedAt, String rank) {
        Peer withEmote(String id) {
            return new Peer(uuid, name, capeId, items, id, System.currentTimeMillis(), rank);
        }
    }

    private static final Map<UUID, Peer> PEERS = new ConcurrentHashMap<>();
    private static final Map<String, Peer> BY_NAME = new ConcurrentHashMap<>();

    private PeerRegistry() {}

    public static Peer get(UUID uuid) {
        return uuid == null ? null : PEERS.get(uuid);
    }

    /** By id, else by name: some servers give players ids of their own instead of Mojang's. */
    public static Peer of(net.minecraft.world.entity.player.Player player) {
        return player == null ? null : of(player.getUUID(), player.getScoreboardName());
    }

    public static Peer of(UUID uuid, String name) {
        if (PEERS.isEmpty()) return null;
        Peer peer = uuid == null ? null : PEERS.get(uuid);
        return peer != null || name == null ? peer : BY_NAME.get(name);
    }

    /** The peer behind a rendered entity id, or null for anyone who isn't one. */
    public static Peer forEntity(int entityId) {
        if (PEERS.isEmpty()) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Entity entity = mc.level.getEntity(entityId);
        return entity instanceof net.minecraft.world.entity.player.Player player ? of(player) : null;
    }

    static void put(Peer peer) {
        Peer old = PEERS.get(peer.uuid());
        // A loadout update must not restart or end an emote in progress.
        if (old != null && peer.emote() == null && old.emote() != null) {
            peer = new Peer(peer.uuid(), peer.name(), peer.capeId(), peer.items(), old.emote(), old.emoteStartedAt(), peer.rank());
        }
        PEERS.put(peer.uuid(), peer);
        PeerCapes.texture(peer.capeId()); // loads it now, so it is there when the player comes into view
        if (peer.name() != null) BY_NAME.put(peer.name(), peer);
    }

    static void setEmote(UUID uuid, String emote) {
        Peer peer = PEERS.computeIfPresent(uuid, (id, p) -> p.withEmote(emote));
        if (peer != null && peer.name() != null) BY_NAME.put(peer.name(), peer);
    }

    static void remove(UUID uuid) {
        Peer gone = PEERS.remove(uuid);
        if (gone != null && gone.name() != null) BY_NAME.remove(gone.name());
    }

    static void clear() {
        PEERS.clear();
        BY_NAME.clear();
    }

    public static int size() {
        return PEERS.size();
    }
}
