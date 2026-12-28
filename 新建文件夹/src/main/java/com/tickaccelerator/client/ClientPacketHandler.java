package com.tickaccelerator.client;

import com.tickaccelerator.net.OpenUiPayload;
import com.tickaccelerator.net.SyncAccelerationsPayload;
import com.tickaccelerator.net.UiStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Client-only receivers. These are referenced only from payload handlers, which the dedicated server never invokes.
 */
public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    public static void handleSync(SyncAccelerationsPayload payload) {
        ClientAccelerationCache.replaceAll(payload);
    }

    public static void handleOpenUi(OpenUiPayload payload) {
        ClientCancelMode.set(payload.state().cancelMode());
        Minecraft.getInstance().setScreen(new AccelerationScreen(payload.state()));
    }

    public static void handleUiState(UiStatePayload payload) {
        ClientCancelMode.set(payload.state().cancelMode());
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof AccelerationScreen accelerationScreen) {
            accelerationScreen.updateState(payload.state());
        }
    }
}
