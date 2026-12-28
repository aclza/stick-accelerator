package com.tickaccelerator.client;

import com.tickaccelerator.accel.ActiveAcceleration;
import com.tickaccelerator.accel.Multiplier;
import com.tickaccelerator.net.SyncAccelerationsPayload;
import com.tickaccelerator.net.SyncedAcceleration;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client-side mirror of the server's active accelerations, grouped by dimension.
 */
public final class ClientAccelerationCache {
    private static final Map<ResourceLocation, Map<BlockPos, ActiveAcceleration>> BY_DIMENSION = new HashMap<>();

    private ClientAccelerationCache() {
    }

    public static void replaceAll(SyncAccelerationsPayload payload) {
        Map<ResourceLocation, Map<BlockPos, ActiveAcceleration>> replacement = new HashMap<>();
        for (SyncedAcceleration entry : payload.entries()) {
            if (Multiplier.byFactor(entry.multiplier()) == null) {
                continue;
            }
            replacement.computeIfAbsent(entry.dimension(), ignored -> new LinkedHashMap<>())
                    .put(entry.pos().immutable(), new ActiveAcceleration(entry.multiplier(), entry.endGameTime()));
        }
        BY_DIMENSION.clear();
        BY_DIMENSION.putAll(replacement);
    }

    public static Map<BlockPos, ActiveAcceleration> forDimension(ResourceLocation dimension) {
        return BY_DIMENSION.getOrDefault(dimension, Collections.emptyMap());
    }

    public static void clear() {
        BY_DIMENSION.clear();
    }
}
