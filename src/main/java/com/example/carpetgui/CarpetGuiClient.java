package com.example.carpetgui;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class CarpetGuiClient implements ClientModInitializer {
    public static KeyBinding openGuiKey;
    public static KeyBinding radialMenuKey;

    @Override
    public void onInitializeClient() {
        HandledScreens.register(CarpetGuiCommon.MOB_INVENTORY_SCREEN_HANDLER, GenericContainerScreen::new);
        SubchunkBorderRenderer.register();
        PortalItems.register();
        CarpetGuiScreen.prewarmAsync();
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.carpetgui.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.carpetgui"
        ));
        radialMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.carpetgui.radial",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "category.carpetgui"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new CarpetGuiScreen());
                }
            }
            while (radialMenuKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new RadialMenuScreen(radialMenuKey));
                }
            }
        });
    }
}
