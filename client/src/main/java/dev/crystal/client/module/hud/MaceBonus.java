package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/** What the fall so far adds to a hit with the mace. */
public class MaceBonus extends HudModule {

    private boolean hearts = true;

    public MaceBonus() {
        super("Keulen-Bonus", "Wie viel Schaden dein Fall der Keule gerade dazugibt, ohne Verzauberungen und Rüstung", 150, 196);
    }

    /** 4 a block for the first three, 2 for the next five, 1 from then on; nothing up to 1.5 blocks. */
    private static double bonus(double fallen) {
        if (fallen <= 1.5) return 0;
        return 4 * Math.min(fallen, 3) + 2 * Math.max(0, Math.min(fallen, 8) - 3) + Math.max(0, fallen - 8);
    }

    @Override
    public Integer valueColor() { return 0xFFFACC15; }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.getMainHandItem().is(Items.MACE) || player.isFallFlying()) return "";
        double bonus = bonus(dev.crystal.client.util.Fall.distance(player));
        if (bonus <= 0) return "";
        return "Keule: +" + (hearts ? String.format(Locale.ROOT, "%.1f Herzen", bonus / 2) : Math.round(bonus) + " Schaden");
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new BooleanSetting("In Herzen", () -> hearts, v -> hearts = v, true));
    }
}
