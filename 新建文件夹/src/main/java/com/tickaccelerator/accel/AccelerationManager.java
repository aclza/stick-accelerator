package com.tickaccelerator.accel;

import com.tickaccelerator.accel.PlayerSettings.Target;
import com.tickaccelerator.compat.Ae2Compat;
import com.tickaccelerator.net.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side owner of all active accelerations.
 *
 * <p>Every server tick the block entity ticker obtained from the target's current block state is called extra times.
 * Optionally, AE2 grid tickables bound to the target are called through the public AE2 API as well. This avoids
 * depending on the vanilla ticker-wrapper list (some performance mods create wrappers whose position is temporarily
 * invalid) and lets AE machines be accelerated without any hard dependency on AE2.</p>
 */
public final class AccelerationManager {
    private static final Map<ServerLevel, LevelAccelerationData> RUNTIME = new IdentityHashMap<>();
    private static final Set<UUID> CANCEL_MODE = new HashSet<>();

    private AccelerationManager() {
    }

    private static LevelAccelerationData dataInternal(ServerLevel level) {
        LevelAccelerationData data = RUNTIME.get(level);
        if (data == null) {
            data = LevelAccelerationData.get(level);
            RUNTIME.put(level, data);
        }
        return data;
    }

    /**
     * Live per-level acceleration map. Also lazily resolves the saved data if the load event was missed.
     */
    public static Map<BlockPos, ActiveAcceleration> entriesFor(ServerLevel level) {
        return dataInternal(level).entries();
    }

    public static void onLevelLoad(ServerLevel level) {
        RUNTIME.put(level, LevelAccelerationData.get(level));
    }

    public static void onLevelUnload(ServerLevel level) {
        RUNTIME.remove(level);
    }

    public static void onServerStarted(MinecraftServer server) {
        RUNTIME.clear();
        CANCEL_MODE.clear();
        for (ServerLevel level : server.getAllLevels()) {
            dataInternal(level);
        }
    }

    public static void clearRuntime() {
        RUNTIME.clear();
        CANCEL_MODE.clear();
    }

    private static boolean hasAe2() {
        return ModList.get().isLoaded("ae2");
    }

    /**
     * @return whether the current block at {@code pos} has a server-side block entity ticker or an AE2 grid tickable
     */
    private static boolean hasUsableTicker(ServerLevel level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null || blockEntity.isRemoved()) {
            return false;
        }

        BlockState state = blockEntity.getBlockState();
        if (state.getTicker(level, blockEntity.getType()) != null) {
            return true;
        }
        return hasAe2() && Ae2Compat.hasGridTickable(level, pos, blockEntity);
    }

    private static ActiveAcceleration createAcceleration(ServerLevel level, Multiplier multiplier, DurationOption duration) {
        long endGameTime = duration.isPermanent() ? -1L : level.getGameTime() + duration.ticks();
        return new ActiveAcceleration(multiplier.factor(), endGameTime);
    }

    /**
     * Applies the player's selected gear to the block that was just sneak-right-clicked.
     *
     * @return whether an acceleration was added or replaced
     */
    public static boolean applyToBlock(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player.serverLevel() != level) {
            return false;
        }
        if (!hasUsableTicker(level, pos)) {
            player.displayClientMessage(Component.translatable("message.tickaccelerator.not_a_machine"), true);
            return false;
        }

        Multiplier multiplier = Multiplier.byIndex(PlayerSettings.getMultiplierIndex(player));
        DurationOption duration = DurationOption.byIndex(PlayerSettings.getDurationIndex(player));
        dataInternal(level).put(pos, createAcceleration(level, multiplier, duration));
        PlayerSettings.setTarget(player, level.dimension(), pos);
        player.displayClientMessage(
                Component.translatable("message.tickaccelerator.applied", multiplier.label(), duration.label()), true);
        return true;
    }

    /**
     * Re-applies the player's currently selected gear to their selected machine.
     */
    public static boolean applyCurrent(ServerPlayer player) {
        Optional<Target> selected = PlayerSettings.getTarget(player);
        if (selected.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.tickaccelerator.no_current_machine"), true);
            return false;
        }

        Target target = selected.get();
        ServerLevel level = player.server.getLevel(target.dimension());
        if (level == null || !level.isLoaded(target.pos())) {
            player.displayClientMessage(Component.translatable("message.tickaccelerator.chunk_unloaded"), true);
            return false;
        }
        if (!hasUsableTicker(level, target.pos())) {
            player.displayClientMessage(Component.translatable("message.tickaccelerator.not_a_machine"), true);
            return false;
        }

        Multiplier multiplier = Multiplier.byIndex(PlayerSettings.getMultiplierIndex(player));
        DurationOption duration = DurationOption.byIndex(PlayerSettings.getDurationIndex(player));
        dataInternal(level).put(target.pos(), createAcceleration(level, multiplier, duration));
        player.displayClientMessage(
                Component.translatable("message.tickaccelerator.applied", multiplier.label(), duration.label()), true);
        return true;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Per-player "cancel mode": after selecting it in the UI, every clicked machine has its acceleration removed.
    // The mode persists until the player turns it off from the panel (or leaves the server).
    // ------------------------------------------------------------------------------------------------------------

    public static boolean isCancelMode(ServerPlayer player) {
        return CANCEL_MODE.contains(player.getUUID());
    }

    public static void setCancelMode(ServerPlayer player, boolean active) {
        boolean changed = active ? CANCEL_MODE.add(player.getUUID()) : CANCEL_MODE.remove(player.getUUID());
        if (!changed) {
            return;
        }
        player.displayClientMessage(
                Component.translatable(active
                        ? "message.tickaccelerator.cancel_mode_on"
                        : "message.tickaccelerator.cancel_mode_off"), true);
    }

    public static void removeCancelMode(UUID playerId) {
        CANCEL_MODE.remove(playerId);
    }

    /**
     * Handles a click on a machine while the player is in cancel mode. The mode stays active after the click so the
     * player can remove the acceleration from several machines without reopening the panel.
     */
    public static void cancelAt(ServerPlayer player, ServerLevel level, BlockPos pos) {
        boolean removed = dataInternal(level).remove(pos);

        if (removed) {
            player.displayClientMessage(Component.translatable("message.tickaccelerator.removed"), true);
            ModNetwork.syncAll(player.server);
        } else {
            player.displayClientMessage(Component.translatable("message.tickaccelerator.no_active_effect"), true);
            ModNetwork.sendUiState(player);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Extra ticking
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Called once at the end of every server tick, after the vanilla level tick. Vanilla has already ticked every
     * machine once, so the ticker is invoked {@code multiplier - 1} additional times. AE grid tickables are not part of
     * that normal pass; they receive {@code multiplier} extra calls, matching common AE acceleration implementations.
     */
    public static void tickAccelerations(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            Map<BlockPos, ActiveAcceleration> entries = dataInternal(level).entries();
            if (entries.isEmpty() || !level.tickRateManager().runsNormally()) {
                continue;
            }

            long gameTime = level.getGameTime();
            for (Map.Entry<BlockPos, ActiveAcceleration> entry : entries.entrySet()) {
                ActiveAcceleration acceleration = entry.getValue();
                if (!acceleration.isActive(gameTime)) {
                    continue;
                }

                BlockPos pos = entry.getKey();
                if (!level.isLoaded(pos) || !level.shouldTickBlocksAt(pos)) {
                    continue;
                }
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity == null || blockEntity.isRemoved()) {
                    continue;
                }

                tickTarget(level, pos, blockEntity, blockEntity.getBlockState(), acceleration.multiplier());
            }
        }
    }

    private static void tickTarget(ServerLevel level, BlockPos pos, BlockEntity blockEntity, BlockState state,
                                   int multiplier) {
        BlockEntityTicker<BlockEntity> ticker = tickerFor(level, state, blockEntity);
        if (ticker != null) {
            for (int i = 0; i < multiplier - 1; i++) {
                if (blockEntity.isRemoved() || blockEntity.getBlockState() != state) {
                    break;
                }
                ticker.tick(level, pos, state, blockEntity);
            }
        }

        if (blockEntity.isRemoved() || blockEntity.getBlockState() != state) {
            return;
        }
        if (hasAe2()) {
            Ae2Compat.tickExtra(level, pos, blockEntity, state, multiplier);
        }
    }

    @SuppressWarnings("unchecked")
    private static BlockEntityTicker<BlockEntity> tickerFor(ServerLevel level, BlockState state,
                                                            BlockEntity blockEntity) {
        BlockEntityTicker<?> ticker = state.getTicker(level, blockEntity.getType());
        return (BlockEntityTicker<BlockEntity>) ticker;
    }

    /**
     * Removes expired effects and effects whose machine no longer exists.
     *
     * @return whether anything changed and clients need a new sync
     */
    public static boolean cleanup(MinecraftServer server) {
        boolean anyChanged = false;
        for (ServerLevel level : server.getAllLevels()) {
            LevelAccelerationData data = dataInternal(level);
            if (data.entries().isEmpty()) {
                continue;
            }

            boolean changed = false;
            long gameTime = level.getGameTime();
            Iterator<Map.Entry<BlockPos, ActiveAcceleration>> iterator = data.entries().entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<BlockPos, ActiveAcceleration> entry = iterator.next();
                if (!entry.getValue().isActive(gameTime)) {
                    iterator.remove();
                    changed = true;
                    continue;
                }
                BlockPos pos = entry.getKey();
                if (level.isLoaded(pos)) {
                    BlockEntity blockEntity = level.getBlockEntity(pos);
                    if (blockEntity == null || blockEntity.isRemoved()) {
                        iterator.remove();
                        changed = true;
                    }
                }
            }

            if (changed) {
                data.setDirty();
                anyChanged = true;
            }
        }
        return anyChanged;
    }
}
