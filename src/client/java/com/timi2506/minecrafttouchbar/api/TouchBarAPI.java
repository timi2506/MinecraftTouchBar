package com.timi2506.minecrafttouchbar.api;

import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import net.minecraft.client.Minecraft;

/**
 * Public API allowing MinecraftTouchBar built-in features and third-party mods
 * to push interactive Live Activities onto the MacBook Touch Bar.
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

    public static void showLiveActivity(TouchBarLiveActivity activity) {
        LiveActivityManager.showActivity(activity);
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
