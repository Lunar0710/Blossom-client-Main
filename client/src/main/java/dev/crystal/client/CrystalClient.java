package dev.crystal.client;

import dev.crystal.client.config.ConfigManager;
import dev.crystal.client.config.HudPreset;
import dev.crystal.client.config.HudPresetManager;
import dev.crystal.client.config.ThemeManager;
import dev.crystal.client.event.EventBus;
import dev.crystal.client.gui.CrystalHUD;
import dev.crystal.client.module.ModuleManager;
import dev.crystal.client.module.player.SkinChanger;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=1.21.6
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;

import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.word;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CrystalClient implements ClientModInitializer {

    /** Where Blossom's pictures and fonts live in the jar (assets/crystal); the mod itself is {@link #ID}. */
    public static final String MOD_ID = "crystal";
    public static final String ID = "blossom-client";
    public static final String NAME = "Blossom Client";
    public static final String VERSION = "2.0.0-beta.35";
    /** What players see: "1.2", with hotfixes named in the release, not the number. */
    public static final String DISPLAY_VERSION = VERSION.replaceFirst("^(\\d+\\.\\d+)\\..*$", "$1");
    public static final Logger LOGGER = LoggerFactory.getLogger("Blossom");

    private static CrystalClient instance;

    private ModuleManager moduleManager;
    private ConfigManager configManager;
    private ThemeManager themeManager;
    private HudPresetManager hudPresetManager;
    private EventBus eventBus;
    private CrystalHUD hud;

    @Override
    public void onInitializeClient() {
        instance = this;
        dev.crystal.client.util.StartupTimer.initStarted();
        LOGGER.info("[Blossom] Initializing {} v{}", NAME, VERSION);

        eventBus = new EventBus();
        configManager = new ConfigManager();
        themeManager = new ThemeManager();
        dev.crystal.client.module.render.TextStyle.registerPacks();
        moduleManager = new ModuleManager(eventBus);
        hud = new CrystalHUD(moduleManager);

        // Modules must exist before load() can restore anything into them —
        // loading first (the old order) silently did nothing, since
        // getModuleManager().getModules() was still empty at that point, so
        // every module always came back at its constructor default no matter
        // what the player had toggled last session.
        moduleManager.initModules();
        dev.crystal.client.gui.MenuSwap.register();
        dev.crystal.client.module.misc.ChestSearch.register();
        dev.crystal.client.util.GraphicsApi.register();
        boolean hadSavedConfig = configManager.load();
        themeManager.load();

        hudPresetManager = new HudPresetManager(moduleManager);
        // Only force the default HUD layout for a fresh install — a loaded
        // config already restored each module's saved position/enabled state,
        // and re-applying DEFAULT here would stomp right back over it.
        if (!hadSavedConfig) {
            hudPresetManager.apply(HudPreset.DEFAULT);
        } else {
            hudPresetManager.moveOffOldDefaults();
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.tickKeys(client);
            eventBus.post(new dev.crystal.client.event.events.TickEvent(client));
            dev.crystal.client.net.CrystalNet.tick(client);
            dev.crystal.client.util.Fall.tick(client.player);
            //? if >=1.21.6
            dev.crystal.client.render.WorldEffect.tick(client);
        });

        // Other Blossom players' emotes and cosmetics; off without a server address.
        if (Lite.ON) LOGGER.info("[Blossom] Blossom Lite: fewer mobs and items drawn, all modules available");
        dev.crystal.client.net.CrystalNet.start();

        // Drawn after every vanilla HUD element, on top of them.
        //? if >=1.21.6 {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (drawContext, tickCounter) -> hud.render(drawContext, tickCounter.getGameTimeDeltaPartialTick(true)));
        //?} else {
        /*net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(
                (drawContext, tickCounter) -> hud.render(drawContext, tickCounter.getGameTimeDeltaPartialTick(true)));
        *///?}

        // Block outline, hitboxes and chunk borders draw in world space.
        dev.crystal.client.render.WorldRenderHandler.register();

        // Hats, masks, wings etc. from the launcher's Cosmetics page, on the player model.
        registerCosmeticsRenderer();

        // Colour grading and motion blur post effects.
        dev.crystal.client.util.PostEffects.register();

        // Frame rate per session, for the launcher's performance history.
        dev.crystal.client.util.PerfRecorder.register();

        // Hits, misses and rounds for the PvP HUD (HitMarker, TargetHUD).
        dev.crystal.client.util.CombatTracker.register();

        // A theme changed in the launcher reaches the running game.
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(new net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick() {
            private int ticks;

            @Override
            public void onEndTick(net.minecraft.client.Minecraft mc) {
                if (++ticks % 60 != 0) return;
                themeManager.refresh();
                dev.crystal.client.render.WorldText.forget();
                dev.crystal.client.render.NameTagKeeper.forget();
                if (dev.crystal.client.module.misc.CrystalMenu.usesWallpaper()) dev.crystal.client.util.Wallpaper.refresh();
            }
        });

        // The first start asks a few questions before the main menu (WelcomeScreen).
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(dev.crystal.client.gui.WelcomeScreen::showIfDue);

        // The first world asks how things should look, with the game itself as the picture (SetupScreen).
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.level != null && mc.screen == null && mc.player.tickCount > 40 && mc.getOverlay() == null
                    && dev.crystal.client.gui.SetupScreen.due()) {
                mc.setScreen(new dev.crystal.client.gui.SetupScreen(null));
            }
        });

        // Your real ping, for the Ping display.
        dev.crystal.client.util.PingMeter.register();

        // Joining a world or server: totem counts start over, and a profile
        // tied to that server loads itself.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            dev.crystal.client.module.player.TotemPops.reset();
            dev.crystal.client.module.hud.TPSDisplay.reset();
            client.execute(dev.crystal.client.module.misc.Profiles::onJoin);
        });

        // No-op unless started by the launcher's automated world test.
        dev.crystal.client.util.SmokeTest.registerIfRequested();

        // Skin preview, friend chat, invites and Hypixel quickplay.
        registerCommands();

        dev.crystal.client.util.StartupTimer.initFinished();
        LOGGER.info("[Blossom] {} loaded successfully!", NAME);
    }

    private void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("blossomskin")
                    .then(ClientCommandManager.argument("username", word())
                            .executes(ctx -> {
                                String name = getString(ctx, "username");
                                moduleManager.getModuleByName("SkinChanger")
                                        .filter(m -> m instanceof SkinChanger)
                                        .map(m -> (SkinChanger) m)
                                        .ifPresent(skin -> {
                                            skin.setTargetUsername(name);
                                            skin.setEnabled(true);
                                            ctx.getSource().sendFeedback(dev.crystal.client.util.Lang.literal(
                                                    "[Blossom] Previewing " + name + "'s skin"));
                                        });
                                return 1;
                            })));

            // Chat with a Blossom friend without leaving the game: /bmsg <name> <text>.
            // Goes to the Blossom server only, never into the Minecraft server's chat.
            dispatcher.register(ClientCommandManager.literal("bmsg")
                    .then(ClientCommandManager.argument("name", word())
                            .suggests((ctx, builder) -> {
                                for (String n : dev.crystal.client.net.CrystalNet.friendNames()) builder.suggest(n);
                                return builder.buildFuture();
                            })
                            .then(ClientCommandManager.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                    .executes(ctx -> {
                                        String name = getString(ctx, "name");
                                        String problem = dev.crystal.client.net.CrystalNet.sendChat(name, getString(ctx, "text"));
                                        if (problem != null) ctx.getSource().sendError(dev.crystal.client.util.Lang.literal("[Blossom] " + problem));
                                        else ctx.getSource().sendFeedback(Component.literal("\u2709 \u2192 " + name + ": " + getString(ctx, "text"))
                                                .withStyle(net.minecraft.ChatFormatting.GRAY));
                                        return 1;
                                    }))));
            // Invite a Blossom friend to the server you are on, and join one you were invited to.
            dispatcher.register(ClientCommandManager.literal("binvite")
                    .then(ClientCommandManager.argument("name", word())
                            .suggests((ctx, builder) -> {
                                for (String n : dev.crystal.client.net.CrystalNet.friendNames()) builder.suggest(n);
                                return builder.buildFuture();
                            })
                            .executes(ctx -> {
                                String problem = dev.crystal.client.net.CrystalNet.invite(getString(ctx, "name"));
                                if (problem != null) ctx.getSource().sendError(dev.crystal.client.util.Lang.literal("[Blossom] " + problem));
                                return 1;
                            })));
            dispatcher.register(ClientCommandManager.literal("bjoin")
                    .then(ClientCommandManager.argument("address", com.mojang.brigadier.arguments.StringArgumentType.string())
                            .executes(ctx -> {
                                String address = getString(ctx, "address");
                                if (!address.matches("[A-Za-z0-9.-]{1,253}(:\\d{1,5})?")) return 0;
                                var mc = net.minecraft.client.Minecraft.getInstance();
                                // Leave the current world first, then connect like the server list does.
                                mc.execute(() -> {
                                    if (mc.level != null) {
                                        //? if >=1.21.9 {
                                        mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
                                        //?} else if >=1.21.6 {
                                        /*mc.level.disconnect(Component.literal(""));
                                        mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen(), false);
                                        *///?} else {
                                        /*mc.level.disconnect();
                                        mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen(), false);
                                        *///?}
                                    }
                                    var data = new net.minecraft.client.multiplayer.ServerData(address, address, net.minecraft.client.multiplayer.ServerData.Type.OTHER);
                                    net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.TitleScreen(), mc,
                                            net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(address), data, false, null);
                                });
                                return 1;
                            })));
            dispatcher.register(ClientCommandManager.literal("bplay")
                    .then(ClientCommandManager.argument("mode", word())
                            .executes(ctx -> {
                                String mode = getString(ctx, "mode");
                                moduleManager.getModuleByName("HypixelQuickplay")
                                        .filter(dev.crystal.client.module.Module::isEnabled)
                                        .map(m -> (dev.crystal.client.module.misc.HypixelQuickplay) m)
                                        .ifPresentOrElse(
                                                q -> q.quickplay(mode),
                                                () -> ctx.getSource().sendFeedback(dev.crystal.client.util.Lang.literal(
                                                        "[Blossom] Enable the HypixelQuickplay module first.")));
                                return 1;
                            })));
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerCosmeticsRenderer() {
        //? if >=26 {
        /*net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register(
                (entityType, renderer, helper, context) -> {
        *///?} else {
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
                (entityType, renderer, helper, context) -> {
        //?}
                    //? if >=1.21.9 {
                    if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> player) {
                    //?} else {
                    /*if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer player) {
                    *///?}
                        helper.register(new dev.crystal.client.render.CosmeticsFeatureRenderer(
                                (net.minecraft.client.renderer.entity.RenderLayerParent) player));
                        helper.register(new dev.crystal.client.render.Skins3DFeatureRenderer(
                                (net.minecraft.client.renderer.entity.RenderLayerParent) player));
                    }
                });
    }

    public static CrystalClient getInstance() {
        return instance;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ThemeManager getThemeManager() {
        return themeManager;
    }

    public HudPresetManager getHudPresetManager() {
        return hudPresetManager;
    }

    public CrystalHUD getHud() {
        return hud;
    }

    public EventBus getEventBus() {
        return eventBus;
    }
}
