package io.github.chakyl.cobblemonfarmers.event;

import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.blockentity.renderer.*;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.screen.*;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.minecraft.client.resources.model.ModelResourceLocation;

public class ClientEvents {


    @EventBusSubscriber(modid = CobblemonFarmers.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void registerScreens(RegisterMenuScreensEvent event) {
            event.register(CobblemonFarmersRegistery.MenuRegistry.CRAFT_STATION.get(), CraftStationScreen::new);
            event.register(CobblemonFarmersRegistery.MenuRegistry.MYSTERY_MINE.get(), MysteryMineScreen::new);
            event.register(CobblemonFarmersRegistery.MenuRegistry.GARDENING_STATION.get(), GardeningStationScreen::new);
            event.register(CobblemonFarmersRegistery.MenuRegistry.RANCHING_STATION.get(), RanchingStationScreen::new);
            event.register(CobblemonFarmersRegistery.MenuRegistry.CRYSTAL_BALL.get(), CrystalBallScreen::new);
            event.register(CobblemonFarmersRegistery.MenuRegistry.ENERGY_PYLON.get(), EnergyPylonScreen::new);
        }

        @SubscribeEvent
        public static void registerBER(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(CobblemonFarmersRegistery.BlockEntityRegistry.CRAFT_STATION.get(), CraftStationBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(CobblemonFarmersRegistery.BlockEntityRegistry.MYSTERY_MINE.get(), MysteryMineBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(CobblemonFarmersRegistery.BlockEntityRegistry.GARDENING_STATION.get(), GardeningStationBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(CobblemonFarmersRegistery.BlockEntityRegistry.RANCHING_STATION.get(), RanchingStationBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(CobblemonFarmersRegistery.BlockEntityRegistry.CRYSTAL_BALL.get(), CrystalBallBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(CobblemonFarmersRegistery.BlockEntityRegistry.ENERGY_PYLON.get(), EnergyPylonBlockEntityRenderer::new);
        }
        public static final ModelResourceLocation CRYSTAL_BALL_BALL = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CobblemonFarmers.MODID, "block/crystal_ball_ball"));

        @SubscribeEvent
        public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
            event.register(CRYSTAL_BALL_BALL);
        }
    }
}