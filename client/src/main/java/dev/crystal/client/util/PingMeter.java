package dev.crystal.client.util;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;

/**
 * Your real ping. The number in the player list is whatever the server writes there, and many networks
 * write 0 or 1. This asks the way Minecraft's own ping chart (F3+3) does: one small packet every two
 * seconds, and the time until its answer. Servers that don't answer: the number from the player list.
 */
public final class PingMeter {

    private static final int EVERY = 40;

    private static ClientPacketListener connection;
    private static int ticks;
    private static volatile long sentAt;
    private static volatile int measured = -1;

    private PingMeter() {}

    public static void register() { ClientTickEvents.END_CLIENT_TICK.register(PingMeter::tick); }

    private static void tick(Minecraft mc) {
        ClientPacketListener now = mc.getConnection();
        if (now != connection) {
            connection = now;
            measured = -1;
            sentAt = 0;
            ticks = EVERY - 20;
        }
        if (now == null || mc.player == null || mc.hasSingleplayerServer() || ++ticks < EVERY) return;
        // Still waiting for the last one: ask again only after ten seconds.
        if (sentAt != 0 && ticks < 200) return;
        if (sentAt != 0) measured = -1;
        ticks = 0;
        sentAt = System.nanoTime();
        now.send(new ServerboundPingRequestPacket(sentAt));
    }

    /** An answer came in (network thread). True if it was for this and not for Minecraft's chart. */
    public static boolean answered(long time) {
        if (time == 0 || time != sentAt) return false;
        measured = (int) Math.round((System.nanoTime() - time) / 1e6);
        sentAt = 0;
        return true;
    }

    /** In milliseconds, or -1 if nothing is known. */
    public static int get() {
        if (measured >= 0) return measured;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) return -1;
        var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? -1 : info.getLatency();
    }
}
