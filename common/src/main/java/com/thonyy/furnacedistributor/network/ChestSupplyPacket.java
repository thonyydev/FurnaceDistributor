package com.thonyy.furnacedistributor.network;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.logic.DistributionManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Intent only: fill the area's furnaces from the linked chest. The server validates everything again. */
public record ChestSupplyPacket(BlockPos pos1, BlockPos pos2, BlockPos chest, ResourceLocation dimension) {
    public static final PacketCodec<ChestSupplyPacket> STREAM_CODEC = new PacketCodec<>(
            new ResourceLocation(FurnaceDistributor.MOD_ID, "chest_supply"),
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos1());
                buffer.writeBlockPos(packet.pos2());
                buffer.writeBlockPos(packet.chest());
                buffer.writeUtf(packet.dimension().toString(), 256);
            }, buffer -> new ChestSupplyPacket(buffer.readBlockPos(), buffer.readBlockPos(), buffer.readBlockPos(),
                    new ResourceLocation(buffer.readUtf(256))));

    public static void handle(ChestSupplyPacket packet, NetworkManager.PacketContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            DistributionManager.supplyFromContainer(player, packet.pos1(), packet.pos2(), packet.chest(), packet.dimension());
        }
    }
}
