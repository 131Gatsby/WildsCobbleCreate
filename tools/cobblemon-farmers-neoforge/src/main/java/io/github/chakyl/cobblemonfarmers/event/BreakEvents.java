package io.github.chakyl.cobblemonfarmers.event;

import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.blockentity.StationBaseBlockEntity;
import io.github.chakyl.cobblemonfarmers.command.SetOwnerCommand;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.tag.CobblemonFarmersTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import static io.github.chakyl.cobblemonfarmers.utils.GeneralUtils.removePublicContract;

@EventBusSubscriber(modid = CobblemonFarmers.MODID)
public class BreakEvents {

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        Level level = (Level) event.getLevel();
        if (event.getState().is(CobblemonFarmersTags.POKEMON_WORKSTATION_BLOCK)) {
            BlockEntity blockEntity = event.getLevel().getBlockEntity(event.getPos());
            if (blockEntity instanceof StationBaseBlockEntity stationBaseBlockEntity) {
                if (stationBaseBlockEntity.hasWorker()) {
                    event.setCanceled(true);
                    player.displayClientMessage(Component.translatable("message.cobblemon_farmers.has_pokemon").setStyle(Style.EMPTY.withColor(TextColor.fromLegacyFormat(ChatFormatting.RED))), false);
                } else if (stationBaseBlockEntity.validateOwner(player)) {
                   if (stationBaseBlockEntity.getPublicContract()) {
                       if (!level.isClientSide()) {
                           removePublicContract(level, player);
                       }
                   }
                } else {
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            double workerAssigned = event.getOriginal().getAttribute(CobblemonFarmersRegistery.AttributeRegistry.WORKERS_ASSIGNED).getValue();
            double workerPermits = event.getOriginal().getAttribute(CobblemonFarmersRegistery.AttributeRegistry.WORKER_PERMITS).getValue();
            double publicContracts = event.getOriginal().getAttribute(CobblemonFarmersRegistery.AttributeRegistry.PUBLIC_CONTRACTS).getValue();
            event.getEntity().getAttribute(CobblemonFarmersRegistery.AttributeRegistry.WORKERS_ASSIGNED).setBaseValue(workerAssigned);
            event.getEntity().getAttribute(CobblemonFarmersRegistery.AttributeRegistry.WORKER_PERMITS).setBaseValue(workerPermits);
            event.getEntity().getAttribute(CobblemonFarmersRegistery.AttributeRegistry.PUBLIC_CONTRACTS).setBaseValue(publicContracts);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SetOwnerCommand.register(event.getDispatcher());
    }
}
