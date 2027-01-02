package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
//? if >=1.21.11 {
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
//?} else {
/*import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
*///?}
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;
import java.util.List;

/**
 * Swaps the font used everywhere: chat, menus, item names and Blossom's own
 * HUD and menus, since they all draw through Minecraft's text renderer.
 *
 * Blossom (Geist, the menus' typeface) and Mono are built-in resource packs shipped in the mod jar
 * (resourcepacks/smooth_font*, one per GUI scale; resourcepacks/mono_font) that replace
 * minecraft:default with a TTF font; characters the TTF lacks fall back to the
 * normal Minecraft glyphs. Unicode is Minecraft's own "Force Unicode Font".
 *
 * Switching fonts reloads resources, so it is applied from the tick loop once
 * the game is ready, never while a reload is already running.
 */
public class TextStyle extends Module {

    public static final String FONT_MINECRAFT = "Minecraft";
    public static final String FONT_SMOOTH = "Blossom";
    public static final String FONT_CHEWY = "Chewy";
    public static final String FONT_BUBBLEGUM = "Bubblegum";
    public static final String FONT_SNIGLET = "Sniglet";
    public static final String FONT_LILITA = "Lilita";
    public static final String FONT_COMIC = "Comic";
    public static final String FONT_HAND = "Handschrift";
    public static final String FONT_RETRO = "Retro";
    public static final String FONT_MONO = "Mono";
    public static final String FONT_UNICODE = "Unicode";

    /** The fonts that come as packs, and what their packs are called. */
    private static final java.util.Map<String, String> SIZED = java.util.Map.of(
            FONT_CHEWY, "chewy_font",
            FONT_BUBBLEGUM, "bubble_font",
            FONT_SNIGLET, "sniglet_font",
            FONT_LILITA, "lilita_font",
            FONT_COMIC, "comic_font",
            FONT_HAND, "hand_font",
            FONT_RETRO, "retro_font",
            FONT_SMOOTH, "smooth_font");

    /**
     * The game does not smooth font pictures: letters are only clean when their picture is as big as they
     * end up on screen. So there is one pack per GUI scale; this is the one that fits now, or null.
     */
    private String sized(String want) {
        String name = SIZED.get(want);
        if (name == null) return null;
        double scale = mc.getWindow().getGuiScale();
        return "crystal:" + name + (scale == 3 ? "_3" : scale == 1 || scale == 2 ? "_2" : "");
    }

    private static final String PACK_MONO = "crystal:mono_font";

    private String font = FONT_CHEWY;

    public TextStyle() {
        super("TextStyle", "Die Schrift im Chat, im HUD und überall sonst im Spiel", ModuleCategory.RENDER);
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, e -> sync());
    }

    /** Every size of every font; "smooth_font" itself is registered on its own. */
    private static final String[] MORE_FONTS = SIZED.values().stream().flatMap(n -> java.util.stream.Stream.of("_2", "_3", "").map(x -> n + x))
            .filter(n -> !n.equals("smooth_font")).toArray(String[]::new);

    public static void registerPacks() {
        var crystal = FabricLoader.getInstance().getModContainer(CrystalClient.ID).orElseThrow();
        // The Blossom menus' own typeface (Geist, fonts crystal:ui and crystal:ui_bold,
        // see GuiRender). Always on.
        //? if >=1.21.11 {
        ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "ui_font"), crystal,
                Component.literal("Blossom: Menu Font"), PackActivationType.ALWAYS_ENABLED);
        ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "smooth_font"), crystal,
                Component.literal("Blossom: Font"), PackActivationType.NORMAL);
        for (String size : MORE_FONTS) ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, size), crystal,
                Component.literal("Blossom: Font"), PackActivationType.NORMAL);
        ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "mono_font"), crystal,
                Component.literal("Blossom: Mono Font"), PackActivationType.NORMAL);
        if (dev.crystal.client.Lite.MORE) ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "lite"), crystal,
                Component.literal("Blossom Lite"), PackActivationType.ALWAYS_ENABLED);
        if (dev.crystal.client.Lite.MORE) ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "lite_no_plants"), crystal,
                Component.literal("Blossom Lite: ohne Gras"), PackActivationType.NORMAL);
        //?} else {
        /*ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "ui_font"), crystal,
                Component.literal("Blossom: Menu Font"), ResourcePackActivationType.ALWAYS_ENABLED);
        ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "smooth_font"), crystal,
                Component.literal("Blossom: Font"), ResourcePackActivationType.NORMAL);
        for (String size : MORE_FONTS) ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, size), crystal,
                Component.literal("Blossom: Font"), ResourcePackActivationType.NORMAL);
        ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "mono_font"), crystal,
                Component.literal("Blossom: Mono Font"), ResourcePackActivationType.NORMAL);
        if (dev.crystal.client.Lite.MORE) ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "lite"), crystal,
                Component.literal("Blossom Lite"), ResourcePackActivationType.ALWAYS_ENABLED);
        if (dev.crystal.client.Lite.MORE) ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "lite_no_plants"), crystal,
                Component.literal("Blossom Lite: ohne Gras"), ResourcePackActivationType.NORMAL);
        *///?}
    }

    /** The font that should be showing right now. */
    private String wanted() {
        return isEnabled() ? font : FONT_MINECRAFT;
    }

    /** Brings packs and the Unicode option in line with {@link #wanted()} when they differ. */
    private void sync() {
        if (mc.getOverlay() != null || mc.options == null) return;
        PackRepository packs = mc.getResourcePackRepository();
        String want = wanted();
        // Asking for the chosen packs builds a list each time: right after a change here, else once a second.
        if (want.equals(lastApplied) && ++waited < 20) return;
        waited = 0;

        boolean monoOn = packs.getSelectedIds().contains(PACK_MONO);
        String needed = sized(want);
        List<String> all = SIZED.values().stream().flatMap(n -> java.util.stream.Stream.of("", "_2", "_3").map(x -> "crystal:" + n + x)).toList();
        boolean smoothOff = all.stream().anyMatch(p -> packs.getSelectedIds().contains(p) != p.equals(needed));
        boolean needMono = FONT_MONO.equals(want);

        if (smoothOff || monoOn != needMono) {
            for (String p : all) if (p.equals(needed)) packs.addPack(p); else packs.removePack(p);
            if (needMono) packs.addPack(PACK_MONO); else packs.removePack(PACK_MONO);
            // Saves the pack list to options.txt and reloads resources.
            mc.options.updateResourcePacks(packs);
            return;
        }

        boolean unicode = mc.options.forceUnicodeFont().get();
        boolean wantUnicode = FONT_UNICODE.equals(want);
        boolean turnOn = wantUnicode && !unicode;
        boolean turnOff = !wantUnicode && unicode && FONT_UNICODE.equals(lastApplied);
        if (turnOn || turnOff) {
            mc.options.forceUnicodeFont().set(turnOn);
            mc.options.save();
        }
        lastApplied = want;
    }

    /**
     * Only switches Unicode back off if this module turned it on, so a player
     * who enabled Force Unicode Font in Minecraft's own settings keeps it.
     */
    private String lastApplied = null;
    private int waited;

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(new EnumSetting("Schriftart", () -> font, v -> font = v,
                List.of(FONT_CHEWY, FONT_BUBBLEGUM, FONT_SNIGLET, FONT_LILITA, FONT_COMIC, FONT_HAND, FONT_RETRO, FONT_SMOOTH, FONT_MONO, FONT_UNICODE, FONT_MINECRAFT)));
    }
}
