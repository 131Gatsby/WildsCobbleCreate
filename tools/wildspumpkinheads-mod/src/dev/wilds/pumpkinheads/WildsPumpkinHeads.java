package dev.wilds.pumpkinheads;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;

/**
 * Chipped's carved pumpkin and jack o'lantern variants work like the vanilla carved pumpkin on the head:
 * endermen do not get angry when the wearer looks at them. (Their head-slot model rotation is fixed by the
 * item model overrides in this mod's assets.)
 */
@Mod("wildspumpkinheads")
@EventBusSubscriber(modid = "wildspumpkinheads")
public class WildsPumpkinHeads {
    public static boolean isFaceBlock(ItemStack s) {
        if (s.isEmpty()) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals("chipped")
                && (id.getPath().endsWith("_carved_pumpkin") || id.getPath().endsWith("_jack_o_lantern"));
    }

    @SubscribeEvent
    public static void onAnger(EnderManAngerEvent e) {
        if (isFaceBlock(e.getPlayer().getItemBySlot(EquipmentSlot.HEAD))) e.setCanceled(true);
    }
}
