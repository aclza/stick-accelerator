package com.tickaccelerator.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: accelerate the machine the player is currently aiming at.
 */
public record ApplyAtPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<ApplyAtPayload> TYPE = new Type<>(ModNetwork.id("apply_at"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApplyAtPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeBlockPos(payload.pos),
                    buffer -> new ApplyAtPayload(buffer.readBlockPos()));

    @Override
    public Type<ApplyAtPayload> type() {
        return TYPE;
    }
}
