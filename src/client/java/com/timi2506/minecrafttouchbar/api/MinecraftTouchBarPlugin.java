package com.timi2506.minecrafttouchbar.api;

import net.minecraft.client.gui.screens.Screen;

import java.util.List;

/**
 * Entrypoint interface for MinecraftTouchBar plugins.
 * Third-party Fabric mods can register an implementation under the
 * {@code "minecrafttouchbar"} entrypoint in their {@code fabric.mod.json}
 * or register dynamically via {@link TouchBarAPI#registerPlugin(MinecraftTouchBarPlugin)}.
 */
public interface MinecraftTouchBarPlugin {
    /**
     * Unique plugin identifier, e.g. {@code "mymod:party_invites"}.
     */
    String getPluginId();

    /**
     * Human-readable name displayed in the Touch Bar Plugins manager.
     */
    default String getPluginName() {
        return getPluginId();
    }

    /**
     * Short description displayed in the Touch Bar Plugins manager.
     */
    default String getPluginDescription() {
        return "Provides custom Touch Bar Live Activities.";
    }

    /**
     * Called once on client initialization when MinecraftTouchBar discovers this plugin.
     */
    void onInitializeTouchBar(TouchBarAPI api);

    /**
     * Optional per-plugin configuration options shown when clicking the settings cog on this plugin.
     */
    default List<TouchBarControlOption> getOptions() {
        return List.of();
    }

    /**
     * Whether this plugin provides a custom Fabric {@link Screen} for advanced configuration.
     */
    default boolean hasConfigScreen() {
        return false;
    }

    /**
     * Optional custom configuration {@link Screen} opened from the plugin's settings cog.
     */
    default Screen createConfigScreen(Screen parent) {
        return null;
    }

    /**
     * Returns true if this plugin exposes either declarative options or a custom config screen.
     */
    default boolean hasConfig() {
        return !getOptions().isEmpty() || hasConfigScreen();
    }
}
