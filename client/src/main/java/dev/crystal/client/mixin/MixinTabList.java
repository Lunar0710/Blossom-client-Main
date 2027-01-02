package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.BlossomTabList;
import dev.crystal.client.module.misc.TabList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** TabList: Blossom's player list in place of vanilla's. */
@Mixin(PlayerTabOverlay.class)
public abstract class MixinTabList {

    @Shadow private Component header;
    @Shadow private Component footer;

    @Shadow private List<PlayerInfo> getPlayerInfos() { throw new AssertionError(); }
    @Shadow public abstract Component getNameForDisplay(PlayerInfo info);

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void crystal$list(GuiGraphics ctx, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        CrystalClient client = CrystalClient.getInstance();
        TabList module = client == null ? null : client.getModuleManager().getEnabled(TabList.class);
        if (module == null) return;
        BlossomTabList.draw(ctx, width, ctx.guiHeight(), module, getPlayerInfos(), this::getNameForDisplay, header, footer, scoreboard, objective);
        ci.cancel();
    }
}
