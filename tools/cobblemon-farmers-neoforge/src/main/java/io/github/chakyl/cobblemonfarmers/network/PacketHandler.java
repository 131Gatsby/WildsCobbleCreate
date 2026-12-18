package io.github.chakyl.cobblemonfarmers.network;

import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class PacketHandler {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ServerBoundSwapPriorityPacket.TYPE, ServerBoundSwapPriorityPacket.STREAM_CODEC, ServerBoundSwapPriorityPacket::handle);
    }

    public static void sendToServer(CustomPacketPayload message) {
        PacketDistributor.sendToServer(message);
    }
}
