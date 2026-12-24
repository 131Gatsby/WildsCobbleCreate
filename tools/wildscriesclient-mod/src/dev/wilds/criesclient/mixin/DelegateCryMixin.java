package dev.wilds.criesclient.mixin;

import com.cobblemon.mod.common.client.entity.PokemonClientDelegate;
import dev.wilds.criesclient.WildsCriesClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cobblemon's own client-side cry trigger (also lands in the model's cry animation, if it has one). */
@Mixin(value = PokemonClientDelegate.class, remap = false)
public class DelegateCryMixin {
    @Inject(method = "cry()V", at = @At("HEAD"), remap = false)
    private void wildscriesclient$onCry(CallbackInfo ci) {
        PokemonClientDelegate d = (PokemonClientDelegate) (Object) this;
        WildsCriesClient.onCry(d.getCurrentEntity(), "delegate");
    }
}
