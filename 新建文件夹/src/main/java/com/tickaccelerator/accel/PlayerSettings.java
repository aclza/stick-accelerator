package com.tickaccelerator.accel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Per-player state, stored in NeoForge's persistent player data so it survives relogging.
 */
public final class PlayerSettings {
    private static final String ROOT = "tickaccelerator";
    private static final String MULTIPLIER_INDEX = "multiplier_index";
    private static final String DURATION_INDEX = "duration_index";
    private static final String HAS_TARGET = "has_target";
    private static final String TARGET_DIMENSION = "target_dimension";
    private static final String TARGET_X = "target_x";
    private static final String TARGET_Y = "target_y";
    private static final String TARGET_Z = "target_z";

    public record Target(ResourceKey<Level> dimension, BlockPos pos) {
    }

    private PlayerSettings() {
    }

    private static CompoundTag root(Player player) {
        return player.getPersistentData().getCompound(ROOT);
    }

    private static void saveRoot(Player player, CompoundTag root) {
        player.getPersistentData().put(ROOT, root);
    }

    public static int getMultiplierIndex(Player player) {
        int index = root(player).getInt(MULTIPLIER_INDEX);
        return index < 0 || index >= Multiplier.VALUES.length ? 0 : index;
    }

    public static int getDurationIndex(Player player) {
        int index = root(player).getInt(DURATION_INDEX);
        return index < 0 || index >= DurationOption.VALUES.length ? 0 : index;
    }

    public static void setMultiplierIndex(Player player, int index) {
        CompoundTag root = root(player);
        root.putInt(MULTIPLIER_INDEX, index);
        saveRoot(player, root);
    }

    public static void setDurationIndex(Player player, int index) {
        CompoundTag root = root(player);
        root.putInt(DURATION_INDEX, index);
        saveRoot(player, root);
    }

    public static Optional<Target> getTarget(Player player) {
        CompoundTag root = root(player);
        if (!root.getBoolean(HAS_TARGET)) {
            return Optional.empty();
        }
        ResourceLocation dimensionId = ResourceLocation.tryParse(root.getString(TARGET_DIMENSION));
        if (dimensionId == null
                || !root.contains(TARGET_X, Tag.TAG_INT)
                || !root.contains(TARGET_Y, Tag.TAG_INT)
                || !root.contains(TARGET_Z, Tag.TAG_INT)) {
            return Optional.empty();
        }
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
        BlockPos pos = new BlockPos(root.getInt(TARGET_X), root.getInt(TARGET_Y), root.getInt(TARGET_Z));
        return Optional.of(new Target(dimension, pos));
    }

    public static void setTarget(Player player, ResourceKey<Level> dimension, BlockPos pos) {
        CompoundTag root = root(player);
        root.putBoolean(HAS_TARGET, true);
        root.putString(TARGET_DIMENSION, dimension.location().toString());
        root.putInt(TARGET_X, pos.getX());
        root.putInt(TARGET_Y, pos.getY());
        root.putInt(TARGET_Z, pos.getZ());
        saveRoot(player, root);
    }

    public static void clearTarget(Player player) {
        CompoundTag root = root(player);
        root.putBoolean(HAS_TARGET, false);
        root.remove(TARGET_DIMENSION);
        root.remove(TARGET_X);
        root.remove(TARGET_Y);
        root.remove(TARGET_Z);
        saveRoot(player, root);
    }
}
