package com.tickaccelerator.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: remove acceleration from the machine the player is currently aiming at.
 */
public record CancelAtPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<CancelAtPayload> TYPE = new Type<>(ModNetwork.id("cancel_at"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CancelAtPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeBlockPos(payload.pos),
                    buffer -> new CancelAtPayload(buffer.readBlockPos()));

    @Override
    public Type<CancelAtPayload> type() {
        return TYPE;
    }
}
