package io.github.chakyl.cobblemonfarmers.network;

import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.screen.AbstractWorkerMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ServerBoundSwapPriorityPacket implements CustomPacketPayload {
    public static final Type<ServerBoundSwapPriorityPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CobblemonFarmers.MODID, "swap_priority"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerBoundSwapPriorityPacket> STREAM_CODEC = StreamCodec.unit(new ServerBoundSwapPriorityPacket());

    public ServerBoundSwapPriorityPacket() {
    }

    // StreamCodec.unit() encode requires value equality with its single instance
    @Override
    public boolean equals(Object o) {
        return o instanceof ServerBoundSwapPriorityPacket;
    }

    @Override
    public int hashCode() {
        return 1;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            if (player.containerMenu instanceof AbstractWorkerMenu menu && menu.stillValid(player)) {
                menu.setPrioritySwapped();
                menu.broadcastChanges();
            }
        }
    }
}
