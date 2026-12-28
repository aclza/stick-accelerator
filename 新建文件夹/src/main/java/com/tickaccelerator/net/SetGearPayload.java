package com.tickaccelerator.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server gear selection. {@code kind} is 0 for multiplier and 1 for duration.
 */
public record SetGearPayload(int kind, int index) implements CustomPacketPayload {
    public static final int KIND_MULTIPLIER = 0;
    public static final int KIND_DURATION = 1;

    public static final Type<SetGearPayload> TYPE = new Type<>(ModNetwork.id("set_gear"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetGearPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeVarInt(payload.kind);
                        buffer.writeVarInt(payload.index);
                    },
                    buffer -> new SetGearPayload(buffer.readVarInt(), buffer.readVarInt()));

    @Override
    public Type<SetGearPayload> type() {
        return TYPE;
    }
}
