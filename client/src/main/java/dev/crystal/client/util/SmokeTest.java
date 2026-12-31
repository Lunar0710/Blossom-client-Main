package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.crystal.client.compat.InventoryCompat;

/**
 * Automated in-world check, used only by launcher/scripts/smoke-world.cjs.
 * Active solely when the JVM is started with -Dcrystal.smoke.screenshot; a
 * normal launch never sets it, so none of this runs for players.
 *
 * Once a singleplayer world is loaded it gives the player some damaged armor
 * (for the Armor HUD), switches to the front camera (to see cosmetics), takes
 * a screenshot and quits, logging a marker the script waits for.
 */
public final class SmokeTest {

    private static float pitchBefore;
    private static final String PROPERTY = "crystal.smoke.screenshot";
    /** Set instead of loading a world: photograph the main menu and quit. */
    private static final String MENU_ONLY = "crystal.smoke.menu";
    /** Set to photograph the landscape from a few angles, for the menu backdrop. */
    private static final String SCENE = "crystal.smoke.scene";
    private static final int SCENE_SHOTS = 6;
    /** Set to measure frame rate with groups of Blossom modules switched off in turn. */
    private static final String BENCH = "crystal.smoke.bench";
    private static int worldTicks = 0;
    private static int menuTicks = 0;
    private static int sceneStart = -1;
    /** When the world test asked to leave through the pause menu; 0 before and after. */
    private static long leftAt = 0;

    private SmokeTest() {}

    public static void registerIfRequested() {
        String name = System.getProperty(PROPERTY);
        if (name == null || name.isBlank()) return;
        CrystalClient.LOGGER.info("[Blossom] Smoke test active, screenshot: {}", name);
        // Near the end of Blossom's own start, which runs inside Minecraft's constructor.
        if (System.getProperty(BENCH) != null) clientReadyMs = sinceJvmStart();
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client, name));
    }

    /** Switches to a second account the way the menu does; the test's launcher side hands out a made-up one. */
    private static void accountTest(Minecraft mc) {
        if (!AccountSwitch.possible()) {
            CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
            GraphicsApi.restart(mc, !GraphicsApi.vulkan());
            return;
        }
        String before = mc.getUser().getName();
        AccountSwitch.to("00196142-0019-3019-8001-00196142c1a6", problem -> {
            String now = mc.getUser().getName();
            boolean ok = problem == null && "BlossomZwei".equals(now) && !now.equals(before)
                    && mc.getUser().getProfileId().toString().equals("00196142-0019-3019-8001-00196142c1a6");
            CrystalClient.LOGGER.info("[Blossom] Account switch test {}: {} -> {} {}", ok ? "PASS" : "FAILED", before, now, problem == null ? "" : problem);
            CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
            // Closes the way the button in the video settings does; smoke-world.cjs looks for the note it leaves.
            GraphicsApi.restart(mc, !GraphicsApi.vulkan());
        });
    }

    private static void tick(Minecraft mc, String screenshotName) {
        if (System.getProperty(BENCH) != null) startupMarks(mc);
        // The main menu is the one screen that shows the panorama behind
        // Blossom's own. The world test starts straight in a world and never
        // sees it, so it gets a run of its own: launched without a world, this
        // waits for the menu, photographs it and quits.
        if (mc.level == null) {
            // Back at the menu after the world test left through the pause menu.
            if (finished && leftAt > 0) {
                if (mc.getOverlay() == null && mc.screen instanceof dev.crystal.client.gui.CrystalTitleScreen) {
                    CrystalClient.LOGGER.info("[Blossom] Quit to title PASS: menu after {} ms",
                            System.currentTimeMillis() - leftAt);
                    leftAt = 0;
                    accountTest(mc);
                } else if (System.currentTimeMillis() - leftAt > 60_000) {
                    CrystalClient.LOGGER.info("[Blossom] Quit to title FAILED: world closed, menu never came");
                    leftAt = 0;
                    CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
                    mc.stop();
                }
                return;
            }
            if (System.getProperty(MENU_ONLY) == null) return;
            // Ticks run through the loading screens too, so count only the ones
            // where a menu is actually up: the loading overlay is gone and a
            // screen is showing.
            if (mc.getOverlay() != null || mc.screen == null) {
                menuTicks = 0;
                return;
            }
            if (!PackBench.tick(mc)) return;
            menuTicks++;
            String base = screenshotName.endsWith(".png")
                    ? screenshotName.substring(0, screenshotName.length() - 4) : screenshotName;
            if (menuTicks == 60) {
                Screenshot.grab(mc.gameDirectory, base + "-mainmenu.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (menuTicks >= 90) {
                CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
                mc.stop();
            }
            return;
        }
        if (mc.player == null) return;
        worldTicks++;

        if (STEADY) {
            steadyTick(mc);
            return;
        }
        if (System.getProperty(BENCH) != null) {
            benchTick(mc);
            return;
        }

        // A run that only takes landscape pictures, for the menu's backdrop.
        if (System.getProperty(SCENE) != null) {
            sceneTick(mc, screenshotName);
            return;
        }

        if (worldTicks == 30) profileTest();
        if (worldTicks == 30) fpsBenchTest(mc);
        // After tick 40, which fills the hotbar with the test gear.
        if (worldTicks >= 46 && worldTicks <= 300) pvpTest(mc);

        if (worldTicks == 40) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.player.setXRot(10f);
            var server = mc.getSingleplayerServer();
            if (server != null) {
                var uuid = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sp == null) return;
                    //? if >=1.21.6 && <26 {
                    sp.level().setDayTime(6000);
                    //?}
                    // No helmet, so hat and mask cosmetics stay visible in the screenshot.
                    equip(sp, EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE), 0.5f);
                    equip(sp, EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS), 0.8f);
                    equip(sp, EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS), 0.3f);
                    equip(sp, EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD), 0.2f);
                    sp.getInventory().setItem(3, new ItemStack(Items.ENDER_PEARL, 16));
                    // Flat worlds spawn slimes; one killed the test player mid-build once.
                    server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
                    placeCullingTargets(server.overworld(), sp.blockPosition());
                });
            }
        }

        // Half hungry with a steak in the off hand, for the gold rim and the preview on the hunger bar.
        if (worldTicks == 150 || worldTicks == 165) {
            boolean hungry = worldTicks == 150;
            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            if (server != null) server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sp == null) return;
                sp.getFoodData().setFoodLevel(hungry ? 9 : 20);
                sp.getFoodData().setSaturation(5f);
                sp.setItemSlot(EquipmentSlot.OFFHAND, hungry ? new ItemStack(Items.COOKED_BEEF) : ItemStack.EMPTY);
            });
        }

        if (worldTicks == 160) {
            Screenshot.grab(mc.gameDirectory, screenshotName, mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }

        // The Right Shift menu: module grid, then a settings page.
        String base = screenshotName.endsWith(".png") ? screenshotName.substring(0, screenshotName.length() - 4) : screenshotName;
        if (worldTicks == 170) mc.setScreen(new dev.crystal.client.gui.HudEditorScreen());
        if (worldTicks == 188) {
            Screenshot.grab(mc.gameDirectory, base + "-editor.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 192) mc.setScreen(new dev.crystal.client.gui.CrystalClientScreen());
        if (worldTicks == 210) {
            Screenshot.grab(mc.gameDirectory, base + "-menu.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 214 && mc.screen instanceof dev.crystal.client.gui.CrystalClientScreen menu) {
            menu.openSettingsForTest("ShulkerPreview");
            // The whole way of a shulker's tooltip, as an inventory asks for it.
            ItemStack box = new ItemStack(Items.SHULKER_BOX);
            box.set(net.minecraft.core.component.DataComponents.CONTAINER,
                    net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(new ItemStack(Items.TOTEM_OF_UNDYING))));
            var picture = box.getTooltipImage().map(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent::create).orElse(null);
            CrystalClient.LOGGER.info("[Blossom] Shulker test {}", picture instanceof dev.crystal.client.gui.ContainerTooltip ? "PASS" : "FAILED");
        }
        if (worldTicks == 232) {
            Screenshot.grab(mc.gameDirectory, base + "-settings.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }

        // The Cosmetics menu.
        if (worldTicks == 234) mc.setScreen(new dev.crystal.client.gui.CosmeticsScreen());
        if (worldTicks == 246) {
            Screenshot.grab(mc.gameDirectory, base + "-cosmetics.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }

        // The crosshair pixel editor, with a few pixels painted.
        if (worldTicks == 248) {
            CrystalClient.getInstance().getModuleManager().getModuleByName("Crosshair")
                    .filter(m -> m instanceof dev.crystal.client.module.render.Crosshair)
                    .map(m -> (dev.crystal.client.module.render.Crosshair) m)
                    .ifPresent(c -> mc.setScreen(new dev.crystal.client.gui.CrosshairEditorScreen(c)));
        }
        if (worldTicks == 258) {
            Screenshot.grab(mc.gameDirectory, base + "-crosshair.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }

        // The Blossom main menu over the world, for a look at its layout.
        if (worldTicks == 262) mc.setScreen(new dev.crystal.client.gui.CrystalTitleScreen());
        if (worldTicks == 276) {
            Screenshot.grab(mc.gameDirectory, base + "-titlescreen.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 278) mc.setScreen(new dev.crystal.client.gui.BlossomPauseScreen());
        if (worldTicks == 289) {
            Screenshot.grab(mc.gameDirectory, base + "-pause.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 290) mc.setScreen(null);

        // Back view for wings, backpack and the cape, once the menus are gone.
        if (worldTicks == 260) {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (worldTicks == 299) {
            Screenshot.grab(mc.gameDirectory, base + "-back.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }

        // SmartCulling: the walled-in stand must count as hidden, the open one as visible.
        // The culler answers from a background thread, so the result may take a
        // few passes; it counts as soon as it is right within the window.
        // With EntityCulling installed SmartCulling must stay off instead: no culling thread.
        if (cullingResult == null && worldTicks >= 100 && dev.crystal.client.ModCompat.replacedBy("SmartCulling") != null) {
            boolean thread = Thread.getAllStackTraces().keySet().stream().anyMatch(t -> "Blossom-Culling".equals(t.getName()));
            cullingResult = !thread;
            CrystalClient.LOGGER.info("[Blossom] Culling test {}: EntityCulling installed, SmartCulling off, culling thread running={}",
                    thread ? "FAILED" : "PASS", thread);
        }
        if (cullingResult == null && worldTicks >= 100 && worldTicks <= CULLING_DEADLINE) {
            Boolean walled = null, open = null;
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity.getCustomName() == null) continue;
                boolean hidden = dev.crystal.client.util.OcclusionCuller.isEntityHidden(entity.getId(), entity.getBoundingBox());
                if (CULL_WALLED.equals(entity.getCustomName().getString())) walled = hidden;
                if (CULL_OPEN.equals(entity.getCustomName().getString())) open = hidden;
            }
            boolean ok = Boolean.TRUE.equals(walled) && Boolean.FALSE.equals(open);
            if (ok || worldTicks == CULLING_DEADLINE) {
                cullingResult = ok;
                if (!ok) CrystalClient.LOGGER.info("[Blossom] Culling state: {} player={}",
                        dev.crystal.client.util.OcclusionCuller.debugState(), mc.player.position());
                CrystalClient.LOGGER.info("[Blossom] Culling test {}: walled={} open={}", ok ? "PASS" : "FAILED", walled, open);
            }
        }

        // Emotes (Blossom+): the wheel, then the player mid-dance from the front.
        if (worldTicks == 300) {
            CrystalClient.getInstance().getModuleManager().getModuleByName("Emotes").ifPresent(m -> m.setEnabled(true));
            mc.setScreen(new dev.crystal.client.gui.EmoteWheelScreen(false));
        }
        if (worldTicks == 305) {
            Screenshot.grab(mc.gameDirectory, base + "-emotes.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 306 && mc.screen instanceof dev.crystal.client.gui.EmoteWheelScreen wheel) {
            var one = dev.crystal.client.emote.Emote.values()[0];
            int none = wheel.find("zzzq"), named = wheel.find(Lang.t(one.label()).toLowerCase(java.util.Locale.ROOT)), some = wheel.find("a");
            wheel.point(1);
            CrystalClient.LOGGER.info("[Blossom] Emote search {}: {} / {} / {}", none == 0 && named >= 1 && some > named ? "PASS" : "FAILED", none, named, some);
        }
        if (worldTicks == 309) {
            Screenshot.grab(mc.gameDirectory, base + "-emotesearch.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 310) {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            dev.crystal.client.emote.EmotePlayer.play(dev.crystal.client.emote.Emote.DANCE, false);
        }
        if (worldTicks == 322) {
            CrystalClient.LOGGER.info("[Blossom] Emote playing: {}", dev.crystal.client.emote.EmotePlayer.isPlaying());
            Screenshot.grab(mc.gameDirectory, base + "-dance.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }

        // Blossom server (only when the test started one): another Blossom
        // player stands in front of us with their cape, hat and dance.
        boolean peerTest = System.getProperty("crystal.server") != null;
        if (peerTest && worldTicks == 330) spawnPeer(mc);
        if (peerTest && worldTicks == 345) mc.setScreen(null);
        if (peerTest && worldTicks == 350) {
            var peer = dev.crystal.client.net.PeerRegistry.get(PEER_UUID);
            // The cape the game hands the renderer for that player. Whether it
            // is drawn then also depends on the player's own "show cape"
            // setting, which a server sends and this stand-in doesn't have.
            var entity = mc.level.getEntity(peerEntityId);
            Identifier skinCape = entity instanceof net.minecraft.client.player.AbstractClientPlayer p
                    ? dev.crystal.client.compat.SkinCompat.capeTexture(p.getSkin()) : null;
            boolean capeOk = skinCape != null && skinCape.getPath().startsWith("peer_cape/cc-");
            CrystalClient.LOGGER.info("[Blossom] Peer test {}: connected={} peers={} cape={} skinCape={} items={} emote={}",
                    peer != null && dev.crystal.client.module.render.BlossomLogo.usesCrystal(PEER_UUID) && capeOk && !peer.items().isEmpty() && "DANCE".equals(peer.emote()) && "owner".equals(peer.rank()) ? "PASS" : "FAILED",
                    dev.crystal.client.net.CrystalNet.isConnected(), dev.crystal.client.net.PeerRegistry.size(),
                    peer == null ? null : peer.capeId(), skinCape, peer == null ? null : peer.items().keySet(), peer == null ? null : peer.emote());
            Screenshot.grab(mc.gameDirectory, base + "-peer.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }

        // Emotes with something in the air, from the front.
        if (worldTicks == 360) dev.crystal.client.emote.EmotePlayer.play(dev.crystal.client.emote.Emote.VAPE, false);
        if (worldTicks == 420) dev.crystal.client.emote.EmotePlayer.play(dev.crystal.client.emote.Emote.TSUNDERE, false);
        if (worldTicks == 385 || worldTicks == 418 || worldTicks == 440 || worldTicks == 472 || worldTicks == 508) {
            String shot = worldTicks < 420 ? "-vape" : "-tsundere";
            Screenshot.grab(mc.gameDirectory, base + shot + worldTicks + ".png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 512) mc.options.setCameraType(CameraType.FIRST_PERSON);

        // Choosing items and a colour, and the newest emotes on the wheel.
        var loot = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.LootBeam.class);
        if (worldTicks == 514) mc.setScreen(new dev.crystal.client.gui.ItemPickScreen(null, loot, (dev.crystal.client.module.ItemsSetting) loot.getSettings().get(1)));
        if (worldTicks == 520 && mc.screen instanceof dev.crystal.client.gui.ItemPickScreen pick) {
            int[] sizes = pick.sizes();
            CrystalClient.LOGGER.info("[Blossom] Item list {}: {} items in {} groups", sizes[0] > 900 && sizes[1] >= 8 ? "PASS" : "FAILED", sizes[0], sizes[1]);
        }
        if (worldTicks == 524) mc.setScreen(new dev.crystal.client.gui.ColorPickScreen(null, (dev.crystal.client.module.ColorSetting) loot.getSettings().get(loot.getSettings().size() - 1)));
        if (worldTicks == 534) {
            var wheel = new dev.crystal.client.gui.EmoteWheelScreen(false);
            mc.setScreen(wheel);
            wheel.lastPage();
            wheel.point(2);
        }
        if (worldTicks == 544) {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            dev.crystal.client.emote.EmotePlayer.play(dev.crystal.client.emote.Emote.ROCKET, false);
        }
        if (worldTicks == 522 || worldTicks == 532 || worldTicks == 542 || worldTicks == 557 || worldTicks == 576 || worldTicks == 592) {
            String shot = base + (worldTicks == 576 ? "-umbrella" : worldTicks == 592 ? "-sparkler" : worldTicks == 522 ? "-items" : worldTicks == 532 ? "-color" : worldTicks == 542 ? "-emotenew" : "-rocket") + ".png";
            Screenshot.grab(mc.gameDirectory, shot, mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (worldTicks == 558) {
            // Nothing in front of the emotes, and their own colours.
            CrystalClient.getInstance().getModuleManager().getModuleByName("ColorSaturation").ifPresent(m -> m.setEnabled(false));
            //? if <26
            mc.options.hideGui = true;
        }
        if (worldTicks == 558) dev.crystal.client.emote.EmotePlayer.play(dev.crystal.client.emote.Emote.UMBRELLA, false);
        if (worldTicks == 577) dev.crystal.client.emote.EmotePlayer.play(dev.crystal.client.emote.Emote.SPARKLER, false);
        if (worldTicks == 594) {
            //? if <26
            mc.options.hideGui = false;
            dev.crystal.client.emote.EmotePlayer.stop();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }

        // The vanilla screens behind the menu - options and the server list -
        // for a look at the skin Blossom gives their buttons and lists. They run
        // last, so they hold up nothing and collide with no other check.
        if (worldTicks > 596 && !uiShotsDone) {
            if (uiShotsStart == 0) uiShotsStart = worldTicks;
            int since = worldTicks - uiShotsStart;
            if (since == 2) {
                mc.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(null, mc.options/*? if >=26 {*//*, false*//*?}*/));
            }
            if (since == 12) {
                Screenshot.grab(mc.gameDirectory, base + "-options.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The video settings with the graphics API on them: Sodium's own page where it is installed.
            if (since == 13) {
                CrystalClient.LOGGER.info("[Blossom] Smoke graphics: {}", GraphicsApi.vulkan() ? "Vulkan" : "OpenGL");
                net.minecraft.client.gui.screens.Screen video = null;
                try {
                    video = (net.minecraft.client.gui.screens.Screen) Class.forName("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen")
                            .getMethod("createScreen", net.minecraft.client.gui.screens.Screen.class).invoke(null, mc.screen);
                } catch (ReflectiveOperationException noSodium) {
                    video = new net.minecraft.client.gui.screens.options.VideoSettingsScreen(mc.screen, mc, mc.options);
                }
                mc.setScreen(video);
            }
            if (since == 19) {
                Screenshot.grab(mc.gameDirectory, base + "-video.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 20) mc.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(null));
            if (since == 24) {
                Screenshot.grab(mc.gameDirectory, base + "-servers.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The profiles page, with two saved ones and the second in use.
            if (since == 26) {
                var config = CrystalClient.getInstance().getConfigManager();
                config.deleteProfile(5);
                for (String name : new String[]{"PvP", "Bauen"}) {
                    int slot = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.misc.Profiles.class).create();
                    config.renameProfile(slot, name, name.equals("PvP") ? "hugosmp.net" : null);
                }
                mc.setScreen(new dev.crystal.client.gui.ProfilesScreen());
            }
            if (since == 38) {
                Screenshot.grab(mc.gameDirectory, base + "-profiles.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The key bindings with something typed into their search.
            if (since == 39) {
                mc.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, mc.options));
                var keys = mc.screen;
                for (var child : keys.children()) {
                    if (child instanceof net.minecraft.client.gui.components.EditBox box) box.setValue("sh");
                }
            }
            if (since == 40) {
                Screenshot.grab(mc.gameDirectory, base + "-keys.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The Packs menu. Its selection lies in the shared folder before the game
            // starts, so by now this game folder has to hold and show the mix.
            if (since == 41) {
                boolean on = !dev.crystal.client.packs.Packs.pending()
                        && mc.getResourcePackRepository().getSelectedIds().contains("file/" + dev.crystal.client.packs.MixWriter.FOLDER);
                var crystal = mc.getResourceManager().getResource(net.minecraft.resources.Identifier.withDefaultNamespace("textures/item/end_crystal.png"));
                boolean seen = crystal.isPresent() && crystal.get().sourcePackId().equals("file/" + dev.crystal.client.packs.MixWriter.FOLDER);
                CrystalClient.LOGGER.info("[Blossom] Packs test {} (on={}, seen={})", on && seen ? "PASS" : "FAILED", on, seen);
                mc.setScreen(new dev.crystal.client.gui.PacksScreen());
            }
            // A shuffle and one step back: the selection is the one before.
            if (since == 48) {
                dev.crystal.client.packs.Packs.shuffle();
                boolean mixed = dev.crystal.client.packs.Packs.chosen() > 0;
                dev.crystal.client.packs.Packs.undo();
                var first = dev.crystal.client.packs.Packs.all().stream().findFirst().orElse(null);
                if (first != null && !dev.crystal.client.packs.Packs.starred(first)) dev.crystal.client.packs.Packs.star(first);
                CrystalClient.LOGGER.info("[Blossom] Packs shuffle {}", mixed && first != null && !dev.crystal.client.packs.Packs.pending() ? "PASS" : "FAILED");
            }
            if (since == 50) {
                Screenshot.grab(mc.gameDirectory, base + "-packs2.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 51 && mc.screen instanceof dev.crystal.client.gui.PacksScreen packs) packs.showTabForTest(1);
            if (since == 60) {
                Screenshot.grab(mc.gameDirectory, base + "-packs.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // Walking backwards, seen from behind: no leg may come through the cape.
            if (since == 63) {
                mc.setScreen(null);
                // From the front and above first: what the trail leaves lies between the camera and the player.
                pitchBefore = mc.player.getXRot();
                mc.player.setXRot(-35f);
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                CrystalClient.getInstance().getModuleManager().getModuleByName("Trail").ifPresent(m -> m.setEnabled(true));
                //? if <26 {
                mc.options.hideGui = true;
                //?}
            }
            if (since == 74) {
                Screenshot.grab(mc.gameDirectory, base + "-trail.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 75) {
                int left = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.Trail.class).shown();
                CrystalClient.LOGGER.info("[Blossom] Smoke test {}: trail of {} particles", left > 0 ? "PASS" : "FAILED", left);
                mc.player.setXRot(pitchBefore);
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                //? if <26 {
                mc.options.hideGui = false;
                //?}
            }
            if (since >= 63 && since < 84) mc.options.keyDown.setDown(true);
            if (since == 80 || since == 83) {
                Screenshot.grab(mc.gameDirectory, base + "-backwards" + (since == 80 ? "" : "2") + ".png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {} (pace {})", msg.getString(), mc.player.walkAnimation.speed()));
            }
            if (since == 86) {
                mc.options.keyDown.setDown(false);
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.setScreen(new dev.crystal.client.gui.CosmeticsScreen());
            }
            // By now the community list and its picture have arrived.
            if (since == 100 && mc.screen instanceof dev.crystal.client.gui.CosmeticsScreen menu) menu.showCapesForTest();
            if (since == 115 && mc.screen instanceof dev.crystal.client.gui.CosmeticsScreen menu) {
                if (System.getProperty("crystal.server") != null) {
                    CrystalClient.LOGGER.info("[Blossom] Community test {} (capes={})", menu.communityCapes() > 0 ? "PASS" : "FAILED", menu.communityCapes());
                }
                Screenshot.grab(mc.gameDirectory, base + "-community.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The frost aura on the player, to hold next to the launcher's preview.
            if (since >= 117 && since < 150) {
                mc.setScreen(null);
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                CosmeticLoadout.apply(java.util.Map.of(CosmeticLoadout.AURA, new CosmeticLoadout.Item(
                        0xFF38BDF8, 0xFF38BDF8, "snow", false, "", java.util.List.of(), "au_frost", "default")));
            }
            if (since == 145) {
                Screenshot.grab(mc.gameDirectory, base + "-aura.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // Fog and sky in two colours with the block outline's gradient, then thick, then none at all.
            if (since == 150) {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.setScreen(null);
                mc.player.setXRot(-12f);
                //? if <26 {
                mc.options.hideGui = true;
                //?}
                // Colours as they are: without the test's own sky and its shifted hues.
                CrystalClient.getInstance().getModuleManager().getModuleByName("SkyColor").ifPresent(m -> m.setEnabled(false));
                CrystalClient.getInstance().getModuleManager().getModuleByName("ColorSaturation").ifPresent(m -> m.setEnabled(false));
                fogForTest("Dichte", new com.google.gson.JsonPrimitive(0));
                CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.BlockOutline.class).setEnabled(true);
            }
            if (since == 162) {
                mc.player.setXRot(55f);
                //? if <26 {
                mc.options.hideGui = false;
                //?}
            }
            if (since == 162) fogForTest("Dichte", new com.google.gson.JsonPrimitive(70));
            if (since == 174) mc.player.setXRot(-12f);
            if (since == 174) fogForTest("Disable Fog", new com.google.gson.JsonPrimitive(true));
            if (since == 161 || since == 173 || since == 185) {
                Screenshot.grab(mc.gameDirectory, base + (since == 161 ? "-fog" : since == 173 ? "-fogthick" : "-fogoff") + ".png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 186) {
                for (String name : new String[]{"Hitbox", "ChunkBorders", "DamageNumbers", "Trail", "PickupLog", "SessionStats", "FightTimer", "JumpReset", "TargetRing", "JumpRings", "BreakProgress"}) {
                    CrystalClient.getInstance().getModuleManager().getModuleByName(name).ifPresent(m -> m.setEnabled(true));
                }
                // Something without a size next to you, as holograms are: the hitboxes crashed on it.
                var hologram = new net.minecraft.world.entity.Display.TextDisplay(net.minecraft.world.entity.EntityType.TEXT_DISPLAY, mc.level);
                hologram.setId(-4711); // 26.2 wants one before it is added
                hologram.setPos(mc.player.getX() + 1, mc.player.getY() + 1, mc.player.getZ() + 1);
                mc.level.addEntity(hologram);
                CrystalClient.getInstance().getModuleManager().getModuleByName("KillEffect").ifPresent(m -> m.settings().stream()
                        .filter(s -> s.getName().equals("Form")).forEach(s -> s.fromJson(new com.google.gson.JsonPrimitive("Spirale"))));
                mc.player.setXRot(20f);
                //? if <26 {
                mc.options.hideGui = false;
                //?}
            }
            if (since == 188) {
                for (var entity : mc.level.entitiesForRendering()) {
                    if (entity != mc.player && entity instanceof net.minecraft.world.entity.LivingEntity living) {
                        CrystalClient.getInstance().getModuleManager().getModuleByName("KillEffect")
                                .ifPresent(m -> ((dev.crystal.client.module.render.KillEffect) m).play(living));
                    }
                }
            }
            // A jump leaves a ring, seen beside the target's in the picture of the hits.
            if (since == 191) mc.player.jumpFromGround();
            // Both where the camera looks: around whoever stands nearest, and on the ground ahead.
            if (since == 193) {
                var modules = CrystalClient.getInstance().getModuleManager();
                net.minecraft.world.entity.LivingEntity near = null;
                for (var entity : mc.level.entitiesForRendering()) {
                    if (entity != mc.player && entity instanceof net.minecraft.world.entity.LivingEntity living
                            && (near == null || living.distanceToSqr(mc.player) < near.distanceToSqr(mc.player))) near = living;
                }
                var ring = modules.get(dev.crystal.client.module.render.TargetRing.class);
                setForTest(ring, "Stil", new com.google.gson.JsonPrimitive("Beides"));
                if (near != null) ring.hit(near);
                var jumps = modules.get(dev.crystal.client.module.render.JumpRings.class);
                setForTest(jumps, "Dauer (s)", new com.google.gson.JsonPrimitive(2));
                var ahead = mc.player.position().add(mc.player.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
                jumps.rings().add(new dev.crystal.client.module.render.JumpRings.Ring(ahead.x, Math.floor(mc.player.getY() + 0.01), ahead.z, System.currentTimeMillis()));
            }
            if (since == 196) {
                var modules = CrystalClient.getInstance().getModuleManager();
                boolean around = modules.get(dev.crystal.client.module.render.TargetRing.class).target() != null;
                int rings = modules.get(dev.crystal.client.module.render.JumpRings.class).rings().size();
                CrystalClient.LOGGER.info("[Blossom] Smoke test {}: target ring {}, jump rings {}", around && rings > 0 ? "PASS" : "FAILED", around, rings);
            }
            // A hit the server would report (health down) and something picked up.
            // Twice: once with the HUD out of the way for a picture of the numbers alone.
            if (since == 188 || since == 192 || since == 199) {
                for (var entity : mc.level.entitiesForRendering()) {
                    if (entity == mc.player || !(entity instanceof net.minecraft.world.entity.LivingEntity living) || living.getHealth() <= 1f) continue;
                    if (since == 188) dev.crystal.client.util.CombatTracker.onAttack(living);
                    else living.setHealth(Math.max(0.5f, living.getHealth() - 3.5f));
                }
                if (since == 199) mc.player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 12));
            }
            //? if <26 {
            if (since == 188) mc.options.hideGui = true;
            if (since == 197) mc.options.hideGui = false;
            //?}
            if (since == 196) {
                Screenshot.grab(mc.gameDirectory, base + "-hits.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 203) {
                var modules = CrystalClient.getInstance().getModuleManager();
                CrystalClient.LOGGER.info("[Blossom] Smoke test {}: damage numbers {}, pickup log {}",
                        !modules.get(dev.crystal.client.module.render.DamageNumbers.class).numbers().isEmpty() && !modules.get(dev.crystal.client.module.hud.PickupLog.class).entries().isEmpty() ? "PASS" : "FAILED",
                        modules.get(dev.crystal.client.module.render.DamageNumbers.class).numbers().size(), modules.get(dev.crystal.client.module.hud.PickupLog.class).entries().size());
            }
            if (since == 204) {
                Screenshot.grab(mc.gameDirectory, base + "-boxes.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 206) {
                String words = Lang.check();
                CrystalClient.LOGGER.info("[Blossom] English {}: {}", words == null ? "PASS" : "FAILED", words == null ? Lang.size() + " texts" : words);
                String wrong = Lyrics.check();
                CrystalClient.LOGGER.info("[Blossom] Lyrics {}", wrong == null ? "PASS" : "FAILED: " + wrong);
            }
            // The outline's colours all the way around, seen in the world and in the preview.
            if (since == 198) {
                var outline = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.BlockOutline.class);
                setForTest(outline, "Richtung", new com.google.gson.JsonPrimitive("Schräg"));
                setForTest(outline, "Farbsatz", new com.google.gson.JsonPrimitive("Abendrot"));
                var shade = outline.shade();
                CrystalClient.LOGGER.info("[Blossom] Outline gradient {}", (shade.at(0, 1, 0) & 0xFFFFFF) == 0xFFD166 && (shade.at(1, 0, 1) & 0xFFFFFF) == 0x6A3093
                        && (shade.at(0.5, 0.5, 0.5) & 0xFFFFFF) == 0xFF5E62 ? "PASS" : "FAILED");
            }
            // The menu pages with a preview of their own.
            if (since >= 206 && since < 266 && (since - 206) % 10 == 0) {
                String name = new String[]{"FogCustomizer", "BlockOutline", "FPS", "LowHealthWarning", "MediaPlayer", "TotemPops"}[(since - 206) / 10];
                CrystalClient.getInstance().getModuleManager().getModuleByName(name)
                        .ifPresent(m -> {
                            var menu = new dev.crystal.client.gui.CrystalClientScreen();
                            menu.openSettingsFor(m);
                            mc.setScreen(menu);
                        });
            }
            if (since >= 206 && since < 266 && (since - 206) % 10 == 9) {
                Screenshot.grab(mc.gameDirectory, base + "-preview" + (since - 206) / 10 + ".png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // Three looks on the world, then a small totem pop.
            if (since == 205) {
                var fps = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.hud.FPSDisplay.class);
                String pulled = dev.crystal.client.gui.HudEditorScreen.resizeTest(fps, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                CrystalClient.LOGGER.info("[Blossom] HUD corner {}", pulled == null ? "PASS" : "FAILED: " + pulled);
                setForTest(fps, "Rand", new com.google.gson.JsonPrimitive(true));
                setForTest(fps, "Innenabstand", new com.google.gson.JsonPrimitive(3));
                setForTest(fps, "Rundung", new com.google.gson.JsonPrimitive(7));
                setForTest(fps, "Eigene Beschriftung", new com.google.gson.JsonPrimitive("Bilder"));
            }
            if (since == 267) mc.setScreen(null);
            if (since == 267 || since == 275 || since == 283) {
                String look = since == 267 ? "Lebendig" : since == 275 ? "Kino" : "Sakura";
                CrystalClient.getInstance().getModuleManager().getModuleByName("ColorSaturation").ifPresent(m -> {
                    m.settings().getFirst().fromJson(new com.google.gson.JsonPrimitive(look));
                    m.setEnabled(true);
                });
            }
            //? if >=1.21.6 {
            // The third look together with the blur along a quick turn.
            if (since >= 283 && since <= 291) CrystalClient.getInstance().getModuleManager().getModuleByName("MotionBlur").ifPresent(m -> {
                if (since == 283) {
                    m.setEnabled(true);
                    setForTest(m, "Art", new com.google.gson.JsonPrimitive("Kamera"));
                }
                if (since == 290) CrystalClient.LOGGER.info("[Blossom] Camera blur {}", ((dev.crystal.client.module.render.MotionBlur) m).turning() ? "PASS" : "FAILED");
                mc.player.setYRot(mc.player.getYRot() + (since == 291 ? -64f : 8f));
                if (since == 291) setForTest(m, "Art", new com.google.gson.JsonPrimitive("Schweif"));
            });
            //?}
            if (since == 274 || since == 282 || since == 290) {
                Screenshot.grab(mc.gameDirectory, base + "-look" + (since - 274) / 8 + ".png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 291) {
                CrystalClient.getInstance().getModuleManager().getModuleByName("ColorSaturation").ifPresent(m -> m.setEnabled(false));
                CrystalClient.getInstance().getModuleManager().getModuleByName("TotemPops").ifPresent(m -> m.setEnabled(true));
                mc.gameRenderer.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING));
                particleTest(mc);
                for (var entity : mc.level.entitiesForRendering()) {
                    if (!(entity instanceof net.minecraft.world.entity.Mob mob) || mob.hasCustomName()) continue;
                    String wrong = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.AutoFps.class).selfTest(mc, mob);
                    CrystalClient.LOGGER.info("[Blossom] AutoFps {}", wrong == null ? "PASS" : "FAILED: " + wrong);
                    break;
                }
            }
            if (since == 308) {
                Screenshot.grab(mc.gameDirectory, base + "-totem.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The game's own pause menu, from Blossom's.
            // What a server puts on the screen, drawn by Blossom's modules with changed settings.
            if (since == 309) {
                var modules = CrystalClient.getInstance().getModuleManager();
                for (String name : new String[]{"BossBar", "ActionBar", "Titles", "Scoreboard", "WAILA", "ItemPhysics", "TNTCountdown"}) {
                    modules.getModuleByName(name).ifPresent(m -> m.setEnabled(true));
                }
                modules.getModuleByName("BossBar").ifPresent(m -> {
                    setForTest(m, "Farbe vom Boss", new com.google.gson.JsonPrimitive(true));
                    setForTest(m, "Höhe", new com.google.gson.JsonPrimitive(12));
                    setForTest(m, "Rundung", new com.google.gson.JsonPrimitive(6));
                });
                modules.getModuleByName("Scoreboard").ifPresent(m -> {
                    setForTest(m, "Seite", new com.google.gson.JsonPrimitive("Links"));
                    setForTest(m, "Scale", new com.google.gson.JsonPrimitive(1.3f));
                    setForTest(m, "Höhe auf dem Bildschirm (%)", new com.google.gson.JsonPrimitive(80));
                });
                modules.getModuleByName("Titles").ifPresent(m -> setForTest(m, "Höhe auf dem Bildschirm (%)", new com.google.gson.JsonPrimitive(35)));
                modules.getModuleByName("ActionBar").ifPresent(m -> setForTest(m, "Scale", new com.google.gson.JsonPrimitive(1.5f)));
                modules.getModuleByName("ItemPhysics").ifPresent(m -> setForTest(m, "Size", new com.google.gson.JsonPrimitive(200)));
                var server = mc.getSingleplayerServer();
                if (server != null) server.execute(() -> {
                    for (String command : new String[]{"bossbar add crystal:t \"Test-Boss\"", "bossbar set crystal:t color green", "bossbar set crystal:t value 60",
                            "bossbar set crystal:t players @a", "scoreboard objectives add t dummy \"Test\"", "scoreboard objectives setdisplay sidebar t",
                            "scoreboard players set Steve t 7", "scoreboard players set Alex t 3", "title @a title \"Titel\"", "title @a subtitle \"Untertitel\"",
                            "title @a actionbar \"Meldung über der Hotbar\"", "execute as @p at @s run summon tnt ^ ^ ^5 {fuse:200}",
                            "execute as @p at @s run summon item ^1 ^1 ^3 {Item:{id:\"minecraft:diamond_sword\",count:1}}"}) {
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
                    }
                });
            }
            if (since == 330) {
                Screenshot.grab(mc.gameDirectory, base + "-server.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 332) {
                var pause = new dev.crystal.client.gui.BlossomPauseScreen();
                mc.setScreen(pause);
                pause.openOriginal();
                CrystalClient.LOGGER.info("[Blossom] Original pause menu {}", mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen ? "PASS" : "FAILED");
            }
            // An AFK instance: black with the HUD on it.
            if (since == 336) {
                mc.setScreen(null);
                dev.crystal.client.Afk.on = true;
            }
            if (since == 344) {
                Screenshot.grab(mc.gameDirectory, base + "-afk.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 345) dev.crystal.client.Afk.on = false;
            // The chat, with the HUD to be moved behind it. Its constructor differs between the versions.
            if (since == 347) {
                try {
                    var make = net.minecraft.client.gui.screens.ChatScreen.class.getConstructors()[0];
                    Object[] with = java.util.Arrays.stream(make.getParameterTypes()).map(t -> t == String.class ? (Object) "" : false).toArray();
                    mc.setScreen((net.minecraft.client.gui.screens.Screen) make.newInstance(with));
                } catch (ReflectiveOperationException e) {
                    CrystalClient.LOGGER.warn("[Blossom] Smoke chat did not open", e);
                }
            }
            if (since == 352) {
                Screenshot.grab(mc.gameDirectory, base + "-chat.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The community's pack combos, made up here: the test has no server.
            if (since == 360) {
                var packs = new dev.crystal.client.gui.PacksScreen();
                mc.setScreen(packs);
                packs.showTabForTest(6);
            }
            if (since == 364 && mc.screen instanceof dev.crystal.client.gui.PacksScreen packs) {
                packs.showCombos(java.util.List.of(
                        new dev.crystal.client.packs.Combos.Combo("pk-1", "Rosa PvP", "BlossomTester", java.util.Map.of("crystal", "AAAAAAAA", "totem", "BBBBBBBB")),
                        new dev.crystal.client.packs.Combos.Combo("pk-2", "Sauber und klein", "Tuurtle", java.util.Map.of("totem", "CCCCCCCC"))), java.util.Map.of());
            }
            if (since == 368) {
                Screenshot.grab(mc.gameDirectory, base + "-combos.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // Blossom's sign in the corner of a container.
            if (since == 353) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            if (since == 358) {
                Screenshot.grab(mc.gameDirectory, base + "-inventory.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // A chest with something typed into the search box.
            if (since == 370) {
                var chest = new net.minecraft.world.SimpleContainer(27);
                var items = java.util.List.of(net.minecraft.world.item.Items.DIAMOND_SWORD, net.minecraft.world.item.Items.BREAD, net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.STONE);
                for (int i = 0; i < 27; i += 2) chest.setItem(i, new net.minecraft.world.item.ItemStack(items.get(i / 2 % items.size())));
                mc.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(
                        net.minecraft.world.inventory.ChestMenu.threeRows(0, mc.player.getInventory(), chest), mc.player.getInventory(),
                        net.minecraft.network.chat.Component.literal("Kiste")));
                dev.crystal.client.module.misc.ChestSearch.typeForTest("diamond");
            }
            if (since == 375) {
                Screenshot.grab(mc.gameDirectory, base + "-chest.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The questions of the first start.
            if (since == 377) {
                // It makes everything in the hand smaller, the shield too.
                CrystalClient.getInstance().getModuleManager().getModuleByName("HeldItem").ifPresent(m -> m.setEnabled(false));
                setForTest(CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.Overlays.class), "Schild tiefer (%)", new com.google.gson.JsonPrimitive(0));
                setForTest(CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.Overlays.class), "Feuer tiefer (%)", new com.google.gson.JsonPrimitive(0));
                mc.setScreen(new dev.crystal.client.gui.SetupScreen(null));
            }
            if (since == 383) {
                Screenshot.grab(mc.gameDirectory, base + "-setup.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // What Beta 24 draws into the world: waypoints, dark ground, the figure of a totem, a shot's ribbon.
            if (since == 385) {
                mc.setScreen(null);
                String[] sums = {"12*64", "768", "(2+3)*4-1", "19", "5s+3", "323", "1,5k/2", "750", "-2^2", "-4", "7/0", "", "2+", "", "hallo", ""};
                boolean right = true;
                for (int i = 0; i < sums.length; i += 2) {
                    double value = dev.crystal.client.util.Calculator.solve(sums[i]);
                    String got = Double.isNaN(value) || Double.isInfinite(value) ? "" : dev.crystal.client.util.Calculator.format(value);
                    if (!got.equals(sums[i + 1])) { right = false; CrystalClient.LOGGER.info("[Blossom] {} gave \"{}\"", sums[i], got); }
                }
                CrystalClient.LOGGER.info("[Blossom] Calculator {}", right ? "PASS" : "FAILED");
                var modules = CrystalClient.getInstance().getModuleManager();
                for (String name : new String[]{"Hitbox", "ChunkBorders", "MotionBlur"}) modules.getModuleByName(name).ifPresent(m -> m.setEnabled(false));
                for (String name : new String[]{"Monster-Licht", "Wurf-Spur", "Totem-Geist", "Waypoints"}) modules.getModuleByName(name).ifPresent(m -> m.setEnabled(true));
                setForTest(modules.get(dev.crystal.client.module.render.ShotTrail.class), "Nur eigene", new com.google.gson.JsonPrimitive(false));
                mc.player.setXRot(12f);
                var way = mc.player.getLookAngle().multiply(1, 0, 1).normalize();
                var side = new net.minecraft.world.phys.Vec3(-way.z, 0, way.x);
                var points = modules.get(dev.crystal.client.module.misc.Waypoints.class);
                var home = mc.player.position().add(way.scale(14)).add(side.scale(5));
                var far = mc.player.position().add(way.scale(400)).add(side.scale(-120));
                points.addForTest("Basis", (int) home.x, (int) mc.player.getY(), (int) home.z);
                points.addForTest("Tod", (int) far.x, (int) mc.player.getY(), (int) far.z);
            }
            //? if <26 {
            if (since == 397) mc.options.hideGui = true;
            if (since == 407) mc.options.hideGui = false;
            //?}
            if (since == 398) {
                var server = mc.getSingleplayerServer();
                if (server != null) server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                        "execute as @p at @s rotated ~ 0 run summon arrow ^3 ^1.5 ^4 {Motion:[0.3d,0.45d,0.3d]}"));
                var modules = CrystalClient.getInstance().getModuleManager();
                var ghosts = modules.get(dev.crystal.client.module.render.PopGhost.class);
                var ahead = mc.player.position().add(mc.player.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
                ghosts.ghosts().add(new dev.crystal.client.module.render.PopGhost.Ghost(ahead.x, ahead.y, ahead.z, mc.player.getYRot() + 150f, 1.8f, false, System.currentTimeMillis()));
            }
            if (since == 405) {
                var modules = CrystalClient.getInstance().getModuleManager();
                int spots = modules.get(dev.crystal.client.module.render.SpawnLight.class).spots().size(), ways = modules.get(dev.crystal.client.module.render.ShotTrail.class).ways().size(),
                        points = modules.get(dev.crystal.client.module.misc.Waypoints.class).beams().size();
                CrystalClient.LOGGER.info("[Blossom] World drawing {}: {} dark blocks, {} ribbons, {} beams", spots > 0 && ways > 0 && points >= 2 ? "PASS" : "FAILED", spots, ways, points);
                Screenshot.grab(mc.gameDirectory, base + "-world24.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // A sum in the chat, its result above the line.
            if (since == 408) {
                try {
                    var make = net.minecraft.client.gui.screens.ChatScreen.class.getConstructors()[0];
                    mc.setScreen((net.minecraft.client.gui.screens.ChatScreen) (make.getParameterCount() == 1 ? make.newInstance("=5s+3") : make.newInstance("=5s+3", false)));
                } catch (ReflectiveOperationException e) {
                    CrystalClient.LOGGER.error("[Blossom] Chat sum FAILED to open the chat", e);
                }
            }
            if (since == 413) {
                Screenshot.grab(mc.gameDirectory, base + "-sum.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
                if (mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen chat) chat.handleChatInput("=5s+3", false);
                CrystalClient.LOGGER.info("[Blossom] Chat sum {}: \"{}\"", "323".equals(mc.keyboardHandler.getClipboard()) ? "PASS" : "copied nothing", mc.keyboardHandler.getClipboard());
                mc.setScreen(null);
            }
            // One module's settings beside the running game.
            if (since == 415) mc.setScreen(new dev.crystal.client.gui.SetupScreen(null, CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.PopGhost.class)));
            if (since == 426) {
                Screenshot.grab(mc.gameDirectory, base + "-live.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // Under water and in lava without their fog.
            //? if <26 {
            if (since == 427) mc.options.hideGui = true;
            if (since == 453) mc.options.hideGui = false;
            //?}
            if (since == 427 || since == 440) {
                mc.setScreen(null);
                fogForTest("Kein Nebel im Wasser", new com.google.gson.JsonPrimitive(true));
                fogForTest("Kein Nebel in Lava", new com.google.gson.JsonPrimitive(true));
                String fluid = since == 427 ? "water" : "lava";
                var server = mc.getSingleplayerServer();
                if (server != null) server.execute(() -> {
                    for (String command : new String[]{"effect give @a minecraft:fire_resistance 60 0 true", "execute as @p at @s run fill ~-6 ~ ~-6 ~6 ~4 ~6 air replace water", "execute as @p at @s run fill ~-3 ~ ~-3 ~3 ~3 ~3 " + fluid}) {
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
                    }
                });
            }
            if (since == 438 || since == 452) {
                Screenshot.grab(mc.gameDirectory, base + (since == 438 ? "-water.png" : "-lava.png"), mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            // The zoom with its settings beside it.
            if (since == 454) {
                var server = mc.getSingleplayerServer();
                if (server != null) server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                        "execute as @p at @s run fill ~-6 ~ ~-6 ~6 ~4 ~6 air replace lava"));
                mc.setScreen(new dev.crystal.client.gui.SetupScreen(null, CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.Zoom.class)));
            }
            if (since == 470) {
                var zoom = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.Zoom.class);
                double slow = mc.options.sensitivity().get();
                Screenshot.grab(mc.gameDirectory, base + "-zoom.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
                boolean was = zoom.isZooming();
                mc.setScreen(null);
                zoom.update();
                CrystalClient.LOGGER.info("[Blossom] Zoom {}: zoomed {}, sensitivity {} then {}", was && !zoom.isZooming() && mc.options.sensitivity().get() > slow ? "PASS" : "FAILED",
                        was, slow, mc.options.sensitivity().get());
                // Several keys in one number: each counts, a single one stays what it was, and the mouse has its own.
                int keys = Keys.with(Keys.with(Keys.with(-1, 67), 348), Keys.MOUSE + 3);
                CrystalClient.LOGGER.info("[Blossom] Several keys {}: {}", Keys.with(-1, 67) == 67 && Keys.count(keys) == 3 && Keys.has(keys, 67) && Keys.has(keys, 348)
                        && Keys.has(keys, Keys.MOUSE + 3) && !Keys.has(keys, 68) && Keys.with(keys, 70) == keys && Keys.count(-1) == 0 && !Keys.has(-1, 511) && !Keys.down(mc, keys) ? "PASS" : "FAILED", Keys.names(keys));
                // Creative flying: every step in creative, untouched in survival and when switched off.
                var fly = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.movement.CreativeFlySpeed.class);
                var own = mc.player.getAbilities();
                boolean creative = own.instabuild, flyWasOn = fly.isSwitchedOn();
                var tempo = (dev.crystal.client.module.EnumSetting) fly.settings().get(0);
                String flyStep = tempo.getValue();
                fly.setEnabled(false);
                own.instabuild = true;
                float plain = own.getFlyingSpeed();
                boolean flies = tempo.getOptions().size() == 7;
                fly.setEnabled(true);
                for (int i = 0; i < tempo.getOptions().size(); i++) {
                    tempo.setValue(tempo.getOptions().get(i));
                    flies &= Math.abs(own.getFlyingSpeed() - plain * (i + 2)) < 1e-4;
                }
                own.instabuild = false;
                flies &= own.getFlyingSpeed() == plain;
                own.instabuild = creative;
                tempo.setValue(flyStep);
                fly.setEnabled(flyWasOn);
                CrystalClient.LOGGER.info("[Blossom] Creative fly speed {}", flies ? "PASS" : "FAILED");
                // The game's own F3 + C once counted as "C is taken", and the key did nothing.
                // Another mod's zoom on C (the key of the social list stands in for it) has to let go of it.
                var other = mc.options.keySocialInteractions;
                other.setKey(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_C));
                boolean freed = zoom.freeKey(mc, "social") && other.isUnbound() && !zoom.freeKey(mc, "social");
                other.setKey(other.getDefaultKey());
                net.minecraft.client.KeyMapping.resetMapping();
                CrystalClient.LOGGER.info("[Blossom] Zoom key {}", freed ? "PASS" : "FAILED");
                for (var mapping : mc.options.keyMappings) if (mapping.saveString().equals("key.keyboard.c"))
                    CrystalClient.LOGGER.info("[Blossom] On C: {}, own default {}", mapping.getName(), mapping.isDefault());
            }
            // The fight displays: a fall with the mace, a drawn bow, three crystals hit at once.
            if (since == 472) {
                var modules = CrystalClient.getInstance().getModuleManager();
                for (String name : new String[]{"Kristall-Tempo", "Bogen-Kraft", "Keulen-Bonus"}) modules.getModuleByName(name).ifPresent(m -> m.setEnabled(true));
                fight("effect give @a minecraft:resistance 60 4 true", "item replace entity @p weapon.mainhand with minecraft:mace", "execute as @p at @s run tp @s ~ ~25 ~");
            }
            if (since > 474 && since < 520) {
                String now = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.hud.MaceBonus.class).getText();
                if (!now.isEmpty()) maceText = now;
                if (since == 492) Screenshot.grab(mc.gameDirectory, base + "-mace.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 520) {
                CrystalClient.LOGGER.info("[Blossom] Mace bonus {}: \"{}\", on the ground \"{}\"", maceText.startsWith("Keule: +") && CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.hud.MaceBonus.class).getText().isEmpty() ? "PASS" : "FAILED",
                        maceText, CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.hud.MaceBonus.class).getText());
                fight("item replace entity @p weapon.mainhand with minecraft:bow", "give @p minecraft:arrow 5");
                mc.player.setXRot(-60f);
                // Arrows and supplies as pictures with numbers, every kind of them.
                for (String name : new String[]{"ArrowCounter", "PotCounter"}) CrystalClient.getInstance().getModuleManager().getModuleByName(name).ifPresent(m -> {
                    m.setEnabled(true);
                    for (var setting : m.getSettings()) {
                        if (setting instanceof dev.crystal.client.module.BooleanSetting on && (on.getName().startsWith("Alle Pfeil") || on.getName().endsWith("zählen"))) on.setValue(true);
                    }
                    ((dev.crystal.client.module.hud.HudModule) m).setPosition(200, name.startsWith("Arrow") ? 60 : 84);
                });
            }
            if (since == 556) Screenshot.grab(mc.gameDirectory, base + "-arrows.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            if (since >= 530 && since < 567) mc.options.keyUse.setDown(true);
            if (since == 560) {
                String bow = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.hud.BowPower.class).getText();
                CrystalClient.LOGGER.info("[Blossom] Bow power {}: \"{}\"", bow.startsWith("Kraft: 100%") ? "PASS" : "FAILED", bow);
                for (int i = 0; i < 3; i++) {
                    var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
                    crystal.setId(-9000 - i); // 26 gives an id only to what is in a world
                    CombatTracker.onAttack(crystal);
                }
                String rate = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.hud.CrystalRate.class).getText();
                CrystalClient.LOGGER.info("[Blossom] Crystal rate {}: \"{}\"", rate.startsWith("Kristalle: 3/s") ? "PASS" : "FAILED", rate);
            }
            if (since == 566) {
                Screenshot.grab(mc.gameDirectory, base + "-fight.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            }
            if (since == 567) mc.options.keyUse.setDown(false);
            // Good items on the ground, a horse to ride, a hit from the left, and a fight that was won.
            if (since == 570) {
                var modules = CrystalClient.getInstance().getModuleManager();
                for (String name : new String[]{"Beute-Strahl", "Pferde-Werte", "Treffer-Richtung", "Kampfbericht", "Eigener Text"}) modules.getModuleByName(name).ifPresent(m -> m.setEnabled(true));
                fight("effect clear @a", "execute as @p at @s run fill ~-8 ~-3 ~-8 ~8 ~-1 ~8 grass_block", "execute as @p at @s run fill ~-8 ~ ~-8 ~8 ~5 ~8 air",
                        "kill @e[type=minecraft:item]", "execute as @p at @s rotated ~ 0 run summon item ^2 ^1 ^4 {Item:{id:\"minecraft:netherite_ingot\",count:3},Motion:[0d,0d,0d]}",
                        "execute as @p at @s rotated ~ 0 run summon item ^-1 ^1 ^5 {Item:{id:\"minecraft:diamond\",count:5},Motion:[0d,0d,0d]}",
                        "execute as @p at @s rotated ~ 0 run summon item ^0.5 ^1 ^4 {Item:{id:\"minecraft:dirt\",count:1},Motion:[0d,0d,0d]}");
                mc.player.setXRot(15f);
            }
            //? if <26 {
            if (since == 586) mc.options.hideGui = true;
            if (since == 591) mc.options.hideGui = false;
            //?}
            if (since == 590) {
                Screenshot.grab(mc.gameDirectory, base + "-loot.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
                int beams = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.LootBeam.class).beams().size();
                StringBuilder lying = new StringBuilder();
                for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.item.ItemEntity item) {
                    lying.append(item.getItem()).append(mc.player.hasLineOfSight(item) ? " seen " : " hidden ").append(Math.round(item.distanceTo(mc.player))).append(" m");
                    // What is in the way, should one be hidden.
                    var wall = mc.level.clip(new net.minecraft.world.level.ClipContext(mc.player.getEyePosition(), item.getEyePosition(),
                            net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
                    if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS)
                        lying.append(" behind ").append(mc.level.getBlockState(wall.getBlockPos())).append(" at ").append(wall.getBlockPos().toShortString()).append(", item at ").append(item.position());
                    lying.append("; ");
                }
                CrystalClient.LOGGER.info("[Blossom] Loot beams {}: {} of 2, {}", beams == 2 ? "PASS" : "FAILED", beams, lying);
            }
            if (since == 592) {
                var modules = CrystalClient.getInstance().getModuleManager();
                fight("execute as @p at @s run summon horse ~ ~ ~ {Tame:1b,NoAI:1b,Tags:[\"smoke\"]}", "ride @p mount @e[tag=smoke,limit=1]");
                for (int i = 0; i < 9; i++) {
                    boolean won = i % 3 != 1;
                    var fought = FightLog.add(new CombatTracker.Round(i % 2 == 0 ? "PeerBot" : "Steve_PvP", 12 + i, 20 + i, 4 + i % 4, 7, 31_000 + i * 4_000, won), won ? FightLog.WON : FightLog.LOST);
                    modules.get(dev.crystal.client.module.hud.FightReport.class).show(fought);
                }
            }
            if (since == 608) fight("execute as @p at @s rotated as @s run damage @s 3 minecraft:mob_attack at ^4 ^ ^");
            if (since == 614) {
                var modules = CrystalClient.getInstance().getModuleManager();
                Screenshot.grab(mc.gameDirectory, base + "-horse.png", mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
                float turn = modules.get(dev.crystal.client.module.render.HitDirection.class).newestForTest();
                CrystalClient.LOGGER.info("[Blossom] Hit direction {}: {} degrees, should be -90", Math.abs(turn + 90) < 25 ? "PASS" : "FAILED", turn);
                String horse = modules.get(dev.crystal.client.module.hud.HorseStats.class).getText();
                CrystalClient.LOGGER.info("[Blossom] Horse {}: \"{}\"", horse.startsWith("Tempo: ") && horse.contains("Güte: ") && !horse.contains("Tempo: 0.0") ? "PASS" : "FAILED", horse);
                String own = ((dev.crystal.client.module.hud.OwnText) modules.getModuleByName("Eigener Text").orElseThrow()).getText();
                CrystalClient.LOGGER.info("[Blossom] Own text {}: \"{}\"", own.matches("FPS: \\d+  Ping: .+") && !own.contains("{") ? "PASS" : "FAILED", own);
                int[] stand = FightLog.record("PeerBot");
                CrystalClient.LOGGER.info("[Blossom] Fight log {}: {} to {}", stand[0] == 4 && stand[1] == 1 ? "PASS" : "FAILED", stand[0], stand[1]);
            }
            if (since == 616) mc.setScreen(new dev.crystal.client.gui.FightsScreen());
            if (since == 624 || since == 632) {
                Screenshot.grab(mc.gameDirectory, base + (since == 624 ? "-fights.png" : "-rivals.png"), mc.getMainRenderTarget(), 1,
                        msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
                if (since == 624 && mc.screen instanceof dev.crystal.client.gui.FightsScreen list) list.showTabForTest(1);
            }
            if (since >= 635 && since < 689) clientPage(mc, base, since - 635);
            if (since >= 689 && since < 749) welcome(mc, base, since - 689);
            //? if >=1.21.6 {
            if (since >= 749 && since < 956) skies(mc, base, since - 749);
            int hats = since - 956;
            //?} else {
            /*int hats = since - 749;
            *///?}
            // A hat over a helmet: pancakes on a turtle's shell.
            if (hats == 0) {
                mc.setScreen(null);
                //? if <26
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                fight("gamemode survival @a", "time set noon", "item replace entity @p armor.head with turtle_helmet", "ride @p dismount", "effect clear @a", "effect give @a fire_resistance 60 1 true");
                // Set outright: the aura picture before took the hat off again.
                CosmeticLoadout.apply(java.util.Map.of(CosmeticLoadout.HAT, new CosmeticLoadout.Item(
                        0xFFFFFFFF, 0xFFFFFFFF, "", false, "", java.util.List.of(), "pancake_hat", "default")));
            }
            if (hats > 0 && hats < 14) mc.player.setXRot(12f);
            if (hats == 12) {
                var worn = CosmeticLoadout.get(CosmeticLoadout.HAT);
                boolean model = dev.crystal.client.render.CosmeticModels.get("pancake_hat") != null;
                boolean shell = !mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty();
                CrystalClient.LOGGER.info("[Blossom] Hat over a helmet {}: hat {}, model {}, helmet {}",
                        worn != null && "pancake_hat".equals(worn.model()) && model && shell ? "PASS" : "FAILED", worn != null, model, shell);
            }
            if (hats == 12) Screenshot.grab(mc.gameDirectory, base + "-helmet.png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
            if (hats >= 14 && looks(mc, base, hats - 14)) uiShotsDone = true;
        }

        // Every module with every setting, once nothing else is left to disturb.
        if (uiShotsDone && !hudSeen) {
            hudSeen = ModuleTest.pixels(mc);
            return;
        }
        if (uiShotsDone && !modulesTested) {
            modulesTested = ModuleTest.tick(mc);
            return;
        }

        // Done once every check has an answer and the last screenshot is taken.
        if (!finished && uiShotsDone && cullingResult != null) {
            finished = true;
            // Leave the way a player does, through Blossom's pause menu. That
            // button once went straight to the title screen and a world sat on
            // "Saving world" for good; the tick above checks the menu arrives.
            var pause = new dev.crystal.client.gui.BlossomPauseScreen();
            mc.setScreen(pause);
            pause.leaveWorld();
            leftAt = System.currentTimeMillis();
        }
        // Still in the world long after leaving was asked for: that is the hang.
        if (finished && leftAt > 0 && System.currentTimeMillis() - leftAt > 60_000) {
            CrystalClient.LOGGER.info("[Blossom] Quit to title FAILED: still in the world after 60 s");
            CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
            mc.stop();
        }
    }

    private static boolean fpsBefore;

    /** The first start's five pages, twelve ticks each; a press on the HUD page has to switch the FPS display. */
    private static void welcome(Minecraft mc, String base, int step) {
        int page = step / 12;
        var fps = CrystalClient.getInstance().getModuleManager().getModuleByName("FPS").orElseThrow();
        if (step == 0) mc.setScreen(new dev.crystal.client.gui.WelcomeScreen(null));
        if (!(mc.screen instanceof dev.crystal.client.gui.WelcomeScreen screen)) {
            if (step == 1) CrystalClient.LOGGER.info("[Blossom] Welcome FAILED: not open");
            return;
        }
        if (step % 12 == 0) screen.showForTest(page);
        if (step == 28) { fpsBefore = fps.isEnabled(); screen.pressFirstForTest(); }
        if (step == 30) {
            CrystalClient.LOGGER.info("[Blossom] Welcome {}", fps.isEnabled() != fpsBefore ? "PASS" : "FAILED: the press did nothing");
            fps.setEnabled(true);
        }
        if (step % 12 == 10) Screenshot.grab(mc.gameDirectory, base + "-welcome" + (page + 1) + ".png", mc.getMainRenderTarget(), 1,
                msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        if (step == 59) mc.setScreen(null);
    }

    //? if >=1.21.6 {
    private static int paintedBefore;

    /** Every sky over a pond with two towers, then the shader alone under the game's own sky. */
    private static void skies(Minecraft mc, String base, int step) {
        var modules = CrystalClient.getInstance().getModuleManager();
        var sky = modules.get(dev.crystal.client.module.render.SkyStyle.class);
        var light = modules.get(dev.crystal.client.module.render.WorldShader.class);
        if (step == 0) {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            //? if <26
            mc.options.hideGui = true;
            for (String name : new String[]{"SkyColor", "FogCustomizer", "TimeChanger", "WeatherChanger", "Trail", "ParticleChanger", "SpawnLight"}) modules.getModuleByName(name).ifPresent(m -> m.setEnabled(false));
            // A spectator: no hand, no fire, no horse. Far from what the steps before left behind.
            fight("weather clear", "time set 1500", "ride @p dismount", "gamemode spectator @a", "execute as @p at @s run tp @s ~60 -59 ~60 0 -8",
                    "execute as @p at @s run fill ~-15 ~ ~-3 ~15 ~14 ~25 air",
                    "execute as @p at @s run fill ~-15 ~-3 ~-3 ~15 ~-1 ~25 stone",
                    "execute as @p at @s run fill ~-14 ~-1 ~1 ~14 ~-1 ~24 water",
                    "execute as @p at @s run fill ~-6 ~-1 ~13 ~-4 ~6 ~15 orange_terracotta",
                    "execute as @p at @s run fill ~3 ~-1 ~17 ~6 ~9 ~19 red_terracotta");
            ((dev.crystal.client.module.EnumSetting) light.getSettings().get(0)).setValue("Kino");
            light.setEnabled(true);
            sky.setEnabled(true);
            paintedBefore = dev.crystal.client.render.WorldEffect.frames();
        }
        var looks = (dev.crystal.client.module.EnumSetting) sky.getSettings().get(0);
        int n = looks.getOptions().size();
        if (step % 12 == 1 && step / 12 < n) looks.setValue(looks.getOptions().get(step / 12));
        if (step == n * 12 + 1) {
            sky.setEnabled(false);
            fight("execute as @p at @s run tp @s ~ ~ ~ -60 -8");
        }
        if (step == 52) {
            // The broken sky is best seen looking up a little.
            fight("execute as @p at @s run tp @s ~ ~ ~ 0 -28");
        }
        if (step % 12 == 11 && step / 12 <= n) Screenshot.grab(mc.gameDirectory, base + "-sky" + (step / 12 + 1) + ".png", mc.getMainRenderTarget(), 1,
                msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        // The light alone over a small landscape, in the evening: with it, quick, and without.
        if (step == 109) {
            fight("time set 11300", "execute as @p at @s run tp @s ~ ~2 ~ 40 14",
                    "execute as @p at @s run fill ~-28 ~-4 ~-2 ~2 ~-3 ~28 grass_block",
                    "execute as @p at @s run fill ~-28 ~-2 ~-2 ~2 ~8 ~28 air",
                    "execute as @p at @s run fill ~-7 ~-2 ~8 ~-7 ~3 ~8 oak_log", "execute as @p at @s run fill ~-9 ~1 ~6 ~-5 ~4 ~10 oak_leaves keep",
                    "execute as @p at @s run fill ~-14 ~-2 ~5 ~-14 ~4 ~5 oak_log", "execute as @p at @s run fill ~-16 ~2 ~3 ~-12 ~5 ~7 oak_leaves keep",
                    "execute as @p at @s run fill ~-17 ~-2 ~13 ~-11 ~2 ~18 oak_planks", "execute as @p at @s run fill ~-16 ~3 ~14 ~-12 ~3 ~17 spruce_planks",
                    "execute as @p at @s run fill ~-15 ~-1 ~13 ~-14 ~0 ~13 glowstone",
                    "execute as @p at @s run fill ~-5 ~-3 ~14 ~1 ~-3 ~22 water",
                    "execute as @p at @s run fill ~-4 ~-2 ~5 ~-3 ~-2 ~6 poppy", "execute as @p at @s run fill ~-10 ~-2 ~3 ~-9 ~-2 ~4 short_grass");
            ((dev.crystal.client.module.EnumSetting) light.getSettings().get(0)).setValue("Schön");
        }
        var fast = (dev.crystal.client.module.BooleanSetting) light.getSettings().get(light.getSettings().size() - 1);
        if (step == 172) fast.setValue(true);
        if (step == 180) { fast.setValue(false); light.setEnabled(false); }
        if (step == 170 || step == 178 || step == 186) Screenshot.grab(mc.gameDirectory,
                base + (step == 170 ? "-light" : step == 178 ? "-lightquick" : "-lightoff") + ".png", mc.getMainRenderTarget(), 1,
                msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        if (step == 200) {
            int painted = dev.crystal.client.render.WorldEffect.frames() - paintedBefore;
            CrystalClient.LOGGER.info("[Blossom] World effect {}: {} frames painted", painted > 5 ? "PASS" : "FAILED", painted);
            light.setEnabled(false);
            //? if <26
            mc.options.hideGui = false;
            fight("gamemode survival @a");
        }
    }
    //?}

    private static com.google.gson.JsonObject beforeLooks;
    private static int photosBefore;

    private static java.io.File[] photos(Minecraft mc) {
        java.io.File[] all = new java.io.File(mc.gameDirectory, "screenshots").listFiles((dir, name) -> name.startsWith("blossom-foto-"));
        if (all == null) return new java.io.File[0];
        java.util.Arrays.sort(all);
        return all;
    }

    /** Every look once in the world, then the menu, a code there and back, and the old settings again; true when done. */
    private static boolean looks(Minecraft mc, String base, int step) {
        var ready = dev.crystal.client.config.Looks.ready();
        int menu = ready.size() * 12;
        if (step == 0) {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            //? if <26
            mc.options.hideGui = true;
            fight("gamemode spectator @a", "execute as @p at @s run tp @s ~ ~1 ~ 0 -8");
            beforeLooks = dev.crystal.client.config.Looks.stateForTest();
            // Every module and setting the ready ones name has to exist, or a look quietly loses a part.
            for (var look : ready) for (var part : look.modules().entrySet()) {
                var module = CrystalClient.getInstance().getModuleManager().getModuleByName(part.getKey());
                if (module.isEmpty()) {
                    //? if >=1.21.6
                    CrystalClient.LOGGER.info("[Blossom] Look {} FAILED: no module {}", look.name(), part.getKey());
                    continue;
                }
                for (var setting : part.getValue().getAsJsonObject().getAsJsonObject("settings").entrySet()) {
                    boolean fits = module.get().settings().stream().anyMatch(x -> x.getName().equals(setting.getKey())
                            && (!(x instanceof dev.crystal.client.module.EnumSetting e) || e.getOptions().contains(setting.getValue().getAsString())));
                    if (!fits) CrystalClient.LOGGER.info("[Blossom] Look {} FAILED: {} has no {} = {}", look.name(), part.getKey(), setting.getKey(), setting.getValue());
                }
            }
        }
        if (step % 12 == 1 && step / 12 < ready.size()) dev.crystal.client.config.Looks.apply(ready.get(step / 12));
        if (step % 12 == 11 && step / 12 < ready.size()) Screenshot.grab(mc.gameDirectory, base + "-style-" + ready.get(step / 12).id() + ".png", mc.getMainRenderTarget(), 1,
                msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        if (step == menu) {
            var saved = dev.crystal.client.config.Looks.save("Test");
            var got = dev.crystal.client.config.Looks.fromCode(dev.crystal.client.config.Looks.code(saved));
            boolean same = got != null && got.modules().toString().equals(saved.modules().toString()) && !got.name().equals(saved.name());
            boolean refused = dev.crystal.client.config.Looks.fromCode("BLOOK-abc") == null && dev.crystal.client.config.Looks.fromCode("hallo") == null;
            CrystalClient.LOGGER.info("[Blossom] Look code {}: same {}, refused {}", same && refused ? "PASS" : "FAILED", same, refused);
            if (got != null) dev.crystal.client.config.Looks.delete(got);
            dev.crystal.client.config.Looks.apply(ready.get(0));
            mc.setScreen(new dev.crystal.client.gui.LooksScreen());
        }
        if (step == menu + 10) Screenshot.grab(mc.gameDirectory, base + "-looks.png", mc.getMainRenderTarget(), 1,
                msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        if (step == menu + 12) {
            dev.crystal.client.config.Looks.off();
            boolean back = dev.crystal.client.config.Looks.stateForTest().equals(beforeLooks) && dev.crystal.client.config.Looks.active() == null;
            CrystalClient.LOGGER.info("[Blossom] Looks off {}", back ? "PASS" : "FAILED");
            mc.setScreen(null);
            //? if <26
            mc.options.hideGui = false;
            fight("gamemode survival @a");
        }
        // The photo mode: its card, then a picture in the phone's format that has to be that narrow.
        int photo = step - menu - 14;
        if (photo == 0) {
            var screen = new dev.crystal.client.gui.PhotoScreen();
            mc.setScreen(screen);
            screen.setForTest(2, 1, 0f);
            photosBefore = photos(mc).length;
        }
        if (photo == 8) Screenshot.grab(mc.gameDirectory, base + "-photo.png", mc.getMainRenderTarget(), 1,
                msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        if (photo == 10 && mc.screen instanceof dev.crystal.client.gui.PhotoScreen screen) screen.shootForTest();
        if (photo == 50) {
            boolean ok = false;
            String size = "none";
            var all = photos(mc);
            try {
                var image = all.length > photosBefore ? javax.imageio.ImageIO.read(all[all.length - 1]) : null;
                if (image != null) {
                    size = image.getWidth() + "x" + image.getHeight();
                    ok = Math.abs(image.getWidth() / (float) image.getHeight() - 9 / 16f) < 0.01f;
                    java.nio.file.Files.copy(all[all.length - 1].toPath(), all[0].toPath().resolveSibling(base + "-phone.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (java.io.IOException e) {
                size = e.toString();
            }
            mc.setScreen(null);
            boolean left = CameraView.current() == null && dev.crystal.client.config.Looks.stateForTest().equals(beforeLooks);
            CrystalClient.LOGGER.info("[Blossom] Photo mode {}: picture {}, all put back {}", ok && left ? "PASS" : "FAILED", size, left);
        }
        return photo >= 52;
    }

    /** Latest ticks at which a check still counts; well past what a healthy run needs. */
    private static final int CULLING_DEADLINE = 280;
    private static Boolean cullingResult = null;
    private static boolean finished = false;
    private static int uiShotsStart = 0;
    private static boolean uiShotsDone = false, hudSeen = false, modulesTested = false;

    /** The test peer's id: the test server derives it from the name (FAKE_AUTH in server.js). */
    private static final java.util.UUID PEER_UUID = fakeUuid("PeerBot");

    private static java.util.UUID fakeUuid(String name) {
        try {
            byte[] md5 = java.security.MessageDigest.getInstance("MD5").digest(("fake:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String hex = java.util.HexFormat.of().formatHex(md5);
            return java.util.UUID.fromString(hex.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** A client-side stand-in for the other Blossom player, three blocks in front of the camera. */
    private static void spawnPeer(Minecraft mc) {
        var peer = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(PEER_UUID, "PeerBot"));
        var look = mc.player.getLookAngle();
        // The front camera looks back at the player, so "in front" of it is
        // behind the player; a step to the side keeps the player from hiding it.
        peer.setPos(mc.player.getX() - look.x * 3 - look.z * 1.5, mc.player.getY(), mc.player.getZ() - look.z * 3 + look.x * 1.5);
        // Back to the camera, so the screenshot shows the cape.
        float away = mc.player.getYRot() + 180f;
        peer.setYRot(away);
        peer.setYHeadRot(away);
        peer.yBodyRot = away;
        peer.yBodyRotO = away;
        // 26.2 no longer hands out an ID on addEntity; one far from the server's range.
        peer.setId(Integer.MAX_VALUE - 7);
        mc.level.addEntity(peer);
        peerEntityId = peer.getId();
    }

    private static int peerEntityId = -1;

    private static final String CULL_WALLED = "crystal-cull-walled";
    private static final String CULL_OPEN = "crystal-cull-open";

    /**
     * Two armor stands 12 blocks behind the player (in view of the front
     * camera): one inside a closed stone box, one in the open.
     */
    private static void placeCullingTargets(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos player) {
        net.minecraft.core.BlockPos walled = player.offset(-2, 0, -12);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean inside = dx == 0 && dz == 0 && (dy == 0 || dy == 1);
                    if (!inside) level.setBlockAndUpdate(walled.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                }
            }
        }
        spawnStand(level, walled, CULL_WALLED);
        spawnStand(level, player.offset(2, 0, -12), CULL_OPEN);
    }

    private static void spawnStand(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, String name) {
        var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        stand.setCustomName(net.minecraft.network.chat.Component.literal(name));
        level.addFreshEntity(stand);
    }

    /** Equips the item with the given fraction of its durability used up. */
    private static void equip(ServerPlayer player, EquipmentSlot slot, ItemStack stack, float wear) {
        if (stack.isDamageableItem()) stack.setDamageValue(Math.round(stack.getMaxDamage() * wear));
        player.setItemSlot(slot, stack);
    }

    /**
     * A run that only takes landscape pictures: hide everything the player
     * would see, look around from above the ground, and save one picture per
     * direction. They become the menu's backdrop after being darkened.
     */
    private static void fogForTest(String setting, com.google.gson.JsonElement value) {
        var fog = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.FogCustomizer.class);
        fog.settings().stream().filter(s -> s.getName().equals(setting)).forEach(s -> s.fromJson(value));
        fog.setEnabled(true);
    }

    /** ParticleChanger: explosions are there, in half the size, and gone when switched off. */
    private static void particleTest(Minecraft mc) {
        var module = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.ParticleChanger.class);
        boolean was = module.isEnabled();
        java.util.function.Supplier<net.minecraft.client.particle.Particle> boom = () -> mc.particleEngine.createParticle(
                net.minecraft.core.particles.ParticleTypes.EXPLOSION, mc.player.getX(), mc.player.getY() + 4, mc.player.getZ(), 1, 0, 0); // near: Lite leaves out far ones
        module.setEnabled(false);
        float full = boom.get() instanceof net.minecraft.client.particle.SingleQuadParticle q ? q.getQuadSize(0f) : -1f;
        module.setEnabled(true);
        setForTest(module, "Explosionsgröße", new com.google.gson.JsonPrimitive(50));
        float half = boom.get() instanceof net.minecraft.client.particle.SingleQuadParticle q ? q.getQuadSize(0f) : -1f;
        setForTest(module, "Explosionen aus", new com.google.gson.JsonPrimitive(true));
        boolean gone = boom.get() == null;
        setForTest(module, "Explosionsgröße", new com.google.gson.JsonPrimitive(100));
        setForTest(module, "Explosionen aus", new com.google.gson.JsonPrimitive(false));
        module.setEnabled(was);
        CrystalClient.LOGGER.info("[Blossom] Explosion size {}: {} {} {}", full > 0 && Math.abs(half - full / 2) < 0.01f && gone ? "PASS" : "FAILED", full, half, gone);
    }

    private static String maceText = "";

    private static void fight(String... commands) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) server.execute(() -> {
            for (String command : commands) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
        });
    }

    /** The client's options with a picture behind the menu, then the module list on it. */
    private static void clientPage(Minecraft mc, String base, int at) {
        var menu = CrystalClient.getInstance().getModuleManager().getModuleByName("BlossomMenu").orElseThrow();
        java.nio.file.Path told = CrystalPaths.root().resolve("config").resolve("wallpaper.json");
        if (at == 0) {
            var all = new com.google.gson.JsonArray();
            java.io.File[] shots = new java.io.File(mc.gameDirectory, "screenshots").listFiles((d, n) -> n.endsWith(".png"));
            for (int i = 0; shots != null && i < Math.min(9, shots.length); i++) {
                var one = new com.google.gson.JsonObject();
                one.addProperty("file", shots[i].getPath());
                one.addProperty("title", shots[i].getName());
                all.add(one);
            }
            var root = new com.google.gson.JsonObject();
            root.addProperty("file", all.isEmpty() ? "" : all.get(0).getAsJsonObject().get("file").getAsString());
            root.addProperty("title", "Desktop");
            root.add("pictures", all);
            try {
                java.nio.file.Files.createDirectories(told.getParent());
                java.nio.file.Files.writeString(told, root.toString());
            } catch (java.io.IOException e) {
                CrystalClient.LOGGER.warn("[Blossom] wallpaper.json", e);
            }
            setForTest(menu, "Hintergrundbild", new com.google.gson.JsonPrimitive(true));
            setForTest(menu, "Farben anpassen", new com.google.gson.JsonPrimitive(true));
            var screen = new dev.crystal.client.gui.CrystalClientScreen();
            mc.setScreen(screen);
            screen.openSettingsForTest("BlossomMenu");
        }
        // The list first, then the pictures the page asks for once it knows the list. A frame may stand
        // for ten ticks after a wait, so more than ten lie between asking, reading and the photo.
        if (at == 1) Wallpaper.refresh();
        if (at == 1 || at == 13 || at == 39) Wallpaper.settle();
        if (at == 26 || at == 52) Screenshot.grab(mc.gameDirectory, base + (at == 26 ? "-client.png" : "-clientmods.png"), mc.getMainRenderTarget(), 1,
                msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        if (at == 27) {
            CrystalClient.LOGGER.info("[Blossom] Menu wallpaper {}: {} pictures, accent {}", Wallpaper.accent() != null && !Wallpaper.pictures().isEmpty() ? "PASS" : "FAILED",
                    Wallpaper.pictures().size(), Wallpaper.accent() == null ? "none" : Integer.toHexString(Wallpaper.accent()));
            setForTest(menu, "Unschärfe", new com.google.gson.JsonPrimitive(8));
            mc.setScreen(new dev.crystal.client.gui.CrystalClientScreen());
        }
        if (at == 53) {
            menu.settings().forEach(dev.crystal.client.module.Setting::resetToDefault);
            told.toFile().delete();
            mc.setScreen(null);
        }
    }

    private static void setForTest(dev.crystal.client.module.Module module, String setting, com.google.gson.JsonElement value) {
        module.settings().stream().filter(s -> s.getName().equals(setting)).forEach(s -> s.fromJson(value));
    }

    /** FPSBench: 990 frames of 2 ms and 10 of 20 ms; then a short real one starts and shows in the first picture. */
    private static void fpsBenchTest(Minecraft mc) {
        long[] times = new long[1000];
        java.util.Arrays.fill(times, 2_000_000L);
        java.util.Arrays.fill(times, 100, 110, 20_000_000L);
        double[] s = dev.crystal.client.module.hud.FpsBench.stats(times, 1000);
        boolean ok = Math.abs(s[0] - 458.7) < 0.1 && Math.abs(s[1] - 50) < 0.1 && Math.abs(s[2] - 50) < 0.1
                && "+38 %".equals(dev.crystal.client.module.hud.FpsBench.change(400, 552));
        CrystalClient.LOGGER.info("[Blossom] FPSBench {}: {}", ok ? "PASS" : "FAILED", java.util.Arrays.toString(s));
        CrystalClient.getInstance().getModuleManager().getModuleByName("FPSBench").ifPresent(m -> {
            m.setEnabled(true);
        });
    }

    /**
     * Module profiles: save one with FrameGraph off, switch it on, load the
     * profile, and FrameGraph must be off again. Slot 5, so a player's own
     * profiles are never touched by the test instance anyway.
     */
    private static void profileTest() {
        var modules = CrystalClient.getInstance().getModuleManager();
        var config = CrystalClient.getInstance().getConfigManager();
        var graph = modules.getModuleByName("FrameGraph").orElse(null);
        if (graph == null) { CrystalClient.LOGGER.info("[Blossom] Profiles FAILED: no FrameGraph"); return; }
        boolean before = graph.isSwitchedOn();
        graph.setEnabled(false);
        boolean saved = config.saveProfile(5, "Smoke");
        graph.setEnabled(true);
        boolean loaded = config.loadProfile(5);
        boolean ok = saved && loaded && !graph.isSwitchedOn() && "Smoke".equals(config.profileName(5));
        CrystalClient.LOGGER.info("[Blossom] Profiles {}: saved={} loaded={} graphOff={} name={}",
                ok ? "PASS" : "FAILED", saved, loaded, !graph.isSwitchedOn(), config.profileName(5));
        graph.setEnabled(before);
        config.save();
    }

    /**
     * PvP HUD: three healing splash potions and a pig in front of the player,
     * one attack through the normal attack path. CombatTracker must count it
     * as a confirmed hit, and PotCounter must read 3.
     */
    /** Tick of the first hit on the pig; 0 until the pig has turned up. */
    private static int pvpFirstHit = 0;
    /** Tick the first hit was confirmed (0 = not yet), and of the second hit. */
    private static int pvpConfirmed = 0, pvpSecondHit = 0;
    private static boolean pvpReported = false, killReported = false;

    private static void pvpTest(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        if (worldTicks == 46) {
            // The test fights a pig; real fights are against players only.
            CombatTracker.countMobs = true;
            String name = mc.player.getName().getString();
            var pos = mc.player.blockPosition();
            server.execute(() -> {
                var source = server.createCommandSourceStack();
                server.getCommands().performPrefixedCommand(source,
                        "give " + name + " splash_potion[potion_contents={potion:\"minecraft:healing\"}] 3");
                server.getCommands().performPrefixedCommand(source, "give " + name + " arrow 5");
                server.getCommands().performPrefixedCommand(source,
                        "give " + name + " tipped_arrow[potion_contents={potion:\"minecraft:slowness\"}] 12");
                server.getCommands().performPrefixedCommand(source,
                        "summon pig " + pos.getX() + " " + pos.getY() + " " + (pos.getZ() + 2) + " {NoAI:1b}");
            });
        } else if (worldTicks >= 56 && worldTicks <= 76 && pvpFirstHit == 0 || pvpConfirmed > 0 && pvpSecondHit == 0 && worldTicks >= pvpConfirmed + 14) {
            // Two hits. The first waits for the pig to reach the client (up to
            // 20 ticks); the second comes once the first is confirmed plus the
            // pig's hurt cooldown, so it kills it even when the test server
            // falls behind (it did, by two seconds, under a loaded machine).
            var pig = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(12),
                    e -> e.getType() == net.minecraft.world.entity.EntityType.PIG).stream().findFirst().orElse(null);
            if (pig == null) {
                if (worldTicks == 76 && pvpFirstHit == 0) CrystalClient.LOGGER.info("[Blossom] PvP HUD FAILED: no pig");
                // Late answers of a slow server can let the first round kill it already.
                if (pvpConfirmed > 0) pvpSecondHit = worldTicks;
                return;
            }
            if (pvpFirstHit == 0) pvpFirstHit = worldTicks; else pvpSecondHit = worldTicks;
            hitPig(mc, pig);
        } else if (pvpFirstHit > 0 && !pvpReported && worldTicks >= pvpFirstHit + 10) {
            // Waits up to six seconds for the server to confirm the hit.
            var round = CombatTracker.current() != null ? CombatTracker.current() : CombatTracker.lastRound();
            String pots = CrystalClient.getInstance().getModuleManager().getModuleByName("PotCounter")
                    .map(m -> ((dev.crystal.client.module.hud.PotCounter) m).getText()).orElse("?");
            boolean ok = round != null && round.hits() >= 1 && "Pots: 3".equals(pots);
            if (!ok) hitAgain(mc, pvpFirstHit);
            if (ok || worldTicks >= pvpFirstHit + 120) {
                pvpReported = true;
                // Two kinds of arrow, each with its own number.
                var arrows = dev.crystal.client.module.hud.ArrowCounter.kinds(mc.player).stream()
                        .map(e -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.stack().getItem()).getPath() + "=" + e.count()).toList();
                CrystalClient.LOGGER.info("[Blossom] Arrow counter {}: {}", arrows.contains("tipped_arrow=12") && arrows.contains("arrow=5") ? "PASS" : "FAILED", arrows);
                if (ok) pvpConfirmed = worldTicks;
                CrystalClient.LOGGER.info("[Blossom] PvP HUD {}: hits={} swings={} pots=\"{}\"",
                        ok ? "PASS" : "FAILED", round == null ? -1 : round.hits(), round == null ? -1 : round.swings(), pots);
                if (!ok) { killReported = true; CrystalClient.LOGGER.info("[Blossom] Kill round FAILED: no first hit"); }
            }
        } else if (pvpSecondHit > 0 && !killReported && worldTicks >= pvpSecondHit + 10) {
            // The pig died from the second hit: a won round (and KillEffect ran on the way).
            var last = CombatTracker.lastRound();
            boolean ok = last != null && last.won() && last.hits() >= 2;
            if (!ok && worldTicks < Math.min(300, pvpSecondHit + 100)) { // the round ends a little after the kill
                hitAgain(mc, pvpSecondHit);
                return;
            }
            killReported = true;
            CrystalClient.LOGGER.info("[Blossom] Kill round {}: won={} hits={}",
                    ok ? "PASS" : "FAILED", last != null && last.won(), last == null ? -1 : last.hits());
            // TotemPops through the real path: entity event packets handed to the
            // connection, the way the server sends them. Two pops, then a death.
            var me = mc.player;
            mc.getConnection().handleEntityEvent(new net.minecraft.network.protocol.game.ClientboundEntityEventPacket(me, (byte) 35));
            mc.getConnection().handleEntityEvent(new net.minecraft.network.protocol.game.ClientboundEntityEventPacket(me, (byte) 35));
            String popped = dev.crystal.client.module.player.TotemPops.decorate(net.minecraft.network.chat.Component.literal("X"), me).getString();
            mc.getConnection().handleEntityEvent(new net.minecraft.network.protocol.game.ClientboundEntityEventPacket(me, (byte) 3));
            String after = dev.crystal.client.module.player.TotemPops.decorate(net.minecraft.network.chat.Component.literal("X"), me).getString();
            CrystalClient.LOGGER.info("[Blossom] TotemPops {}: popped=\"{}\" after=\"{}\"",
                    "X -2".equals(popped) && "X".equals(after) ? "PASS" : "FAILED", popped, after);
        }
    }

    private static void hitPig(Minecraft mc, net.minecraft.world.entity.Entity pig) {
        mc.gameMode.attack(mc.player, pig);
        mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    /** A server seconds behind can drop a hit into the pig's hurt cooldown, so the test hits again, as a player would. */
    private static void hitAgain(Minecraft mc, int first) {
        if ((worldTicks - first) % 15 != 0) return;
        mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(12), e -> e.getType() == net.minecraft.world.entity.EntityType.PIG && e.isAlive())
                .stream().findFirst().ifPresent(pig -> hitPig(mc, pig));
    }

    // ---------------------------------------------------------------- bench

    /**
     * The phases of the frame rate run: what is switched off in each. The
     * first and last are the same, so drift over the run (chunks still
     * building, the machine warming up) shows as a difference between them.
     */
    private static final java.util.List<String> BENCH_PHASES = new java.util.ArrayList<>();
    private static final int BENCH_WARMUP = 400, BENCH_PHASE = 240;
    private static final java.util.List<dev.crystal.client.module.Module> benchWasOn = new java.util.ArrayList<>();
    private static final java.util.List<Integer> benchSamples = new java.util.ArrayList<>();
    private static int benchPhase = -1;

    private static void benchTick(Minecraft mc) {
        if (worldTicks == 20) {
            benchEnvironment(mc);
            for (var m : CrystalClient.getInstance().getModuleManager().getModules()) {
                if (m.isEnabled()) benchWasOn.add(m);
            }
            CrystalClient.LOGGER.info("[Blossom] Bench: {} modules on: {}", benchWasOn.size(),
                    benchWasOn.stream().map(dev.crystal.client.module.Module::getName).toList());
            // Each measurement right after a reference with everything on, so the
            // slow drift over a run (chunks finishing, the machine warming up)
            // cancels out of the difference.
            java.util.List<String> tests = new java.util.ArrayList<>(java.util.List.of("HUD off"));
            for (var m : benchWasOn) {
                // -Dcrystal.smoke.bench=each: every module on its own, not only the Render ones.
                if (m.getCategory() == dev.crystal.client.module.ModuleCategory.RENDER || "each".equals(System.getProperty(BENCH))) tests.add("-" + m.getName());
            }
            tests.add("all off");
            // -Dcrystal.smoke.bench=onoff: only everything on against everything off, three times.
            if ("onoff".equals(System.getProperty(BENCH))) tests = java.util.List.of("all off", "all off", "all off");
            for (String t : tests) {
                BENCH_PHASES.add("all on");
                BENCH_PHASES.add(t);
            }
        }
        if (mc.player.isDeadOrDying() && worldTicks % 100 == 0) CrystalClient.LOGGER.info("[Blossom] Bench: player died, numbers are off");
        // Turn slowly, so every phase draws the same mix of near and far chunks.
        mc.player.setYRot(worldTicks * 0.9f);
        mc.player.setXRot(5f);
        if (worldTicks < BENCH_WARMUP) return;

        int phase = (worldTicks - BENCH_WARMUP) / BENCH_PHASE;
        if (phase != benchPhase) {
            if (benchPhase >= 0) benchReport(BENCH_PHASES.get(benchPhase));
            benchPhase = phase;
            if (phase >= BENCH_PHASES.size()) {
                CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
                mc.stop();
                return;
            }
            benchApply(BENCH_PHASES.get(phase));
        }
        // Skip the first two seconds of a phase: toggling can cost a frame or two.
        if ((worldTicks - BENCH_WARMUP) % BENCH_PHASE >= 40 && worldTicks % 20 == 0) benchSamples.add(mc.getFps());
    }

    /** Same conditions for every frame rate run: no frame cap, nothing that throttles, nothing that kills the player. */
    private static void benchEnvironment(Minecraft mc) {
        mc.options.framerateLimit().set(260);
        mc.options.enableVsync().set(false);
        // Minecraft drops to 30 fps after a minute without input, and BackgroundFps
        // does too when the window loses focus; neither may cut into the numbers.
        mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
        CrystalClient.getInstance().getModuleManager().getModuleByName("BackgroundFps").ifPresent(m -> m.setEnabled(false));
        // First person, the way the game is played; third person adds your own nametag.
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        // The flat world spawns slimes, and a dead player measures the death screen.
        var server = mc.getSingleplayerServer();
        if (server != null) {
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sp != null) sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });
        }
    }

    // ------------------------------------------------------- steady bench

    /**
     * -Dcrystal.smoke.bench=steady: one plain measurement of the game as it is
     * configured, nothing toggled. Used to compare start modes (full Blossom
     * against Blossom Lite, see launcher/scripts/smoke-lite-bench.cjs): the
     * average frame rate and the 1% low from every single frame time, plus how
     * long the start took. -Dcrystal.smoke.bench.seconds sets the length.
     */
    private static final boolean STEADY = BenchClock.ON;
    private static final int STEADY_SECONDS = Integer.getInteger("crystal.smoke.bench.seconds", 60);
    private static long timingSince = 0;
    private static int steadyStartTick = -1;
    private static long clientReadyMs = -1, loadedMs = -1, worldMs = -1;

    private static long sinceJvmStart() {
        return System.currentTimeMillis() - java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime();
    }

    /** When the resources finished loading and when the world was first ticked, counted from the JVM start. */
    private static void startupMarks(Minecraft mc) {
        if (loadedMs < 0 && mc.getOverlay() == null) loadedMs = sinceJvmStart();
        if (worldMs < 0 && mc.level != null && mc.player != null) worldMs = sinceJvmStart();
    }

    private static final boolean BUSY = Boolean.getBoolean("crystal.smoke.bench.busy");

    private static void steadyTick(Minecraft mc) {
        if (worldTicks == 20) {
            benchEnvironment(mc);
            benchCrowd(mc);
            // -Dcrystal.smoke.bench.autofps=true: with AutoFps after a target this machine never reaches.
            if (Boolean.getBoolean("crystal.smoke.bench.autofps")) {
                var auto = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.render.AutoFps.class);
                setForTest(auto, "Ziel-FPS", new com.google.gson.JsonPrimitive(360));
                auto.setEnabled(true);
            }
            java.util.List<String> on = new java.util.ArrayList<>();
            for (var m : CrystalClient.getInstance().getModuleManager().getModules()) if (m.isEnabled()) on.add(m.getName());
            CrystalClient.LOGGER.info("[Blossom] Bench steady: lite={} modules on ({}): {}", dev.crystal.client.Lite.ON, on.size(), on);
        }
        if (mc.player.isDeadOrDying() && worldTicks % 100 == 0) CrystalClient.LOGGER.info("[Blossom] Bench: player died, numbers are off");
        // Turn slowly, so the run draws the same mix of near and far chunks every time.
        mc.player.setYRot(worldTicks * 0.9f);
        mc.player.setXRot(5f);
        // What it looks like, for the eye.
        if (worldTicks == BENCH_WARMUP - 20) {
            Screenshot.grab(mc.gameDirectory, "bench-" + (dev.crystal.client.Lite.MORE ? "lite" : dev.crystal.client.Lite.ON ? "lite1" : "full") + ".png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        // -Dcrystal.smoke.bench.busy=true: a fight's worth of particles all around, half of them behind you.
        if (BUSY && worldTicks > 40) {
            var random = mc.level.getRandom();
            var kinds = new net.minecraft.core.particles.ParticleOptions[]{net.minecraft.core.particles.ParticleTypes.CRIT, net.minecraft.core.particles.ParticleTypes.FLAME, net.minecraft.core.particles.ParticleTypes.SMOKE, net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER};
            for (int i = 0; i < 60; i++) {
                mc.level.addParticle(kinds[i % 4], mc.player.getX() + random.nextDouble() * 24 - 12, mc.player.getY() + random.nextDouble() * 4,
                        mc.player.getZ() + random.nextDouble() * 24 - 12, 0, 0.05, 0);
            }
        }
        // A lamp that goes on and off, as torches, pistons and explosions do: what changing light costs.
        var server = mc.getSingleplayerServer();
        if (server != null && worldTicks % 10 == 0) {
            var spot = mc.player.blockPosition().above(4);
            var lamp = (worldTicks % 20 == 0 ? net.minecraft.world.level.block.Blocks.GLOWSTONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState();
            server.execute(() -> server.overworld().setBlock(spot, lamp, 3));
        }
        if (worldTicks < BENCH_WARMUP) return;
        if (steadyStartTick < 0) {
            steadyStartTick = worldTicks;
            timingSince = System.nanoTime();
            if (Boolean.getBoolean("crystal.smoke.nodraw")) CrystalClient.LOGGER.info("[Blossom] BENCH_NODRAW {} functions", BenchNoDraw.apply());
            BenchClock.start();
            return;
        }
        if (worldTicks - steadyStartTick < STEADY_SECONDS * 20) return;
        long[] frames = BenchClock.stop();
        CrystalClient.LOGGER.info("[Blossom] BENCH_HUD {}", BenchClock.hudCosts());
        steadyReport(frames, (System.nanoTime() - timingSince) / 1e9);
        CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
        mc.stop();
    }

    /** -Dcrystal.smoke.bench.crowd=N: N mobs that stand still, N dropped stacks and N/4 armour stands, spread around the player. */
    private static void benchCrowd(Minecraft mc) {
        int n = Integer.getInteger("crystal.smoke.bench.crowd", 0);
        var server = mc.getSingleplayerServer();
        if (n == 0 || server == null) return;
        int px = mc.player.getBlockX(), py = mc.player.getBlockY(), pz = mc.player.getBlockZ();
        String[] mobs = {"cow", "villager", "iron_golem", "sheep", "chicken", "horse", "pig", "wandering_trader"};
        server.execute(() -> {
            var source = server.createCommandSourceStack().withSuppressedOutput();
            // Text as in a lobby: a full scoreboard, and names over the mobs.
            if (BUSY) {
                server.getCommands().performPrefixedCommand(source, "scoreboard objectives add bench dummy \"Blossom Bench\"");
                server.getCommands().performPrefixedCommand(source, "scoreboard objectives setdisplay sidebar bench");
                for (int i = 0; i < 15; i++) server.getCommands().performPrefixedCommand(source, "scoreboard players set Spieler_Nummer_" + i + " bench " + i * 37);
            }
            // Animated blocks in the ground all around.
            String[] ground = {"water", "lava", "sea_lantern", "magma_block"};
            for (int i = 0; i < 12; i++) {
                int x = px + (int) Math.round(7 * Math.cos(i * Math.PI / 6)), z = pz + (int) Math.round(7 * Math.sin(i * Math.PI / 6));
                server.getCommands().performPrefixedCommand(source, "fill " + x + " " + (py - 1) + " " + z + " " + (x + 2) + " " + (py - 1) + " " + (z + 2) + " minecraft:" + ground[i % 4]);
            }
            // Blocks with a renderer of their own, as in a storage room.
            String[] stores = {"chest", "ender_chest", "white_bed", "shulker_box"};
            for (int i = 0; i < 80; i++) {
                double r = 6 + 24 * Math.sqrt((i + 0.5) / 80), a = i * 2.39996 + 1;
                server.getCommands().performPrefixedCommand(source, "setblock " + (int) (px + r * Math.cos(a)) + " " + py + " " + (int) (pz + r * Math.sin(a)) + " minecraft:" + stores[i % 4]);
            }
            for (int i = 0; i < n * 9 / 4; i++) {
                // The golden angle spreads them evenly between 4 and 40 blocks.
                double r = 4 + 36 * Math.sqrt((i % n + 0.5) / n), a = i * 2.39996;
                String at = String.format(java.util.Locale.ROOT, "%.2f %d %.2f", px + r * Math.cos(a), py, pz + r * Math.sin(a));
                String what = i < n ? mobs[i % mobs.length] + " " + at + " {NoAI:1b,Silent:1b,PersistenceRequired:1b" + (BUSY ? ",CustomNameVisible:1b,CustomName:\"Haendler Nummer " + i + "\"" : "") + "}"
                        : i < 2 * n ? "item " + at + " {Item:{id:\"minecraft:" + (i % 2 == 0 ? "diamond_sword" : "cobblestone") + "\",count:" + (i % 2 == 0 ? 1 : 64) + "},Age:-32768s,PickupDelay:32767s}"
                        : "armor_stand " + at + " {equipment:{chest:{id:\"minecraft:diamond_chestplate\"}}}";
                server.getCommands().performPrefixedCommand(source, "summon minecraft:" + what);
            }
        });
    }

    private static void steadyReport(long[] sorted, double seconds) {
        int n = sorted.length;
        if (n < 10) {
            CrystalClient.LOGGER.info("[Blossom] Bench steady FAILED: only {} frames timed", n);
            return;
        }
        java.util.Arrays.sort(sorted);
        long total = 0;
        for (long t : sorted) total += t;
        double avgFps = n / (total / 1e9);
        // 1% low: the frame rate of the slowest one percent of frames (their average frame time).
        int worst = Math.max(1, n / 100);
        long worstTotal = 0;
        for (int i = n - worst; i < n; i++) worstTotal += sorted[i];
        double lowFps = 1e9 / (worstTotal / (double) worst);
        double medianFps = 1e9 / sorted[n / 2];
        long heap = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20;
        CrystalClient.LOGGER.info(String.format(java.util.Locale.ROOT,
                "[Blossom] BENCH_RESULT lite=%s avg=%.1f low1=%.1f median=%.1f frames=%d seconds=%.1f clientReadyMs=%d loadedMs=%d worldMs=%d heapMb=%d",
                dev.crystal.client.Lite.ON, avgFps, lowFps, medianFps, n, seconds, clientReadyMs, loadedMs, worldMs, heap));
    }

    private static void benchApply(String phase) {
        for (var m : benchWasOn) {
            var c = m.getCategory();
            boolean off = switch (phase) {
                case "HUD off" -> c == dev.crystal.client.module.ModuleCategory.HUD;
                case "all off" -> true;
                default -> phase.equals("-" + m.getName());
            };
            if (m.isEnabled() == off) m.setEnabled(!off);
        }
    }

    private static double benchRefFps = 0;

    private static void benchReport(String phase) {
        if (benchSamples.isEmpty()) return;
        java.util.List<Integer> sorted = new java.util.ArrayList<>(benchSamples);
        java.util.Collections.sort(sorted);
        double avg = sorted.stream().mapToInt(Integer::intValue).average().orElse(0);
        if (phase.equals("all on")) {
            benchRefFps = avg;
        } else if (benchRefFps > 0 && avg > 0) {
            // What this saves per frame, against the reference just before it.
            double saved = 1000.0 / benchRefFps - 1000.0 / avg;
            CrystalClient.LOGGER.info("[Blossom] Bench {}: {} fps against {} with all on, costs {} ms per frame",
                    phase, Math.round(avg), Math.round(benchRefFps), String.format(java.util.Locale.ROOT, "%.3f", saved));
        }
        benchSamples.clear();
    }

    private static void sceneTick(Minecraft mc, String screenshotName) {
        String base = screenshotName.endsWith(".png")
                ? screenshotName.substring(0, screenshotName.length() - 4) : screenshotName;
        var server = mc.getSingleplayerServer();

        if (worldTicks == 20) {
            //? if <26 {
            mc.options.hideGui = true;
            //?}
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            if (server != null) {
                var uuid = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sp == null) return;
                    // Spectator: no body, no hand, and it can sit in the air.
                    sp.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                    // Spawn is as often as not a beach or open water. A forest is
                    // what the backdrop wants, so move to the nearest one.
                    int x = sp.getBlockX(), z = sp.getBlockZ();
                    // The pale garden first: its washed out trees suit a black and
                    // white client. A darker forest will do if there is none near.
                    // Only this build needs the tool, and the older ones have no
                    // such search.
                    //? if >=1.21.11 && <26 {
                    var found = sp.level().findClosestBiome3d(
                            h -> h.is(net.minecraft.world.level.biome.Biomes.PALE_GARDEN),
                            sp.blockPosition(), 12800, 32, 64);
                    if (found == null) found = sp.level().findClosestBiome3d(
                            h -> h.is(net.minecraft.world.level.biome.Biomes.DARK_FOREST)
                                    || h.is(net.minecraft.world.level.biome.Biomes.OLD_GROWTH_BIRCH_FOREST)
                                    || h.is(net.minecraft.world.level.biome.Biomes.FOREST),
                            sp.blockPosition(), 6400, 32, 64);
                    if (found != null) {
                        x = found.getFirst().getX();
                        z = found.getFirst().getZ();
                    }
                    CrystalClient.LOGGER.info("[Blossom] Scene spot: {} {} (biome found: {})", x, z, found != null);
                    //?}
                    int ground = sp.level().getHeight(
                            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                    sp.teleportTo(x + 0.5, ground + 5.0, z + 0.5);
                });
            }
        }

        // The move is a long one and the ground there may still be being made,
        // so the sweep waits for solid blocks under the camera rather than for
        // a set number of ticks, then gives the view a moment to draw.
        if (sceneStart < 0) {
            boolean ground = worldTicks > 60
                    && !mc.level.getBlockState(mc.player.blockPosition().below(6)).isAir();
            if (ground) {
                // The first jump used a surface height from ground that had not
                // been made yet, which can leave the camera inside a hill. Now
                // that the area is really there, put it above the treetops.
                var srv = mc.getSingleplayerServer();
                int px = mc.player.blockPosition().getX();
                int pz = mc.player.blockPosition().getZ();
                int surface = mc.level.getHeight(
                        net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, px, pz);
                if (srv != null) {
                    var uuid = mc.player.getUUID();
                    srv.execute(() -> {
                        ServerPlayer sp = srv.getPlayerList().getPlayer(uuid);
                        if (sp != null) sp.teleportTo(px + 0.5, surface + 7.0, pz + 0.5);
                    });
                }
                sceneStart = worldTicks + 60;
            }
            if (worldTicks > 1400) {
                CrystalClient.LOGGER.info("[Blossom] Scene: no ground under the camera, giving up");
                CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
                mc.stop();
            }
            return;
        }

        int phase = worldTicks - sceneStart;
        if (phase < 0) return;

        // One direction every 20 ticks, photographed ten ticks after turning so
        // the chunks in that direction have drawn.
        if (phase % 20 == 0 && phase / 20 < SCENE_SHOTS) {
            mc.player.setYRot(phase / 20 * (360f / SCENE_SHOTS));
            int index = phase / 20;
            var srv = mc.getSingleplayerServer();
            if (srv != null) srv.execute(() -> {
                //? if >=1.21.6 && <26 {
                srv.overworld().setDayTime(index < SCENE_SHOTS / 2 ? 5800L : 13000L);
                //?}
            });
            mc.player.setXRot(12f);
        }
        if (phase >= 10 && (phase - 10) % 20 == 0 && (phase - 10) / 20 < SCENE_SHOTS) {
            int index = (phase - 10) / 20;
            Screenshot.grab(mc.gameDirectory, base + "-scene" + index + ".png", mc.getMainRenderTarget(), 1,
                    msg -> CrystalClient.LOGGER.info("[Blossom] Smoke screenshot: {}", msg.getString()));
        }
        if (phase > SCENE_SHOTS * 20 + 20) {
            CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
            mc.stop();
        }
    }
}
