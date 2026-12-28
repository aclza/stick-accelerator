package com.tickaccelerator.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ApplyCurrentPayload() implements CustomPacketPayload {
    public static final ApplyCurrentPayload INSTANCE = new ApplyCurrentPayload();

    public static final Type<ApplyCurrentPayload> TYPE = new Type<>(ModNetwork.id("apply_current"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApplyCurrentPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<ApplyCurrentPayload> type() {
        return TYPE;
    }
}
