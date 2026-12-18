package dev.wilds.graves.mixin;

import com.mojang.authlib.properties.Property;
import de.maxhenkel.gravestone.corelib.death.Death;
import dev.wilds.graves.Skins;
import dev.wilds.graves.WildsDeath;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import io.wispforest.accessories.impl.ExpandedSimpleContainer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Remembers what the player wore in accessory slots, and which skin they had, together with the rest of the death.
 * GraveStone only keeps what was dropped, so accessories would come back as loose items.
 */
@Mixin(value = Death.class, remap = false)
public abstract class DeathMixin implements WildsDeath {
    @Unique private List<WildsDeath.Acc> wilds$acc = new ArrayList<>();
    @Unique private String wilds$skin = "";
    @Unique private String wilds$sig = "";

    @Override public List<WildsDeath.Acc> wilds$accessories() { return wilds$acc; }
    @Override public String wilds$skinValue() { return wilds$skin; }
    @Override public String wilds$skinSignature() { return wilds$sig; }
    @Override public void wilds$set(List<WildsDeath.Acc> a, String v, String s) {
        wilds$acc = a; wilds$skin = v == null ? "" : v; wilds$sig = s == null ? "" : s;
    }

    @Inject(method = "fromPlayer(Lnet/minecraft/world/entity/player/Player;)Lde/maxhenkel/gravestone/corelib/death/Death;",
            at = @At("RETURN"), remap = false)
    private static void wilds$capture(Player player, CallbackInfoReturnable<Death> cir) {
        WildsDeath d = (WildsDeath) (Object) cir.getReturnValue();
        List<WildsDeath.Acc> list = new ArrayList<>();
        try {
            AccessoriesCapability cap = AccessoriesCapability.get(player);
            if (cap != null) {
                for (Map.Entry<String, AccessoriesContainer> e : cap.getContainers().entrySet()) {
                    add(list, e.getKey(), false, e.getValue().getAccessories());
                    add(list, e.getKey(), true, e.getValue().getCosmeticAccessories());
                }
            }
        } catch (Throwable t) {
            // never break death handling because of this
        }
        String value = "", sig = "";
        try {
            for (Property p : player.getGameProfile().getProperties().get("textures")) {
                value = p.value();
                sig = p.signature() == null ? "" : p.signature();
                break;
            }
        } catch (Throwable t) {
        }
        d.wilds$set(list, value, sig);
    }

    @Unique
    private static void add(List<WildsDeath.Acc> out, String slot, boolean cosmetic, ExpandedSimpleContainer c) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (!s.isEmpty()) out.add(new WildsDeath.Acc(slot, i, cosmetic, s.copy()));
        }
    }

    @Inject(method = "toNBT(Lnet/minecraft/core/HolderLookup$Provider;Z)Lnet/minecraft/nbt/CompoundTag;",
            at = @At("RETURN"), remap = false)
    private void wilds$save(HolderLookup.Provider provider, boolean full, CallbackInfoReturnable<CompoundTag> cir) {
        CompoundTag tag = cir.getReturnValue();
        if (!wilds$skin.isEmpty()) {
            tag.putString("WildsSkin", wilds$skin);
            tag.putString("WildsSkinSig", wilds$sig);
        }
        if (full && !wilds$acc.isEmpty()) {
            ListTag list = new ListTag();
            for (WildsDeath.Acc a : wilds$acc) {
                CompoundTag t = new CompoundTag();
                t.putString("Slot", a.slot());
                t.putInt("Index", a.index());
                t.putBoolean("Cosmetic", a.cosmetic());
                t.put("Stack", a.stack().save(provider));
                list.add(t);
            }
            tag.put("WildsAccessories", list);
        }
    }

    @Inject(method = "fromNBT(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/CompoundTag;)Lde/maxhenkel/gravestone/corelib/death/Death;",
            at = @At("RETURN"), remap = false)
    private static void wilds$load(HolderLookup.Provider provider, CompoundTag tag, CallbackInfoReturnable<Death> cir) {
        WildsDeath d = (WildsDeath) (Object) cir.getReturnValue();
        List<WildsDeath.Acc> list = new ArrayList<>();
        if (tag.contains("WildsAccessories", Tag.TAG_LIST)) {
            ListTag l = tag.getList("WildsAccessories", Tag.TAG_COMPOUND);
            for (int i = 0; i < l.size(); i++) {
                CompoundTag t = l.getCompound(i);
                ItemStack s = ItemStack.parse(provider, t.get("Stack")).orElse(ItemStack.EMPTY);
                if (!s.isEmpty()) list.add(new WildsDeath.Acc(t.getString("Slot"), t.getInt("Index"), t.getBoolean("Cosmetic"), s));
            }
        }
        String value = tag.getString("WildsSkin"), sig = tag.getString("WildsSkinSig");
        d.wilds$set(list, value, sig);
        Skins.remember(cir.getReturnValue().getPlayerUUID(), cir.getReturnValue().getPlayerName(), value, sig);
    }
}
