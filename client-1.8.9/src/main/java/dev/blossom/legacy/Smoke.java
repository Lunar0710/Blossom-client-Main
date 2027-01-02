package dev.blossom.legacy;

import dev.blossom.legacy.gui.HudEditor;
import dev.blossom.legacy.gui.ModuleMenu;
import dev.blossom.legacy.wear.Acting;
import dev.blossom.legacy.wear.EmoteMenu;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SettingsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.util.ScreenshotUtils;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.level.LevelGeneratorType;
import net.minecraft.world.level.LevelInfo;

import java.util.ArrayList;
import java.util.List;

/** The test run on GitHub: makes a world, opens everything once, tries every setting, takes pictures and quits. */
final class Smoke {
    private static int menuTicks, ticks, tried;
    private static long since;
    private static double counted;
    private static List<Runnable> tries;
    private static List<Boolean> before;
    static int frames;

    private Smoke() { }

    static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            menuTicks++;
            if (menuTicks == 60) photo(mc, "title");
            if (menuTicks == 62) mc.setScreen(new SelectWorldScreen(mc.currentScreen));
            if (menuTicks == 75) photo(mc, "worlds");
            if (menuTicks == 77) mc.setScreen(new ModuleMenu(null));
            if (menuTicks == 90) photo(mc, "menu-title");
            if (menuTicks == 95) mc.startIntegratedServer("blossom-smoke", "Blossom", new LevelInfo(7L, LevelInfo.GameMode.SURVIVAL, false, false, LevelGeneratorType.DEFAULT));
            if (menuTicks > 4000) fail("the world never opened");
            return;
        }
        ticks++;
        if (ticks == 60) {
            mc.options.pauseOnLostFocus = false;
            mc.setScreen(null);
            mc.player.inventory.armor[3] = new ItemStack(Items.DIAMOND_HELMET);
            mc.player.inventory.armor[2] = new ItemStack(Items.DIAMOND_CHESTPLATE);
            mc.player.addStatusEffect(new StatusEffectInstance(1, 6000, 1));
        }
        if (ticks == 65) { Blossom.pressed(-100); Blossom.pressed(-100); Blossom.pressed(-99); }
        shot(mc, 70, "hud", null);
        if (ticks == 75) { mc.setScreen(null); Blossom.pressed(Blossom.CLIENT.menuKey.code); }
        if (ticks == 90) { if (!(mc.currentScreen instanceof ModuleMenu)) fail("right shift did not open the menu"); photo(mc, "menu"); }
        if (ticks == 92) ((ModuleMenu) mc.currentScreen).type("fire");
        shot(mc, 105, "search", null);
        shot(mc, 125, "settings", new ModuleMenu(null, Blossom.CROSSHAIR));
        if (ticks == 127) ((ModuleMenu) mc.currentScreen).pick(Blossom.HIT_COLOR.color);
        shot(mc, 138, "picker", null);
        shot(mc, 160, "client", new ModuleMenu(null, Blossom.CLIENT));
        shot(mc, 180, "editor", new HudEditor(null));
        shot(mc, 200, "pause", new GameMenuScreen());
        shot(mc, 220, "options", new SettingsScreen(null, mc.options));
        shot(mc, 236, "sounds", new net.minecraft.client.gui.screen.SoundsScreen(null, mc.options));
        if (ticks == 238) {
            before = new ArrayList<Boolean>();
            for (Module m : Blossom.ALL) { before.add(m.enabled); m.enabled = true; }
        }
        shot(mc, 256, "all-editor", new HudEditor(null));
        if (ticks == 258) mc.setScreen(null);
        shot(mc, 271, "all-hud", null);
        if (ticks == 272) tries = all();
        if (ticks > 272 && tries != null) {
            // Two each tick; every one is drawn or used at least once before the next.
            for (int i = 0; i < 2 && tried < tries.size(); i++) tries.get(tried++).run();
            if (tried < tries.size()) { ticks = 273; return; }
            Blossom.LOG.info("SMOKE tried " + tried + " values of " + Blossom.ALL.size() + " modules");
            tries = null;
            for (int i = 0; i < Blossom.ALL.size(); i++) {
                Module m = Blossom.ALL.get(i);
                m.enabled = before.get(i);
                for (Option o : m.options) o.reset();
            }
            ticks = 276;
        }
        // The first seconds are for the chunks, then 15 seconds of counting.
        if (ticks == 420) { since = System.nanoTime(); frames = 0; }
        if (ticks == 720) counted = frames * 1e9 / (System.nanoTime() - since);
        dressed(mc);
        turbo(mc);
        if (ticks == 2000) {
            Blossom.LOG.info(String.format(java.util.Locale.ROOT, "SMOKE FPS %.1f on Java %s", counted, System.getProperty("java.version")));
            Blossom.save();
            Config.load();
            Blossom.LOG.info("SMOKE PASS");
        }
    }

    /** Cosmetics, emotes, skies and motion blur, each with a picture. */
    private static void dressed(MinecraftClient mc) {
        if (ticks == 725) { mc.setScreen(null); Blossom.TIME.enabled = true; Blossom.WEATHER.enabled = true; mc.options.perspective = 1; mc.player.inventory.armor[3] = null; }
        shot(mc, 760, "wear-back", null);
        if (ticks == 762) mc.options.perspective = 2;
        shot(mc, 780, "wear-front", null);
        if (ticks == 782) mc.player.inventory.armor[3] = new ItemStack(Items.DIAMOND_HELMET);
        shot(mc, 795, "wear-helmet", null);
        if (ticks == 796) mc.options.perspective = 0;
        String[] acts = {"WAVE", "DAB", "VAPE", "FLOSS"};
        for (int i = 0; i < acts.length; i++) {
            if (ticks == 800 + i * 40 && !Acting.play(acts[i])) Blossom.LOG.warn("SMOKE no emote {}", acts[i]);
            if (ticks == 825 + i * 40) { if (!Acting.isPlaying() || mc.options.perspective == 0) fail("the emote " + acts[i] + " did not play"); photo(mc, "emote-" + acts[i].toLowerCase(java.util.Locale.ROOT)); }
            if (ticks == 838 + i * 40) { Acting.stop(); if (mc.options.perspective != 0) fail("the view did not come back after an emote"); }
        }
        if (ticks == 965) Blossom.pressed(Blossom.EMOTES.key.code);
        if (ticks == 990) { if (!(mc.currentScreen instanceof EmoteMenu)) fail("B did not open the emotes"); photo(mc, "emotes"); ((EmoteMenu) mc.currentScreen).find("da"); }
        shot(mc, 1010, "emotes-search", null);
        if (ticks == 1012) { mc.setScreen(null); Blossom.SKIES.enabled = true; mc.player.pitch = -18f; }
        int looks = Blossom.SKIES.look.all.length;
        for (int i = 0; i < looks; i++) {
            if (ticks == 1015 + i * 15) { Blossom.SKIES.look.at = i; since = System.nanoTime(); frames = 0; }
            if (ticks == 1028 + i * 15) { photo(mc, "sky-" + i); Blossom.LOG.info(String.format(java.util.Locale.ROOT, "SMOKE sky %s %.1f FPS", Blossom.SKIES.look.value(), frames * 1e9 / (System.nanoTime() - since))); }
        }
        if (ticks == 1260) {
            if (!Skies.on()) fail("the skies can't be drawn");
            Blossom.SKIES.enabled = false;
            Blossom.BLUR.enabled = true;
            mc.player.pitch = 5f;
        }
        for (int i = 0; i < 3; i++) {
            if (ticks == 1262 + i * 25) { Blossom.BLUR.kind.at = i; Blossom.BLUR.strength.value = 80f; }
            if (ticks > 1262 + i * 25 && ticks <= 1280 + i * 25) { if (i == 2) mc.player.velocityY = 1.6; else mc.player.yaw += 9f; }
            if (ticks == 1280 + i * 25) photo(mc, "blur-" + (i + 1));
        }
        if (ticks == 1345) {
            if (!Blur.works()) fail("the motion blur can't be drawn");
            for (Module m : new Module[] {Blossom.BLUR, Blossom.SKIES}) { m.enabled = false; for (Option o : m.options) o.reset(); }
            Blossom.TIME.enabled = Blossom.WEATHER.enabled = false;
        }
    }

    /** Time spent handing the world over, by MixinWorldRenderer. */
    static long world;

    /** The same view with Turbo, without and with it again: a picture, the frame rate and the time each. */
    private static void turbo(MinecraftClient mc) {
        if (ticks == 1350) { mc.setScreen(null); mc.options.perspective = 0; mc.player.yaw = 45f; mc.player.pitch = 12f; Blossom.TIME.enabled = Blossom.WEATHER.enabled = true; }
        String[] names = {"turbo-on", "turbo-off", "turbo-again"};
        for (int i = 0; i < names.length; i++) {
            int from = 1360 + i * 200;
            if (ticks == from) Blossom.TURBO.enabled = i != 1;
            if (ticks == from + 100) { since = System.nanoTime(); frames = 0; world = 0; }
            if (ticks != from + 190) continue;
            Blossom.LOG.info(String.format(java.util.Locale.ROOT, "SMOKE %s %.1f FPS, world %d us a frame, %d calls, %d corners, %d left out, %d regions", names[i],
                    frames * 1e9 / (System.nanoTime() - since), world / 1000 / Math.max(1, frames), Turbo.calls, Turbo.corners, Turbo.spared, Turbo.regions()));
            photo(mc, names[i]);
            if (Turbo.on() != (i != 1)) fail("Turbo is " + (i == 1 ? "still on" : "not on"));
            if (i != 1 && (Turbo.calls == 0 || Turbo.corners == 0)) fail("Turbo draws nothing");
            if (i == 1 && Turbo.regions() != 0) fail("Turbo kept its buffers");
        }
        if (ticks == 1990) Blossom.TIME.enabled = Blossom.WEATHER.enabled = false;
    }

    /** Every setting of every module at every value worth trying. */
    private static List<Runnable> all() {
        List<Runnable> out = new ArrayList<Runnable>();
        for (Module m : Blossom.ALL) for (Option option : m.options) {
            if (option instanceof Option.Toggle) {
                final Option.Toggle o = (Option.Toggle) option;
                for (int i = 0; i < 2; i++) out.add(new Runnable() { public void run() { o.on ^= true; } });
            } else if (option instanceof Option.Slider) {
                final Option.Slider o = (Option.Slider) option;
                for (final float v : new float[] {o.min, (o.min + o.max) / 2f, o.max}) out.add(new Runnable() { public void run() { o.set(v); } });
            } else if (option instanceof Option.Choice) {
                final Option.Choice o = (Option.Choice) option;
                for (int i = 0; i < o.all.length; i++) out.add(new Runnable() { public void run() { o.turn(1); } });
            } else if (option instanceof Option.Tint) {
                final Option.Tint o = (Option.Tint) option;
                out.add(new Runnable() { public void run() { o.value = 0x3DDC84; } });
            }
        }
        return out;
    }

    /** Opens the screen a little before its picture is taken; without one, whatever is open. */
    private static void shot(MinecraftClient mc, int at, String name, Screen screen) {
        if (screen != null && ticks == at - 15) mc.setScreen(screen);
        if (ticks == at) photo(mc, name);
    }

    private static void photo(MinecraftClient mc, String name) {
        ScreenshotUtils.saveScreenshot(mc.runDirectory, name + ".png", mc.width, mc.height, mc.getFramebuffer());
    }

    private static void fail(String why) {
        Blossom.LOG.error("SMOKE FAILED: " + why);
        System.exit(1);
    }
}
