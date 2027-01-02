package dev.crystal.client.render;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Name tags as they were a moment ago. Minecraft puts every one together anew in every frame (name, team, click and
 * hover text), and then everything after it starts from zero as well: our logo and health, the order of the letters,
 * their layout. Here each is looked at twenty times a second, as often as anything about it can change, and stays the
 * very same object for as long as it says the same (WorldText then keeps its layout, too).
 */
public final class NameTagKeeper {

    private static final long FRESH = 50_000_000L;

    private static final class Tag {
        Entity entity;
        Component plain, shown;
        long read, decorated;
    }

    private static final Map<Integer, Tag> TAGS = new HashMap<>();
    /** Only the test turns it off, to see what it saves. */
    public static boolean on = true;

    private NameTagKeeper() {}

    private static Tag of(Entity entity) {
        Tag tag = TAGS.computeIfAbsent(entity.getId(), id -> new Tag());
        if (tag.entity != entity) {
            tag.entity = entity;
            tag.plain = tag.shown = null;
            tag.read = tag.decorated = 0;
        }
        return tag;
    }

    /** The name Minecraft would put above it. */
    public static Component plain(Entity entity, Supplier<Component> fresh) {
        if (!on) return fresh.get();
        Tag tag = of(entity);
        long now = System.nanoTime();
        if (tag.plain != null && now - tag.read < FRESH) return tag.plain;
        Component name = fresh.get();
        if (name == null || !name.equals(tag.plain)) tag.plain = name;
        tag.read = now;
        return tag.plain;
    }

    /** That name with everything Blossom adds. */
    public static Component shown(Entity entity, Component name, Supplier<Component> fresh) {
        if (!on) return fresh.get();
        Tag tag = of(entity);
        // Another mod changed the name in between: then nothing is known about it.
        if (name != tag.plain) return fresh.get();
        // Read again since: decorated again as well, both change at the same time.
        if (tag.shown != null && tag.decorated == tag.read) return tag.shown;
        Component shown = fresh.get();
        if (!shown.equals(tag.shown)) tag.shown = shown;
        tag.decorated = tag.read;
        return tag.shown;
    }

    /** Lets go of everything, so that nobody who left is kept. */
    public static void forget() { TAGS.clear(); }
}
