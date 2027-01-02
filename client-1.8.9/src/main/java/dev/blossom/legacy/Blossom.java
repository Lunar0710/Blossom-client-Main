package dev.blossom.legacy;

import dev.blossom.legacy.gui.BlossomPause;
import dev.blossom.legacy.gui.BlossomTitle;
import dev.blossom.legacy.gui.HudEditor;
import dev.blossom.legacy.gui.ModuleMenu;
import dev.blossom.legacy.mixin.DirtAccessor;
import dev.blossom.legacy.wear.Acting;
import dev.blossom.legacy.wear.EmoteMenu;
import dev.blossom.legacy.wear.Loadout;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.Window;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Blossom for Minecraft 1.8.9. */
public final class Blossom implements ClientModInitializer {
    public static final Logger LOG = LogManager.getLogger("Blossom");

    public static final Mods.Client CLIENT = new Mods.Client();
    public static final Mods.Sprint SPRINT = new Mods.Sprint();
    public static final Mods.Sneak SNEAK = new Mods.Sneak();
    public static final Mods.Zoom ZOOM = new Mods.Zoom();
    public static final Mods.Fullbright FULLBRIGHT = new Mods.Fullbright();
    public static final Mods.HurtCam HURT_CAM = new Mods.HurtCam();
    public static final Mods.Crosshair CROSSHAIR = new Mods.Crosshair();
    public static final Mods.Outline OUTLINE = new Mods.Outline();
    public static final Mods.Time TIME = new Mods.Time();
    public static final Mods.Weather WEATHER = new Mods.Weather();
    public static final Mods.Fov FOV = new Mods.Fov();
    public static final Mods.OldAnimations OLD_ANIMATIONS = new Mods.OldAnimations();
    public static final Mods.HitColor HIT_COLOR = new Mods.HitColor();
    public static final Mods.LowFire LOW_FIRE = new Mods.LowFire();
    public static final Mods.Scoreboard SCOREBOARD = new Mods.Scoreboard();

    public static final Mods.Turbo TURBO = new Mods.Turbo();
    public static final Mods.Cosmetics COSMETICS = new Mods.Cosmetics();
    public static final Mods.Emotes EMOTES = new Mods.Emotes();
    public static final Mods.MotionBlur BLUR = new Mods.MotionBlur();
    public static final Mods.Skies SKIES = new Mods.Skies();

    /** What the menu lists. */
    public static final List<Module> MODULES = Arrays.asList(
            new Huds.Fps(), new Huds.Cps(), new Huds.Ping(), new Huds.Keystrokes(), new Huds.ComboHud(), new Huds.Reach(),
            new Huds.Armor(), new Huds.Potions(), new Huds.Coordinates(), new Huds.Direction(), SCOREBOARD,
            new Huds.Arrows(), new Huds.HealPotions(), new Huds.Apples(), new Huds.Speed(), new Huds.Clock(), new Huds.Playtime(),
            new Huds.Server(), new Huds.Memory(),
            SPRINT, SNEAK, OLD_ANIMATIONS, CROSSHAIR, HIT_COLOR, LOW_FIRE, HURT_CAM, FOV,
            COSMETICS, EMOTES, SKIES, BLUR, TURBO,
            ZOOM, FULLBRIGHT, OUTLINE, TIME, WEATHER);
    static final List<Module> ALL = new ArrayList<Module>(MODULES);
    static { ALL.add(CLIENT); }

    private static boolean openMenu, openEmotes, dressed;
    /** The game's own pause menu, asked for on purpose. */
    private static Screen original;
    private static float zoom = 1f, wheel = 1f;
    private static long zoomTime;
    private static boolean zooming, wasSmooth;

    @Override
    public void onInitializeClient() {
        Config.load();
        Loadout.watch();
        LOG.info("Blossom Client loaded successfully (1.8.9, {} modules)", MODULES.size());
    }

    public static String version() {
        String v = FabricLoader.getInstance().getModContainer("blossom").get().getMetadata().getVersion().getFriendlyString();
        return v.contains("+") ? v.substring(0, v.indexOf('+')) : v;
    }

    public static void save() { Config.save(); }

    /** Once per press of a key or mouse button while no screen is open; mouse buttons are -100 and up. */
    public static void pressed(int code) {
        if (code == -100) Clicks.LEFT.add();
        else if (code == -99) Clicks.RIGHT.add();
        else if (code > 0 && code == CLIENT.menuKey.code) openMenu = true;
        else if (code > 0 && EMOTES.enabled && code == EMOTES.key.code) { if (Acting.isPlaying()) Acting.stop(); else openEmotes = true; }
        if (code > 0 && SNEAK.enabled && code == SNEAK.key.code) SNEAK.down ^= true;
    }

    public static void tick(MinecraftClient mc) {
        if (!dressed) {
            dressed = true;
            DirtAccessor.blossom$setDirt(Draw.plain());
        }
        Turbo.tick(mc);
        if (Boolean.getBoolean("blossom.smoke")) Smoke.tick(mc);
        if (mc.player == null) { openMenu = openEmotes = false; if (Acting.isPlaying()) Acting.stop(); SNEAK.down = false; return; }
        Combo.tick(mc);
        Acting.tick(mc);
        if (openEmotes) {
            openEmotes = false;
            if (mc.currentScreen == null) mc.setScreen(new EmoteMenu());
        }
        if (openMenu) {
            openMenu = false;
            if (mc.currentScreen == null) mc.setScreen(new ModuleMenu(null));
        }
        if (mc.currentScreen != null) return;
        if (SPRINT.enabled) KeyBinding.setKeyPressed(mc.options.sprintKey.getCode(), true);
        if (SNEAK.enabled && SNEAK.down) KeyBinding.setKeyPressed(mc.options.sneakKey.getCode(), true);
        if (!SNEAK.down && sneaking) KeyBinding.setKeyPressed(mc.options.sneakKey.getCode(), false);
        sneaking = SNEAK.enabled && SNEAK.down;
        // As in 1.7: the arm goes on swinging at a block while something is used. Only on your own screen.
        if (OLD_ANIMATIONS.enabled && OLD_ANIMATIONS.dig.on && mc.player.isUsingItem() && mc.options.attackKey.isPressed()
                && mc.result != null && mc.result.type == BlockHitResult.Type.BLOCK
                && (!mc.player.handSwinging || mc.player.handSwingTicks >= 3 || mc.player.handSwingTicks < 0)) {
            mc.player.handSwingTicks = -1;
            mc.player.handSwinging = true;
        }
    }

    private static boolean sneaking;

    /** Blossom's own menus in place of the game's. */
    public static Screen swap(MinecraftClient mc, Screen wanted) {
        if (CLIENT.mainMenu.on && (wanted == null ? mc.world == null : wanted.getClass() == TitleScreen.class)) return new BlossomTitle();
        if (CLIENT.pauseMenu.on && wanted != null && wanted.getClass() == GameMenuScreen.class && wanted != original) return new BlossomPause();
        return wanted;
    }

    public static void openOriginalPause(MinecraftClient mc) {
        original = new GameMenuScreen();
        mc.setScreen(original);
    }

    public static void drawHud(MinecraftClient mc) {
        Smoke.frames++;
        if (mc.options.debugEnabled || mc.currentScreen instanceof HudEditor || mc.currentScreen instanceof ModuleMenu || mc.currentScreen instanceof EmoteMenu) return;
        Draw.begin();
        Window window = new Window(mc);
        if (CROSSHAIR.enabled && mc.currentScreen == null && mc.options.perspective == 0) {
            boolean onPlayer = mc.result != null && mc.result.entity instanceof PlayerEntity;
            CROSSHAIR.draw((float) window.getScaledWidth() / 2f, (float) window.getScaledHeight() / 2f, onPlayer);
        }
        drawHud(mc, window.getWidth(), window.getHeight(), false);
    }

    public static void drawHud(MinecraftClient mc, int width, int height, boolean editor) {
        for (Module m : MODULES) if (m.enabled && m instanceof HudModule) ((HudModule) m).show(mc, width, height, editor);
    }

    private static boolean zoomHeld(MinecraftClient mc) { return ZOOM.enabled && mc.currentScreen == null && ZOOM.key.held(); }

    /** The mouse wheel while zooming; true when it was used for that. */
    public static boolean wheel(int by) {
        if (!zoomHeld(MinecraftClient.getInstance()) || !ZOOM.scroll.on) return false;
        wheel = Math.max(0.3f, Math.min(6f, wheel * (by > 0 ? 1.25f : 0.8f)));
        return true;
    }

    /** What the field of view is divided by. */
    public static float zoom(MinecraftClient mc) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - zoomTime) / 1e9f);
        zoomTime = now;
        boolean held = zoomHeld(mc);
        if (held != zooming) {
            zooming = held;
            if (held) { wheel = 1f; wasSmooth = mc.options.smoothCameraEnabled; }
            if (ZOOM.steady.on || !held) mc.options.smoothCameraEnabled = held || wasSmooth;
        }
        float to = held ? Math.max(1.1f, ZOOM.factor.value * wheel) : 1f;
        zoom = ZOOM.smooth.on ? Draw.approach(zoom, to, dt, 14f) : to;
        return zoom;
    }

    /** Whether the key was pressed that closes the menu again. */
    public static boolean closes(int code) { return code == Keyboard.KEY_ESCAPE || code == CLIENT.menuKey.code; }
}
