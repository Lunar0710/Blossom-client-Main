package dev.blossom.legacy;

import net.minecraft.block.material.Material;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/**
 * The big client's painted skies, as it drew them up to beta 31 (shaders/skies.glsl): straight onto the screen.
 * Since then it paints them into a stored picture, which needs its newer pipeline. Drawn after the ground,
 * so nothing is painted that a hill covers. Where the graphics card can't do it, the game's own sky stays.
 */
public final class Skies {
    private static final long START = System.nanoTime();
    private static Shader shader;
    private static boolean broken;

    private Skies() { }

    /** Whether Blossom's sky stands in for the game's in this world right now. */
    public static boolean on() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return Blossom.SKIES.enabled && !broken && mc.world != null && mc.world.dimension.getType() == 0;
    }

    /** The colour far things fade into: between the sky's two; null keeps the game's. */
    public static float[] fog() {
        Entity eye = MinecraftClient.getInstance().getCameraEntity();
        if (!on() || eye == null || eye.isSubmergedIn(Material.WATER) || eye.isSubmergedIn(Material.LAVA)) return null;
        int c = Draw.blend(Blossom.SKIES.first(), Blossom.SKIES.second(), 0.55f);
        float dark = Blossom.SKIES.dark();
        return new float[] {(c >> 16 & 255) / 255f * dark, (c >> 8 & 255) / 255f * dark, (c & 255) / 255f * dark};
    }

    private static Shader load() throws Exception {
        // The upside-down world needs a map of the ground that only the big client draws.
        String skies = Shader.file("shaders/skies.glsl").replace("\r", "").replace("if (style == 6) return skyMirror(d, t);", "");
        return new Shader("#version 330 compatibility\nout vec3 way;\nvoid main() {\n"
                + "    mat4 back = inverse(gl_ModelViewProjectionMatrix);\n"
                + "    vec4 near = back * vec4(gl_Vertex.xy, -1.0, 1.0), far = back * vec4(gl_Vertex.xy, 1.0, 1.0);\n"
                + "    way = far.xyz / far.w - near.xyz / near.w;\n    gl_Position = vec4(gl_Vertex.xy, 1.0, 1.0);\n}\n",
                "#version 330 compatibility\nuniform vec4 First, Second, Camera, Extra, Mirror;\nuniform float Fine;\nuniform sampler2D MapSampler;\nin vec3 way;\nout vec4 fragColor;\n" + skies
                + "\nvoid main() {\n    if (Fine < 0.5) { octaves = 3; curtain = 9; }\n    vec3 d = normalize(way);\n"
                + "    fragColor = vec4(blossomSky(int(First.w + 0.5), normalize(vec3(d.x, abs(d.y), d.z)), Second.w, First.rgb, Second.rgb), 1.0);\n}\n");
    }

    public static void draw() {
        if (!on()) return;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            if (shader == null) shader = load();
            Mods.Skies s = Blossom.SKIES;
            int a = s.first(), b = s.second();
            shader.use();
            GL20.glUniform4f(shader.at("First"), (a >> 16 & 255) / 255f, (a >> 8 & 255) / 255f, (a & 255) / 255f, s.number());
            GL20.glUniform4f(shader.at("Second"), (b >> 16 & 255) / 255f, (b >> 8 & 255) / 255f, (b & 255) / 255f, (float) ((System.nanoTime() - START) / 1e9 % 36000.0) * s.speed.value / 100f);
            GL20.glUniform4f(shader.at("Extra"), s.flashes.value / 100f, 0f, 0f, 1f);
            GL20.glUniform1f(shader.at("Fine"), s.fine.on ? 1f : 0f);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            Shader.cover();
        } catch (Exception e) {
            broken = true;
            Blossom.LOG.warn("The skies can't be drawn on this graphics card, the game's own stays: {}", e.getMessage());
        } finally {
            GL20.glUseProgram(0);
            GL11.glPopAttrib();
        }
    }
}
