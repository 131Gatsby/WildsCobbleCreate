package dev.wilds.bedrevive;

import com.cartoonishvillain.incapacitated.events.AbstractedIncapacitation;
import com.cartoonishvillain.incapacitated.platform.Services;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A downed player can right-click any bed to get back up, once per cooldown. */
@Mod("wildsbedrevive")
@EventBusSubscriber(modid = "wildsbedrevive")
public class WildsBedRevive {
    static final Map<UUID, Long> LAST = new HashMap<>();
    static long cooldownSeconds = 600;
    static long configRead = -1;

    static void loadConfig() {
        long now = System.currentTimeMillis();
        if (configRead > 0 && now - configRead < 5000) return;
        configRead = now;
        Path p = FMLPaths.CONFIGDIR.get().resolve("wildsbedrevive.json");
        try {
            if (!Files.exists(p)) {
                Files.writeString(p, "{\n  \"cooldownSeconds\": 600\n}\n");
            }
            String s = Files.readString(p);
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"cooldownSeconds\"\\s*:\\s*(\\d+)").matcher(s);
            if (m.find()) cooldownSeconds = Long.parseLong(m.group(1));
        } catch (Exception ignored) {
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (!(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof BedBlock)) return;
        boolean downed;
        try {
            downed = Services.PLATFORM.getPlayerData(p).isIncapacitated();
        } catch (Throwable t) {
            return;
        }
        if (!downed) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        loadConfig();
        long now = p.serverLevel().getGameTime();
        Long last = LAST.get(p.getUUID());
        long wait = last == null ? 0 : (last + cooldownSeconds * 20) - now;
        if (wait > 0) {
            p.displayClientMessage(Component.literal("You can pull yourself up from a bed again in " + ((wait + 19) / 20) + " seconds."), true);
            return;
        }
        LAST.put(p.getUUID(), now);
        AbstractedIncapacitation.revive(p, p);
        p.displayClientMessage(Component.literal("You pull yourself up using the bed."), true);
    }
}
