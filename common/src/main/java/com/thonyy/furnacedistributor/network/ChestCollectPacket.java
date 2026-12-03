package com.thonyy.furnacedistributor.network;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.logic.CollectionManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Collect from the area into the linked chest first. A separate packet keeps {@link CollectPacket}'s format stable. */
public record ChestCollectPacket(BlockPos pos1, BlockPos pos2, BlockPos chest) implements CustomPacketPayload {
    public static final Type<ChestCollectPacket> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(FurnaceDistributor.MOD_ID, "chest_collect"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChestCollectPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ChestCollectPacket::pos1,
            BlockPos.STREAM_CODEC, ChestCollectPacket::pos2,
            BlockPos.STREAM_CODEC, ChestCollectPacket::chest,
            ChestCollectPacket::new);

    @Override public Type<ChestCollectPacket> type() { return TYPE; }

    public static void handle(ChestCollectPacket packet, NetworkManager.PacketContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            CollectionManager.collect(player, packet.pos1(), packet.pos2(), packet.chest());
        }
    }
}
