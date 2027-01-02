package dev.crystal.client.packs;

import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.compat.TextureCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The small pictures of the Packs menu, read in the background and dropped when it closes. Render thread only. */
public final class Thumbs {

    /** A picture ready to draw; without {@code id} there is none (yet). */
    public record Thumb(Identifier id, int w, int h) {}

    private static final Thumb NONE = new Thumb(null, 0, 0);
    private static final int LARGEST = 64;
    private static final ExecutorService READER = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "Blossom Packs pictures");
        t.setDaemon(true);
        return t;
    });

    private static final Map<String, Thumb> THUMBS = new HashMap<>();
    private static int count;
    private static volatile int generation;

    private Thumbs() {}

    /** What the slot looks like in the pack. */
    public static Thumb of(Slot slot, PackFiles pack) {
        return get(slot.id() + "|" + pack.path, () -> {
            String entry = MixWriter.previewEntry(pack, slot);
            return entry == null ? null : crop(entry, NativeImage.read(pack.read(entry)));
        });
    }

    /** What the slot looks like in the game without our own mix. */
    public static Thumb current(Slot slot) {
        if (slot.preview().isEmpty()) return NONE;
        String path = MixWriter.here("assets/minecraft/" + slot.preview()).substring("assets/minecraft/".length());
        return get(slot.id(), () -> {
            var stack = new java.util.ArrayList<>(Minecraft.getInstance().getResourceManager().getResourceStack(Identifier.withDefaultNamespace(path)));
            stack.removeIf(r -> r.sourcePackId().equals("file/" + MixWriter.FOLDER));
            if (stack.isEmpty()) return null;
            try (InputStream in = stack.get(stack.size() - 1).open()) { // the topmost pack wins
                return crop(path, NativeImage.read(in));
            }
        });
    }

    public static Thumb icon(Modrinth.Hit hit) {
        return get("icon|" + hit.id(), () -> crop("", NativeImage.read(Modrinth.icon(hit.iconUrl()))));
    }

    private static Thumb get(String key, Callable<NativeImage> read) {
        Thumb known = THUMBS.putIfAbsent(key, NONE);
        if (known != null) return known;
        int asked = generation;
        READER.execute(() -> {
            if (asked != generation) return;
            NativeImage image;
            try {
                image = read.call();
            } catch (Exception e) {
                return; // Not a picture the game can read.
            }
            if (image == null) return;
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                if (asked != generation) {
                    image.close();
                    return;
                }
                Identifier id = Identifier.fromNamespaceAndPath("crystal", "packs/" + count++);
                Thumb thumb = new Thumb(id, image.getWidth(), image.getHeight());
                mc.getTextureManager().register(id, TextureCompat.create(id::toString, image));
                THUMBS.put(key, thumb);
            });
        });
        return NONE;
    }

    /** Drops every picture; the menu closed or the packs changed. */
    public static void clear() {
        generation++;
        for (Thumb t : THUMBS.values()) if (t.id() != null) Minecraft.getInstance().getTextureManager().release(t.id());
        THUMBS.clear();
    }

    // ------------------------------------------------------------ pictures

    /** The telling part of a texture, small. Closes {@code source}. */
    private static NativeImage crop(String path, NativeImage source) {
        try (source) {
            int w = source.getWidth(), h = source.getHeight();
            if (path.contains("entity/end_crystal/")) return crystal(source, w / 64f);
            if (path.contains("entity/shield")) return scaled(source, w / 64f, w / 64f, 12 * w / 64f, 22 * w / 64f);
            if (path.contains("gui/container/")) return scaled(source, 0, 0, w * 176 / 256f, h * 166 / 256f);
            // An animation: its first frame.
            return scaled(source, 0, 0, w, h > w && h % w == 0 ? w : h);
        }
    }

    /** The crystal's model unrolled is no sight: its core in front of the glass around it. */
    private static NativeImage crystal(NativeImage source, float unit) {
        int size = 48;
        NativeImage out = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int color = pixel(source, (8 + x * 8f / size) * unit, (8 + y * 8f / size) * unit);
            if (x >= 12 && x < 36 && y >= 12 && y < 36) {
                int core = pixel(source, (40 + (x - 12) / 3f) * unit, (8 + (y - 12) / 3f) * unit);
                if (core >>> 24 > 25) color = core;
            }
            out.setPixel(x, y, color);
        }
        return out;
    }

    private static int pixel(NativeImage image, float x, float y) {
        return image.getPixel(Math.min(image.getWidth() - 1, (int) x), Math.min(image.getHeight() - 1, (int) y));
    }

    /** Part of a picture, averaged down to at most {@link #LARGEST} pixels a side. */
    private static NativeImage scaled(NativeImage source, float x0, float y0, float w, float h) {
        float step = Math.max(1f, Math.max(w, h) / LARGEST);
        int tw = Math.max(1, Math.round(w / step)), th = Math.max(1, Math.round(h / step)), n = Math.min(8, (int) Math.ceil(step));
        NativeImage out = new NativeImage(tw, th, false);
        for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
            int a = 0, r = 0, g = 0, b = 0;
            for (int i = 0; i < n * n; i++) {
                int c = pixel(source, x0 + (x + (i % n + 0.5f) / n) * w / tw, y0 + (y + (i / n + 0.5f) / n) * h / th), alpha = c >>> 24;
                a += alpha;
                r += (c >> 16 & 0xFF) * alpha;
                g += (c >> 8 & 0xFF) * alpha;
                b += (c & 0xFF) * alpha;
            }
            out.setPixel(x, y, a == 0 ? 0 : a / (n * n) << 24 | r / a << 16 | g / a << 8 | b / a);
        }
        return out;
    }
}
