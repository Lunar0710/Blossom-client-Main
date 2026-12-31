package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * How long resource packs take to load: with -Dcrystal.smoke.packs=a.zip,b.zip the
 * main menu test loads each of them four times and logs the times
 * (launcher/scripts/pack-bench.cjs).
 */
final class PackBench {

    private static final String PACKS = System.getProperty("crystal.smoke.packs", "");
    private static final int RUNS = 4;
    private static int step = 0;
    private static boolean busy;

    private PackBench() {}

    /** Every tick in the main menu; true once there is nothing (more) to measure. */
    static boolean tick(Minecraft mc) {
        if (PACKS.isEmpty()) return true;
        if (busy) return false;
        String[] packs = PACKS.split(",");
        if (step >= packs.length * RUNS) return true;
        String pack = packs[step / RUNS];
        step++;
        PackRepository repository = mc.getResourcePackRepository();
        repository.reload();
        List<String> ids = new ArrayList<>(repository.getSelectedIds());
        ids.removeIf(id -> id.startsWith("file/"));
        ids.add("file/" + pack);
        repository.setSelected(ids);
        boolean selected = repository.getSelectedIds().contains("file/" + pack);
        busy = true;
        long start = System.nanoTime();
        mc.reloadResourcePacks().whenComplete((ok, error) -> {
            CrystalClient.LOGGER.info("[Blossom] Pack bench {} {} ms selected={} error={}", pack, (System.nanoTime() - start) / 1_000_000, selected, error);
            busy = false;
        });
        return false;
    }
}
