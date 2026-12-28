package com.tickaccelerator.event;

import com.tickaccelerator.TickAcceleratorMod;
import com.tickaccelerator.accel.AccelerationManager;
import com.tickaccelerator.net.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Game-bus events that keep server-side acceleration data in sync.
 *
 * <p>This class is deliberately active on both the integrated server (client dist) and a dedicated server,
 * because singleplayer also needs the server-side logic. Individual callbacks still guard on the logical side.</p>
 */
@EventBusSubscriber(
        modid = TickAcceleratorMod.MOD_ID,
        value = {Dist.CLIENT, Dist.DEDICATED_SERVER})
public final class ServerGameEvents {
    private ServerGameEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        AccelerationManager.tickAccelerations(event.getServer());
        if (AccelerationManager.cleanup(event.getServer())) {
            ModNetwork.syncAll(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.sendAccelerationSync(player);
            ModNetwork.sendUiState(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AccelerationManager.removeCancelMode(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            AccelerationManager.onLevelLoad(level);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            AccelerationManager.onLevelUnload(level);
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        AccelerationManager.onServerStarted(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AccelerationManager.clearRuntime();
    }
}
