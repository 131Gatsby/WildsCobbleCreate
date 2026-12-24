package dev.wilds.criesclient.mixin;

import dev.wilds.criesclient.WildsCriesClient;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Log only: every cry sound the client is asked to play, so a test can read the log instead of listening. */
@Mixin(value = SoundEngine.class, remap = false)
public class SoundEngineMixin {
    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"), remap = false)
    private void wildscriesclient$onPlay(SoundInstance s, CallbackInfo ci) {
        WildsCriesClient.onSound(s.getLocation().toString());
    }
}
