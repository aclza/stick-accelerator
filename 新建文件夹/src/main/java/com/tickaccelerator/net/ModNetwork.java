package com.tickaccelerator.net;

import com.tickaccelerator.TickAcceleratorMod;
import com.tickaccelerator.accel.AccelerationManager;
import com.tickaccelerator.accel.ActiveAcceleration;
import com.tickaccelerator.accel.PlayerSettings;
import com.tickaccelerator.accel.PlayerSettings.Target;
import com.tickaccelerator.client.ClientPayloadRegistrar;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "3";

    private ModNetwork() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TickAcceleratorMod.MOD_ID, path);
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            // Kept in a client-only class so a dedicated server never loads screen or renderer classes.
            ClientPayloadRegistrar.register(registrar);
        } else {
            // The dedicated server still registers the types, but never receives these client-bound packets.
            registrar.playToClient(SyncAccelerationsPayload.TYPE, SyncAccelerationsPayload.STREAM_CODEC,
                    (payload, context) -> {
                    });
            registrar.playToClient(OpenUiPayload.TYPE, OpenUiPayload.STREAM_CODEC,
                    (payload, context) -> {
                    });
            registrar.playToClient(UiStatePayload.TYPE, UiStatePayload.STREAM_CODEC,
                    (payload, context) -> {
                    });
        }

        registrar.playToServer(
                SetGearPayload.TYPE,
                SetGearPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPacketHandler.handleSetGear(player, payload);
                    }
                }));
        registrar.playToServer(
                ApplyCurrentPayload.TYPE,
                ApplyCurrentPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPacketHandler.handleApplyCurrent(player);
                    }
                }));
        registrar.playToServer(
                SetCancelModePayload.TYPE,
                SetCancelModePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPacketHandler.handleSetCancelMode(player, payload);
                    }
                }));
        registrar.playToServer(
                ApplyAtPayload.TYPE,
                ApplyAtPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPacketHandler.handleApplyAt(player, payload);
                    }
                }));
        registrar.playToServer(
                CancelAtPayload.TYPE,
                CancelAtPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPacketHandler.handleCancelAt(player, payload);
                    }
                }));
        registrar.playToServer(
                OpenUiRequestPayload.TYPE,
                OpenUiRequestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPacketHandler.handleOpenUiRequest(player);
                    }
                }));
    }

    public static List<SyncedAcceleration> buildSyncEntries(MinecraftServer server) {
        List<SyncedAcceleration> entries = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            long gameTime = level.getGameTime();
            for (Map.Entry<BlockPos, ActiveAcceleration> entry : AccelerationManager.entriesFor(level).entrySet()) {
                if (entry.getValue().isActive(gameTime)) {
                    entries.add(new SyncedAcceleration(
                            level.dimension().location(),
                            entry.getKey().immutable(),
                            entry.getValue().multiplier(),
                            entry.getValue().endGameTime()));
                }
            }
        }
        return entries;
    }

    public static UiState buildUiState(ServerPlayer player) {
        int multiplierIndex = PlayerSettings.getMultiplierIndex(player);
        int durationIndex = PlayerSettings.getDurationIndex(player);
        boolean cancelMode = AccelerationManager.isCancelMode(player);
        Optional<Target> selected = PlayerSettings.getTarget(player);
        if (selected.isEmpty()) {
            return new UiState(multiplierIndex, durationIndex, cancelMode, false, null, null, false, 0, 0L, "");
        }

        Target target = selected.get();
        ServerLevel level = player.server.getLevel(target.dimension());
        if (level == null) {
            return new UiState(multiplierIndex, durationIndex, cancelMode, false, null, null, false, 0, 0L, "");
        }

        String blockKey = "";
        if (level.isLoaded(target.pos())) {
            BlockEntity blockEntity = level.getBlockEntity(target.pos());
            if (blockEntity == null || blockEntity.isRemoved()) {
                // The machine was broken (or replaced): forget this selection so the UI reflects reality.
                PlayerSettings.clearTarget(player);
                return new UiState(multiplierIndex, durationIndex, cancelMode, false, null, null, false, 0, 0L, "");
            }
            blockKey = blockEntity.getBlockState().getBlock().getDescriptionId();
        }

        ActiveAcceleration active = AccelerationManager.entriesFor(level).get(target.pos());
        boolean targetActive = active != null && active.isActive(level.getGameTime());
        return new UiState(
                multiplierIndex,
                durationIndex,
                cancelMode,
                true,
                target.dimension().location(),
                target.pos(),
                targetActive,
                targetActive ? active.multiplier() : 0,
                targetActive ? active.endGameTime() : 0L,
                blockKey);
    }

    public static void sendOpenUi(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenUiPayload(buildUiState(player)));
    }

    public static void sendUiState(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new UiStatePayload(buildUiState(player)));
    }

    public static void sendAccelerationSync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player,
                new SyncAccelerationsPayload(buildSyncEntries(player.server)));
    }

    /**
     * Sends the overlay snapshot and refreshed UI state to everyone. Called after any change to active accelerations.
     */
    public static void syncAll(MinecraftServer server) {
        SyncAccelerationsPayload sync = new SyncAccelerationsPayload(buildSyncEntries(server));
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            PacketDistributor.sendToPlayer(player, sync);
        }
        for (ServerPlayer player : players) {
            sendUiState(player);
        }
    }

    public static void sendSetGear(int kind, int index) {
        sendToServer(new SetGearPayload(kind, index));
    }

    public static void sendApplyCurrent() {
        sendToServer(ApplyCurrentPayload.INSTANCE);
    }

    public static void sendSetCancelMode(boolean active) {
        sendToServer(new SetCancelModePayload(active));
    }

    public static void sendApplyAt(BlockPos pos) {
        sendToServer(new ApplyAtPayload(pos));
    }

    public static void sendCancelAt(BlockPos pos) {
        sendToServer(new CancelAtPayload(pos));
    }

    public static void sendOpenUiRequest() {
        sendToServer(OpenUiRequestPayload.INSTANCE);
    }

    private static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }
}
