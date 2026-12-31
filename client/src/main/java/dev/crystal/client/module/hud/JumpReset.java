package dev.crystal.client.module.hud;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/**
 * For practising jump resets: jumping in the moment a hit lands takes away
 * part of the knockback. Shows how close your jump was. It only measures; the
 * jump is yours.
 */
public class JumpReset extends HudModule {

    private static final int NEAR = 6;

    private float seconds = 3f;
    private int tick, hurtAt = -100, jumpAt = -100, hurtBefore;
    private boolean groundBefore;
    /** Ticks from the hit to the jump, below 0 when the jump came first. */
    private int off;
    private long shownAt;

    public JumpReset() {
        super("JumpReset", "Zeigt nach einem Treffer, ob dein Sprung zu früh, zu spät oder perfekt war", 345, 168);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        var player = mc.player;
        if (!isEnabled() || player == null) return;
        tick++;
        boolean ground = player.onGround();
        // The knockback lifts you as well, so the key has to be down.
        boolean jumped = groundBefore && !ground && mc.options.keyJump.isDown(), hit = player.hurtTime > hurtBefore;
        if (hit) hurtAt = tick;
        if (jumped) jumpAt = tick;
        if ((hit || jumped) && Math.abs(jumpAt - hurtAt) <= NEAR) {
            off = jumpAt - hurtAt;
            shownAt = System.currentTimeMillis();
        }
        groundBefore = ground;
        hurtBefore = player.hurtTime;
    }

    private boolean fresh() { return System.currentTimeMillis() - shownAt < seconds * 1000f; }

    @Override
    public String getText() {
        if (!fresh()) return "Jump Reset: -";
        if (off >= 0 && off <= 1) return "Jump Reset: perfekt";
        return "Jump Reset: " + Math.abs(off) + (Math.abs(off) == 1 ? " Tick" : " Ticks") + (off < 0 ? " zu früh" : " zu spät");
    }

    @Override
    public Integer valueColor() { return !fresh() ? null : off >= 0 && off <= 1 ? 0xFF6FE08A : Math.abs(off) <= 3 ? 0xFFF4D35E : 0xFFFF5A54; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new SliderSetting("Anzeigedauer (s)", () -> seconds, v -> seconds = v, 1f, 10f, 1f, 0));
    }
}
