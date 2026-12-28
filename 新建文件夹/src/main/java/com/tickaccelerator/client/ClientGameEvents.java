package com.tickaccelerator.client;

import com.tickaccelerator.TickAcceleratorMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = TickAcceleratorMod.MOD_ID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        // AFTER_LEVEL is declared by NeoForge but not dispatched by the 1.21.1 vanilla level renderer.
        // AFTER_WEATHER is the last level stage that is reliably fired before the GUI is drawn.
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            AccelerationOverlayRenderer.render(event);
        }
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (!event.getItemStack().is(Items.STICK)) {
            return;
        }
        event.getToolTip().add(Component.translatable("tooltip.tickaccelerator.stick.1")
                .withStyle(ChatFormatting.GOLD));
        event.getToolTip().add(Component.translatable("tooltip.tickaccelerator.stick.2")
                .withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable("tooltip.tickaccelerator.stick.3")
                .withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable("tooltip.tickaccelerator.stick.4")
                .withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientAccelerationCache.clear();
        ClientCancelMode.clear();
    }
}
