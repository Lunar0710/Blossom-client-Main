package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.FOVChanger;
import dev.crystal.client.module.render.Zoom;

/**
 * FOVChanger and Zoom applied to the field of view the game computed. Called
 * once per frame from whichever class computes the FOV on this version.
 */
public final class FovControl {

    private static float zoomMultiplier = 1f;
    private static long lastAt;

    private FovControl() {}

    public static float adjust(float fov) {
        CrystalClient client = CrystalClient.getInstance();
        if (client == null) return fov;

        CameraView photo = CameraView.current();
        if (photo != null) return photo.fov();

        FOVChanger fovChanger = client.getModuleManager().getEnabled(FOVChanger.class);
        if (fovChanger != null) fov = fovChanger.getFov();

        Zoom zoom = client.getModuleManager().get(Zoom.class);
        if (zoom != null) {
            zoom.update();
            long now = System.nanoTime();
            float passed = Math.min(0.1f, (now - lastAt) / 1e9f);
            lastAt = now;
            float target = zoom.isZooming() ? (float) (1.0 / zoom.getFactor()) : 1f;
            // By time, not by frame, and by ratio: from 1x to 2x takes as long as from 2x to 4x.
            if (!zoom.isSmooth() || Math.abs(target / zoomMultiplier - 1f) < 0.0005f) zoomMultiplier = target;
            else zoomMultiplier *= (float) Math.pow(target / zoomMultiplier, 1 - Math.exp(-passed * zoom.getSpeed()));
            fov *= zoomMultiplier;
        }
        return fov;
    }
}
