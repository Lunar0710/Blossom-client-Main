package dev.crystal.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.hud.TNTCountdown;
import dev.crystal.client.module.render.DamageNumbers;
import dev.crystal.client.module.render.BlockOutline;
import dev.crystal.client.module.render.ChunkBorders;
import dev.crystal.client.module.render.Hitbox;
import dev.crystal.client.module.render.JumpRings;
import dev.crystal.client.module.render.TargetRing;
import dev.crystal.client.module.render.WorldEditCUI;
import dev.crystal.client.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
//? if >=26 {
/*import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
*///?} else if >=1.21.10 {
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
//?} else if >=1.21.9 {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
*///?} else {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
*///?}

import java.util.HashMap;
import java.util.Map;

/**
 * Central hook for everything Blossom draws in world space (block outline,
 * hitboxes, chunk borders, WorldEdit selection, TNT timers).
 *
 * Outlines use the vanilla line layer, the same one vanilla's own block
 * outline uses, so they respect depth and line width like vanilla geometry.
 * Up to 1.21.11 they are drawn straight into the frame's buffers; from 26.1
 * on the world is drawn from submitted nodes, so they are submitted instead.
 * Fabric API for 1.21.9 has no world render events, so there
 * MixinLevelRendererLegacy calls in from the block outline pass.
 */
public final class WorldRenderHandler {

    // The frame being drawn: its pose stack plus the version's render context.
    //? if >=26 {
    /*private record Ctx(PoseStack poseStack, LevelRenderContext level) {
        CameraRenderState camera() { return level.levelState().cameraRenderState; }
        Vec3 cameraPos() { return camera().pos; }
        Quaternionf cameraRotation() { return camera().orientation; }
    }
    *///?} else if >=1.21.10 {
    private record Ctx(PoseStack poseStack, WorldRenderContext level) {
        CameraRenderState camera() { return level.worldState().cameraRenderState; }
        Vec3 cameraPos() { return camera().pos; }
        Quaternionf cameraRotation() { return camera().orientation; }
    }
    //?} else if >=1.21.9 {
    /*private record Ctx(PoseStack poseStack, LegacyLevel level) {
        CameraRenderState camera() { return level.worldState().cameraRenderState; }
        Vec3 cameraPos() { return camera().pos; }
        Quaternionf cameraRotation() { return camera().orientation; }
    }

    // The two things the handler needs from a frame, like Fabric's context has them.
    private record LegacyLevel(MultiBufferSource consumers, LevelRenderState worldState) {}

    // One block outline pass (opaque, then translucent). Everything else is drawn
    // once, in the opaque pass. Returns true to skip vanilla's outline.
    public static boolean onLegacyOutlinePass(PoseStack poseStack, MultiBufferSource buffers, boolean translucent, LevelRenderState state) {
        Ctx ctx = new Ctx(poseStack, new LegacyLevel(buffers, state));
        if (!translucent) afterEntities(ctx);
        BlockOutlineRenderState outline = state.blockOutlineRenderState;
        if (outline == null || outline.isTranslucent() != translucent) return false;
        return !beforeOutline(ctx, outline.pos(), outline.shape());
    }
    *///?} else {
    /*private record Ctx(PoseStack poseStack, WorldRenderContext level) {
        Vec3 cameraPos() { return level.camera().getPosition(); }
        Quaternionf cameraRotation() { return level.camera().rotation(); }
    }
    *///?}

    private WorldRenderHandler() {}

    public static void register() {
        //? if >=26 {
        /*LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) ->
                outline == null || beforeOutline(new Ctx(context.poseStack(), context), outline.pos(), outline.shape()));
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> afterEntities(new Ctx(context.poseStack(), context)));
        *///?} else if >=1.21.10 {
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) ->
                outline == null || beforeOutline(new Ctx(context.matrices(), context), outline.pos(), outline.shape()));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> afterEntities(new Ctx(context.matrices(), context)));
        //?} else if <1.21.9 {
        /*WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, hit) -> {
            if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return true;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return true;
            BlockPos pos = blockHit.getBlockPos();
            Entity viewer = context.camera().getEntity();
            VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos,
                    viewer == null ? CollisionContext.empty() : CollisionContext.of(viewer));
            return beforeOutline(new Ctx(context.matrixStack(), context), pos, shape);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> afterEntities(new Ctx(context.matrixStack(), context)));
        *///?}
    }

    /** Returning false cancels vanilla's own outline so ours replaces it rather than double-drawing. */
    private static boolean beforeOutline(Ctx ctx, BlockPos pos, VoxelShape shape) {
        BlockOutline module = module("BlockOutline", BlockOutline.class);
        if (module == null) return true;

        if (!shape.isEmpty()) {
            Vec3 camera = ctx.cameraPos();
            double[] at = module.isGlide() ? glide(pos) : new double[]{pos.getX(), pos.getY(), pos.getZ()};
            shape(ctx, shape, at[0] - camera.x, at[1] - camera.y, at[2] - camera.z,
                    module.getOutlineColor(), module.getLowerColor(), module.getLineWidth(), 1f, module.getFill());
        }
        return false;
    }

    private static void afterEntities(Ctx ctx) {
        Hitbox hitbox = module("Hitbox", Hitbox.class);
        if (hitbox != null) drawHitboxes(ctx, hitbox);

        ChunkBorders borders = module("ChunkBorders", ChunkBorders.class);
        if (borders != null) drawChunkBorders(ctx, borders);

        WorldEditCUI worldEdit = module("WorldEditCUI", WorldEditCUI.class);
        if (worldEdit != null) {
            Vec3 camera = ctx.cameraPos();
            //? if >=26 {
            /*ctx.level().submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.lines(),
                    (pose, lines) -> worldEdit.render(pose, lines, camera));
            *///?} else {
            worldEdit.render(ctx.poseStack().last(), ctx.level().consumers().getBuffer(RenderTypes.lines()), camera);
            //?}
        }

        TNTCountdown tnt = module("TNTCountdown", TNTCountdown.class);
        if (tnt != null) drawTntCountdowns(ctx, tnt);

        DamageNumbers damage = module("DamageNumbers", DamageNumbers.class);
        if (damage != null) drawDamageNumbers(ctx, damage);

        TargetRing ring = module("TargetRing", TargetRing.class);
        if (ring != null) drawTargetRing(ctx, ring);

        JumpRings jumps = module("JumpRings", JumpRings.class);
        if (jumps != null) drawJumpRings(ctx, jumps);
    }

    /** The enabled instance of a module, or null when it's off — every draw path starts here. */
    private static <T extends Module> T module(String name, Class<T> type) {
        if (CrystalClient.getInstance() == null) return null;
        return CrystalClient.getInstance().getModuleManager().getEnabled(type);
    }

    private static final double[] GLIDE = new double[3];
    private static long glideAt;

    /** Where the block outline is on its way to {@code pos}; after a pause or a long jump it is simply there. */
    private static double[] glide(BlockPos pos) {
        long now = System.nanoTime();
        double passed = (now - glideAt) / 1e9;
        glideAt = now;
        double dx = pos.getX() - GLIDE[0], dy = pos.getY() - GLIDE[1], dz = pos.getZ() - GLIDE[2], far = dx * dx + dy * dy + dz * dz;
        double step = passed > 0.25 || far > 36 || far < 1e-5 ? 1 : 1 - Math.exp(-passed * 28);
        GLIDE[0] += dx * step;
        GLIDE[1] += dy * step;
        GLIDE[2] += dz * step;
        return GLIDE;
    }

    /**
     * {@code shape} with its edges and, where {@code fill} (percent) is above 0, its faces, running from
     * one colour at its top into another at its foot. {@code part} below 1 leaves only the ends of every
     * edge, so just the corners show.
     */
    private static void shape(Ctx ctx, VoxelShape shape, double x, double y, double z, int upper, int lower, float width, float part, float fill) {
        //? if >=26 {
        /*var nodes = ctx.level().submitNodeCollector();
        if (fill > 0f) nodes.submitCustomGeometry(ctx.poseStack(), RenderTypes.debugQuads(),
                (pose, quads) -> faces(pose, quads, shape, x, y, z, ColorUtil.withAlphaPercent(upper, fill), ColorUtil.withAlphaPercent(lower, fill)));
        nodes.submitCustomGeometry(ctx.poseStack(), RenderTypes.lines(), (pose, lines) -> edges(pose, lines, shape, x, y, z, upper, lower, width, part));
        *///?} else {
        PoseStack.Pose pose = ctx.poseStack().last();
        if (fill > 0f) faces(pose, ctx.level().consumers().getBuffer(RenderTypes.debugQuads()), shape, x, y, z,
                ColorUtil.withAlphaPercent(upper, fill), ColorUtil.withAlphaPercent(lower, fill));
        edges(pose, ctx.level().consumers().getBuffer(RenderTypes.lines()), shape, x, y, z, upper, lower, width, part);
        //?}
    }

    private static void edges(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer lines, VoxelShape shape,
                              double x, double y, double z, int upper, int lower, float width, float part) {
        AABB box = shape.bounds();
        double height = Math.max(0.001, box.getYsize());
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            int from = ColorUtil.mix(lower, upper, (float) ((y1 - box.minY) / height));
            int to = ColorUtil.mix(lower, upper, (float) ((y2 - box.minY) / height));
            if (part >= 0.5f) {
                line(pose, lines, x1 + x, y1 + y, z1 + z, x2 + x, y2 + y, z2 + z, from, to, width);
                return;
            }
            double dx = (x2 - x1) * part, dy = (y2 - y1) * part, dz = (z2 - z1) * part;
            line(pose, lines, x1 + x, y1 + y, z1 + z, x1 + x + dx, y1 + y + dy, z1 + z + dz, from, ColorUtil.mix(from, to, part), width);
            line(pose, lines, x2 + x, y2 + y, z2 + z, x2 + x - dx, y2 + y - dy, z2 + z - dz, to, ColorUtil.mix(to, from, part), width);
        });
    }

    private static void line(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer lines, double x1, double y1, double z1,
                             double x2, double y2, double z2, int from, int to, float width) {
        org.joml.Vector3f normal = new org.joml.Vector3f((float) (x2 - x1), (float) (y2 - y1), (float) (z2 - z1)).normalize();
        // Line width is a vertex attribute from 1.21.11 on.
        //? if >=1.21.11 {
        lines.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(from).setNormal(pose, normal).setLineWidth(width);
        lines.addVertex(pose, (float) x2, (float) y2, (float) z2).setColor(to).setNormal(pose, normal).setLineWidth(width);
        //?} else {
        /*lines.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(from).setNormal(pose, normal);
        lines.addVertex(pose, (float) x2, (float) y2, (float) z2).setColor(to).setNormal(pose, normal);
        *///?}
    }

    /** The outsides of every box of the shape, a hair off the block so the two don't flicker. */
    private static void faces(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer quads, VoxelShape shape,
                              double x, double y, double z, int upper, int lower) {
        AABB all = shape.bounds();
        double height = Math.max(0.001, all.getYsize());
        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
            float l = (float) (x1 + x) - 0.003f, r = (float) (x2 + x) + 0.003f, d = (float) (y1 + y) - 0.003f, u = (float) (y2 + y) + 0.003f;
            float n = (float) (z1 + z) - 0.003f, s = (float) (z2 + z) + 0.003f;
            int top = ColorUtil.mix(lower, upper, (float) ((y2 - all.minY) / height)), foot = ColorUtil.mix(lower, upper, (float) ((y1 - all.minY) / height));
            float[][] sides = {{l, n, r, n}, {r, s, l, s}, {l, s, l, n}, {r, n, r, s}};
            for (float[] f : sides) {
                quads.addVertex(pose, f[0], d, f[1]).setColor(foot);
                quads.addVertex(pose, f[0], u, f[1]).setColor(top);
                quads.addVertex(pose, f[2], u, f[3]).setColor(top);
                quads.addVertex(pose, f[2], d, f[3]).setColor(foot);
            }
            for (int i = 0; i < 2; i++) {
                float h = i == 0 ? u : d;
                int c = i == 0 ? top : foot;
                quads.addVertex(pose, l, h, n).setColor(c);
                quads.addVertex(pose, l, h, s).setColor(c);
                quads.addVertex(pose, r, h, s).setColor(c);
                quads.addVertex(pose, r, h, n).setColor(c);
            }
        });
    }

    /** The chunk's four walls as a grid around the player's height, fading out above and below. */
    private static void chunkGrid(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer lines, ChunkBorders module,
                                  double x, double z, double cameraY, double feet) {
        float reach = module.getReach(), width = module.getLineWidth();
        int plain = module.getBorderColor(), section = module.getSectionColor();
        double middle = feet - cameraY;
        for (int side = 0; side < 4; side++) {
            for (int i = 0; i < 16; i += 4) {
                double px = x + (side == 0 ? i : side == 1 ? 16 : side == 2 ? 16 - i : 0), pz = z + (side == 0 ? 0 : side == 1 ? i : side == 2 ? 16 : 16 - i);
                int c = i == 0 ? section : ColorUtil.scaleAlpha(plain, 0.6f), gone = ColorUtil.scaleAlpha(c, 0f);
                line(pose, lines, px, middle, pz, px, middle + reach, pz, c, gone, width);
                line(pose, lines, px, middle, pz, px, middle - reach, pz, c, gone, width);
            }
        }
        for (int h = Math.floorDiv((int) Math.floor(feet - reach), 4) * 4 + 4; h <= feet + reach; h += 4) {
            float near = 1f - (float) Math.abs(h - feet) / reach;
            boolean border = Math.floorMod(h, 16) == 0;
            int c = ColorUtil.scaleAlpha(border ? section : plain, near * (border ? 1f : 0.6f));
            double y = h - cameraY;
            line(pose, lines, x, y, z, x + 16, y, z, c, c, width);
            line(pose, lines, x + 16, y, z, x + 16, y, z + 16, c, c, width);
            line(pose, lines, x + 16, y, z + 16, x, y, z + 16, c, c, width);
            line(pose, lines, x, y, z + 16, x, y, z, c, c, width);
        }
    }

    /** The edges of {@code shape}, offset by (x, y, z) from the camera. */
    private static void outline(Ctx ctx, VoxelShape shape, double x, double y, double z, int color, float width) {
        //? if >=26 {
        /*PoseStack poseStack = ctx.poseStack();
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        ctx.level().submitNodeCollector().submitShapeOutline(poseStack, shape, RenderTypes.lines(), color, width, false);
        poseStack.popPose();
        *///?} else {
        VertexConsumer consumer = ctx.level().consumers().getBuffer(RenderTypes.lines());
        //? if >=1.21.11 {
        ShapeRenderer.renderShape(ctx.poseStack(), consumer, shape, x, y, z, color, width);
        //?} else {
        /*ShapeRenderer.renderShape(ctx.poseStack(), consumer, shape, x, y, z, color);
        *///?}
        //?}
    }

    private static void drawHitboxes(Ctx ctx, Hitbox module) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 camera = ctx.cameraPos();
        double maxDistanceSq = module.getRange() * module.getRange();

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player && !module.isShowOwnHitbox()) continue;
            if (module.isPlayersOnly() && !(entity instanceof Player)) continue;
            if (entity.distanceToSqr(mc.player) > maxDistanceSq) continue;

            AABB box = entity.getBoundingBox();
            // Holograms and markers have no size, and an empty shape has no bounds to ask for.
            if (box.getXsize() < 0.001 || box.getYsize() < 0.001 || box.getZsize() < 0.001) continue;
            shape(ctx, hitboxShape(box.getXsize(), box.getYsize(), box.getZsize()),
                    box.minX - camera.x, box.minY - camera.y, box.minZ - camera.z,
                    module.colorFor(entity), module.lowerColorFor(entity), module.getLineWidth(), module.edgePart(), module.getFill());
        }
    }

    /**
     * Hitbox outlines by size. Nearly every entity shares one of a few box sizes,
     * so reusing the shape avoids building a VoxelShape per entity per frame,
     * which added up on busy servers. Sizes are keyed at 1/1000 block.
     */
    private static final Map<Long, VoxelShape> HITBOX_SHAPES = new HashMap<>();

    private static VoxelShape hitboxShape(double x, double y, double z) {
        long key = (Math.round(x * 1000) << 42) ^ (Math.round(y * 1000) << 21) ^ Math.round(z * 1000);
        VoxelShape shape = HITBOX_SHAPES.get(key);
        if (shape == null) {
            // Sizes change continuously for a few entities (e.g. growing slimes); keep the cache bounded.
            if (HITBOX_SHAPES.size() > 256) HITBOX_SHAPES.clear();
            shape = Shapes.box(0, 0, 0, x, y, z);
            HITBOX_SHAPES.put(key, shape);
        }
        return shape;
    }

    private static void drawChunkBorders(Ctx ctx, ChunkBorders module) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        Vec3 camera = ctx.cameraPos();

        // The 16x16 column the player is standing in, from world bottom to top.
        int chunkX = mc.player.blockPosition().getX() >> 4;
        int chunkZ = mc.player.blockPosition().getZ() >> 4;
        double minX = chunkX << 4;
        double minZ = chunkZ << 4;
        if (module.isGrid()) {
            double feet = mc.player.getY();
            //? if >=26 {
            /*ctx.level().submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.lines(),
                    (pose, lines) -> chunkGrid(pose, lines, module, minX - camera.x, minZ - camera.z, camera.y, feet));
            *///?} else {
            chunkGrid(ctx.poseStack().last(), ctx.level().consumers().getBuffer(RenderTypes.lines()), module, minX - camera.x, minZ - camera.z, camera.y, feet);
            //?}
            return;
        }
        double minY = mc.level != null ? mc.level.getMinY() : -64;
        double maxY = minY + (mc.level != null ? mc.level.getHeight() : 384);

        VoxelShape column = Shapes.box(0, 0, 0, 16, maxY - minY, 16);
        outline(ctx, column, minX - camera.x, minY - camera.y, minZ - camera.z,
                module.getBorderColor(), module.getLineWidth());
    }

    private static void drawTntCountdowns(Ctx ctx, TNTCountdown module) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = ctx.cameraPos();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof PrimedTnt tnt) || entity.position().distanceToSqr(camera) > module.getRange() * module.getRange()) continue;
            // Tenths of a second; String.format per TNT per frame was needlessly heavy.
            int tenths = tnt.getFuse() / 2;
            label(ctx, entity.getX(), entity.getY() + entity.getBbHeight() + 0.5, entity.getZ(), (tenths / 10) + "." + (tenths % 10) + "s", module.getScale(), module.colorAt(tenths), module.getBackground());
        }
    }

    /** The numbers rise fast at first, drift a little to the side and spring in from a larger size. */
    private static void drawDamageNumbers(Ctx ctx, DamageNumbers module) {
        if (module.numbers().isEmpty()) return;
        long now = System.currentTimeMillis();
        Quaternionf facing = ctx.cameraRotation();
        // To the right as seen by the camera.
        org.joml.Vector3f right = new org.joml.Vector3f(1, 0, 0).rotate(facing);
        for (DamageNumbers.Number n : module.numbers()) {
            float age = Math.min(1f, (now - n.born()) / module.lifeMs()), up = 1f - (1f - age) * (1f - age), pop = 1f + 0.6f * (float) Math.pow(1f - Math.min(1f, age * 6f), 2);
            double side = n.side() * (0.25 + 0.45 * up);
            label(ctx, n.x() + right.x() * side, n.y() + 0.9 * up, n.z() + right.z() * side, n.text(), module.scale() * pop * (1f + 0.35f * n.strength()),
                    module.colorOf(n.heal(), n.strength(), age), module.background());
        }
    }

    private static final int RING_PARTS = 48;

    /** The colour at a place around a ring, 0 to 1. */
    private interface Around { int at(double part); }

    /** A closed band between two circles around (x, y, z), each with its own radius, height and colours. */
    private static void band(Ctx ctx, double x, double y, double z, double r1, double y1, Around c1, double r2, double y2, Around c2) {
        //? if >=26 {
        /*ctx.level().submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.debugQuads(),
                (pose, quads) -> band(pose, quads, x, y, z, r1, y1, c1, r2, y2, c2));
        *///?} else {
        band(ctx.poseStack().last(), ctx.level().consumers().getBuffer(RenderTypes.debugQuads()), x, y, z, r1, y1, c1, r2, y2, c2);
        //?}
    }

    private static void band(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer quads, double x, double y, double z,
                             double r1, double y1, Around c1, double r2, double y2, Around c2) {
        for (int i = 0; i < RING_PARTS; i++) {
            double p = i / (double) RING_PARTS, q = (i + 1) / (double) RING_PARTS;
            double ax = Math.cos(p * Math.PI * 2), az = Math.sin(p * Math.PI * 2), bx = Math.cos(q * Math.PI * 2), bz = Math.sin(q * Math.PI * 2);
            quads.addVertex(pose, (float) (x + ax * r1), (float) (y + y1), (float) (z + az * r1)).setColor(c1.at(p));
            quads.addVertex(pose, (float) (x + bx * r1), (float) (y + y1), (float) (z + bz * r1)).setColor(c1.at(q));
            quads.addVertex(pose, (float) (x + bx * r2), (float) (y + y2), (float) (z + bz * r2)).setColor(c2.at(q));
            quads.addVertex(pose, (float) (x + ax * r2), (float) (y + y2), (float) (z + az * r2)).setColor(c2.at(p));
        }
    }

    /** Glides up and down the target with a tail behind it, or lies at its feet. */
    private static void drawTargetRing(Ctx ctx, TargetRing module) {
        var target = module.target();
        if (target == null) return;
        Vec3 camera = ctx.cameraPos(), at = target.getPosition(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
        double x = at.x - camera.x, y = at.y - camera.y, z = at.z - camera.z, r = (target.getBbWidth() * 0.5 + 0.3) * module.getSize();
        float strength = module.strength();
        Around full = p -> ColorUtil.scaleAlpha(module.colorAt(p), 0.95f * strength), soft = p -> ColorUtil.scaleAlpha(module.colorAt(p), 0.5f * strength), none = p -> ColorUtil.scaleAlpha(module.colorAt(p), 0f);
        if (module.isMoving()) {
            double wave = Math.sin(module.phase()), h = (0.5 + 0.5 * wave) * target.getBbHeight();
            // The tail trails behind the way it is going and is short where it turns.
            double tail = -Math.cos(module.phase()) * module.getTail();
            band(ctx, x, y, z, r, h - 0.025, full, r, h + 0.025, full);
            if (Math.abs(tail) > 0.01) band(ctx, x, y, z, r, h, soft, r, h + tail, none);
        }
        if (module.isGround()) {
            band(ctx, x, y, z, r, 0.03, full, r + 0.07, 0.03, full);
            band(ctx, x, y, z, r, 0.03, soft, r * 0.45, 0.03, none);
        }
    }

    /** They spread fast at first and fade while they slow down. */
    private static void drawJumpRings(Ctx ctx, JumpRings module) {
        if (module.rings().isEmpty()) return;
        long now = System.currentTimeMillis();
        Vec3 camera = ctx.cameraPos();
        for (JumpRings.Ring ring : module.rings()) {
            float age = Math.min(1f, (now - ring.born()) / module.lifeMs()), left = 1f - age;
            double r = module.getSize() * (1 - left * left * left), inner = Math.max(0, r - module.getWidth() * (0.4 + 0.6 * left));
            double x = ring.x() - camera.x, y = ring.y() + 0.02 - camera.y, z = ring.z() - camera.z;
            float strength = Math.min(1f, left * 1.6f);
            band(ctx, x, y, z, inner, 0, p -> ColorUtil.scaleAlpha(module.colorAt(p, false), 0f), r, 0, p -> ColorUtil.scaleAlpha(module.colorAt(p, false), 0.75f * strength));
            band(ctx, x, y, z, r, 0, p -> ColorUtil.scaleAlpha(module.colorAt(p, true), strength), r + 0.03, 0, p -> ColorUtil.scaleAlpha(module.colorAt(p, true), strength));
        }
    }

    /**
     * Text facing the camera at a place in the world. The same technique vanilla
     * uses for entity nametags: rotate the text to face the camera using the
     * camera's own orientation quaternion, then draw through the "see through"
     * text layer so it isn't hidden behind blocks (nametags do the same).
     */
    private static void label(Ctx ctx, double x, double y, double z, String label, float scale, int color, int background) {
        Font font = Minecraft.getInstance().font;
        Vec3 camera = ctx.cameraPos();
        int textWidth = font.width(label);
        PoseStack matrices = ctx.poseStack();
        matrices.pushPose();
        matrices.translate(x - camera.x, y - camera.y, z - camera.z);
        matrices.mulPose(ctx.cameraRotation());
        // As vanilla since 1.21: a negative x would mirror the text, and mirrored faces are not drawn.
        matrices.scale(0.025f * scale, -0.025f * scale, 0.025f * scale);
        //? if >=26 {
        /*ctx.level().submitNodeCollector().submitText(matrices, -textWidth / 2f, 0,
                Component.literal(label).getVisualOrderText(), false, Font.DisplayMode.SEE_THROUGH,
                0xF000F0, color, background, 0);
        *///?} else {
        font.drawInBatch(label, -textWidth / 2f, 0, color, false,
                matrices.last().pose(), ctx.level().consumers(), Font.DisplayMode.SEE_THROUGH, background, 0xF000F0);
        //?}
        matrices.popPose();
    }
}
