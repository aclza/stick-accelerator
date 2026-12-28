package com.tickaccelerator.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Everything the control panel needs to draw itself.
 *
 * <p>Designed for {@code null} safety: dimension, position and block key are only present when
 * {@link #hasTarget()} is true.</p>
 */
public record UiState(
        int multiplierIndex,
        int durationIndex,
        boolean cancelMode,
        boolean hasTarget,
        ResourceLocation targetDimension,
        BlockPos targetPos,
        boolean targetActive,
        int activeMultiplier,
        long targetEndGameTime,
        String targetBlockKey) {

    public static UiState initial() {
        return new UiState(0, 0, false, false, null, null, false, 0, 0L, "");
    }

    public UiState withMultiplierIndex(int index) {
        return new UiState(index, this.durationIndex, this.cancelMode, this.hasTarget, this.targetDimension, this.targetPos,
                this.targetActive, this.activeMultiplier, this.targetEndGameTime, this.targetBlockKey);
    }

    public UiState withDurationIndex(int index) {
        return new UiState(this.multiplierIndex, index, this.cancelMode, this.hasTarget, this.targetDimension, this.targetPos,
                this.targetActive, this.activeMultiplier, this.targetEndGameTime, this.targetBlockKey);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.multiplierIndex);
        buffer.writeVarInt(this.durationIndex);
        buffer.writeBoolean(this.cancelMode);
        buffer.writeBoolean(this.hasTarget);
        if (this.hasTarget) {
            buffer.writeResourceLocation(this.targetDimension);
            buffer.writeBlockPos(this.targetPos);
            buffer.writeUtf(this.targetBlockKey, 256);
            buffer.writeBoolean(this.targetActive);
            if (this.targetActive) {
                buffer.writeVarInt(this.activeMultiplier);
                buffer.writeVarLong(this.targetEndGameTime);
            }
        }
    }

    public static UiState read(FriendlyByteBuf buffer) {
        int multiplierIndex = buffer.readVarInt();
        int durationIndex = buffer.readVarInt();
        boolean cancelMode = buffer.readBoolean();
        boolean hasTarget = buffer.readBoolean();
        if (!hasTarget) {
            return new UiState(multiplierIndex, durationIndex, cancelMode, false, null, null, false, 0, 0L, "");
        }

        ResourceLocation dimension = buffer.readResourceLocation();
        BlockPos pos = buffer.readBlockPos();
        String blockKey = buffer.readUtf(256);
        boolean targetActive = buffer.readBoolean();
        int activeMultiplier = targetActive ? buffer.readVarInt() : 0;
        long endGameTime = targetActive ? buffer.readVarLong() : 0L;
        return new UiState(multiplierIndex, durationIndex, cancelMode, true, dimension, pos, targetActive,
                activeMultiplier, endGameTime, blockKey);
    }
}
