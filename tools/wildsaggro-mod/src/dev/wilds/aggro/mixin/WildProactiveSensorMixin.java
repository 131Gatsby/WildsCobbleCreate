package dev.wilds.aggro.mixin;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import dev.wilds.aggro.Gate;
import me.rufia.fightorflight.utils.PokemonUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fight or Flight's brain sensor that lets an aggressive wild Pokemon pick the nearest visible player. Same rule as
 * Fight or Flight (not creative, not spectating, not in a battle) plus the party level rule.
 */
@Mixin(targets = "me.rufia.fightorflight.entity.ai.sensors.PokemonWildProactiveSensor", remap = false)
public abstract class WildProactiveSensorMixin {
    @Inject(method = "findTarget", at = @At("HEAD"), cancellable = true, remap = false)
    private void wildsaggro$onlyAbovePartyLevel(PokemonEntity wild, NearestVisibleLivingEntities nearby,
                                                CallbackInfoReturnable<LivingEntity> cir) {
        cir.setReturnValue(nearby.findClosest(entity -> entity instanceof ServerPlayer player
                && !player.isCreative() && !player.isSpectator() && !PokemonUtils.playerHasBattle(player)
                && Gate.allows(wild, player)).orElse(null));
    }
}
