package dev.crystal.client.module.hud;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.world.entity.Entity;

import java.util.ArrayDeque;
import java.util.List;

/** How many end crystals you hit in the last second. */
public class CrystalRate extends HudModule {

    private final ArrayDeque<Long> hits = new ArrayDeque<>();
    private int best, lastId;
    private boolean showBest = true, always = false;

    public CrystalRate() {
        super("Kristall-Tempo", "Wie viele Endkristalle du pro Sekunde schlägst", 150, 164);
    }

    /** From your own attacks. */
    public static void onAttack(Entity target) {
        if (target.getType() != net.minecraft.world.entity.EntityType.END_CRYSTAL) return;
        CrystalClient client = CrystalClient.getInstance();
        CrystalRate module = client == null ? null : client.getModuleManager().getEnabled(CrystalRate.class);
        // The same crystal hit twice before it is gone counts once.
        if (module == null || target.getId() == module.lastId) return;
        module.lastId = target.getId();
        module.hits.add(System.currentTimeMillis());
        module.best = Math.max(module.best, module.rate());
    }

    private int rate() {
        long now = System.currentTimeMillis();
        while (!hits.isEmpty() && now - hits.peek() > 1000) hits.poll();
        return hits.size();
    }

    @Override
    public String getText() {
        int rate = rate();
        if (rate == 0 && !always) return "";
        return "Kristalle: " + rate + "/s" + (showBest && best > 0 ? "  Best: " + best : "");
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Bestwert zeigen", () -> showBest, v -> showBest = v, true),
                new BooleanSetting("Immer zeigen", () -> always, v -> always = v, false));
    }
}
