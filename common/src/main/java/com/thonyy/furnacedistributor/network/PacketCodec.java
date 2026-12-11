package com.thonyy.furnacedistributor.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** A C2S packet's channel id and wire format. */
public record PacketCodec<T>(ResourceLocation id, BiConsumer<FriendlyByteBuf, T> writer, Function<FriendlyByteBuf, T> reader) {
    public void encode(FriendlyByteBuf buffer, T packet) {
        writer.accept(buffer, packet);
    }

    public T decode(FriendlyByteBuf buffer) {
        return reader.apply(buffer);
    }
}
