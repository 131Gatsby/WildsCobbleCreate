package io.github.chakyl.cobblemonfarmers.event;

import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.network.PacketHandler;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class CommonEvents {
    @EventBusSubscriber(modid = CobblemonFarmers.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static class ModBus {
        @SubscribeEvent
        public static void onCommonSetup(final FMLCommonSetupEvent event) {
            // GROWTH_EDITION_INSTALLED stays false: the optional Sturdy Farmland - Growth Edition integration has no 1.21.1 build.
        }

        @SubscribeEvent
        public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
            PacketHandler.register(event);
        }

        @SubscribeEvent
        public static void registerCapabilities(final RegisterCapabilitiesEvent event) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CobblemonFarmersRegistery.BlockEntityRegistry.CRAFT_STATION.get(), (be, side) -> be.getItemHandler(side));
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CobblemonFarmersRegistery.BlockEntityRegistry.GARDENING_STATION.get(), (be, side) -> be.getItemHandler(side));
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CobblemonFarmersRegistery.BlockEntityRegistry.MYSTERY_MINE.get(), (be, side) -> be.getItemHandler(side));
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CobblemonFarmersRegistery.BlockEntityRegistry.RANCHING_STATION.get(), (be, side) -> be.getItemHandler(side));
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CobblemonFarmersRegistery.BlockEntityRegistry.CRYSTAL_BALL.get(), (be, side) -> be.getItemHandler(side));
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CobblemonFarmersRegistery.BlockEntityRegistry.ENERGY_PYLON.get(), (be, side) -> be.getItemHandler(side));
        }

        @SubscribeEvent
        public static void setAttributes(final EntityAttributeModificationEvent event) {
            event.add(EntityType.PLAYER, CobblemonFarmersRegistery.AttributeRegistry.WORKERS_ASSIGNED);
            event.add(EntityType.PLAYER, CobblemonFarmersRegistery.AttributeRegistry.WORKER_CAP);
            event.add(EntityType.PLAYER, CobblemonFarmersRegistery.AttributeRegistry.WORKER_PERMITS);
            event.add(EntityType.PLAYER, CobblemonFarmersRegistery.AttributeRegistry.PUBLIC_CONTRACTS);
        }
    }
}
