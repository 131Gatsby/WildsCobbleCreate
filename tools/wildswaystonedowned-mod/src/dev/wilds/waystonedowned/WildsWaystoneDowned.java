package dev.wilds.waystonedowned;

import com.cartoonishvillain.incapacitated.platform.Services;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Set;

/**
 * While a player is downed (Incapacitated mod) they cannot escape: waystones (blocks, warp stones, scrolls,
 * inventory button), self-teleport commands (Essentials /home /spawn /tpa /back ...), ender pearls and chorus fruit.
 * Chat, reviving and operator teleports (/tp, /tphere) are untouched.
 */
@Mod("wildswaystonedowned")
@EventBusSubscriber(modid = "wildswaystonedowned")
public class WildsWaystoneDowned {
    /** Commands a downed player may not run (first word, lowercase, without any "plugin:" prefix or slash). */
    static final Set<String> BLOCKED_COMMANDS = Set.of(
            "home", "homes", "ehome", "ehomes", "h", "spawn", "espawn", "back", "eback", "return", "ereturn", "dback", "edback",
            "tpa", "etpa", "tpask", "etpask", "call", "ecall", "tpahere", "etpahere", "tpaall", "etpaall",
            "tpaccept", "etpaccept", "tpyes", "etpyes", "tpr", "etpr", "tprandom", "etprandom", "rtp", "wild", "ewild",
            "warp", "ewarp", "warps", "ewarps", "tpo", "etpo", "tppos", "etppos", "tpacancel", "etpacancel",
            "tptoggle", "etptoggle", "top", "etop", "jump", "ejump", "bed", "ebed", "tpdeny", "etpdeny", "tpno", "etpno",
            "wp", "waystone", "waystones");

    static boolean downed(Entity ent) {
        if (!(ent instanceof ServerPlayer p)) return false;
        try {
            return Services.PLATFORM.getPlayerData(p).isIncapacitated();
        } catch (Throwable t) {
            return false;
        }
    }

    static void say(Entity ent, String s, boolean overlay) {
        if (ent instanceof Player p) p.displayClientMessage(Component.literal(s), overlay);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onWaystone(WaystoneTeleportEvent.Pre e) {
        Entity ent = e.getContext().getEntity();
        if (!downed(ent)) return;
        e.setCanceled(true);
        say(ent, "You can't use waystones while downed.", true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCommand(CommandEvent e) {
        Entity ent = e.getParseResults().getContext().getSource().getEntity();
        if (!downed(ent)) return;
        String s = e.getParseResults().getReader().getString().trim();
        if (s.startsWith("/")) s = s.substring(1);
        int sp = s.indexOf(' ');
        String name = (sp < 0 ? s : s.substring(0, sp)).toLowerCase();
        int colon = name.indexOf(':');
        if (colon >= 0) name = name.substring(colon + 1);
        if (!BLOCKED_COMMANDS.contains(name)) return;
        e.setCanceled(true);
        say(ent, "You can't teleport while downed.", false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPearlOrChorusTeleport(EntityTeleportEvent e) {
        if (!(e instanceof EntityTeleportEvent.EnderPearl) && !(e instanceof EntityTeleportEvent.ChorusFruit)) return;
        if (!downed(e.getEntity())) return;
        e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUsePearl(PlayerInteractEvent.RightClickItem e) {
        if (!e.getItemStack().is(Items.ENDER_PEARL)) return;
        if (!downed(e.getEntity())) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        say(e.getEntity(), "You can't use ender pearls while downed.", true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEatChorus(LivingEntityUseItemEvent.Start e) {
        if (!e.getItem().is(Items.CHORUS_FRUIT)) return;
        if (!downed(e.getEntity())) return;
        e.setCanceled(true);
        say(e.getEntity(), "You can't eat chorus fruit while downed.", true);
    }
}
