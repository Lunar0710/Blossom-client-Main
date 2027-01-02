package dev.crystal.client.module;

import dev.crystal.client.event.EventBus;
import dev.crystal.client.module.hud.*;
import dev.crystal.client.module.misc.*;
import dev.crystal.client.module.movement.*;
import dev.crystal.client.module.player.*;
import dev.crystal.client.module.render.*;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import java.util.stream.Collectors;

public class ModuleManager {

    private final List<Module> modules = new ArrayList<>();
    /**
     * Name -> module, so lookups are a hash probe instead of a stream scan.
     * getModuleByName() is called from render hot paths (FOV, camera, world
     * and HUD rendering) more than twenty times per frame; scanning all 82
     * modules with equalsIgnoreCase each time allocated a stream, a lambda and
     * an Optional per call, which showed up as uneven frame times.
     */
    private final Map<String, Module> byName = new HashMap<>();
    private final EventBus eventBus;

    public ModuleManager(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    public void initModules() {
        // Player
        register(new HitSound());
        register(new SkinChanger());
        register(new AutoRespawn());
        register(new InventoryCleanup());
        register(new AutoTool());
        register(new dev.crystal.client.module.player.Emotes());
        register(new dev.crystal.client.module.player.CosmeticsMenu());
        register(new dev.crystal.client.module.player.BlossomPacks());
        register(new Cooldowns());
        register(new PotionEffectsDisplay());
        register(new SaturationDisplay());
        register(new ToggleSneakSprint());
        register(new NickHider());
        register(new dev.crystal.client.module.misc.StreamerUtils());
        register(new dev.crystal.client.module.player.DropProtection());
        register(new LowHealthWarning());
        register(new DurabilityWarning());

        // Movement
        register(new Sprint());
        register(new AutoJump());
        register(new Freelook());
        register(new Snaplook());
        register(new dev.crystal.client.module.movement.CreativeFlySpeed());
        register(new MomentumMod());

        // Render
        register(new NoHurtCam());
        register(new Zoom());
        register(new Lighting());
        register(new MenuBlur());
        register(new Titles());
        register(new ScrollableTooltips());
        register(new BlockOutline());
        register(new ChunkBorders());
        //? if >=1.21.6
        register(new ColorSaturation());
        register(new Crosshair());
        register(new AttackIndicator());
        register(new FogCustomizer());
        register(new dev.crystal.client.module.render.SkyColor());
        // Everything for the frame rate in one module: in Blossom Lite that is LiteBoost.
        if (dev.crystal.client.Lite.ON) register(new dev.crystal.client.module.render.LiteBoost());
        else {
            register(new dev.crystal.client.module.render.RenderLimits());
            register(new dev.crystal.client.module.render.FastFrames());
        }
        register(new dev.crystal.client.module.render.AutoFps());
        register(new dev.crystal.client.module.render.CrowdBoost());
        register(new dev.crystal.client.module.render.HitMarker());
        register(new dev.crystal.client.module.hud.PotCounter());
        register(new dev.crystal.client.module.player.TotemPops());
        register(new dev.crystal.client.module.render.Overlays());
        register(new dev.crystal.client.module.render.KillEffect());
        register(new dev.crystal.client.module.render.Trail());
        register(new dev.crystal.client.module.render.DamageNumbers());
        register(new dev.crystal.client.module.render.TargetRing());
        register(new dev.crystal.client.module.render.JumpRings());
        register(new dev.crystal.client.module.hud.InventoryHUD());
        register(new dev.crystal.client.module.hud.TPSDisplay());
        register(new dev.crystal.client.module.hud.OpponentArmor());
        register(new dev.crystal.client.module.hud.ArrowCounter());
        register(new dev.crystal.client.module.hud.TotemWarning());
        register(new dev.crystal.client.module.hud.ElytraInfo());
        register(new dev.crystal.client.module.hud.FreeSlots());
        register(new dev.crystal.client.module.hud.FoodCounter());
        register(new dev.crystal.client.module.hud.XpDisplay());
        register(new dev.crystal.client.module.hud.DistanceCounter());
        register(new dev.crystal.client.module.hud.FallDistance());
        register(new dev.crystal.client.module.hud.BreakReminder());
        register(new dev.crystal.client.module.player.DeathCoords());
        register(new dev.crystal.client.module.hud.MediaPlayer());
        if (!dev.crystal.client.Lite.ON) register(new PerformanceMode());
        register(new BackgroundFps());
        register(new CapeFlutter());
        register(new FOVChanger());
        register(new Hitbox());
        register(new WeatherChanger());
        register(new WAILA());

        // Misc
        register(new AutoReconnect());
        register(new ChatFilter());
        register(new ChatMod());
        register(new HypixelBedwars());
        register(new HypixelMods());
        register(new ScreenshotUploader());
        register(new Waypoints());
        register(new dev.crystal.client.module.misc.ChestSearch());
        register(new dev.crystal.client.module.render.ItemInfos());
        register(new ActionBarDisplay());
        register(new AutoTextHotkey());
        register(new CrystalMenu());
        register(new dev.crystal.client.module.misc.Profiles());
        register(new HypixelQuickplay());
        register(new PackDisplay());
        register(new TimeChanger());
        register(new CustomMainMenu());

        // HUD
        register(new FPSDisplay());
        register(new dev.crystal.client.module.hud.FrameGraph());
        register(new FpsBench());
        register(new CPSDisplay());
        register(new Coordinates());
        register(new ArmorDisplay());
        register(new PingDisplay());
        register(new Keystrokes());
        register(new TargetHUD());
        register(new BossBar());
        //? if >=1.21.6
        register(new LocatorBarHUD());
        register(new DirectionHUD());
        register(new Scoreboard());
        register(new ComboCounter());
        register(new DayCounter());
        register(new ItemCounter());
        register(new ItemTracker());
        register(new MemoryUsage());
        register(new Playtime());
        register(new PvPInfo());
        register(new dev.crystal.client.module.hud.SessionStats());
        register(new dev.crystal.client.module.hud.FightTimer());
        register(new dev.crystal.client.module.hud.JumpReset());
        register(new dev.crystal.client.module.hud.BreakProgress());
        register(new dev.crystal.client.module.hud.PickupLog());
        register(new ReachDisplay());
        register(new Stopwatch());
        register(new TNTCountdown());
        register(new ClockDisplay());
        register(new ServerAddressDisplay());
        register(new SpeedDisplay());
        register(new BiomeDisplay());
        register(new LightLevelDisplay());
        register(new PlayerCountDisplay());
        register(new dev.crystal.client.module.render.TextStyle());
        register(new dev.crystal.client.module.misc.SmoothScroll());
        register(new dev.crystal.client.module.render.ShinyPots());
        register(new dev.crystal.client.module.render.HitColor());
        register(new dev.crystal.client.module.render.NameTags());
        register(new dev.crystal.client.module.render.TeamView());
        register(new dev.crystal.client.module.render.BlossomLogo());
        register(new dev.crystal.client.module.render.SmartCulling());
        register(new dev.crystal.client.module.render.ParticleChanger());
        register(new dev.crystal.client.module.render.BetterSounds());
        register(new dev.crystal.client.module.misc.PackOrganizer());
        register(new dev.crystal.client.module.render.Items2D());
        register(new dev.crystal.client.module.render.ItemPhysics());
        //? if >=1.21.6
        register(new dev.crystal.client.module.render.MotionBlur());
        register(new dev.crystal.client.module.render.WorldEditCUI());
        register(new dev.crystal.client.module.misc.MumbleLink());
        register(new dev.crystal.client.module.render.Skins3D());
        register(new dev.crystal.client.module.render.HeldItem());
        register(new dev.crystal.client.module.render.OldAnimations());
        register(new dev.crystal.client.module.render.BigDrops());
        register(new dev.crystal.client.module.render.ItemPiles());
        register(new dev.crystal.client.module.hud.VanillaHud());
        register(new dev.crystal.client.module.misc.SmartDisconnect());
        register(new dev.crystal.client.module.misc.ShulkerPreview());
        register(new dev.crystal.client.module.render.PopGhost());
        register(new dev.crystal.client.module.render.SpawnLight());
        register(new dev.crystal.client.module.render.ShotTrail());
        register(new dev.crystal.client.module.misc.ChatCalculator());
        register(new dev.crystal.client.module.hud.CrystalRate());
        register(new dev.crystal.client.module.hud.BowPower());
        register(new dev.crystal.client.module.hud.PotHeal());
        register(new dev.crystal.client.module.hud.RefillReminder());
        register(new dev.crystal.client.module.hud.AppleTimer());
        register(new dev.crystal.client.module.hud.MaceBonus());
        register(new dev.crystal.client.module.hud.FightReport());
        register(new dev.crystal.client.module.hud.KillBanner());
        register(new dev.crystal.client.module.hud.ShieldBreak());
        register(new dev.crystal.client.module.hud.HorseStats());
        register(new dev.crystal.client.module.hud.OwnText("Eigener Text", 228));
        register(new dev.crystal.client.module.hud.OwnText("Eigener Text 2", 244));
        register(new dev.crystal.client.module.render.HitDirection());
        register(new dev.crystal.client.module.misc.PhotoMode());
        register(new dev.crystal.client.module.misc.TabList());
        register(new dev.crystal.client.module.render.LootBeam());
        //? if >=1.21.6 {
        register(new dev.crystal.client.module.render.SkyStyle());
        register(new dev.crystal.client.module.render.WorldShader());
        //?}
        //? if >=1.21.9
        register(new dev.crystal.client.module.misc.ChatHeads());
    }

    /** Module by its class, for hot paths. Filled once at registration; modules are never replaced. */
    private final Map<Class<?>, Module> byType = new HashMap<>();

    /**
     * The module of this type if it is enabled, otherwise null. Allocation-free,
     * unlike getModuleByName(..).filter(..).map(..), which render and world hooks
     * called many times per frame (weather and time of day are queried per
     * rain column and per light update).
     */
    @SuppressWarnings("unchecked")
    public <T extends Module> T getEnabled(Class<T> type) {
        Module module = byType.get(type);
        return module != null && module.isEnabled() ? (T) module : null;
    }

    /** The module of this type whether or not it is enabled. */
    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> type) {
        return (T) byType.get(type);
    }

    private void register(Module module) {
        modules.add(module);
        byType.put(module.getClass(), module);
        byName.put(module.getName(), module);
        byName.putIfAbsent(module.getName().toLowerCase(Locale.ROOT), module);
    }

    /**
     * The live list, wrapped once. Wrapping on every call allocated a new
     * unmodifiable view each frame - the HUD iterates this every frame.
     */
    private final List<Module> modulesView = Collections.unmodifiableList(modules);

    public List<Module> getModules() {
        return modulesView;
    }

    public List<Module> getModulesByCategory(ModuleCategory category) {
        return modules.stream()
                .filter(m -> m.getCategory() == category)
                .collect(Collectors.toList());
    }

    public Optional<Module> getModuleByName(String name) {
        // Exact name first: every internal caller uses the canonical spelling, so
        // the lower-casing (a new String per call, 20+ times a frame) is skipped.
        Module exact = byName.get(name);
        return Optional.ofNullable(exact != null ? exact : byName.get(name.toLowerCase(Locale.ROOT)));
    }

    /** The modules that are on because their key is held right now. */
    private final java.util.Set<Module> held = new java.util.HashSet<>();

    /** Once a tick: the mouse's buttons as keys, and the modules that are on only while their key is held. */
    public void tickKeys(net.minecraft.client.Minecraft mc) {
        dev.crystal.client.util.Keys.pollMouse(mc, button -> {
            if (mc.screen != null) return;
            if (dev.crystal.client.module.misc.CrystalMenu.isKey(button)) mc.setScreen(new dev.crystal.client.gui.HudEditorScreen());
            else handleKeybind(button);
        });
        for (Module module : modules) {
            boolean wasHeld = !held.isEmpty() && held.contains(module);
            if (!module.isHoldKey() && !wasHeld) continue;
            boolean down = module.isHoldKey() && mc.screen == null && mc.player != null && dev.crystal.client.util.Keys.down(mc, module.getKeybind());
            if (down == wasHeld) continue;
            if (down) held.add(module); else held.remove(module);
            if (module.isSwitchedOn() != down) module.toggle();
        }
    }

    public void handleKeybind(int key) {
        // An unbound module's keybind IS GLFW_KEY_UNKNOWN (-1), and GLFW reports
        // that same -1 for keys it can't map - which Alt+Tab produces. Without
        // this guard every single unbound module got toggled on the way out of
        // the window and toggled back on the way in.
        if (key == GLFW.GLFW_KEY_UNKNOWN) return;

        for (Module module : modules) {
            if (!module.isHoldKey() && dev.crystal.client.util.Keys.has(module.getKeybind(), key)) {
                module.toggle();
            }
        }
    }
}
