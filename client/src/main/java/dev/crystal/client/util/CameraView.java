package dev.crystal.client.util;

/** A screen that moves the camera itself (photo mode). The HUD is gone while one is open. */
public interface CameraView {

    float yaw();
    float pitch();
    float distance();
    float fov();

    /** The one on screen, or null; asked several times a frame. */
    static CameraView current() { return Holder.current; }
    static void set(CameraView view) { Holder.current = view; }

    final class Holder {
        private static CameraView current;
        private Holder() {}
    }
}
