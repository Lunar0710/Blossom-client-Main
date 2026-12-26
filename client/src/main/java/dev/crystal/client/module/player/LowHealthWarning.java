package dev.crystal.client.module.player;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.List;

/**
 * Pulsing red edge around the screen while health is at or below the
 * threshold. Only shows information the health bar already has, just harder
 * to miss mid-fight. Drawn in CrystalHUD.
 */
public class LowHealthWarning extends Module {

    private float threshold = 6f;
    private float intensity = 60f;
    private int color = 0xFFDC2626, criticalColor = 0xFF7F0A3C;
    private boolean heartbeat = true, sound = false;
    private long beatStart = System.currentTimeMillis();
    private float beat;

    /**
     * How strong the edge is right now, 0 to 1, for a severity of 0 (just under the threshold) to 1 (almost
     * dead): two beats and a pause like a heart, faster the closer it gets. Called once per frame.
     */
    public float pulse(float severity) { return pulse(severity, sound); }

    /** For the menu's preview, which stays silent. */
    public float pulse(float severity, boolean sound) {
        long now = System.currentTimeMillis();
        if (!heartbeat) return 0.7f + 0.3f * (float) Math.sin(now / (severity > 0.7f ? 140.0 : 260.0));
        float before = beat;
        beat += Math.min(250, now - beatStart) / (1150f - 600f * severity);
        beatStart = now;
        if (beat >= 1f) { beat %= 1f; before = 0f; }
        if (sound && mc.player != null && (before == 0f && beat > 0f || before < 0.28f && beat >= 0.28f)) {
            mc.player.playSound(net.minecraft.sounds.SoundEvents.WARDEN_HEARTBEAT, 0.5f + 0.4f * severity, beat < 0.28f ? 1f : 0.85f);
        }
        return 0.45f + 0.55f * Math.max(thump(beat), 0.75f * thump(beat - 0.28f));
    }

    /** One beat: up at once, down slowly. */
    private static float thump(float t) {
        return t < 0f ? 0f : t < 0.06f ? t / 0.06f : (float) Math.exp(-(t - 0.06f) * 9f);
    }

    /** The edge's colour, turning into the second one the less life is left. */
    public int colorAt(float severity) {
        return dev.crystal.client.util.ColorUtil.mix(color, criticalColor, Math.max(0f, Math.min(1f, severity)));
    }

    public LowHealthWarning() {
        super("LowHealthWarning", "Der Bildrand schlägt wie ein Herz, wenn du wenig Leben hast", ModuleCategory.PLAYER);
    }

    /** Health in half-hearts (vanilla units) at which the warning starts. */
    public float getThreshold() { return threshold; }
    public float getIntensity() { return intensity / 100f; }
    public int getColor() { return color; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Health Threshold", () -> threshold, v -> threshold = v, 2f, 14f, 1f, 0),
                new SliderSetting("Intensity", () -> intensity, v -> intensity = v, 10f, 100f, 5f, 0),
                new ColorSetting("Color", () -> color, v -> color = v, 0xFFDC2626),
                new ColorSetting("Farbe kurz vor dem Tod", () -> criticalColor, v -> criticalColor = v, 0xFF7F0A3C),
                new BooleanSetting("Herzschlag", () -> heartbeat, v -> heartbeat = v, true),
                new BooleanSetting("Herzschlag hören", () -> sound, v -> sound = v, false)
        );
    }
}
