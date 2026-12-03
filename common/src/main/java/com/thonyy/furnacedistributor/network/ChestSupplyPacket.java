package com.thonyy.furnacedistributor.network;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.logic.DistributionManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Intent only: fill the area's furnaces from the linked chest. The server validates everything again. */
public record ChestSupplyPacket(BlockPos pos1, BlockPos pos2, BlockPos chest, Identifier dimension)
        implements CustomPacketPayload {
    public static final Type<ChestSupplyPacket> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(FurnaceDistributor.MOD_ID, "chest_supply"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChestSupplyPacket> STREAM_CODEC = StreamCodec.of(
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos1());
                buffer.writeBlockPos(packet.pos2());
                buffer.writeBlockPos(packet.chest());
                buffer.writeUtf(packet.dimension().toString(), 256);
            }, buffer -> new ChestSupplyPacket(buffer.readBlockPos(), buffer.readBlockPos(), buffer.readBlockPos(),
                    Identifier.parse(buffer.readUtf(256))));

    @Override public Type<ChestSupplyPacket> type() { return TYPE; }

    public static void handle(ChestSupplyPacket packet, NetworkManager.PacketContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            DistributionManager.supplyFromContainer(player, packet.pos1(), packet.pos2(), packet.chest(), packet.dimension());
        }
    }
}
