package com.timi2506.minecrafttouchbar.api;

import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.plugin.CustomControlRegistry;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * Public API allowing MinecraftTouchBar built-in features and third-party mods
 * to push interactive Live Activities and register custom controls on the MacBook Touch Bar.
 */
public final class TouchBarAPI {
    private static final TouchBarAPI INSTANCE = new TouchBarAPI();

    private TouchBarAPI() {
    }

    public static TouchBarAPI getInstance() {
        return INSTANCE;
    }

    public static void registerPlugin(MinecraftTouchBarPlugin plugin) {
        LiveActivityManager.registerPlugin(plugin, "external", "External Plugin");
    }

    // -------------------------------------------------------------------------
    // Live Activities (Expanded & Minimized)
    // -------------------------------------------------------------------------

    public static void showLiveActivity(TouchBarLiveActivity activity) {
        LiveActivityManager.showActivity(activity);
    }

    public static void updateLiveActivity(TouchBarLiveActivity updated) {
        LiveActivityManager.updateActivity(updated);
    }

    public static void updateLiveActivityProgress(String activityId, float progress, String compactLabel, String subtitle) {
        LiveActivityManager.updateProgress(activityId, progress, compactLabel, subtitle);
    }

    public static void minimizeLiveActivity(String activityId) {
        LiveActivityManager.minimizeActivity(activityId);
    }

    public static void expandLiveActivity(String activityId) {
        LiveActivityManager.expandActivity(activityId);
    }

    public static void dismissLiveActivity(String activityId) {
        LiveActivityManager.dismissActivity(activityId);
    }

    public static void dismissAllLiveActivities() {
        LiveActivityManager.dismissAll();
    }

    public static TouchBarLiveActivity getActiveLiveActivity() {
        return LiveActivityManager.getCurrentActivity();
    }

    public static TouchBarLiveActivity getExpandedLiveActivity() {
        return LiveActivityManager.getCurrentActivity();
    }

    public static List<TouchBarLiveActivity> getMinimizedLiveActivities() {
        return LiveActivityManager.getMinimizedActivities();
    }

    // -------------------------------------------------------------------------
    // Custom Touch Bar Controls & Preset Menus
    // -------------------------------------------------------------------------

    public static void registerControl(TouchBarControl control) {
        CustomControlRegistry.register(control);
    }

    public static void unregisterControl(String controlId) {
        CustomControlRegistry.unregister(controlId);
    }

    public static void updateControl(TouchBarControl control) {
        CustomControlRegistry.update(control);
    }

    public static void refreshControl(String controlId) {
        CustomControlRegistry.refresh(controlId);
    }

    public static List<TouchBarControl> getRegisteredControls() {
        return CustomControlRegistry.getAllControls();
    }

    public static void registerPresetMenu(String pluginId, String menuName, String iconItemId, List<String> controlIds) {
        CustomControlRegistry.registerPresetMenu(pluginId, menuName, iconItemId, controlIds);
    }

    // -------------------------------------------------------------------------
    // Per-Item / Per-Plugin Configuration Persistence
    // -------------------------------------------------------------------------

    private static String normalizeItemKey(String controlOrPluginId) {
        if (controlOrPluginId == null) return "";
        String trimmed = controlOrPluginId.trim();
        if (trimmed.isEmpty() || trimmed.contains(":")) {
            return trimmed;
        }
        return "plugin:" + trimmed;
    }

    public static boolean getControlBooleanOption(String controlId, String optionKey, boolean defaultValue) {
        return ModConfig.get().getItemBooleanOption(normalizeItemKey(controlId), optionKey, defaultValue);
    }

    public static int getControlIntOption(String controlId, String optionKey, int defaultValue) {
        return ModConfig.get().getItemIntOption(normalizeItemKey(controlId), optionKey, defaultValue);
    }

    public static String getControlStringOption(String controlId, String optionKey, String defaultValue) {
        return ModConfig.get().getItemOption(normalizeItemKey(controlId), optionKey, defaultValue);
    }

    public static void setControlOption(String controlId, String optionKey, Object value) {
        String key = normalizeItemKey(controlId);
        ModConfig.get().setItemOption(key, optionKey, value != null ? value.toString() : "");
        CustomControlRegistry.refresh(controlId);
    }

    /**
     * Convenience helper for plugins to send a command (prefixed with '/') or chat message
     * safely on the Minecraft client thread.
     */
    public static void sendPlayerCommand(String commandOrChat) {
        if (commandOrChat == null || commandOrChat.trim().isEmpty()) {
            return;
        }
        String trimmed = commandOrChat.trim();
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null && mc.getConnection() != null) {
                if (trimmed.startsWith("/")) {
                    mc.getConnection().sendCommand(trimmed.substring(1));
                } else {
                    mc.getConnection().sendChat(trimmed);
                }
            }
        });
    }
}
