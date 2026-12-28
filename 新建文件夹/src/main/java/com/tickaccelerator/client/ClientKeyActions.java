package com.tickaccelerator.client;

import com.tickaccelerator.TickAcceleratorMod;
import com.tickaccelerator.net.ModNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * Translates the configurable key mappings into the mod's context-sensitive actions.
 *
 * <p>The three mappings all default to right mouse, so the legacy "sneak + right-click air" and
 * "right-click a machine" gestures keep working. Context decides which action a click means:
 * in cancel mode a right-click on a machine cancels; otherwise a right-click on a machine applies;
 * looking at air while sneaking opens the panel. Left-click is deliberately not part of any default
 * mapping anymore. The vanilla use/attack input is suppressed by {@link #onInteractionKey} when a mod
 * action handles it, so no machine GUI or block breaking is triggered by the same click.</p>
 */
@EventBusSubscriber(modid = TickAcceleratorMod.MOD_ID, value = Dist.CLIENT)
public final class ClientKeyActions {
    private ClientKeyActions() {
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!event.isUseItem() && !event.isAttack()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.screen != null) {
            return;
        }
        if (player.isSpectator() || !player.getMainHandItem().is(Items.STICK)) {
            return;
        }

        HitResult hitResult = minecraft.hitResult;
        boolean air = isAir(hitResult);
        BlockPos target = blockTarget(hitResult);

        boolean defaultOpenGesture = ModKeyMappings.usesDefaultOpenGesture();
        boolean openHandled = sameKey(ModKeyMappings.OPEN_UI, event.getKeyMapping())
                && (defaultOpenGesture ? air && player.isShiftKeyDown() : true);
        if (openHandled) {
            event.setCanceled(true);
            return;
        }

        if (target == null) {
            return;
        }
        if (ClientCancelMode.isActive()) {
            if (sameKey(ModKeyMappings.CANCEL, event.getKeyMapping())) {
                event.setCanceled(true);
            }
        } else if (sameKey(ModKeyMappings.APPLY, event.getKeyMapping())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        // Always drain the click queue, even outside gameplay, so stale clicks cannot fire later.
        boolean open = ModKeyMappings.OPEN_UI.consumeClick();
        boolean apply = ModKeyMappings.APPLY.consumeClick();
        boolean cancel = ModKeyMappings.CANCEL.consumeClick();
        if (!open && !apply && !cancel) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.screen != null || minecraft.gameMode == null) {
            return;
        }
        if (player.isSpectator() || player.isUsingItem() || !player.getMainHandItem().is(Items.STICK)) {
            return;
        }

        HitResult hitResult = minecraft.hitResult;
        boolean air = isAir(hitResult);
        BlockPos target = blockTarget(hitResult);
        boolean sneaking = player.isShiftKeyDown();
        boolean openReady = open
                && (ModKeyMappings.usesDefaultOpenGesture() ? air && sneaking : true);

        if (ClientCancelMode.isActive()) {
            if (cancel && target != null) {
                ModNetwork.sendCancelAt(target);
            } else if (openReady) {
                ModNetwork.sendOpenUiRequest();
            }
            return;
        }

        if (apply && target != null) {
            ModNetwork.sendApplyAt(target);
        } else if (openReady) {
            ModNetwork.sendOpenUiRequest();
        }
    }

    private static boolean sameKey(KeyMapping action, KeyMapping vanilla) {
        return action.getKey().equals(vanilla.getKey());
    }

    private static boolean isAir(HitResult hitResult) {
        return hitResult == null || hitResult.getType() == HitResult.Type.MISS;
    }

    private static BlockPos blockTarget(HitResult hitResult) {
        if (hitResult instanceof BlockHitResult blockHitResult
                && hitResult.getType() == HitResult.Type.BLOCK) {
            return blockHitResult.getBlockPos();
        }
        return null;
    }
}
