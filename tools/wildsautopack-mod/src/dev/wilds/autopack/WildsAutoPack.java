package dev.wilds.autopack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.Locale;

/**
 * Marks WildLands servers as "accept server resource packs" when the player logs in, so the vanilla client downloads and
 * applies the pack the server sends (a moment after join) without showing the prompt. Works for server-list joins and
 * quick-play/join-on-launch alike. Other servers are untouched.
 */
@Mod(value = "wildsautopack", dist = Dist.CLIENT)
@EventBusSubscriber(modid = "wildsautopack", value = Dist.CLIENT)
public class WildsAutoPack {
    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) {
        ServerData sd = Minecraft.getInstance().getCurrentServer();
        if (sd == null || sd.ip == null || !isWilds(sd.ip)) return;
        // The client fixes its pack policy at connect time (ConnectScreen), so also allow packs for this connection now.
        boolean wasPrompt = sd.getResourcePackStatus() != ServerData.ServerPackStatus.ENABLED;
        sd.setResourcePackStatus(ServerData.ServerPackStatus.ENABLED);
        Minecraft.getInstance().getDownloadedPackSource().allowServerPacks();
        System.out.println("[wildsautopack] auto-accepting server resource pack for " + sd.ip + (wasPrompt ? " (was not enabled)" : ""));
    }

    static boolean isWilds(String addr) {
        String a = addr.toLowerCase(Locale.ROOT).trim();
        String host = a; String port = "";
        int c = a.lastIndexOf(':');
        if (c > 0 && a.indexOf(':') == c) { host = a.substring(0, c); port = a.substring(c + 1); }
        if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        if (host.equals("wilds.dev") || host.endsWith(".wilds.dev")) return true;
        return (host.equals("127.0.0.1") || host.equals("localhost")) && port.equals("25999"); // staging
    }
}
