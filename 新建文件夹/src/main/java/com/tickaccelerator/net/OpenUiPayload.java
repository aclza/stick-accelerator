package com.tickaccelerator.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Tells the client to open the control panel. The initial state is included so the panel can render immediately.
 */
public record OpenUiPayload(UiState state) implements CustomPacketPayload {
    public static final Type<OpenUiPayload> TYPE = new Type<>(ModNetwork.id("open_ui"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenUiPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> payload.state.write(buffer),
                    buffer -> new OpenUiPayload(UiState.read(buffer)));

    @Override
    public Type<OpenUiPayload> type() {
        return TYPE;
    }
}
