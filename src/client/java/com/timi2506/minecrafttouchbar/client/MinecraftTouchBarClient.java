package com.timi2506.minecrafttouchbar.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class MinecraftTouchBarClient implements ClientModInitializer {
    private static KeyMapping configKey;

    @Override
    public void onInitializeClient() {
        MinecraftTouchBar.LOGGER.info("Initializing MinecraftTouchBar client");

        // Load configuration
        ModConfig.load();

        // Register configuration key mapping (Default: K)
        configKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.minecrafttouchbar.config",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                KeyMapping.Category.MISC
        ));

        // Initialize native Touch Bar manager
        TouchBarManager.init();

        // Register client tick event
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (configKey.consumeClick()) {
                client.gui.setScreen(ModConfig.createConfigScreen(client.gui.screen()));
            }
            TouchBarManager.tick(client);
        });

    }
}
