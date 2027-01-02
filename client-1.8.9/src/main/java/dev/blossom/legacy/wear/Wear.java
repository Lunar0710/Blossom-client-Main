package dev.blossom.legacy.wear;

import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.blossom.legacy.Blossom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.BiPedModel;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Draws what you wear: hats, masks, wings, backpack, aura and pet, and the things of an emote. Built like CosmeticsFeatureRenderer in the big client. */
public final class Wear implements FeatureRenderer<AbstractClientPlayerEntity> {
    private static final float PIXEL = 1 / 16f, OVER_HELMET = 1.27f;
    private static final String[] ON_HEAD = {Loadout.HAT, Loadout.BANDANA, Loadout.MASK};

    private final PlayerEntityRenderer renderer;
    /** The light where the player stands, for after something that glows. */
    private static float block, sky;

    public Wear(PlayerEntityRenderer renderer) { this.renderer = renderer; }

    static void bright(boolean on) { GLX.gl13MultiTexCoord2f(GLX.lightmapTextureUnit, on ? 240f : block, on ? 240f : sky); }

    @Override public boolean combineTextures() { return false; }

    private static boolean own(Entity player) { return player == MinecraftClient.getInstance().player; }

    private static Loadout.Item worn(String slot, boolean wanted) { return Blossom.COSMETICS.enabled && wanted ? Loadout.get(slot) : null; }

    /** Wings or a backpack over the cape: then it hangs still beneath them. */
    public static boolean coversCape(Entity player) {
        return own(player) && (worn(Loadout.WINGS, Blossom.COSMETICS.back.on) != null || worn(Loadout.BACKPACK, Blossom.COSMETICS.back.on) != null);
    }

    @Override
    public void render(AbstractClientPlayerEntity player, float limbAngle, float limbDistance, float delta, float age, float headYaw, float headPitch, float scale) {
        if (!own(player) || player.isInvisible()) return;
        Emote emote = Acting.showing(player);
        if (emote == null && (!Blossom.COSMETICS.enabled || Loadout.isEmpty())) return;
        int light = player.getLightmapCoordinates(delta);
        block = light % 65536;
        sky = light / 65536;
        BiPedModel model = (BiPedModel) renderer.getModel();
        float move = Mth.clamp(limbDistance, 0f, 1f), crouch = player.isSneaking() ? 0.2f : 0f;
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableBlend();
        GlStateManager.disableCull();

        if (emote != null) {
            Emote.Props held = emote.held(Acting.seconds());
            hold(model.rightArm, crouch, held.right);
            hold(model.leftArm, crouch, held.left);
            hold(model.head, crouch, held.head);
            hold(null, 0f, held.ground);
        }

        for (String slot : ON_HEAD) {
            Loadout.Item item = worn(slot, Blossom.COSMETICS.head.on);
            if (item == null) continue;
            GlStateManager.pushMatrix();
            at(model.head, crouch);
            // The middle of the head. A helmet is a pixel thicker on every side: just as much bigger, the item fits over it.
            GlStateManager.translate(0f, -4f, 0f);
            if (player.getArmorSlot(3) != null) GlStateManager.scale(OVER_HELMET, OVER_HELMET, OVER_HELMET);
            draw(item, age, move, 0f, 1);
            GlStateManager.popMatrix();
        }

        Loadout.Item pack = worn(Loadout.BACKPACK, Blossom.COSMETICS.back.on), wings = worn(Loadout.WINGS, Blossom.COSMETICS.back.on);
        if (pack != null || wings != null) {
            GlStateManager.pushMatrix();
            at(model.body, crouch);
            if (player.getArmorSlot(2) != null) GlStateManager.translate(0f, 0f, 1f);
            if (pack != null) draw(pack, age, move, 0f, 1);
            if (wings != null) wings(player, wings, age, move);
            GlStateManager.popMatrix();
        }

        Loadout.Item aura = worn(Loadout.AURA, Blossom.COSMETICS.aura.on);
        if (aura != null) aura(aura, age);
        Loadout.Item pet = worn(Loadout.PET, Blossom.COSMETICS.pet.on);
        if (pet != null) pet(player, model, pet, age, move, crouch);

        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableTexture();
    }

    /** To a part of the figure, in its pixels from here on. */
    private static void at(ModelPart part, float crouch) {
        if (crouch != 0f) GlStateManager.translate(0f, crouch, 0f);
        if (part != null) part.preRender(PIXEL);
        GlStateManager.scale(PIXEL, PIXEL, PIXEL);
    }

    private static void hold(ModelPart part, float crouch, List<Box> boxes) {
        if (boxes.isEmpty()) return;
        GlStateManager.pushMatrix();
        at(part, crouch);
        plain(boxes, 1);
        GlStateManager.popMatrix();
    }

    private static void plain(List<Box> boxes, int mirror) {
        GlStateManager.disableTexture();
        Shapes.boxes(boxes, mirror);
        GlStateManager.enableTexture();
    }

    private static void draw(Loadout.Item item, float age, float move, float flap, int mirror) {
        Shapes.Model shape = Shapes.get(item.model);
        if (shape != null) Shapes.draw(shape, item.skin, age, move, flap, mirror);
        else plain(item.boxes, mirror);
    }

    private static void wings(AbstractClientPlayerEntity player, Loadout.Item wings, float age, float move) {
        boolean sneaks = player.isSneaking(), over = cape() != null;
        float swing = 0.16f + move * 0.2f;
        if (sneaks) swing *= 0.35f;
        float flap = Mth.lerp(move, Mth.sin(age * 0.1f), Mth.sin(age * 0.21f)) * swing, rest = (sneaks ? 1.1f : 0.8f) + (over ? 0.15f : 0f);
        for (int side = 1; side >= -1; side -= 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 1.5f, 2.5f, over ? 4.6f : 2.6f);
            GlStateManager.rotate((float) Math.toDegrees(-side * (rest + flap)), 0f, 1f, 0f);
            draw(wings, age, move, flap, side);
            GlStateManager.popMatrix();
        }
    }

    private static void aura(Loadout.Item aura, float age) {
        Identifier picture = Shapes.picture("cosmetics/auras/" + aura.model);
        GlStateManager.pushMatrix();
        at(null, 0f);
        List<Box> boxes = AuraShape.boxes(aura.style, aura.color, aura.second, age, picture != null);
        if (picture == null) plain(boxes, 1);
        else {
            MinecraftClient.getInstance().getTextureManager().bindTexture(picture);
            Shapes.boxes(boxes, 1);
        }
        Identifier flower = "bloom".equals(aura.style) ? Shapes.picture("gui/flower") : null;
        if (flower != null) {
            MinecraftClient.getInstance().getTextureManager().bindTexture(flower);
            float breath = 1f + Mth.sin(age * 0.05f) * 0.06f;
            for (int i = 0; i < 2; i++) {
                float size = (i == 0 ? 30f : 17f) * breath;
                GlStateManager.pushMatrix();
                GlStateManager.rotate((float) Math.toDegrees(age * (i == 0 ? 0.012f : -0.02f)), 0f, 1f, 0f);
                List<Box> one = new ArrayList<Box>(1);
                one.add(new Box(0f, -19.6f + i * 0.4f, 0f, size, 0f, size, 0f, i == 0 ? aura.color : aura.second, true));
                Shapes.boxes(one, 1);
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.popMatrix();
    }

    private static void pet(AbstractClientPlayerEntity player, BiPedModel model, Loadout.Item pet, float age, float move, float crouch) {
        PetMotion.Place place = PetMotion.place(pet.model);
        boolean ground = !place.shoulder && player.vehicle == null && !player.isTouchingWater();
        float size = place.shoulder || ground ? place.size : place.size * 0.65f;
        GlStateManager.pushMatrix();
        if (ground) {
            at(null, 0f);
            GlStateManager.translate(-13f, 24f, 2f);
            PetMotion.apply(PoseStack.GL, place.gait, place.trick, age, move, size, place.feet);
        } else if (place.head && worn(Loadout.HAT, Blossom.COSMETICS.head.on) == null) {
            at(model.head, crouch);
            GlStateManager.translate(0f, -((player.getArmorSlot(3) != null ? 9.3f : 8.3f) + place.feet * size), 0f); // on top of a helmet
            GlStateManager.scale(size, size, size);
        } else {
            at(model.body, crouch);
            GlStateManager.translate(size > 1f ? -8.5f : -6.4f, -(0.2f + place.feet * size), 0f);
            GlStateManager.rotate((float) Math.toDegrees(Mth.sin(age * 0.03f) * 0.2f), 0f, 1f, 0f);
            GlStateManager.scale(size, size, size);
        }
        draw(pet, age, ground ? move : 0f, 0f, 1);
        GlStateManager.popMatrix();
    }

    // ------------------------------------------------------------ cape

    private static Loadout.CapePicture loaded;
    private static NativeImageBackedTexture texture;
    private static Identifier capeId;
    private static int shown;

    /** Your cape's picture, its next frame when it moves; null without one. */
    public static Identifier cape() {
        Loadout.CapePicture now = Blossom.COSMETICS.enabled && Blossom.COSMETICS.cape.on ? Loadout.cape : null;
        if (now == null) return null;
        int w = now.strip.getWidth(), h = now.strip.getHeight() / now.frames, frame = (int) (System.currentTimeMillis() * now.speed / 1000L % now.frames);
        if (now != loaded) {
            if (capeId != null) MinecraftClient.getInstance().getTextureManager().close(capeId);
            texture = new NativeImageBackedTexture(w, h);
            capeId = MinecraftClient.getInstance().getTextureManager().registerDynamicTexture("blossom_cape", texture);
            loaded = now;
            shown = -1;
        }
        if (frame != shown) {
            now.strip.getRGB(0, frame * h, w, h, texture.getPixels(), 0, w);
            texture.upload();
            shown = frame;
        }
        return capeId;
    }
}
