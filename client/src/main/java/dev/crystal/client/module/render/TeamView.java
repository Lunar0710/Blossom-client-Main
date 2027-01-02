package dev.crystal.client.module.render;

import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

/**
 * Marks players by scoreboard team: a coloured dot in front of teammates' and
 * opponents' nametags. Uses only the team data the server already sends (the
 * same that colours names in the tab list), so it shows nothing hidden.
 */
public class TeamView extends Module {

    private static final java.util.Map<String, String> SIGNS = new java.util.LinkedHashMap<>();
    static {
        SIGNS.put("Punkt", "●");
        SIGNS.put("Raute", "◆");
        SIGNS.put("Stern", "★");
        SIGNS.put("Herz", "❤");
        SIGNS.put("Dreieck", "▼");
        SIGNS.put("Keins", "");
    }

    private String teamSign = "Herz", enemySign = "Raute";
    private boolean tintName = true;
    private int teamColor = 0xFF22C55E;
    private int enemyColor = 0xFFC94F49;
    private boolean markEnemies = true;

    public TeamView() {
        super("TeamView", "Zeichen und Farbe am Namen von Mitspielern und Gegnern", ModuleCategory.RENDER);
    }

    public Component decorate(Component name, Player player) {
        var self = Minecraft.getInstance().player;
        if (self == null || player == self) return name;
        var ownTeam = self.getTeam();
        var theirTeam = player.getTeam();
        if (ownTeam == null || theirTeam == null) return name;

        boolean teammate = ownTeam.isAlliedTo(theirTeam);
        if (!teammate && !markEnemies) return name;
        int color = (teammate ? teamColor : enemyColor) & 0xFFFFFF;
        String sign = SIGNS.getOrDefault(teammate ? teamSign : enemySign, "●");
        // The plain name takes the colour; parts the server coloured itself keep theirs.
        Component shown = tintName ? Component.empty().withStyle(s -> s.withColor(color)).append(name) : name;
        if (sign.isEmpty()) return shown;
        MutableComponent text = Component.empty().append(Component.literal(sign + " ").withStyle(s -> s.withColor(color)));
        return text.append(shown);
    }

    @Override
    public List<Setting<?>> getSettings() {
        List<String> signs = List.copyOf(SIGNS.keySet());
        return List.of(
                new EnumSetting("Zeichen Mitspieler", () -> teamSign, v -> teamSign = v, signs),
                new EnumSetting("Zeichen Gegner", () -> enemySign, v -> enemySign = v, signs),
                new BooleanSetting("Namen färben", () -> tintName, v -> tintName = v, true),
                new ColorSetting("Team Color", () -> teamColor, v -> teamColor = v, 0xFF22C55E),
                new ColorSetting("Enemy Color", () -> enemyColor, v -> enemyColor = v, 0xFFC94F49),
                new BooleanSetting("Mark Enemies", () -> markEnemies, v -> markEnemies = v, true));
    }
}
