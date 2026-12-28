package com.tickaccelerator.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Refreshes an already-open control panel after a gear change, apply, cancel, expiry or offline change.
 */
public record UiStatePayload(UiState state) implements CustomPacketPayload {
    public static final Type<UiStatePayload> TYPE = new Type<>(ModNetwork.id("ui_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UiStatePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> payload.state.write(buffer),
                    buffer -> new UiStatePayload(UiState.read(buffer)));

    @Override
    public Type<UiStatePayload> type() {
        return TYPE;
    }
}
