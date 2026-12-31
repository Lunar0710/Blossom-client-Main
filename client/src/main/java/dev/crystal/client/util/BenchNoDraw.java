package dev.crystal.client.util;

import java.lang.reflect.Field;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;

/**
 * -Dcrystal.smoke.nodraw=true, frame rate test on Linux only: the driver's functions that paint are swapped for one that
 * does nothing. What is left is the processor's share, as on a PC with a fast graphics card. The test
 * machines have none, and painting would hide everything else.
 */
final class BenchNoDraw {

    private static final String[] PAINT = {"glDrawArrays", "glDrawElements", "glDrawElementsBaseVertex", "glDrawRangeElements", "glDrawRangeElementsBaseVertex",
            "glDrawElementsInstanced", "glDrawArraysInstanced", "glDrawElementsInstancedBaseVertex", "glDrawElementsInstancedBaseInstance",
            "glDrawElementsInstancedBaseVertexBaseInstance", "glDrawArraysInstancedBaseInstance", "glDrawElementsIndirect", "glDrawArraysIndirect",
            "glMultiDrawArrays", "glMultiDrawElements", "glMultiDrawElementsBaseVertex", "glMultiDrawElementsIndirect", "glMultiDrawArraysIndirect",
            "glClear", "glClearTexImage", "glClearTexSubImage", "glClearNamedFramebufferfv", "glClearNamedFramebufferfi", "glBlitFramebuffer", "glBlitNamedFramebuffer"};

    private BenchNoDraw() {}

    /** Returns how many functions were swapped. */
    static int apply() {
        int swapped = 0;
        try {
            GLCapabilities caps = GL.getCapabilities();
            Field field = GLCapabilities.class.getDeclaredField("addresses");
            field.setAccessible(true);
            PointerBuffer addresses = (PointerBuffer) field.get(caps);
            // Takes nothing and changes nothing; what the caller passes along is ignored.
            long nothing = caps.glGetError;
            for (String name : PAINT) {
                Field function = GLCapabilities.class.getField(name);
                long address = function.getLong(caps);
                if (address == 0) continue;
                for (int i = 0; i < addresses.capacity(); i++) if (addresses.get(i) == address) addresses.put(i, nothing);
                function.setAccessible(true);
                function.setLong(caps, nothing);
                swapped++;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            dev.crystal.client.CrystalClient.LOGGER.warn("[Blossom] Bench: painting stays on", e);
        }
        return swapped;
    }
}
