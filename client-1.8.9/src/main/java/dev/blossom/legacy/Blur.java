package dev.blossom.legacy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

/** Motion blur in the big client's three kinds (MotionBlur and motion_blur.fsh there); the hand and the HUD stay sharp. */
public final class Blur {
    private static final String VERTEX = "#version 120\nvarying vec2 at;\nvoid main() { at = gl_Vertex.xy * 0.5 + 0.5; gl_Position = vec4(gl_Vertex.xy, 0.0, 1.0); }\n";
    private static final String FRAGMENT = "#version 120\nuniform sampler2D Now, Before;\nuniform float Strength, Kind;\nuniform vec2 Move;\nvarying vec2 at;\nvoid main() {\n"
            + "    vec3 now = texture2D(Now, at).rgb;\n"
            + "    if (Kind < 0.5) {\n"
            + "        vec3 rest = texture2D(Before, at).rgb - now;\n"
            // At least one of the 255 steps closer: with many frames a second the rest would round to a shadow that never goes.
            + "        gl_FragColor = vec4(now + sign(rest) * max(min(abs(rest) * Strength, abs(rest) - 1.0 / 255.0), 0.0), 1.0);\n"
            + "        return;\n    }\n"
            + "    vec2 way = Move;\n"
            + "    if (Kind > 1.5) { vec2 off = at - 0.5; way = off * Strength * smoothstep(0.12, 0.7, length(off)); }\n"
            + "    float start = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));\n"
            + "    vec3 sum = vec3(0.0);\n"
            + "    for (int i = 0; i < 16; i++) sum += texture2D(Now, clamp(at + way * ((float(i) + start) / 16.0 - 0.5), 0.001, 0.999)).rgb;\n"
            + "    gl_FragColor = vec4(sum / 16.0, 1.0);\n}\n";

    private static Shader shader;
    private static boolean broken;
    private static int now, before, width, height;
    private static long last;
    private static float yaw, pitch, moveX, moveY, speed;

    private Blur() { }

    static boolean works() { return shader != null && !broken; }

    private static int texture(int w, int h) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, w, h, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        return id;
    }

    /** After the world, before the hand. */
    public static void draw(float delta) {
        if (!Blossom.BLUR.enabled || broken) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long time = System.nanoTime();
        float dt = (time - last) / 1e9f;
        last = time;
        // The first frame, or one after a pause.
        boolean fresh = dt > 0.25f || mc.width != width || mc.height != height;
        dt = Math.max(0.0002f, Math.min(0.25f, dt));
        int kind = Blossom.BLUR.kind.at;
        float amount = Blossom.BLUR.strength.value / 100f;
        if (kind == 1) { turn(mc, delta, dt, amount, fresh); if (moveX == 0f && moveY == 0f) return; }
        if (kind == 2) { amount = pace(mc, dt, fresh) * amount * 0.36f; if (amount < 0.002f) return; }

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            if (shader == null) shader = new Shader(VERTEX, FRAGMENT);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            if (mc.width != width || mc.height != height) {
                if (now != 0) { GL11.glDeleteTextures(now); GL11.glDeleteTextures(before); }
                width = mc.width;
                height = mc.height;
                now = texture(width, height);
                before = texture(width, height);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, now);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
            if (kind != 0 || !fresh) {
                GL13.glActiveTexture(GL13.GL_TEXTURE1);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, before);
                shader.use();
                GL20.glUniform1i(shader.at("Now"), 0);
                GL20.glUniform1i(shader.at("Before"), 1);
                GL20.glUniform1f(shader.at("Strength"), amount);
                GL20.glUniform1f(shader.at("Kind"), kind);
                GL20.glUniform2f(shader.at("Move"), moveX, moveY);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glDepthMask(false);
                Shader.cover();
            }
            if (kind == 0) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, before);
                GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
            }
        } catch (RuntimeException e) {
            broken = true;
            Blossom.LOG.warn("Motion blur can't be drawn on this graphics card: {}", e.getMessage());
        } finally {
            GL20.glUseProgram(0);
            GL11.glPopAttrib();
        }
    }

    /** How far the picture went while a shutter of up to 1/25 s is open, as a part of its size. */
    private static void turn(MinecraftClient mc, float delta, float dt, float amount, boolean fresh) {
        Entity eye = mc.getCameraEntity();
        if (eye == null) return;
        float nowYaw = eye.prevYaw + (eye.yaw - eye.prevYaw) * delta, nowPitch = eye.prevPitch + (eye.pitch - eye.prevPitch) * delta;
        float turned = (nowYaw - yaw) % 360f, raised = nowPitch - pitch;
        if (turned > 180f) turned -= 360f;
        if (turned < -180f) turned += 360f;
        yaw = nowYaw;
        pitch = nowPitch;
        if (fresh || Math.abs(turned) > 90f) turned = raised = 0f; // a teleport also turns the head
        float open = amount * 0.04f / dt, across = 2f * (float) Math.tan(Math.toRadians(mc.options.fov) / 2), follow = fresh ? 1f : 1f - (float) Math.exp(-dt / 0.02f);
        float x = (float) (-Math.toRadians(turned) * Math.cos(Math.toRadians(nowPitch))) * open / across * mc.height / Math.max(1, mc.width);
        float y = (float) Math.toRadians(raised) * open / across;
        moveX += (x - moveX) * follow;
        moveY += (y - moveY) * follow;
        float length = (float) Math.sqrt(moveX * moveX + moveY * moveY), most = Math.min(1f, 0.12f / Math.max(0.0001f, length));
        if (length < 0.0006f) moveX = moveY = 0f;
        else { moveX *= most; moveY *= most; }
    }

    /** 0 while walking, a little from sprinting on, 1 at some 30 blocks a second. */
    private static float pace(MinecraftClient mc, float dt, boolean fresh) {
        float going = 0f;
        if (mc.player != null) {
            Entity body = mc.player.vehicle == null ? mc.player : mc.player.vehicle;
            double x = body.x - body.prevX, y = body.y - body.prevY, z = body.z - body.prevZ;
            going = (float) Math.sqrt(x * x + y * y + z * z) * 20f;
            if (going > 200f) going = 0f;
        }
        float wanted = (float) Math.sqrt(Draw.clamp((going - 4.6f) / 26f));
        speed += (wanted - speed) * (fresh ? 1f : 1f - (float) Math.exp(-dt / 0.15f));
        return speed;
    }
}
