package com.tickaccelerator.accel;

/**
 * One active acceleration on a block entity.
 *
 * @param multiplier  the number of times the block entity is ticked per server tick
 * @param endGameTime absolute {@link net.minecraft.world.level.Level#getGameTime()} at which the effect ends,
 *                    or {@code -1} for a permanent effect
 */
public record ActiveAcceleration(int multiplier, long endGameTime) {
    public boolean isPermanent() {
        return this.endGameTime < 0L;
    }

    public boolean isActive(long gameTime) {
        return this.isPermanent() || gameTime < this.endGameTime;
    }

    public long remainingTicks(long gameTime) {
        if (this.isPermanent()) {
            return -1L;
        }
        return Math.max(0L, this.endGameTime - gameTime);
    }
}
