package com.tickaccelerator.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Client key bindings. Defaults preserve the stick interaction the mod has always used:
 * sneak + right-click air opens the panel, and right-clicking a machine applies/cancels acceleration.
 */
public final class ModKeyMappings {
    public static final String CATEGORY = "key.categories.tickaccelerator";

    public static final KeyMapping OPEN_UI = new KeyMapping(
            "key.tickaccelerator.open_ui", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, CATEGORY);
    public static final KeyMapping APPLY = new KeyMapping(
            "key.tickaccelerator.apply", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, CATEGORY);
    public static final KeyMapping CANCEL = new KeyMapping(
            "key.tickaccelerator.cancel", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, CATEGORY);

    private ModKeyMappings() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModKeyMappings::onRegisterKeyMappings);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_UI);
        event.register(APPLY);
        event.register(CANCEL);
    }

    /**
     * The default open gesture is sneak + right-click air with the stick. That context is needed because right-click
     * is also the default apply/cancel key. Once the open binding is changed to another key, it can open the panel
     * directly while holding the stick.
     */
    public static boolean usesDefaultOpenGesture() {
        return OPEN_UI.getKey().equals(OPEN_UI.getDefaultKey());
    }
}
