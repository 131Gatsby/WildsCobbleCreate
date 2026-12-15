package dev.wilds.aggro.mixin;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import dev.wilds.aggro.Gate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fight or Flight's goal that lets an aggressive wild Pokemon pick the nearest player. Adding a selector to its
 * targeting conditions makes it skip players the Pokemon is not allowed to attack and pick the nearest other one.
 */
@Mixin(targets = "me.rufia.fightorflight.goals.targeting.PokemonNearestAttackableTargetGoal", remap = false)
public abstract class NearestGoalMixin {
    @Shadow(remap = false)
    protected TargetingConditions targetConditions;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void wildsaggro$onlyAbovePartyLevel(Mob mob, Class<?> type, float safeDistance, boolean mustSee,
                                                boolean mustReach, CallbackInfo ci) {
        if (!(mob instanceof PokemonEntity wild)) {
            return;
        }
        this.targetConditions = this.targetConditions.selector(entity ->
                !(entity instanceof ServerPlayer player) || Gate.allows(wild, player));
    }
}
