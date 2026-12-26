package dev.crystal.client.module.render;

import dev.crystal.client.Lite;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything for the frame rate in Blossom Lite, in one module: it stands in for RenderLimits and
 * PerformanceMode, with tighter limits and on from the start. The picture settings PerformanceMode
 * turns down are already down in Lite. Its name is its own, so its values and the ones of full
 * Blossom don't overwrite each other in the shared settings file.
 */
public class LiteBoost extends RenderLimits {

    private boolean noGlint = true;
    private boolean fewParticles = true;
    private boolean noExplosions = false;
    private boolean noMagic = false;
    private boolean noTotem = false;
    private float particleDistance = 24f;
    private float hudRate = 60f;
    private boolean noLight = true;
    private boolean straight = true;
    private boolean dropUnseen = false;
    private int addedThisTick, blockBreak;
    private long tick;

    public LiteBoost() {
        super("LiteBoost", "Alles für mehr FPS in einem Modul: Mobs, Items, Partikel, Licht, HUD und Bildausgabe. Spieler sind immer zu sehen");
        items = 24f;
        orbs = 12f;
        decorations = 32f;
        signs = 24f;
        displays = 48f;
        maxItems = 60f;
        maxMobs = Lite.MORE ? 30f : 40f;
        // The frame rate test compares with and without it.
        if (!Boolean.getBoolean("crystal.smoke.noboost")) setEnabled(true);
    }

    /** The one that is on, or null: outside Lite, switched off, or in the old half of the frame rate test. */
    public static LiteBoost on() {
        return Lite.MORE && active() instanceof LiteBoost boost ? boost : null;
    }

    /** Whether it wants no light and dark (Lighting). */
    static boolean wantsNoLight() {
        LiteBoost boost = on();
        return boost != null && boost.noLight;
    }

    /** Whether the copy of the finished picture is left out (DirectScreen). */
    public boolean straightToScreen() { return straight; }

    /** Whether frames the monitor couldn't show stay out of the window (DirectScreen). */
    public boolean dropsUnseen() { return dropUnseen; }

    public boolean hidesGlint() { return noGlint; }

    /** How long the HUD stays as it is, in nanoseconds; 0: new in every frame (HudReuse). */
    public long hudInterval() { return hudRate >= 240f ? 0 : (long) (1e9 / hudRate); }

    /** Whether a particle of this kind at this spot is not created at all. Totems are, unless switched off. */
    public boolean blocks(ParticleOptions options, double x, double y, double z) {
        if (options.getType() == ParticleTypes.TOTEM_OF_UNDYING) return noTotem;
        if (noExplosions && PerformanceMode.explosion(options.getType()) || noMagic && PerformanceMode.magic(options.getType())) return true;
        if (!fewParticles) return false;
        if (PerformanceMode.needless(options.getType())) return true;
        var camera = Minecraft.getInstance().getCameraEntity();
        return camera != null && camera.distanceToSqr(x, y, z) > particleDistance * particleDistance;
    }

    /** Whether blocks beyond 16 steps are left alone when Minecraft looks for ones that smoke, drip or crackle. */
    public boolean skipsFarBlocks() { return fewParticles; }

    /** At most 30 new ones a tick, and every third of a broken block. */
    public boolean admits(Particle particle) {
        if (!fewParticles) return true;
        if (particle instanceof TerrainParticle && blockBreak++ % 3 != 0) return false;
        var level = Minecraft.getInstance().level;
        long now = level == null ? 0 : level.getGameTime();
        if (now != tick) {
            tick = now;
            addedThisTick = 0;
        }
        return ++addedThisTick <= 30;
    }

    @Override
    public List<Setting<?>> getSettings() {
        List<Setting<?>> all = new ArrayList<>(super.getSettings());
        all.add(new BooleanSetting("Kein Verzauberungs-Glanz", () -> noGlint, v -> noGlint = v, true));
        all.add(new BooleanSetting("Nur wichtige Partikel", () -> fewParticles, v -> fewParticles = v, true));
        all.add(new BooleanSetting("Keine Explosions-Partikel", () -> noExplosions, v -> noExplosions = v, false));
        all.add(new BooleanSetting("Keine Portal- und Trank-Partikel", () -> noMagic, v -> noMagic = v, false));
        all.add(new BooleanSetting("Keine Totem-Partikel", () -> noTotem, v -> noTotem = v, false));
        all.add(new BooleanSetting("Licht aus (alles hell)", () -> noLight, v -> noLight = v, true));
        //? if >=1.21.9 <26
        all.add(new BooleanSetting("Direkt auf den Bildschirm zeichnen", () -> straight, v -> straight = v, true));
        //? if >=1.21.9 <26
        all.add(new BooleanSetting("Bilder weglassen, die der Monitor nicht zeigt (Test)", () -> dropUnseen, v -> dropUnseen = v, false));
        all.add(new SliderSetting("Partikel bis Blöcke", () -> particleDistance, v -> particleDistance = v, 8f, 64f, 4f, 0));
        all.add(new SliderSetting("HUD neu pro Sekunde (240 = jedes Bild)", () -> hudRate, v -> hudRate = v, 20f, 240f, 10f, 0));
        return all;
    }
}
