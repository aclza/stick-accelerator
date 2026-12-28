package com.tickaccelerator.client;

/**
 * Client-side copy of the player's one-shot cancel-selection mode. Kept in sync by UI state packets so block click
 * prediction can be suppressed even while the control panel is closed.
 */
public final class ClientCancelMode {
    private static volatile boolean active;

    private ClientCancelMode() {
    }

    public static boolean isActive() {
        return active;
    }

    public static void set(boolean value) {
        active = value;
    }

    public static void clear() {
        active = false;
    }
}
