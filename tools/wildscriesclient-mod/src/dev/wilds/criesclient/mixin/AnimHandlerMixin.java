package dev.wilds.criesclient.mixin;

import com.cobblemon.mod.common.client.net.animation.PlayPosableAnimationHandler;
import com.cobblemon.mod.common.net.messages.client.animation.PlayPosableAnimationPacket;
import dev.wilds.criesclient.WildsCriesClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server asks a Pokemon to cry by sending a "cry" posable animation; this is where it arrives on the client. */
@Mixin(value = PlayPosableAnimationHandler.class, remap = false)
public class AnimHandlerMixin {
    @Inject(method = "handle(Lcom/cobblemon/mod/common/net/messages/client/animation/PlayPosableAnimationPacket;Lnet/minecraft/client/Minecraft;)V", at = @At("HEAD"), remap = false)
    private void wildscriesclient$onAnim(PlayPosableAnimationPacket packet, Minecraft mc, CallbackInfo ci) {
        WildsCriesClient.onAnimation(packet.getEntityId(), packet.getAnimation());
    }
}
