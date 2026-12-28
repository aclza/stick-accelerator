package com.tickaccelerator.accel;

import net.minecraft.network.chat.Component;

/**
 * How long an acceleration stays active. Durations are measured in server game ticks (20 ticks = 1 second).
 */
public enum DurationOption {
    S30(600, "duration.tickaccelerator.30s"),
    S60(1200, "duration.tickaccelerator.60s"),
    PERMANENT(-1, "duration.tickaccelerator.permanent");

    public static final DurationOption[] VALUES = values();

    private final int ticks;
    private final String translationKey;

    DurationOption(int ticks, String translationKey) {
        this.ticks = ticks;
        this.translationKey = translationKey;
    }

    public int ticks() {
        return this.ticks;
    }

    public boolean isPermanent() {
        return this.ticks < 0;
    }

    public Component label() {
        return Component.translatable(this.translationKey);
    }

    public static DurationOption byIndex(int index) {
        if (index < 0 || index >= VALUES.length) {
            return S30;
        }
        return VALUES[index];
    }
}
