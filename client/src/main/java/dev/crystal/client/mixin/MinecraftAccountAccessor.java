package dev.crystal.client.mixin;

//? if <26 {
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
//?}
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** Everything in Minecraft that belongs to the signed-in account (AccountSwitch). Write only: nothing here reads a session. */
@Mixin(Minecraft.class)
public interface MinecraftAccountAccessor {
    //? if <26 {
    @Mutable @Accessor("user") void crystal$setUser(User user);
    @Mutable @Accessor("userApiService") void crystal$setUserApiService(UserApiService api);
    @Mutable @Accessor("userPropertiesFuture") void crystal$setUserPropertiesFuture(CompletableFuture<UserApiService.UserProperties> properties);
    @Mutable @Accessor("profileFuture") void crystal$setProfileFuture(CompletableFuture<ProfileResult> profile);
    @Mutable @Accessor("profileKeyPairManager") void crystal$setProfileKeyPairManager(ProfileKeyPairManager keys);
    @Mutable @Accessor("playerSocialManager") void crystal$setPlayerSocialManager(PlayerSocialManager social);
    @Accessor("reportingContext") void crystal$setReportingContext(ReportingContext context);
    //?}
}
