package com.thonyy.furnacedistributor.network;

import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;

public final class ModNetworking {

    public static void register() {
        receive(BulkDistributePacket.STREAM_CODEC, BulkDistributePacket::handle);
        receive(DistributePacket.STREAM_CODEC, DistributePacket::handle);
        receive(ChestCollectPacket.STREAM_CODEC, ChestCollectPacket::handle);
        receive(ChestSupplyPacket.STREAM_CODEC, ChestSupplyPacket::handle);
        receive(CollectPacket.STREAM_CODEC, CollectPacket::handle);
    }

    /** Decodes on the network thread, then handles on the server thread. */
    private static <T> void receive(PacketCodec<T> codec, BiConsumer<T, NetworkManager.PacketContext> handler) {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, codec.id(), (buffer, context) -> {
            T packet = codec.decode(buffer);
            context.queue(() -> handler.accept(packet, context));
        });
    }

    @Environment(EnvType.CLIENT)
    private static <T> void send(PacketCodec<T> codec, T packet) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        codec.encode(buffer, packet);
        NetworkManager.sendToServer(codec.id(), buffer);
    }

    @Environment(EnvType.CLIENT)
    public static void sendBulk(BulkDistributePacket packet) {
        send(BulkDistributePacket.STREAM_CODEC, packet);
    }

    @Environment(EnvType.CLIENT)
    public static void sendDistribute(DistributePacket packet) {
        send(DistributePacket.STREAM_CODEC, packet);
    }

    @Environment(EnvType.CLIENT)
    public static void sendCollect(CollectPacket packet) {
        send(CollectPacket.STREAM_CODEC, packet);
    }

    @Environment(EnvType.CLIENT)
    public static void sendChestCollect(ChestCollectPacket packet) {
        send(ChestCollectPacket.STREAM_CODEC, packet);
    }

    @Environment(EnvType.CLIENT)
    public static void sendChestSupply(ChestSupplyPacket packet) {
        send(ChestSupplyPacket.STREAM_CODEC, packet);
    }

    private ModNetworking() {
    }
}
