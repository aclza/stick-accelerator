package com.tickaccelerator.client;

import com.tickaccelerator.net.OpenUiPayload;
import com.tickaccelerator.net.SyncAccelerationsPayload;
import com.tickaccelerator.net.UiStatePayload;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Client-only payload handler registration. Only reachable when {@code FMLEnvironment.dist == Dist.CLIENT}.
 */
public final class ClientPayloadRegistrar {
    private ClientPayloadRegistrar() {
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(
                SyncAccelerationsPayload.TYPE,
                SyncAccelerationsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientPacketHandler.handleSync(payload)));
        registrar.playToClient(
                OpenUiPayload.TYPE,
                OpenUiPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientPacketHandler.handleOpenUi(payload)));
        registrar.playToClient(
                UiStatePayload.TYPE,
                UiStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientPacketHandler.handleUiState(payload)));
    }
}
