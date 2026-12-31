package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.BlossomLogo;
import dev.crystal.client.module.render.NameTags;
import dev.crystal.client.module.render.TeamView;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NameTags health, TeamView markers and the Blossom logo, added to a
 * player's label as its render state is built.
 */
@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void crystal$decorateLabel(Entity entity, EntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (state.nameTag == null || !(entity instanceof Player player)) return;
        CrystalClient client = CrystalClient.getInstance();
        if (client == null) return;

        NameTags tags = client.getModuleManager().getEnabled(NameTags.class);
        if (tags != null) state.nameTag = tags.decorate(state.nameTag, player);
        state.nameTag = dev.crystal.client.module.player.TotemPops.decorate(state.nameTag, player);
        TeamView team = client.getModuleManager().getEnabled(TeamView.class);
        if (team != null) state.nameTag = team.decorate(state.nameTag, player);
        BlossomLogo logo = client.getModuleManager().getEnabled(BlossomLogo.class);
        if (logo != null && BlossomLogo.usesCrystal(player.getUUID())) {
            state.nameTag = BlossomLogo.withLogo(state.nameTag, player.getUUID());
        }
    }
}
