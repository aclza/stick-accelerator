package com.tickaccelerator.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Full snapshot of every active acceleration. It is sent after any change and on player login.
 */
public record SyncAccelerationsPayload(List<SyncedAcceleration> entries) implements CustomPacketPayload {
    public static final Type<SyncAccelerationsPayload> TYPE =
            new Type<>(ModNetwork.id("sync_accelerations"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAccelerationsPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeVarInt(payload.entries.size());
                        for (SyncedAcceleration entry : payload.entries) {
                            entry.write(buffer);
                        }
                    },
                    buffer -> {
                        int count = buffer.readVarInt();
                        if (count < 0 || count > 65536) {
                            throw new io.netty.handler.codec.DecoderException("Invalid acceleration count: " + count);
                        }
                        List<SyncedAcceleration> entries = new ArrayList<>(count);
                        for (int i = 0; i < count; i++) {
                            entries.add(SyncedAcceleration.read(buffer));
                        }
                        return new SyncAccelerationsPayload(List.copyOf(entries));
                    });

    @Override
    public Type<SyncAccelerationsPayload> type() {
        return TYPE;
    }
}
