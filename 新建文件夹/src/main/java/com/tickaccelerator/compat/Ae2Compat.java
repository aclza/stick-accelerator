package com.tickaccelerator.compat;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Optional Applied Energistics 2 integration.
 *
 * <p>AE machines usually do their work in an {@link IGridTickable} that is scheduled by AE's own grid tick manager,
 * not through the block entity ticker scanned by vanilla. To accelerate such a machine we resolve its grid node(s)
 * through the public AE2 API and invoke {@link IGridTickable#tickingRequest(IGridNode, int)} extra times. This is the
 * same approach used by established time-acceleration mods for AE2.</p>
 *
 * <p>This class is only loaded when AE2 is installed; every call site is guarded by
 * {@code ModList.get().isLoaded("ae2")}. AE2 is a compile-only dependency of this mod.</p>
 */
public final class Ae2Compat {
    private static final Direction[] DIRECTIONS = Direction.values();

    private Ae2Compat() {
    }

    public static boolean hasGridTickable(Level level, BlockPos pos, BlockEntity blockEntity) {
        return !findEndpoints(level, pos, blockEntity).isEmpty();
    }

    /**
     * Calls AE's tickingRequest for every tickable bound to the machine's in-world grid node(s).
     *
     * @param extraTicks number of extra grid ticks to perform
     */
    public static void tickExtra(Level level, BlockPos pos, BlockEntity blockEntity, BlockState initialState,
                                 int extraTicks) {
        if (extraTicks <= 0) {
            return;
        }
        List<AeEndpoint> endpoints = findEndpoints(level, pos, blockEntity);
        if (endpoints.isEmpty()) {
            return;
        }

        for (int tick = 0; tick < extraTicks; tick++) {
            if (blockEntity.isRemoved() || blockEntity.getBlockState() != initialState) {
                break;
            }

            for (int i = 0; i < endpoints.size(); ) {
                AeEndpoint endpoint = endpoints.get(i);
                try {
                    TickRateModulation modulation = endpoint.tickable().tickingRequest(endpoint.node(), 1);
                    if (modulation == TickRateModulation.SLEEP) {
                        endpoints.remove(i);
                    } else {
                        i++;
                    }
                } catch (RuntimeException | LinkageError ignored) {
                    // A broken or stale node must not abort the whole acceleration tick.
                    endpoints.remove(i);
                }
            }

            if (endpoints.isEmpty()) {
                break;
            }
        }
    }

    private static List<AeEndpoint> findEndpoints(Level level, BlockPos pos, BlockEntity blockEntity) {
        IInWorldGridNodeHost host = findHost(level, pos, blockEntity);
        if (host == null) {
            return List.of();
        }

        Set<IGridNode> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<AeEndpoint> endpoints = new ArrayList<>(2);
        addEndpoint(host, null, seen, endpoints);
        for (Direction direction : DIRECTIONS) {
            addEndpoint(host, direction, seen, endpoints);
        }
        return endpoints;
    }

    private static IInWorldGridNodeHost findHost(Level level, BlockPos pos, BlockEntity blockEntity) {
        try {
            IInWorldGridNodeHost host = GridHelper.getNodeHost(level, pos);
            if (host != null) {
                return host;
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Fall through to the block entity itself.
        }
        return blockEntity instanceof IInWorldGridNodeHost host ? host : null;
    }

    private static void addEndpoint(IInWorldGridNodeHost host, Direction side, Set<IGridNode> seen,
                                    List<AeEndpoint> endpoints) {
        try {
            IGridNode node = host.getGridNode(side);
            if (node == null || !seen.add(node)) {
                return;
            }
            IGridTickable tickable = node.getService(IGridTickable.class);
            if (tickable != null) {
                endpoints.add(new AeEndpoint(node, tickable));
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Ignore hosts/nodes that are still being formed or torn down.
        }
    }

    private record AeEndpoint(IGridNode node, IGridTickable tickable) {
    }
}
