package com.thonyy.furnacedistributor.network;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.logic.CollectionManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record CollectPacket(
        BlockPos pos1,
        BlockPos pos2
) {

    public static final PacketCodec<CollectPacket> STREAM_CODEC = new PacketCodec<>(
            new ResourceLocation(FurnaceDistributor.MOD_ID, "collect"),
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos1());
                buffer.writeBlockPos(packet.pos2());
            },
            buffer -> new CollectPacket(buffer.readBlockPos(), buffer.readBlockPos()));

    public static void handle(
            CollectPacket packet,
            NetworkManager.PacketContext context
    ) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return;
        }

        CollectionManager.collect(
                player,
                packet.pos1(),
                packet.pos2()
        );
    }
}
