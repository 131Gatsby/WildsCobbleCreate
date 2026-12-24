package dev.wilds.waystonedowned;

import com.cartoonishvillain.incapacitated.platform.Services;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

/** Waystones (blocks, warp stones, scrolls, inventory button) do nothing while the player is downed. */
@Mod("wildswaystonedowned")
@EventBusSubscriber(modid = "wildswaystonedowned")
public class WildsWaystoneDowned {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTeleport(WaystoneTeleportEvent.Pre e) {
        Entity ent = e.getContext().getEntity();
        if (!(ent instanceof ServerPlayer p)) return;
        boolean downed;
        try {
            downed = Services.PLATFORM.getPlayerData(p).isIncapacitated();
        } catch (Throwable t) {
            return;
        }
        if (!downed) return;
        e.setCanceled(true);
        p.displayClientMessage(Component.literal("You can't use waystones while downed."), true);
    }
}
