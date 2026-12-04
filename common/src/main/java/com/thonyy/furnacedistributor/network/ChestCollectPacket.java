package com.thonyy.furnacedistributor.network;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.logic.CollectionManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Collect from the area into the linked chest first. A separate packet keeps {@link CollectPacket}'s format stable. */
public record ChestCollectPacket(BlockPos pos1, BlockPos pos2, BlockPos chest) {
    public static final PacketCodec<ChestCollectPacket> STREAM_CODEC = new PacketCodec<>(
            new ResourceLocation(FurnaceDistributor.MOD_ID, "chest_collect"),
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos1());
                buffer.writeBlockPos(packet.pos2());
                buffer.writeBlockPos(packet.chest());
            },
            buffer -> new ChestCollectPacket(buffer.readBlockPos(), buffer.readBlockPos(), buffer.readBlockPos()));

    public static void handle(ChestCollectPacket packet, NetworkManager.PacketContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            CollectionManager.collect(player, packet.pos1(), packet.pos2(), packet.chest());
        }
    }
}
