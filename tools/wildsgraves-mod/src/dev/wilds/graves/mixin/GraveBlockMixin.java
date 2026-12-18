package dev.wilds.graves.mixin;

import de.maxhenkel.gravestone.blocks.GraveStoneBlock;
import de.maxhenkel.gravestone.corelib.death.Death;
import dev.wilds.graves.WildsDeath;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import io.wispforest.accessories.impl.ExpandedSimpleContainer;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** When a grave is collected, accessories go back into their accessory slots (like armor) instead of the inventory. */
@Mixin(value = GraveStoneBlock.class, remap = false)
public abstract class GraveBlockMixin {
    @Inject(method = "fillPlayerInventory(Lnet/minecraft/world/entity/player/Player;Lde/maxhenkel/gravestone/corelib/death/Death;)Lnet/minecraft/core/NonNullList;",
            at = @At("HEAD"), remap = false)
    private void wilds$accessories(Player player, Death death, CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        List<WildsDeath.Acc> acc = ((WildsDeath) (Object) death).wilds$accessories();
        if (acc.isEmpty()) return;
        AccessoriesCapability cap;
        try {
            cap = AccessoriesCapability.get(player);
        } catch (Throwable t) {
            return;
        }
        if (cap == null) return;
        NonNullList<ItemStack> loose = death.getAdditionalItems();
        for (WildsDeath.Acc a : acc) {
            AccessoriesContainer container = cap.getContainers().get(a.slot());
            if (container == null) continue;
            ExpandedSimpleContainer target = a.cosmetic() ? container.getCosmeticAccessories() : container.getAccessories();
            int slot = -1;
            if (a.index() < target.getContainerSize() && target.getItem(a.index()).isEmpty()) {
                slot = a.index();
            } else {
                for (int i = 0; i < target.getContainerSize(); i++) {
                    if (target.getItem(i).isEmpty()) { slot = i; break; }
                }
            }
            if (slot < 0) continue;
            int found = wilds$find(loose, a.stack(), true);
            if (found < 0) found = wilds$find(loose, a.stack(), false);
            if (found < 0) continue; // it was not dropped (kept on death or lost): never create items
            ItemStack stack = loose.get(found);
            loose.remove(found);
            target.setItem(slot, stack);
            container.markChanged();
        }
    }

    @Unique
    private static int wilds$find(List<ItemStack> list, ItemStack want, boolean exact) {
        for (int i = 0; i < list.size(); i++) {
            ItemStack s = list.get(i);
            if (s.isEmpty()) continue;
            if (exact ? ItemStack.matches(s, want) : (ItemStack.isSameItem(s, want) && s.getCount() == want.getCount())) return i;
        }
        return -1;
    }
}
