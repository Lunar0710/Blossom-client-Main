package dev.crystal.client.module.render;

import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * Motion blur in three kinds: a tail behind everything that moves, a smear along the turn of the
 * camera, or one away from the middle at speed. A post effect (assets/crystal/post_effect/motion_blur.json)
 * switched on by {@link dev.crystal.client.util.PostEffects}; the world is blurred, the HUD is not.
 * All three look the same at 60 and at 1000 frames a second.
 */
public class MotionBlur extends Module {

    private static final String TRAIL = "Schweif", CAMERA = "Kamera", SPEED = "Tempo";
    private static final List<String> KINDS = List.of(TRAIL, CAMERA, SPEED);

    private String kind = TRAIL;
    private float strength = 50f;

    private long last;
    private float yaw, pitch, moveX, moveY, speed;

    public MotionBlur() {
        super("MotionBlur", "Bewegungsunschärfe in drei Arten: Schweif, Kamera oder Tempo", ModuleCategory.RENDER);
    }

    /** The shader's uniform block for this frame: strength, kind and the way the picture moved. Called once a frame. */
    public float[] values() {
        Minecraft mc = Minecraft.getInstance();
        float amount = Math.max(0f, Math.min(90f, strength)) / 100f;
        long now = System.nanoTime();
        float dt = (now - last) / 1e9f;
        last = now;
        // The first frame, or one after a pause.
        boolean fresh = dt > 0.25f;
        dt = Math.max(0.0002f, Math.min(0.25f, dt));
        if (kind.equals(TRAIL)) {
            // As much as stays of a frame after 1/60 s, whatever the frame rate; in steps, so the buffer is rarely written.
            return new float[]{Math.round(Math.pow(amount, dt * 60) * 200) / 200f, 0f, 0f, 0f};
        }

        // Changes settle over some 20 ms: the mouse reports less often than many PCs draw.
        float follow = fresh ? 1f : 1f - (float) Math.exp(-dt / 0.02f);
        if (kind.equals(CAMERA)) {
            var ahead = dev.crystal.client.render.WorldEffect.camera().rotation().transform(new org.joml.Vector3f(0f, 0f, -1f));
            float nowYaw = (float) Math.toDegrees(Math.atan2(-ahead.x, ahead.z)), nowPitch = (float) Math.toDegrees(Math.asin(Math.max(-1f, Math.min(1f, -ahead.y))));
            float turned = net.minecraft.util.Mth.wrapDegrees(nowYaw - yaw), raised = nowPitch - pitch;
            yaw = nowYaw;
            pitch = nowPitch;
            // A teleport also turns the head.
            if (fresh || Math.abs(turned) > 90f) turned = raised = 0f;
            // How far the picture goes while a shutter of up to 1/25 s is open, as a part of its size.
            float open = amount * 0.04f / dt, across = 2f * (float) Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
            float x = (float) -Math.toRadians(turned) * (float) Math.cos(Math.toRadians(nowPitch)) * open / across * mc.getWindow().getHeight() / Math.max(1, mc.getWindow().getWidth());
            float y = (float) Math.toRadians(raised) * open / across;
            moveX += (x - moveX) * follow;
            moveY += (y - moveY) * follow;
            float length = (float) Math.sqrt(moveX * moveX + moveY * moveY), most = Math.min(1f, 0.12f / Math.max(0.0001f, length));
            return length < 0.0006f ? new float[]{amount, 1f, 0f, 0f} : new float[]{amount, 1f, moveX * most, moveY * most};
        }

        // Blocks per second: nothing while walking, a little from sprinting on, all of it with an elytra.
        float going = 0f;
        if (mc.player != null) {
            var body = mc.player.getRootVehicle();
            going = (float) new net.minecraft.world.phys.Vec3(body.getX() - body.xo, body.getY() - body.yo, body.getZ() - body.zo).length() * 20f;
            if (going > 200f) going = 0f;
        }
        float wanted = Math.max(0f, Math.min(1f, (going - 4.6f) / 26f));
        speed += ((float) Math.sqrt(wanted) - speed) * (fresh ? 1f : 1f - (float) Math.exp(-dt / 0.15f));
        return new float[]{Math.round(speed * amount * 0.36f * 500) / 500f, 2f, 0f, 0f};
    }

    /** For the smoke test: whether the turn of the camera was noticed. */
    public boolean turning() { return kind.equals(CAMERA) && Math.abs(moveX) > 0.001f; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Art", () -> kind, v -> kind = v, KINDS),
                new SliderSetting("Strength", () -> strength, v -> strength = v, 10f, 90f, 5f, 0));
    }
}
