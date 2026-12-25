package com.timi2506.minecrafttouchbar.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

public class MinecraftTouchBarClient implements ClientModInitializer {
    private static KeyMapping configKey;
    private static boolean pendingOpenConfigScreen = false;

    @Override
    public void onInitializeClient() {
        MinecraftTouchBar.LOGGER.info("Initializing MinecraftTouchBar client");

        // Load configuration
        ModConfig.load();

        // Register configuration key mapping (Default: K)
        configKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.minecrafttouchbar.config",
                McCompat.KEY_K,
                KeyMapping.Category.MISC
        ));

        // Initialize native Touch Bar manager
        TouchBarManager.init();

        // Register /touchbar client command (opens config without needing Mod Menu)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(LiteralArgumentBuilder.<FabricClientCommandSource>literal("touchbar")
                        .executes(context -> {
                            pendingOpenConfigScreen = true;
                            return 1;
                        }))
        );

        // Register client tick event
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (pendingOpenConfigScreen) {
                pendingOpenConfigScreen = false;
                McCompat.setScreen(client, ModConfig.createConfigScreen(null));
            }
            while (configKey.consumeClick()) {
                McCompat.setScreen(client, ModConfig.createConfigScreen(McCompat.getScreen(client)));
            }
            TouchBarManager.tick(client);
        });

    }
}
