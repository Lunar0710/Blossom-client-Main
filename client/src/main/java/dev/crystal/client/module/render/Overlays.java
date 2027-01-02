package dev.crystal.client.module.render;

import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.TextureCompat;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.io.InputStream;
import java.util.List;
//? if >=26 {
/*import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
*///?} else {
import net.minecraft.client.renderer.entity.ItemRenderer;
//?}
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Everything the game lays over your view or your items, in one place: fire,
 * shield, enchantment glint, pumpkin, powder snow, portal, nausea, water and
 * the dark corners. Drawn in MixinFireOverlay, MixinItemInHandRenderer and
 * MixinScreenOverlays.
 *
 * The glint is a greyish purple texture scrolled over the item. This module
 * loads the original from the resource pack, tints each pixel by its
 * brightness, and puts the result in place of the original texture. After a
 * resource reload the game brings back the original, which the tick check
 * notices and tints again. Turning it off restores the original.
 */
public class Overlays extends Module {

    //? if >=26 {
    /*private static final Identifier[] GLINTS = {ItemFeatureRenderer.ENCHANTED_GLINT_ITEM, ItemFeatureRenderer.ENCHANTED_GLINT_ARMOR};
    *///?} else if >=1.21.5 {
    private static final Identifier[] GLINTS = {ItemRenderer.ENCHANTED_GLINT_ITEM, ItemRenderer.ENCHANTED_GLINT_ARMOR};
    //?} else {
    /*private static final Identifier[] GLINTS = {ItemRenderer.ENCHANTED_GLINT_ITEM, ItemRenderer.ENCHANTED_GLINT_ENTITY};
    *///?}

    private float fire = 30f, shield = 20f;
    private float pumpkin = 30f, snow = 50f, portal = 50f, nausea = 100f;
    private boolean water = true, corners = true;
    private boolean glint = false;
    private int color = 0xFFFF4FAB;
    private float strength = 100f;

    private final AbstractTexture[] ours = new AbstractTexture[GLINTS.length];
    private int appliedKey = 0;

    public Overlays() {
        super("Overlays", "Feuer, Schild, Glanz und alles andere, was dir im Bild liegt", ModuleCategory.RENDER);
        // Not while Blossom Lite leaves this module out: its texture is never replaced there.
        if (runsInThisMode()) CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, e -> sync());
    }

    /** The module while it is on, or null. */
    public static Overlays active() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(Overlays.class);
    }

    /** How far down the fire goes, in the overlay's own units (its height is about 1). */
    public float fireOffset() { return fire / 100f; }

    /** How far down a shield in the hand goes. */
    public float shieldOffset() { return shield / 100f; }

    /** How visible a full-screen picture stays, by its file: the pumpkin or the frost of powder snow. */
    public float picture(Identifier id) {
        String path = id.getPath();
        return path.contains("pumpkin") ? pumpkin / 100f : path.contains("powder_snow") ? snow / 100f : 1f;
    }

    public float portal() { return portal / 100f; }

    public float nausea() { return nausea / 100f; }

    public boolean water() { return water; }

    public boolean corners() { return corners; }

    private void sync() {
        if (mc.getOverlay() != null) return;
        var textures = mc.getTextureManager();
        int key = isEnabled() && glint ? (color ^ Math.round(strength) * 31) | 1 : 0;

        for (int i = 0; i < GLINTS.length; i++) {
            AbstractTexture current = textures.getTexture(GLINTS[i]);
            boolean ourTextureShowing = current == ours[i] && ours[i] != null;

            if (key == 0) {
                if (ourTextureShowing) {
                    // Drop ours; the next lookup loads the original from the resource pack again.
                    textures.release(GLINTS[i]);
                    ours[i] = null;
                }
                continue;
            }
            if (ourTextureShowing && key == appliedKey) continue;
            if (!ourTextureShowing && ours[i] != null) ours[i] = null; // replaced by a resource reload

            NativeImage tinted = loadTinted(GLINTS[i]);
            if (tinted == null) continue;
            DynamicTexture texture = TextureCompat.create(() -> "Blossom glint", tinted);
            textures.register(GLINTS[i], texture);
            ours[i] = texture;
        }
        appliedKey = key;
    }

    private NativeImage loadTinted(Identifier id) {
        var resource = mc.getResourceManager().getResource(id);
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().open()) {
            NativeImage image = NativeImage.read(in);
            float mix = Math.max(0f, Math.min(1f, strength / 100f));
            int tr = (color >> 16) & 0xFF, tg = (color >> 8) & 0xFF, tb = color & 0xFF;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getPixel(x, y);
                    int a = (argb >>> 24), r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
                    float light = (r * 0.3f + g * 0.59f + b * 0.11f) / 255f;
                    int nr = Math.round(r + (tr * light * 1.4f - r) * mix);
                    int ng = Math.round(g + (tg * light * 1.4f - g) * mix);
                    int nb = Math.round(b + (tb * light * 1.4f - b) * mix);
                    image.setPixel(x, y, (a << 24) | (clamp(nr) << 16) | (clamp(ng) << 8) | clamp(nb));
                }
            }
            return image;
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Glint texture {} could not be tinted: {}", id, e.getMessage());
            return null;
        }
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Feuer tiefer (%)", () -> fire, v -> fire = v, 0f, 60f, 5f, 0),
                new SliderSetting("Schild tiefer (%)", () -> shield, v -> shield = v, 0f, 60f, 5f, 0),
                new BooleanSetting("Glanz färben", () -> glint, v -> glint = v, false),
                new ColorSetting("Glanzfarbe", () -> color, v -> color = v, 0xFFFF4FAB),
                new SliderSetting("Glanz Stärke", () -> strength, v -> strength = v, 10f, 100f, 5f, 0),
                new SliderSetting("Kürbis (%)", () -> pumpkin, v -> pumpkin = v, 0f, 100f, 5f, 0),
                new SliderSetting("Pulverschnee (%)", () -> snow, v -> snow = v, 0f, 100f, 5f, 0),
                new SliderSetting("Portal (%)", () -> portal, v -> portal = v, 0f, 100f, 5f, 0),
                new SliderSetting("Übelkeit (%)", () -> nausea, v -> nausea = v, 0f, 100f, 5f, 0),
                new BooleanSetting("Wasser vor den Augen", () -> water, v -> water = v, true),
                new BooleanSetting("Dunkle Ecken", () -> corners, v -> corners = v, true));
    }
}
