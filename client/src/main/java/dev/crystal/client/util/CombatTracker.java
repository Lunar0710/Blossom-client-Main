package dev.crystal.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * What happens in a fight, for the PvP HUD: confirmed hits, swings, combos,
 * and a summary once the fight is over.
 *
 * A swing that reaches an entity is only a hit if the server accepts it. The
 * sign of that on the client is the target starting its hurt animation right
 * after the attack, so an attack becomes a hit when that happens within a few
 * ticks. Swings into the air count as misses for the hit rate.
 *
 * A fight ends when neither side has hit for {@link #FIGHT_OVER_TICKS}, or
 * when the opponent dies; then the round's numbers become the last summary.
 */
public final class CombatTracker {

    /**
     * How long a swing waits for the server to confirm it (the target's hurt
     * animation), in ticks: a second at least, plus the round trip of your
     * ping, so hits on a laggy server or with high ping still count. It was a
     * flat 250 ms, which dropped real hits as soon as the answer came later.
     */
    private static int confirmWindowTicks(Minecraft mc) {
        int ping = Math.max(0, PingMeter.get());
        return Math.min(60, 20 + Math.round(2 * ping / 50f));
    }
    private static final int FIGHT_OVER_TICKS = 160; // 8 seconds

    /** One finished (or running) round. */
    public record Round(String opponent, int hits, int swings, int longestCombo, int hitsTaken, long durationMs, boolean won) {
        public int accuracy() { return swings == 0 ? 0 : Math.round(100f * hits / swings); }
    }

    private static LivingEntity pendingTarget = null;
    private static int pendingSince = 0;
    private static int pendingHurtBefore = 0;

    private static boolean inFight = false;
    private static String opponent = null;
    private static LivingEntity opponentEntity = null;
    private static int hits, swings, combo, longestCombo, hitsTaken;
    private static long fightStart = 0;
    private static int lastActionTick = 0;
    private static float lastHealth = -1;
    private static int tick = 0;


    private static long lastHitAt = 0;

    private static Round lastRound = null;

    private CombatTracker() {}

    public static void register() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(CombatTracker::tick);
    }

    /**
     * Fights are against players only: a mob farm would otherwise be
     * one endless fight. The world test, which fights a pig, turns mobs on.
     */
    public static boolean countMobs = false;

    private static double swingReach, hitReach, pendingReach;
    private static long swingReachAt, hitReachAt;
    private static final double[] REACHES = new double[10];
    private static int reaches;

    /** Average reach of the last ten confirmed hits, or -1 before the first. */
    public static double averageReach() {
        int n = Math.min(reaches, REACHES.length);
        if (n == 0) return -1;
        double sum = 0;
        for (int i = 0; i < n; i++) sum += REACHES[i];
        return sum / n;
    }

    /** Reach of your last confirmed hit (or, failing that, your last swing) in the last few seconds; -1 if none. */
    public static double recentReach(long withinMs, boolean[] confirmed) {
        long now = System.currentTimeMillis();
        if (now - hitReachAt <= withinMs) { if (confirmed != null) confirmed[0] = true; return hitReach; }
        if (now - swingReachAt <= withinMs) { if (confirmed != null) confirmed[0] = false; return swingReach; }
        return -1;
    }

    /** From MultiPlayerGameMode.attack: the player swung at an entity. */
    public static void onAttack(Entity target) {
        dev.crystal.client.module.hud.CrystalRate.onAttack(target);
        if (!(target instanceof LivingEntity living)) return;
        // Reach the way the server measures it: from your eyes to the nearest
        // point of the target's hitbox. Kept for ReachDisplay, for every target.
        var self = Minecraft.getInstance().player;
        if (self != null) {
            var eye = self.getEyePosition();
            var box = living.getBoundingBox();
            double dx = Math.max(0, Math.max(box.minX - eye.x, eye.x - box.maxX));
            double dy = Math.max(0, Math.max(box.minY - eye.y, eye.y - box.maxY));
            double dz = Math.max(0, Math.max(box.minZ - eye.z, eye.z - box.maxZ));
            swingReach = Math.sqrt(dx * dx + dy * dy + dz * dz);
            swingReachAt = System.currentTimeMillis();
            pendingReach = swingReach;
        }
        var client = dev.crystal.client.CrystalClient.getInstance();
        var numbers = client == null ? null : client.getModuleManager().getEnabled(dev.crystal.client.module.render.DamageNumbers.class);
        if (numbers != null) numbers.watch(living);
        var ring = client == null ? null : client.getModuleManager().getEnabled(dev.crystal.client.module.render.TargetRing.class);
        if (ring != null) ring.hit(living);
        if (!countMobs && !(living instanceof net.minecraft.world.entity.player.Player)) return;
        actionAt = System.currentTimeMillis();
        startFightIfNeeded(living);
        swings++;
        pendingTarget = living;
        pendingSince = tick;
        pendingHurtBefore = living.hurtTime;
        lastActionTick = tick;
    }

    /** A swing that hit nothing (attack key pressed, no entity under the crosshair). */
    public static void onMiss() {
        if (!inFight) return;
        swings++;
        combo = 0;
    }

    public static void tick(Minecraft mc) {
        tick++;
        if (mc.player == null) { reset(); return; }

        // The attack is confirmed once the target's hurt animation starts.
        if (pendingTarget != null) {
            // The hurt animation only counts down, so a jump up means a fresh, accepted hit.
            if (pendingTarget.hurtTime > pendingHurtBefore) {
                hitReach = pendingReach;
                REACHES[reaches++ % REACHES.length] = hitReach;
                hitReachAt = System.currentTimeMillis();
                hits++;
                combo++;
                longestCombo = Math.max(longestCombo, combo);
                lastHitAt = System.currentTimeMillis();
                pendingTarget = null;
            } else if (tick - pendingSince > confirmWindowTicks(mc)) {
                combo = 0;
                pendingTarget = null;
            }
        }

        // Taking damage breaks the combo and keeps the fight going.
        float health = mc.player.getHealth();
        boolean alive = mc.player.isAlive();
        if (wasAlive && !alive) { deaths++; streak = 0; actionAt = 0; }
        wasAlive = alive;

        if (inFight && lastHealth >= 0 && health < lastHealth) {
            hitsTaken++;
            combo = 0;
            actionAt = System.currentTimeMillis();
            lastActionTick = tick;
        }
        lastHealth = health;

        if (!inFight) return;
        // Dead, not merely gone: an opponent running out of view ends the fight by the timeout instead.
        boolean opponentDead = opponentEntity != null && opponentEntity.isDeadOrDying();
        if (opponentDead || tick - lastActionTick > FIGHT_OVER_TICKS || !mc.player.isAlive()) {
            endFight(opponentDead && mc.player.isAlive());
        }
    }

    private static void startFightIfNeeded(LivingEntity target) {
        if (inFight && target == opponentEntity) return;
        if (inFight) endFight(false);
        inFight = true;
        opponentEntity = target;
        opponent = target.getName().getString();
        hits = swings = combo = longestCombo = hitsTaken = 0;
        fightStart = System.currentTimeMillis();
    }

    private static long lastKillAt, actionAt, lastRoundAt;

    /** Milliseconds since the last fight ended; very large if there was none. */
    public static long sinceRoundMs() { return lastRoundAt == 0 ? Long.MAX_VALUE / 2 : System.currentTimeMillis() - lastRoundAt; }

    private static int kills, deaths, streak;
    private static boolean wasAlive;

    /** Milliseconds since you last hit a player or were hit in a fight; very large if never. */
    public static long sinceActionMs() { return actionAt == 0 ? Long.MAX_VALUE / 2 : System.currentTimeMillis() - actionAt; }

    /** Won fights, deaths and wins without dying since the game started (SessionStats). */
    public static int kills() { return kills; }
    public static int deaths() { return deaths; }
    public static int streak() { return streak; }
    public static void clearSession() { kills = deaths = streak = 0; }

    /** When the last opponent fell (System.currentTimeMillis), 0 if none yet. */
    public static long lastKillAt() { return lastKillAt; }

    private static void endFight(boolean won) {
        if (won && opponentEntity != null) {
            kills++;
            streak++;
            lastKillAt = System.currentTimeMillis();
            var client = dev.crystal.client.CrystalClient.getInstance();
            var effect = client == null ? null : client.getModuleManager().getEnabled(dev.crystal.client.module.render.KillEffect.class);
            if (effect != null) effect.play(opponentEntity);
            var banner = client == null ? null : client.getModuleManager().getEnabled(dev.crystal.client.module.hud.KillBanner.class);
            if (banner != null) banner.show(opponent, streak);
        }
        if (swings > 0) {
            lastRoundAt = System.currentTimeMillis();
            lastRound = new Round(opponent, hits, swings, longestCombo, hitsTaken, System.currentTimeMillis() - fightStart, won);
            var client = dev.crystal.client.CrystalClient.getInstance();
            var report = client == null ? null : client.getModuleManager().getEnabled(dev.crystal.client.module.hud.FightReport.class);
            var self = Minecraft.getInstance().player;
            if (report != null) report.fightOver(lastRound, won ? FightLog.WON : self != null && !self.isAlive() ? FightLog.LOST : FightLog.OPEN);
        }
        inFight = false;
        opponentEntity = null;
        pendingTarget = null;
    }

    private static void reset() {
        inFight = false;
        opponentEntity = null;
        pendingTarget = null;
        lastHealth = -1;
    }

    /** When the last confirmed hit landed (System.currentTimeMillis), 0 if none yet. */
    public static long lastHitAt() { return lastHitAt; }

    /** The entity fought right now, or null outside a fight. */
    public static LivingEntity opponent() { return inFight ? opponentEntity : null; }

    /** The round going on right now, or null outside a fight. */
    public static Round current() {
        return inFight ? new Round(opponent, hits, swings, longestCombo, hitsTaken, System.currentTimeMillis() - fightStart, false) : null;
    }

    public static Round lastRound() { return lastRound; }

    public static int combo() { return inFight ? combo : 0; }
}
