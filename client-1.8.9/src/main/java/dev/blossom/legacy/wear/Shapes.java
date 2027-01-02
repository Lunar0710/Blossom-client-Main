package dev.blossom.legacy.wear;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.blossom.legacy.Blossom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The 3D cosmetics. Their models and pictures (25 MB) are not in this mod a second time: the launcher says
 * where the big client's jar lies (-Dblossom.cosmetics), and they are read out of it. The same way of
 * reading and moving them as CosmeticModels and CosmeticModelRenderer there.
 */
final class Shapes {
    private static final float DEG = (float) (Math.PI / 180.0);
    private static final String[] FACES = {"pz", "nz", "px", "nx", "py", "ny"};
    private static final int[][][] CORNERS = {
            {{0, 1, 1}, {1, 1, 1}, {1, 0, 1}, {0, 0, 1}},
            {{1, 1, 0}, {0, 1, 0}, {0, 0, 0}, {1, 0, 0}},
            {{1, 1, 1}, {1, 1, 0}, {1, 0, 0}, {1, 0, 1}},
            {{0, 1, 0}, {0, 1, 1}, {0, 0, 1}, {0, 0, 0}},
            {{0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}},
            {{0, 0, 1}, {1, 0, 1}, {1, 0, 0}, {0, 0, 0}}};
    private static final float[][] NORMALS = {{0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    private static final class Bone {
        String anim = "";
        float px, py, pz, rx, ry, rz, amp = Float.NaN, speed = Float.NaN;
        /** Drawn already and kept by the graphics card; 0 for none. */
        int solid, glow;
        final List<Bone> children = new ArrayList<Bone>();
    }

    static final class Model {
        String id;
        final List<Bone> roots = new ArrayList<Bone>();
        final List<String> variants = new ArrayList<String>();
    }

    private static final Map<String, Model> MODELS = new HashMap<String, Model>();
    private static final Map<String, Identifier> PICTURES = new HashMap<String, Identifier>();
    private static ZipFile jar;
    private static boolean looked;

    private Shapes() { }

    private static InputStream open(String path) throws java.io.IOException {
        if (!looked) {
            looked = true;
            String at = System.getProperty("blossom.cosmetics");
            if (at != null && new File(at).isFile()) jar = new ZipFile(at);
            else Blossom.LOG.warn("The cosmetics' models are missing ({}), plain boxes are shown instead", at);
        }
        ZipEntry entry = jar == null ? null : jar.getEntry("assets/crystal/" + path);
        return entry == null ? null : jar.getInputStream(entry);
    }

    /** Null when there is no such model; then its boxes are drawn. */
    static Model get(String id) {
        if (MODELS.containsKey(id)) return MODELS.get(id);
        Model model = null;
        if (id.matches("[a-z0-9_]{1,40}")) try (InputStream in = open("cosmetics/models/" + id + ".json")) {
            if (in != null) model = read(id, new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (Exception e) {
            Blossom.LOG.warn("The cosmetic {} could not be read: {}", id, e.toString());
        }
        MODELS.put(id, model);
        return model;
    }

    /** A picture out of the big client, or null. */
    static Identifier picture(String path) {
        if (PICTURES.containsKey(path)) return PICTURES.get(path);
        Identifier id = null;
        try (InputStream in = path.matches("[a-z0-9_/]{1,90}") ? open("textures/" + path + ".png") : null) {
            BufferedImage image = in == null ? null : ImageIO.read(in);
            if (image != null) id = MinecraftClient.getInstance().getTextureManager().registerDynamicTexture("blossom_wear", new NativeImageBackedTexture(image));
        } catch (Exception e) {
            Blossom.LOG.warn("The picture {} could not be read: {}", path, e.toString());
        }
        PICTURES.put(path, id);
        return id;
    }

    private static float[] vec(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        return new float[] {a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private static Model read(String id, JsonObject root) {
        Model model = new Model();
        model.id = id;
        for (JsonElement v : root.getAsJsonArray("variants")) model.variants.add(v.getAsString());
        JsonArray size = root.getAsJsonArray("texture");
        float tw = size.get(0).getAsFloat(), th = size.get(1).getAsFloat();
        Map<String, Bone> named = new HashMap<String, Bone>();
        for (JsonElement e : root.getAsJsonArray("bones")) {
            JsonObject b = e.getAsJsonObject();
            Bone bone = new Bone();
            float[] pivot = vec(b.get("pivot")), turn = b.has("rotation") ? vec(b.get("rotation")) : new float[3];
            bone.px = pivot[0]; bone.py = pivot[1]; bone.pz = pivot[2];
            bone.rx = turn[0] * DEG; bone.ry = turn[1] * DEG; bone.rz = turn[2] * DEG;
            if (b.has("anim")) bone.anim = b.get("anim").getAsString().toLowerCase(java.util.Locale.ROOT);
            if (b.has("amp")) bone.amp = b.get("amp").getAsFloat();
            if (b.has("speed")) bone.speed = b.get("speed").getAsFloat();
            bone.solid = list(b.getAsJsonArray("cubes"), pivot, tw, th, false);
            bone.glow = list(b.getAsJsonArray("cubes"), pivot, tw, th, true);
            Bone parent = b.has("parent") ? named.get(b.get("parent").getAsString()) : null;
            if (parent == null) model.roots.add(bone);
            else {
                // Kept relative to the parent's joint, where drawing it starts.
                parent.children.add(bone);
            }
            named.put(b.get("name").getAsString(), bone);
        }
        return model;
    }

    private static int list(JsonArray cubes, float[] pivot, float tw, float th, boolean glowing) {
        int list = 0;
        for (JsonElement e : cubes) {
            JsonObject c = e.getAsJsonObject();
            if ((c.has("glow") && c.get("glow").getAsBoolean()) != glowing) continue;
            if (list == 0) {
                list = GL11.glGenLists(1);
                GL11.glNewList(list, GL11.GL_COMPILE);
                GL11.glBegin(GL11.GL_QUADS);
            }
            float[] from = vec(c.get("from")), to = vec(c.get("to"));
            JsonObject uv = c.getAsJsonObject("uv");
            for (int f = 0; f < FACES.length; f++) {
                JsonArray r = uv.getAsJsonArray(FACES[f]);
                if (r == null) continue; // a flat plate has only a front and a back
                GL11.glNormal3f(NORMALS[f][0], NORMALS[f][1], NORMALS[f][2]);
                for (int k = 3; k >= 0; k--) {
                    int[] at = CORNERS[f][k];
                    GL11.glTexCoord2f(r.get(k == 1 || k == 2 ? 2 : 0).getAsFloat() / tw, r.get(k < 2 ? 1 : 3).getAsFloat() / th);
                    GL11.glVertex3f((at[0] == 1 ? to[0] : from[0]) - pivot[0], (at[1] == 1 ? to[1] : from[1]) - pivot[1], (at[2] == 1 ? to[2] : from[2]) - pivot[2]);
                }
            }
        }
        if (list != 0) {
            GL11.glEnd();
            GL11.glEndList();
        }
        return list;
    }

    /** {@code move}: how fast the wearer walks, 0 to 1. {@code flap}: the wings' turn, their tips follow it. {@code mirror}: -1 for the left wing. */
    static void draw(Model model, String variant, float age, float move, float flap, int mirror) {
        String skin = model.variants.contains(variant) || model.variants.isEmpty() ? variant : model.variants.get(0);
        Identifier picture = picture("cosmetics/models/" + model.id + "/" + skin);
        if (picture == null) return;
        MinecraftClient.getInstance().getTextureManager().bindTexture(picture);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.pushMatrix();
        // The models are y up with the face to +z; the game's figure is upside down.
        GlStateManager.rotate(180f, 1f, 0f, 0f);
        if (mirror < 0) GlStateManager.scale(-1f, 1f, 1f);
        for (Bone b : model.roots) bone(b, 0f, 0f, 0f, age, move, flap);
        GlStateManager.popMatrix();
    }

    private static float or(float v, float otherwise) { return Float.isNaN(v) ? otherwise : v; }

    private static void bone(Bone b, float ox, float oy, float oz, float age, float move, float flap) {
        float rx = b.rx, ry = b.ry, rz = b.rz, dy = 0f, stretch = 1f, reach = 1f, speed = or(b.speed, 1f);
        String a = b.anim;
        if (a.equals("sway")) rx += or(b.amp, 8f) * DEG * (0.35f + move) * Mth.sin(age * 0.11f * speed);
        else if (a.equals("swayz")) rz += or(b.amp, 8f) * DEG * (0.35f + move) * Mth.sin(age * 0.1f * speed + 1f);
        else if (a.equals("spin")) ry += age * or(b.speed, 2f) % 360f * DEG;
        else if (a.equals("bob")) dy = or(b.amp, 0.4f) * Mth.sin(age * 0.08f * speed);
        else if (a.equals("bounce")) dy = -or(b.amp, 0.3f) * Math.abs(Mth.sin(age * 0.33f)) * move;
        else if (a.equals("fold")) ry += flap * 0.45f;
        else if (a.equals("flicker")) stretch = 0.8f + 0.2f * Mth.sin(age * 0.9f * speed) + 0.1f * Mth.sin(age * 2.3f * speed + 1f);
        else if (a.equals("walk")) rx += or(b.amp, 8f) * DEG * move * Mth.sin(age * 0.45f * speed);
        else if (a.equals("look")) ry += or(b.amp, 8f) * DEG * Mth.clamp(Mth.sin(age * 0.045f * speed) * 3f, -1f, 1f) * (1f - move * 0.7f);
        else if (a.equals("blink")) { if (age % (70f * speed) >= 3f) return; } // lids are only there while they are shut
        else if (a.equals("breath")) {
            float p = (age / 20f % 7f - 5f) / 2f;
            if (p <= 0.2f || p >= 0.85f || move >= 0.5f) return;
            reach = 0.75f + 0.35f * Math.abs(Mth.sin(age * 0.9f));
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(b.px - ox, b.py - oy + dy, b.pz - oz);
        if (rz != 0f) GlStateManager.rotate(rz / DEG, 0f, 0f, 1f);
        if (ry != 0f) GlStateManager.rotate(ry / DEG, 0f, 1f, 0f);
        if (rx != 0f) GlStateManager.rotate(rx / DEG, 1f, 0f, 0f);
        if (stretch != 1f || reach != 1f) GlStateManager.scale(1f, stretch, reach);
        if (b.solid != 0) GL11.glCallList(b.solid);
        if (b.glow != 0) {
            Wear.bright(true);
            GL11.glCallList(b.glow);
            Wear.bright(false);
        }
        for (Bone child : b.children) bone(child, b.px, b.py, b.pz, age, move, flap);
        GlStateManager.popMatrix();
    }

    /** Boxes in skin pixels; from the preview's space (y up) into the figure's. */
    static void boxes(List<Box> boxes, int mirror) {
        for (Box b : boxes) {
            if (b.glow()) Wear.bright(true);
            int c = b.color();
            GlStateManager.color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
            GlStateManager.pushMatrix();
            GlStateManager.translate(b.x() * mirror, -b.y(), -b.z());
            if (b.rz() != 0f) GlStateManager.rotate(-b.rz() * mirror / DEG, 0f, 0f, 1f);
            cube(b.w() / 2f, b.h() / 2f, b.d() / 2f);
            GlStateManager.popMatrix();
            if (b.glow()) Wear.bright(false);
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void cube(float x, float y, float z) {
        GL11.glBegin(GL11.GL_QUADS);
        if (x > 0 && y > 0) { face(0, 0, -1, -x, -y, -z, x, -y, -z, x, y, -z, -x, y, -z); if (z > 0) face(0, 0, 1, x, -y, z, -x, -y, z, -x, y, z, x, y, z); }
        if (z > 0 && y > 0) { face(-1, 0, 0, -x, -y, z, -x, -y, -z, -x, y, -z, -x, y, z); if (x > 0) face(1, 0, 0, x, -y, -z, x, -y, z, x, y, z, x, y, -z); }
        if (x > 0 && z > 0) { face(0, -1, 0, -x, -y, z, x, -y, z, x, -y, -z, -x, -y, -z); if (y > 0) face(0, 1, 0, -x, y, -z, x, y, -z, x, y, z, -x, y, z); }
        GL11.glEnd();
    }

    private static void face(float nx, float ny, float nz, float... p) {
        GL11.glNormal3f(nx, ny, nz);
        for (int i = 0; i < 4; i++) {
            GL11.glTexCoord2f(i == 1 || i == 2 ? 1f : 0f, i < 2 ? 0f : 1f);
            GL11.glVertex3f(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
        }
    }
}
