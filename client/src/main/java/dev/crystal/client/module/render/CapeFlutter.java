package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;

/**
 * Lets capes swing softly, only forwards and backwards; with Wavy Cloth on
 * the cloth also bends on its way down instead of moving as one flat board.
 *
 * The swing ({@link #apply}) works on vanilla's cape model (MixinPlayerCapeModel);
 * the bent cloth is drawn in {@link dev.crystal.client.mixin.MixinCapeFeatureRenderer}.
 */
public class CapeFlutter extends Module {

    private float strength = 1f;
    private float speed = 1f;

    private boolean wavyCloth = true;
    private float thickness = 0.5f;

    public CapeFlutter() {
        super("CapeFlutter", "Capes wehen wie Stoff, statt steif zu hängen", ModuleCategory.RENDER);
        setEnabled(true);
    }

    public float getStrength() { return strength; }
    public float getSpeed() { return speed; }
    public boolean isWavyCloth() { return wavyCloth; }
    /** Wavy cloth thickness in pixels; vanilla's cape is 1. */
    public float getThickness() { return thickness; }

    /** One calm swing back and forth on top of vanilla's own; nothing to the sides. */
    public void apply(AvatarRenderState state) {
        float movement = Mth.clamp(state.walkAnimationSpeed, 0f, 1f);
        state.capeFlap += (0.8f + 4f * movement) * (0.5f + 0.5f * Mth.sin(state.ageInTicks * speed * 0.22f)) * strength;
        state.capeLean2 = 0f;
        // Walking backwards, the game lets the cape hang straight down and the legs swing through it.
        if (state.isFallFlying || state.isPassenger || state.swimAmount > 0f) return;
        float missing = clearOfLegs(state.walkAnimationSpeed) - (6f + state.capeLean / 2f + state.capeFlap);
        if (missing > 0f) state.capeLean += 2f * missing;
    }

    /** How far (degrees) a cape has to stand off for legs swinging at this pace to stay in front of it. */
    static float clearOfLegs(float pace) {
        float swing = Math.min(1.4f * pace, 1.25f); // the legs' largest angle, in radians
        return 34f * (float) Math.pow(swing / 1.25f, 1.5);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Stärke", () -> strength, v -> strength = v, 0f, 2.5f, 0.1f, 1),
                new SliderSetting("Tempo", () -> speed, v -> speed = v, 0.3f, 2.5f, 0.1f, 1),
                new BooleanSetting("Weicher Stoff", () -> wavyCloth, v -> wavyCloth = v, true),
                new SliderSetting("Dicke", () -> thickness, v -> thickness = v, 0.2f, 1.5f, 0.1f, 1)
        );
    }
}
