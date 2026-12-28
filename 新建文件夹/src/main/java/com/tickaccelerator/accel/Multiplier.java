package com.tickaccelerator.accel;

/**
 * The acceleration multipliers offered by the stick's control panel.
 */
public enum Multiplier {
    X32(32),
    X64(64),
    X128(128),
    X256(256),
    X1024(1024);

    public static final Multiplier[] VALUES = values();

    private final int factor;

    Multiplier(int factor) {
        this.factor = factor;
    }

    public int factor() {
        return this.factor;
    }

    public String label() {
        return this.factor + "x";
    }

    public static Multiplier byIndex(int index) {
        if (index < 0 || index >= VALUES.length) {
            return X32;
        }
        return VALUES[index];
    }

    /**
     * @return the multiplier with this factor, or {@code null} if the factor is unknown
     */
    public static Multiplier byFactor(int factor) {
        for (Multiplier multiplier : VALUES) {
            if (multiplier.factor == factor) {
                return multiplier;
            }
        }
        return null;
    }

    public static int indexOfFactor(int factor) {
        for (int i = 0; i < VALUES.length; i++) {
            if (VALUES[i].factor == factor) {
                return i;
            }
        }
        return -1;
    }
}
