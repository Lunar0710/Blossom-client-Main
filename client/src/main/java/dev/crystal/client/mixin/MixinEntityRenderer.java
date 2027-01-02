package dev.crystal.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.BlossomLogo;
import dev.crystal.client.module.render.CrowdBoost;
import dev.crystal.client.module.render.NameTags;
import dev.crystal.client.module.render.TeamView;
import dev.crystal.client.render.NameTagKeeper;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NameTags health, TeamView markers and the Blossom logo, added to a
 * player's label as its render state is built, and kept for a tick (NameTagKeeper).
 */
@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void crystal$decorateLabel(Entity entity, EntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (state.nameTag == null) return;
        CrystalClient client = CrystalClient.getInstance();
        if (client == null) return;
        if (entity instanceof Player && CrowdBoost.hidesName(state.distanceToCameraSq)) {
            state.nameTag = null;
            return;
        }
        Component name = state.nameTag;
        state.nameTag = NameTagKeeper.shown(entity, name, () -> blossom$decorated(client, entity, name));
    }

    /** The name itself; other mods may still change it on the way. */
    @WrapOperation(method = "extractRenderState", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;getNameTag(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/chat/Component;"))
    private Component blossom$known(EntityRenderer<?, ?> renderer, Entity entity, Operation<Component> original) {
        return NameTagKeeper.plain(entity, () -> original.call(renderer, entity));
    }

    @Unique
    private static Component blossom$decorated(CrystalClient client, Entity entity, Component name) {
        if (!(entity instanceof Player player)) {
            // Servers with their own name tags hang them on an armour stand above the player.
            return entity instanceof net.minecraft.world.entity.decoration.ArmorStand ? BlossomLogo.onOwnTag(entity, name) : name;
        }

        NameTags tags = client.getModuleManager().getEnabled(NameTags.class);
        if (tags != null) name = tags.decorate(name, player);
        name = dev.crystal.client.module.player.TotemPops.decorate(name, player);
        TeamView team = client.getModuleManager().getEnabled(TeamView.class);
        if (team != null) name = team.decorate(name, player);
        BlossomLogo logo = client.getModuleManager().getEnabled(BlossomLogo.class);
        if (logo != null && BlossomLogo.usesCrystal(player.getUUID(), player.getScoreboardName())) {
            name = BlossomLogo.withLogo(name, player.getUUID(), player.getScoreboardName());
        }
        return name;
    }
}
