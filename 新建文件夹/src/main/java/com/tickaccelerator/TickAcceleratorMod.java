package com.tickaccelerator;

import com.tickaccelerator.client.ModKeyMappings;
import com.tickaccelerator.net.ModNetwork;
import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(TickAcceleratorMod.MOD_ID)
public final class TickAcceleratorMod {
    public static final String MOD_ID = "tickaccelerator";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TickAcceleratorMod(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(ModNetwork::register);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ModKeyMappings.register(modEventBus);
        }
        LOGGER.info("Stick Accelerator loaded");
    }
}
