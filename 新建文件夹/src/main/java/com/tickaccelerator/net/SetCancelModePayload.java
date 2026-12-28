package com.tickaccelerator.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: the player selected (or exited) the cancel-selection mode in the control panel.
 */
public record SetCancelModePayload(boolean active) implements CustomPacketPayload {
    public static final Type<SetCancelModePayload> TYPE = new Type<>(ModNetwork.id("set_cancel_mode"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetCancelModePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeBoolean(payload.active),
                    buffer -> new SetCancelModePayload(buffer.readBoolean()));

    @Override
    public Type<SetCancelModePayload> type() {
        return TYPE;
    }
}
