package com.tickaccelerator.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * One entry sent to clients for the floating overlay.
 *
 * @param dimension   dimension id the machine is in
 * @param pos         machine position
 * @param multiplier  active multiplier
 * @param endGameTime absolute end time, or {@code -1} for a permanent effect
 */
public record SyncedAcceleration(ResourceLocation dimension, BlockPos pos, int multiplier, long endGameTime) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(this.dimension);
        buffer.writeBlockPos(this.pos);
        buffer.writeVarInt(this.multiplier);
        buffer.writeVarLong(this.endGameTime);
    }

    public static SyncedAcceleration read(FriendlyByteBuf buffer) {
        return new SyncedAcceleration(
                buffer.readResourceLocation(),
                buffer.readBlockPos(),
                buffer.readVarInt(),
                buffer.readVarLong());
    }
}
