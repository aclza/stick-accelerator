package com.tickaccelerator.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: the player used the "open panel" key binding.
 */
public record OpenUiRequestPayload() implements CustomPacketPayload {
    public static final OpenUiRequestPayload INSTANCE = new OpenUiRequestPayload();

    public static final Type<OpenUiRequestPayload> TYPE = new Type<>(ModNetwork.id("open_ui_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenUiRequestPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<OpenUiRequestPayload> type() {
        return TYPE;
    }
}
