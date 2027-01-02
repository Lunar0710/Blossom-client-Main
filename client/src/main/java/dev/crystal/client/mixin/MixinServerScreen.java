package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.BlossomWidgets;
import dev.crystal.client.gui.ServerCard;
import dev.crystal.client.module.misc.CrystalMenu;
import dev.crystal.client.net.CrystalNet;
import dev.crystal.client.util.Lang;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Beside the title: friends on servers that aren't in the list, one click to join, and whether friends see yours. */
@Mixin(JoinMultiplayerScreen.class)
public class MixinServerScreen {

    @Shadow private ServerList servers;

    @Inject(method = "init", at = @At("TAIL"))
    private void crystal$friends(CallbackInfo ci) {
        if (!BlossomWidgets.enabled()) return;
        Screen self = (Screen) (Object) this;
        int room = Math.min(150, self.width / 2 - 62);
        if (room < 70) return;
        ((ScreenInvoker) this).crystal$add(Button.builder(crystal$share(), b -> {
            CrystalMenu.shareServer(!CrystalMenu.shareServer());
            CrystalClient.getInstance().getConfigManager().save();
            b.setMessage(crystal$share());
        }).bounds(self.width - room - 8, 7, room, 18).build());

        for (CrystalNet.Friend friend : CrystalNet.friendsOn(null)) {
            boolean listed = false;
            for (int i = 0; i < servers.size(); i++) listed |= CrystalNet.friendsOn(servers.get(i).ip).contains(friend);
            if (listed) continue;
            ((ScreenInvoker) this).crystal$add(Button.builder(net.minecraft.network.chat.Component.literal(friend.name() + ": " + friend.server()), b ->
                    ServerCard.join(self, new ServerData(friend.server(), friend.server(), ServerData.Type.OTHER))).bounds(8, 7, room, 18).build());
            break;
        }
    }

    @Unique
    private static net.minecraft.network.chat.Component crystal$share() {
        return Lang.literal("Freunde sehen deinen Server").append(": ").append(Lang.literal(CrystalMenu.shareServer() ? "An" : "Aus"));
    }
}
