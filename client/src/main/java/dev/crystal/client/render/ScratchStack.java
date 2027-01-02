package dev.crystal.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.system.MemoryStack;

/**
 * The render thread's scratch memory without the search for it. LWJGL keeps one per thread in a ThreadLocal, and with
 * many mods that table is crowded: looking it up for every face of every item took a seventh of a frame.
 * It is the very same stack, only remembered. Hooked in MixinScratchStack.
 */
public final class ScratchStack {

    private static Thread owner;
    private static MemoryStack stack;

    private ScratchStack() {}

    public static MemoryStack push() {
        // Only the thread that wrote itself down here can find itself, so its stack is there too.
        if (Thread.currentThread() == owner) return stack.push();
        MemoryStack mine = MemoryStack.stackGet();
        if (owner == null && RenderSystem.isOnRenderThread()) {
            stack = mine;
            owner = Thread.currentThread();
        }
        return mine.push();
    }
}
