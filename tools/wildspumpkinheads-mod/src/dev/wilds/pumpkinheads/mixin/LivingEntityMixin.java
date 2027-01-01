package dev.wilds.pumpkinheads.mixin;

import dev.wilds.pumpkinheads.WildsPumpkinHeads;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chipped's carved pumpkins are plain blocks (not Equipable): make them wearable in the head slot like the vanilla one. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "getEquipmentSlotForItem", at = @At("HEAD"), cancellable = true)
    private void wilds$pumpkinHead(ItemStack stack, CallbackInfoReturnable<EquipmentSlot> cir) {
        if (WildsPumpkinHeads.isFaceBlock(stack)) cir.setReturnValue(EquipmentSlot.HEAD);
    }
}
