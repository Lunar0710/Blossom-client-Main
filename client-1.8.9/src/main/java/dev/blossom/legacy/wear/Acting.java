package dev.blossom.legacy.wear;

import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.blossom.legacy.Blossom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.model.BiPedModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;

/** The emote you are doing. It ends by itself, or when you walk off; those made for walking go on until you fight, swim or ride. */
public final class Acting {
    private static final double LIMIT = 0.15;

    private static Emote current, preview;
    private static long since, previewSince;
    private static double x, y, z;
    /** The view from before; -1 when it was not changed. */
    private static int viewBefore = -1;
    /** While the figure in the emote menu is drawn. */
    private static boolean inMenu;

    private static final PlayerModel FIGURE = new PlayerModel();
    /** How the parts were before an emote moved them. Several models, since armour has its own. */
    private static final Map<BiPedModel, float[]> BEFORE = new HashMap<BiPedModel, float[]>();

    private Acting() { }

    public static boolean isPlaying() { return current != null; }

    static void play(Emote emote) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        stop();
        current = emote;
        since = System.currentTimeMillis();
        x = mc.player.x; y = mc.player.y; z = mc.player.z;
        if (Blossom.EMOTES.camera.on && mc.options.perspective == 0) {
            viewBefore = 0;
            mc.options.perspective = emote.moves() ? 1 : 2;
        }
    }

    public static boolean play(String name) {
        Emote emote = Emote.byName(name);
        if (emote != null) play(emote);
        return emote != null;
    }

    public static void stop() {
        current = null;
        if (viewBefore < 0) return;
        MinecraftClient.getInstance().options.perspective = viewBefore;
        viewBefore = -1;
    }

    static void preview(Emote emote) {
        if (emote != preview) previewSince = System.currentTimeMillis();
        preview = emote;
    }

    static float seconds() {
        if (!inMenu) return (System.currentTimeMillis() - since) / 1000f;
        float t = (System.currentTimeMillis() - previewSince) / 1000f;
        return preview == null || preview.isLooping() ? t : t % (preview.duration() + 0.6f);
    }

    static Emote showing(Entity player) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (player == null || player != mc.player) return null;
        if (inMenu) return preview;
        // In first person the same figure is what your hands are drawn from.
        return mc.options.perspective == 0 || !Blossom.EMOTES.enabled ? null : current;
    }

    /** The emote has something of its own in the hands: then the real item is put away. */
    public static boolean handsFull(Entity player) {
        Emote emote = showing(player);
        if (emote == null) return false;
        Emote.Props held = emote.held(seconds());
        return !(held.right.isEmpty() && held.left.isEmpty() && held.ground.isEmpty());
    }

    public static void tick(MinecraftClient mc) {
        if (current == null) return;
        PlayerEntity me = mc.player;
        double dx = me.x - x, dz = me.z - z;
        boolean over = dx * dx + dz * dz > LIMIT * LIMIT || Math.abs(me.y - y) > 0.3;
        if (current.moves()) over = me.handSwinging || me.hurtTime > 0 || me.isTouchingWater() || me.vehicle != null || me.isSleeping();
        if (over || !Blossom.EMOTES.enabled || current.isOver(seconds())) { stop(); return; }
        if (Blossom.EMOTES.particles.on && mc.options.perspective != 0) EmoteParticles.tick(current, new Player(me), seconds());
    }

    // ------------------------------------------------------------ the figure

    /** Before the game poses a figure: what an emote moved goes back, since the game itself does not set all of it. */
    public static void restore(BiPedModel model) {
        if (BEFORE.isEmpty()) return;
        float[] was = BEFORE.remove(model);
        if (was == null) return;
        FIGURE.read(model);
        int i = 0;
        for (ModelPart p : FIGURE.all) { p.x = was[i++]; p.y = was[i++]; p.z = was[i++]; p.xRot = was[i++]; p.yRot = was[i++]; p.zRot = was[i++]; }
        FIGURE.write();
    }

    /** After it: the emote on top. */
    public static void pose(BiPedModel model, Entity player) {
        Emote emote = showing(player);
        if (emote == null) return;
        FIGURE.read(model);
        float[] was = new float[36];
        int i = 0;
        for (ModelPart p : FIGURE.all) { was[i++] = p.x; was[i++] = p.y; was[i++] = p.z; was[i++] = p.xRot; was[i++] = p.yRot; was[i++] = p.zRot; }
        BEFORE.put(model, was);
        emote.apply(FIGURE, seconds());
        FIGURE.write();
        // The hat layer was already laid over the head as it stood before.
        model.hat.pivotX = model.head.pivotX; model.hat.pivotY = model.head.pivotY; model.hat.pivotZ = model.head.pivotZ;
        model.hat.posX = model.head.posX; model.hat.posY = model.head.posY; model.hat.posZ = model.head.posZ;
    }

    /** To where the emote has the back, for the cape. */
    public static void bend(Entity player) {
        if (showing(player) == null) return;
        ModelPart b = FIGURE.body;
        GlStateManager.translate(b.x / 16f, b.y / 16f, b.z / 16f);
        GlStateManager.rotate((float) Math.toDegrees(b.zRot), 0f, 0f, 1f);
        GlStateManager.rotate((float) Math.toDegrees(b.yRot), 0f, 1f, 0f);
        GlStateManager.rotate((float) Math.toDegrees(b.xRot), 1f, 0f, 0f);
    }

    /** You, doing the previewed emote, with the feet at that place of the menu. */
    static void drawPreview(float px, float py, float size, float turn) {
        MinecraftClient mc = MinecraftClient.getInstance();
        PlayerEntity me = mc.player;
        if (me == null) return;
        float body = me.bodyYaw, bodyBefore = me.prevBodyYaw, yaw = me.yaw, pitch = me.pitch, head = me.headYaw, headBefore = me.prevHeadYaw, yawBefore = me.prevYaw, pitchBefore = me.prevPitch;
        GlStateManager.enableDepthTest();
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate(px, py, 100f);
        GlStateManager.scale(-size, size, size);
        GlStateManager.rotate(180f, 0f, 0f, 1f);
        GlStateManager.rotate(135f, 0f, 1f, 0f);
        DiffuseLighting.enableNormally();
        GlStateManager.rotate(-135f, 0f, 1f, 0f);
        me.bodyYaw = me.prevBodyYaw = me.yaw = me.prevYaw = me.headYaw = me.prevHeadYaw = turn;
        me.pitch = me.prevPitch = 0f;
        EntityRenderDispatcher dispatcher = mc.getEntityRenderManager();
        dispatcher.setYaw(180f);
        dispatcher.setRenderShadows(false);
        inMenu = true;
        try {
            dispatcher.render(me, 0.0, 0.0, 0.0, 0f, 1f);
        } finally {
            inMenu = false;
            dispatcher.setRenderShadows(true);
            me.bodyYaw = body; me.prevBodyYaw = bodyBefore;
            me.yaw = yaw; me.prevYaw = yawBefore;
            me.pitch = pitch; me.prevPitch = pitchBefore;
            me.headYaw = head; me.prevHeadYaw = headBefore;
            GlStateManager.popMatrix();
            DiffuseLighting.disable();
            GlStateManager.disableRescaleNormal();
            GlStateManager.activeTexture(GLX.lightmapTextureUnit);
            GlStateManager.disableTexture();
            GlStateManager.activeTexture(GLX.textureUnit);
            GlStateManager.disableDepthTest();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }
}
