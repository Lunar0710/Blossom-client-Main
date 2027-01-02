package dev.crystal.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.crystal.client.util.CosmeticLoadout;
import dev.crystal.client.util.CosmeticLoadout.Box;
import dev.crystal.client.util.CosmeticLoadout.Item;
import dev.crystal.client.net.PeerRegistry;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws the launcher's hats, bandanas, masks, backpacks, wings and auras on the
 * local player and on other Blossom players.
 *
 * 3D model items (CosmeticModels) are drawn from their baked model; block
 * items, and model items this game doesn't have, from their boxes. Hats and
 * face items grow over a helmet and sit on it, wings and backpacks for an elytra, and
 * a backpack moves out over a chestplate. Wings flap with the wearer's pace.
 *
 * Shapes are not defined here: the launcher sends the exact boxes its 3D
 * preview draws (cosmeticShapes.ts) in cosmetics/loadout.json, so the preview
 * and the game always match. Those boxes are in skin pixels with y up and +z
 * towards the face; Minecraft's model space has y down and the face towards
 * -z, which is what the conversions below account for.
 */
public class CosmeticsFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {

    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("crystal", "textures/cosmetics/white.png");
    /** From the head's half width of 4 pixels to the helmet's 5, and a hair more against flicker. */
    private static final float OVER_HELMET = 1.27f;
    private static final int GLOW_LIGHT = 0xF000F0;

    public CosmeticsFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
        super(context);
    }

    // Before 1.21.9 layers draw straight into the frame's buffers.
    //? if <1.21.9 {
    /*@Override
    public void render(PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                       AvatarRenderState state, float limbAngle, float limbDistance) {
        submit(matrices, new SubmitNodeCollector(buffers), light, state, limbAngle, limbDistance);
    }
    *///?}

    //? if >=1.21.9
    @Override
    public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || state.isInvisible) return;
        var emote = dev.crystal.client.emote.EmotePlayer.showing(state.id);
        if (emote != null) {
            var held = emote.held(dev.crystal.client.emote.EmotePlayer.seconds(state.id));
            hold(matrices, queue, light, getParentModel().rightArm, held.right);
            hold(matrices, queue, light, getParentModel().leftArm, held.left);
            hold(matrices, queue, light, getParentModel().head, held.head);
            hold(matrices, queue, light, null, held.ground);
        }
        // Your own loadout comes from the launcher's file, other Blossom
        // players' from the Blossom server (already checked for their rank there).
        java.util.function.Function<String, Item> itemIn;
        if (state.id == mc.player.getId()) {
            if (CosmeticLoadout.isEmpty()) return;
            itemIn = CosmeticLoadout::get;
        } else {
            if (dev.crystal.client.module.render.CrowdBoost.hidesCosmetics(state.distanceToCameraSq)) return;
            PeerRegistry.Peer peer = PeerRegistry.forEntity(state.id);
            if (peer == null || peer.items().isEmpty()) return;
            itemIn = peer.items()::get;
        }

        RenderType layer = RenderTypes.entityCutoutNoCull(WHITE);
        PlayerModel model = getParentModel();
        float age = state.ageInTicks;
        float move = Mth.clamp(state.walkAnimationSpeed, 0f, 1f);
        // Armour, or a block or head worn as one.
        boolean helmet = !state.headEquipment.isEmpty() || state.wornHeadType != null || !state.headItem.isEmpty();
        boolean elytra = state.chestEquipment.is(net.minecraft.world.item.Items.ELYTRA);
        boolean chestplate = !elytra && !state.chestEquipment.isEmpty();

        for (String slot : HEAD_SLOTS) {
            Item item = itemIn.apply(slot);
            if (item == null) continue;
            CosmeticModels.Model m = CosmeticModels.get(item.model());
            if (m == null && item.boxes().isEmpty()) continue;
            matrices.pushPose();
            model.head.translateAndRotate(matrices);
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            // Head-centre space: the head cuboid spans y -8..0 in model space.
            matrices.translate(0f, -4f, 0f);
            // A helmet is a pixel thicker than the head on every side: just as much bigger, the item fits over it.
            if (helmet) matrices.scale(OVER_HELMET, OVER_HELMET, OVER_HELMET);
            if (m != null) CosmeticModelRenderer.render(matrices, queue, light, m, item.skin(), age, move, 0f, 1);
            else submit(matrices, queue, layer, light, item.boxes(), 1);
            matrices.popPose();
        }

        // An elytra takes the back: no wings or backpack over it.
        Item backpack = elytra ? null : itemIn.apply(CosmeticLoadout.BACKPACK);
        Item wings = elytra ? null : itemIn.apply(CosmeticLoadout.WINGS);
        CosmeticModels.Model packModel = backpack == null ? null : CosmeticModels.get(backpack.model());
        CosmeticModels.Model wingModel = wings == null ? null : CosmeticModels.get(wings.model());
        boolean drawPack = backpack != null && (packModel != null || !backpack.boxes().isEmpty());
        boolean drawWings = wings != null && (wingModel != null || !wings.boxes().isEmpty());
        if (drawPack || drawWings) {
            matrices.pushPose();
            model.body.translateAndRotate(matrices);
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            // A chestplate is a pixel thicker than the body: the pack sits on it, not in it.
            if (chestplate) matrices.translate(0f, 0f, 1f);
            if (drawPack) {
                if (packModel != null) CosmeticModelRenderer.render(matrices, queue, light, packModel, backpack.skin(), age, move, 0f, 1);
                else submit(matrices, queue, layer, light, backpack.boxes(), 1);
            }
            if (drawWings) renderWings(matrices, queue, layer, light, wings, wingModel, state);
            matrices.popPose();
        }

        Item aura = itemIn.apply(CosmeticLoadout.AURA);
        if (aura != null) renderAura(matrices, queue, layer, aura, state.ageInTicks);

        // Pets are textured models now; the boxes stay for games without the model.
        Item pet = itemIn.apply(CosmeticLoadout.PET);
        CosmeticModels.Model petModel = pet == null ? null : CosmeticModels.get(pet.model());
        if (pet != null && (petModel != null || !pet.boxes().isEmpty())) {
            renderPet(matrices, queue, layer, light, model, pet, petModel, state, itemIn.apply(CosmeticLoadout.HAT) != null && !helmet, helmet, move);
        }
    }

    /** What this player wears in a slot, or null: your own from the launcher's file, others' from the server. */
    private static Item worn(AvatarRenderState state, String slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && state.id == mc.player.getId()) return CosmeticLoadout.get(slot);
        PeerRegistry.Peer peer = PeerRegistry.forEntity(state.id);
        return peer == null ? null : peer.items().get(slot);
    }

    /** Wings or a backpack on the back: a cape has to stay flat beneath them (MixinCapeFeatureRenderer). */
    public static boolean coversCape(AvatarRenderState state) {
        if (state.chestEquipment.is(net.minecraft.world.item.Items.ELYTRA)) return false;
        return worn(state, CosmeticLoadout.WINGS) != null || worn(state, CosmeticLoadout.BACKPACK) != null;
    }

    private static final String[] HEAD_SLOTS = {CosmeticLoadout.HAT, CosmeticLoadout.BANDANA, CosmeticLoadout.MASK};

    /**
     * Pets walk next to you, each in its own way ({@link PetMotion}); the ones
     * that climb sit on the shoulder, the turtle on the head (on the shoulder
     * too when a hat is there). Nobody walks next to a swimmer, a flyer
     * or a rider, so then every pet holds on to the shoulder.
     */
    private static void renderPet(PoseStack matrices, SubmitNodeCollector queue, RenderType layer, int light,
                                  PlayerModel model, Item pet, CosmeticModels.Model petModel,
                                  AvatarRenderState state, boolean hat, boolean helmet, float move) {
        float age = state.ageInTicks;
        PetMotion.Place place = PetMotion.place(pet.model());
        boolean ground = !place.shoulder && !(state.swimAmount > 0f || state.isFallFlying || state.isPassenger);
        float size = !place.shoulder && !ground ? place.size * 0.65f : place.size;

        matrices.pushPose();
        // Preview space is y up and +z forward; model space is y down and +z back.
        if (ground) {
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            matrices.translate(-13f, 24f, 2f);
            PetMotion.apply(matrices, place.gait, place.trick, age, move, size, place.feet);
        } else if (place.head && !hat) {
            model.head.translateAndRotate(matrices);
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            matrices.translate(0f, -((helmet ? 9.3f : 8.3f) + place.feet * size), 0f); // on top of a helmet
            matrices.scale(size, size, size);
        } else {
            model.body.translateAndRotate(matrices);
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            // A big one sits further out, clear of the head.
            matrices.translate(size > 1f ? -8.5f : -6.4f, -(0.2f + place.feet * size), 0f);
            matrices.mulPose(Axis.YP.rotation(Mth.sin(age * 0.03f) * 0.2f));
            matrices.scale(size, size, size);
        }
        if (petModel != null) CosmeticModelRenderer.render(matrices, queue, light, petModel, pet.skin(), age, ground ? move : 0f, 0f, 1);
        else submit(matrices, queue, layer, light, pet.boxes(), 1);
        matrices.popPose();
    }

    private static final int[] SIDES = {1, -1};

    /**
     * How far the wings swing this frame, radians around the hinge. They
     * beat slowly while standing, faster and wider when walking, and fold in
     * when sneaking.
     * Same numbers as the launcher preview (SkinPreview3D).
     */
    static float flap(AvatarRenderState state) {
        float move = Mth.clamp(state.walkAnimationSpeed, 0f, 1f);
        float amp = 0.16f + move * 0.2f;
        if (state.isCrouching) amp *= 0.35f;
        // Two steady beats, mixed by the pace. One beat whose speed follows the pace jumps wildly: age is in the thousands.
        return Mth.lerp(move, Mth.sin(state.ageInTicks * 0.1f), Mth.sin(state.ageInTicks * 0.21f)) * amp;
    }

    /**
     * Both wings from the one right-wing shape: the left is mirrored. Each is
     * hinged on the upper back, swept backwards and flapping with the pace.
     */
    private static void renderWings(PoseStack matrices, SubmitNodeCollector queue, RenderType layer, int light,
                                    Item wings, CosmeticModels.Model wingModel, AvatarRenderState state) {
        float flap = flap(state);
        // Sneaking folds them further back.
        float rest = state.isCrouching ? 1.1f : 0.8f;
        // Over a cape they sit on the cloth instead of in it, and swept back a little more.
        boolean cape = state.showCape && dev.crystal.client.compat.SkinCompat.capeTexture(state.skin) != null;
        if (cape) rest += 0.15f;
        float move = Mth.clamp(state.walkAnimationSpeed, 0f, 1f);
        for (int side : SIDES) {
            matrices.pushPose();
            // Hinge: upper back, just off the spine (model space: y down, +z = back).
            matrices.translate(side * 1.5f, 2.5f, cape ? 4.6f : 2.6f);
            // Positive x swings toward -z (front) for a positive angle, so the
            // right wing takes a negative one to sweep back, the left a positive one.
            matrices.mulPose(Axis.YP.rotation(-side * (rest + flap)));
            if (wingModel != null) CosmeticModelRenderer.render(matrices, queue, light, wingModel, wings.skin(), state.ageInTicks, move, flap, side);
            else submit(matrices, queue, layer, light, wings.boxes(), side);
            matrices.popPose();
        }
    }

    /**
     * The aura's particles moving around the player, each style its own way.
     * With the aura's pixel-art sprite in the jar (a snowflake, a flame, a
     * heart...), every particle is two crossed planes showing that sprite; games
     * sent an aura they don't know draw plain coloured cubes as before.
     */
    private static void renderAura(PoseStack matrices, SubmitNodeCollector queue, RenderType layer, Item aura, float age) {
        Identifier sprite = CosmeticPictures.auraSprite(aura.model());
        if (sprite != null) layer = RenderTypes.entityCutoutNoCull(sprite);
        matrices.pushPose();
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        submit(matrices, queue, layer, GLOW_LIGHT, AuraShape.boxes(aura.variant(), aura.color(), aura.secondary(), age, sprite != null), 1);
        if ("bloom".equals(aura.variant())) {
            // A whole blossom under the feet, a smaller one turning the other way on it.
            float breath = 1f + Mth.sin(age * 0.05f) * 0.06f;
            for (int i = 0; i < 2; i++) {
                float size = (i == 0 ? 30f : 17f) * breath;
                matrices.pushPose();
                matrices.mulPose(com.mojang.math.Axis.YP.rotation(age * (i == 0 ? 0.012f : -0.02f)));
                submit(matrices, queue, RenderTypes.entityCutoutNoCull(FLOWER), GLOW_LIGHT,
                        List.of(new Box(0f, -19.6f + i * 0.4f, 0f, size, 0f, size, 0f, i == 0 ? aura.color() : aura.secondary(), true)), 1);
                matrices.popPose();
            }
        }
        matrices.popPose();
    }

    private static final Identifier FLOWER = Identifier.fromNamespaceAndPath("crystal", "textures/gui/flower.png");

    /**
     * Queues the boxes in one custom draw. {@code mirrorX} is -1 for the left
     * wing. Conversion from preview space: y and z flip, and so does the sign of
     * a rotation around z; mirroring x flips it once more.
     */
    /** An emote's things: at that part of the figure, or on the ground for null. */
    private static void hold(PoseStack matrices, SubmitNodeCollector queue, int light, net.minecraft.client.model.geom.ModelPart part, List<Box> boxes) {
        if (boxes.isEmpty()) return;
        matrices.pushPose();
        if (part != null) part.translateAndRotate(matrices);
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        submit(matrices, queue, RenderTypes.entityCutoutNoCull(WHITE), light, boxes, 1);
        matrices.popPose();
    }

    private static void submit(PoseStack matrices, SubmitNodeCollector queue, RenderType layer, int light, List<Box> boxes, int mirrorX) {
        queue.submitCustomGeometry(matrices, layer, (entry, vc) -> {
            for (Box b : boxes) {
                int boxLight = b.glow() ? GLOW_LIGHT : light;
                float cx = b.x() * mirrorX;
                float cy = -b.y();
                float cz = -b.z();
                float angle = -b.rz() * mirrorX;
                drawBox(entry, vc, cx, cy, cz, b.w() / 2f, b.h() / 2f, b.d() / 2f, angle, b.color(), boxLight);
            }
        });
    }

    /** Box around (cx, cy, cz) with half sizes, rotated by {@code angle} around z. */
    private static void drawBox(PoseStack.Pose e, VertexConsumer vc, float cx, float cy, float cz,
                                float hx, float hy, float hz, float angle, int color, int light) {
        float cos = Mth.cos(angle), sin = Mth.sin(angle);
        float[][] corners = new float[8][3];
        int i = 0;
        for (int sx : new int[]{-1, 1}) for (int sy : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) {
            float lx = sx * hx, ly = sy * hy;
            corners[i][0] = cx + lx * cos - ly * sin;
            corners[i][1] = cy + lx * sin + ly * cos;
            corners[i][2] = cz + sz * hz;
            i++;
        }
        // corner index = (sx>0)*4 + (sy>0)*2 + (sz>0)
        float nxX = cos, nxY = sin, nyX = -sin, nyY = cos;
        quad(e, vc, color, light, 0, 0, -1, corners[0], corners[4], corners[6], corners[2]); // -z
        quad(e, vc, color, light, 0, 0, 1, corners[5], corners[1], corners[3], corners[7]);  // +z
        quad(e, vc, color, light, -nxX, -nxY, 0, corners[1], corners[0], corners[2], corners[3]); // -x
        quad(e, vc, color, light, nxX, nxY, 0, corners[4], corners[5], corners[7], corners[6]);   // +x
        quad(e, vc, color, light, -nyX, -nyY, 0, corners[1], corners[5], corners[4], corners[0]); // -y
        quad(e, vc, color, light, nyX, nyY, 0, corners[2], corners[6], corners[7], corners[3]);   // +y
    }

    private static void quad(PoseStack.Pose e, VertexConsumer vc, int color, int light, float nx, float ny, float nz,
                             float[] a, float[] b, float[] c, float[] d) {
        vertex(e, vc, color, light, nx, ny, nz, a, 0, 0);
        vertex(e, vc, color, light, nx, ny, nz, b, 1, 0);
        vertex(e, vc, color, light, nx, ny, nz, c, 1, 1);
        vertex(e, vc, color, light, nx, ny, nz, d, 0, 1);
    }

    private static void vertex(PoseStack.Pose e, VertexConsumer vc, int color, int light, float nx, float ny, float nz,
                               float[] p, float u, float v) {
        vc.addVertex(e, p[0], p[1], p[2]).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, nx, ny, nz);
    }
}
