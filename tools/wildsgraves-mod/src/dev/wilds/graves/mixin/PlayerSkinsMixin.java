package dev.wilds.graves.mixin;

import com.mojang.authlib.GameProfile;
import dev.wilds.graves.Skins;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The grave head asked Mojang's profile cache for the skin by name, which is wrong on an offline-mode server. */
@Pseudo
@Mixin(targets = "de.maxhenkel.gravestone.corelib.client.PlayerSkins", remap = false)
public abstract class PlayerSkinsMixin {
    @Inject(method = "getGameProfile(Ljava/util/UUID;Ljava/lang/String;)Lcom/mojang/authlib/GameProfile;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void wilds$skin(UUID id, String name, CallbackInfoReturnable<GameProfile> cir) {
        GameProfile p = Skins.profile(id);
        if (p != null) cir.setReturnValue(p);
    }
}
