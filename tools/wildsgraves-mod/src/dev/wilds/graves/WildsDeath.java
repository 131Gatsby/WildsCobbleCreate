package dev.wilds.graves;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Extra data attached to a GraveStone Death (implemented by DeathMixin). */
public interface WildsDeath {
    record Acc(String slot, int index, boolean cosmetic, ItemStack stack) {}

    List<Acc> wilds$accessories();
    String wilds$skinValue();
    String wilds$skinSignature();
    void wilds$set(List<Acc> accessories, String skinValue, String skinSignature);
}
