package com.thonyy.furnacedistributor.network;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.logic.DistributionManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record DistributePacket(
        BlockPos pos1,
        BlockPos pos2
) {

    public static final PacketCodec<DistributePacket> STREAM_CODEC = new PacketCodec<>(
            new ResourceLocation(FurnaceDistributor.MOD_ID, "distribute"),
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos1());
                buffer.writeBlockPos(packet.pos2());
            },
            buffer -> new DistributePacket(buffer.readBlockPos(), buffer.readBlockPos()));

    public static void handle(
            DistributePacket packet,
            NetworkManager.PacketContext context
    ) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return;
        }

        DistributionManager.distribute(
                player,
                packet.pos1(),
                packet.pos2()
        );
    }
}
