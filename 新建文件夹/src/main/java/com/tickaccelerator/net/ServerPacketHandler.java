package com.tickaccelerator.net;

import com.tickaccelerator.accel.AccelerationManager;
import com.tickaccelerator.accel.DurationOption;
import com.tickaccelerator.accel.Multiplier;
import com.tickaccelerator.accel.PlayerSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * Handles the client -> server packets that drive the control panel. Every index is validated here.
 */
public final class ServerPacketHandler {
    private ServerPacketHandler() {
    }

    public static void handleSetGear(ServerPlayer player, SetGearPayload payload) {
        if (payload.kind() == SetGearPayload.KIND_MULTIPLIER
                && payload.index() >= 0 && payload.index() < Multiplier.VALUES.length) {
            PlayerSettings.setMultiplierIndex(player, payload.index());
        } else if (payload.kind() == SetGearPayload.KIND_DURATION
                && payload.index() >= 0 && payload.index() < DurationOption.VALUES.length) {
            PlayerSettings.setDurationIndex(player, payload.index());
        }
        ModNetwork.sendUiState(player);
    }

    public static void handleApplyCurrent(ServerPlayer player) {
        boolean changed = AccelerationManager.applyCurrent(player);
        if (changed) {
            ModNetwork.syncAll(player.server);
        } else {
            ModNetwork.sendUiState(player);
        }
    }

    public static void handleSetCancelMode(ServerPlayer player, SetCancelModePayload payload) {
        AccelerationManager.setCancelMode(player, payload.active());
        ModNetwork.sendUiState(player);
    }

    public static void handleApplyAt(ServerPlayer player, ApplyAtPayload payload) {
        if (!canUseStickOn(player, payload.pos()) || AccelerationManager.isCancelMode(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (AccelerationManager.applyToBlock(player, level, payload.pos())) {
            ModNetwork.syncAll(player.server);
        } else {
            ModNetwork.sendUiState(player);
        }
    }

    public static void handleCancelAt(ServerPlayer player, CancelAtPayload payload) {
        if (!canUseStickOn(player, payload.pos()) || !AccelerationManager.isCancelMode(player)) {
            return;
        }
        AccelerationManager.cancelAt(player, player.serverLevel(), payload.pos());
    }

    public static void handleOpenUiRequest(ServerPlayer player) {
        if (player.isSpectator() || !holdsStick(player)) {
            return;
        }
        ModNetwork.sendOpenUi(player);
    }

    private static boolean holdsStick(ServerPlayer player) {
        return player.getMainHandItem().is(Items.STICK);
    }

    private static boolean canUseStickOn(ServerPlayer player, BlockPos pos) {
        return !player.isSpectator()
                && holdsStick(player)
                && player.serverLevel().isLoaded(pos)
                && player.canInteractWithBlock(pos, 1.0D);
    }
}
