package dev.wilds.names;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.UsernameCache;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Offline-mode player ids cannot be looked up at Mojang, so tooltips showed "Owner: ???".
 * Remember the names of everyone in the player list in NeoForge's username cache, which the tooltip reads.
 */
@Mod(value = "wildsnames", dist = Dist.CLIENT)
@EventBusSubscriber(modid = "wildsnames", value = Dist.CLIENT)
public class WildsNames {
    static int ticks;
    static boolean failed;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post e) {
        if (failed || ++ticks % 40 != 0) return;
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        try {
            Method set = UsernameCache.class.getDeclaredMethod("setUsername", UUID.class, String.class);
            set.setAccessible(true);
            for (PlayerInfo info : connection.getOnlinePlayers()) {
                UUID id = info.getProfile().getId();
                String name = info.getProfile().getName();
                if (name != null && !name.isEmpty() && !name.equals(UsernameCache.getLastKnownUsername(id))) set.invoke(null, id, name);
            }
        } catch (ReflectiveOperationException ex) {
            failed = true;
        }
    }
}
