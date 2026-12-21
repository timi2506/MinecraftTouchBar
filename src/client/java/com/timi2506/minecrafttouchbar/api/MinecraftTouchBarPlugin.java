package com.timi2506.minecrafttouchbar.api;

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
}
