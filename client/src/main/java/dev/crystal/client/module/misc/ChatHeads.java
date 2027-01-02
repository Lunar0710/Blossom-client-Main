package dev.crystal.client.module.misc;

import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/** The sender's face in front of a chat line. Needs 1.21.9, the first version that can put faces into text. */
public class ChatHeads extends Module {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    public ChatHeads() {
        super("ChatHeads", "Der Kopf des Spielers vor seiner Nachricht im Chat", ModuleCategory.MISC);
    }

    /** The part of a line that can hold the sender: up to the first ":", ">" or "»", ranks included. */
    static String head(String plain) {
        int end = Math.min(plain.length(), 60);
        for (int i = 0; i < end; i++) {
            char c = plain.charAt(i);
            if (c == ':' || c == '>' || c == '»') return plain.substring(0, i);
        }
        return plain.substring(0, end);
    }

    private PlayerInfo sender(String plain) {
        var connection = mc.getConnection();
        if (connection == null) return null;
        Matcher m = NAME.matcher(head(plain));
        while (m.find()) {
            PlayerInfo info = connection.getPlayerInfo(m.group());
            if (info != null) return info;
        }
        return null;
    }

    public Component decorate(String plain, Component message) {
        //? if >=1.21.9 {
        PlayerInfo info = sender(plain);
        if (info != null) {
            var face = new net.minecraft.network.chat.contents.objects.PlayerSprite(
                    net.minecraft.world.item.component.ResolvableProfile.createResolved(info.getProfile()), true);
            return Component.empty().append(Component.object(face).withStyle(s -> s.withShadowColor(0))).append(" ").append(message);
        }
        //?}
        return message;
    }
}
