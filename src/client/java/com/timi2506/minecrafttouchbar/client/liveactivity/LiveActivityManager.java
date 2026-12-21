package com.timi2506.minecrafttouchbar.client.liveactivity;

import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import com.timi2506.minecrafttouchbar.api.LiveActivityButton;
import com.timi2506.minecrafttouchbar.api.MinecraftTouchBarPlugin;
import com.timi2506.minecrafttouchbar.api.TouchBarAPI;
import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarBridge;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Manages registered TouchBar plugins, Live Activity priority/queueing,
 * native Touch Bar transitions, timeouts, and interactive button callbacks.
 */
public final class LiveActivityManager {
    public static final class PluginContainerInfo {
        private final MinecraftTouchBarPlugin plugin;
        private final String modId;
        private final String modName;

        public PluginContainerInfo(MinecraftTouchBarPlugin plugin, String modId, String modName) {
            this.plugin = plugin;
            this.modId = modId;
            this.modName = modName;
        }

        public MinecraftTouchBarPlugin getPlugin() {
            return plugin;
        }

        public String getModId() {
            return modId;
        }

        public String getModName() {
            return modName;
        }
    }

    private static boolean initialized = false;
    private static final List<PluginContainerInfo> PLUGINS = new ArrayList<>();
    private static final List<TouchBarLiveActivity> QUEUE = new ArrayList<>();
    private static TouchBarLiveActivity currentActivity = null;
    private static long currentActivityStartMs = 0L;

    private LiveActivityManager() {
    }

    public static void init() {
        if (initialized) return;
        initialized = true;

        List<EntrypointContainer<MinecraftTouchBarPlugin>> containers =
                FabricLoader.getInstance().getEntrypointContainers("minecrafttouchbar", MinecraftTouchBarPlugin.class);

        for (EntrypointContainer<MinecraftTouchBarPlugin> container : containers) {
            try {
                MinecraftTouchBarPlugin plugin = container.getEntrypoint();
                ModContainer provider = container.getProvider();
                String modId = provider.getMetadata().getId();
                String modName = provider.getMetadata().getName();
                registerPlugin(plugin, modId, modName);
            } catch (Throwable t) {
                MinecraftTouchBar.LOGGER.error("Failed to load MinecraftTouchBar plugin entrypoint: " + t.getMessage(), t);
            }
        }
    }

    public static void registerPlugin(MinecraftTouchBarPlugin plugin, String modId, String modName) {
        if (plugin == null || plugin.getPluginId() == null || plugin.getPluginId().isEmpty()) {
            return;
        }
        for (PluginContainerInfo existing : PLUGINS) {
            if (existing.getPlugin().getPluginId().equals(plugin.getPluginId())) {
                return;
            }
        }
        PLUGINS.add(new PluginContainerInfo(plugin, modId != null ? modId : "unknown", modName != null ? modName : "Unknown Mod"));
        try {
            plugin.onInitializeTouchBar(TouchBarAPI.getInstance());
            MinecraftTouchBar.LOGGER.info("Initialized TouchBar plugin '{}' from {}", plugin.getPluginName(), modName);
        } catch (Throwable t) {
            MinecraftTouchBar.LOGGER.error("Error initializing TouchBar plugin '{}': {}", plugin.getPluginId(), t.getMessage(), t);
        }
    }

    public static List<PluginContainerInfo> getRegisteredPlugins() {
        return Collections.unmodifiableList(PLUGINS);
    }

    public static void showActivity(TouchBarLiveActivity activity) {
        if (activity == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && !mc.isSameThread()) {
            mc.execute(() -> showActivityInternal(activity));
        } else {
            showActivityInternal(activity);
        }
    }

    private static void showActivityInternal(TouchBarLiveActivity activity) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled || !cfg.enableLiveActivities) {
            return;
        }
        String pluginId = activity.getPluginId();
        if (pluginId != null && !pluginId.isEmpty() && !cfg.isPluginEnabled(pluginId)) {
            return;
        }

        // Remove any queued duplicate with the same activity ID
        QUEUE.removeIf(queued -> queued.getId().equals(activity.getId()));

        if (currentActivity == null) {
            activateNow(activity);
            return;
        }

        if (currentActivity.getId().equals(activity.getId())) {
            activateNow(activity);
            return;
        }

        if (activity.getPriority().getLevel() >= currentActivity.getPriority().getLevel()) {
            // Re-queue current if it still has remaining life and higher than LOW
            if (currentActivity.getDurationMs() == 0) {
                QUEUE.add(currentActivity);
            }
            activateNow(activity);
        } else {
            QUEUE.add(activity);
            QUEUE.sort(Comparator.comparingInt((TouchBarLiveActivity a) -> a.getPriority().getLevel()).reversed());
        }
    }

    private static void activateNow(TouchBarLiveActivity activity) {
        currentActivity = activity;
        currentActivityStartMs = System.currentTimeMillis();
        pushToNative(activity);
    }

    private static void pushToNative(TouchBarLiveActivity activity) {
        if (!TouchBarBridge.isSupported() || activity == null) {
            return;
        }
        TouchBarBridge.clearLiveActivityButtons();
        for (LiveActivityButton btn : activity.getButtons()) {
            TouchBarBridge.addLiveActivityButton(
                    btn.getId(),
                    btn.getLabel(),
                    btn.getBackgroundColor(),
                    btn.getIconPng()
            );
        }
        TouchBarBridge.showLiveActivity(
                activity.getId(),
                activity.getTitle(),
                activity.getSubtitle(),
                activity.getTitleColor(),
                activity.getSubtitleColor(),
                activity.getBackgroundColor(),
                activity.getFlashColor(),
                activity.getFlashCount(),
                activity.isDismissible(),
                activity.getIconPng()
        );
    }

    public static void tick() {
        if (currentActivity == null) return;

        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled || !cfg.enableLiveActivities) {
            dismissAll();
            return;
        }

        long duration = currentActivity.getDurationMs();
        if (duration > 0 && (System.currentTimeMillis() - currentActivityStartMs) >= duration) {
            advanceOrRestore();
        }
    }

    public static void dismissActivity(String activityId) {
        if (activityId == null) return;
        Minecraft mc = Minecraft.getInstance();
        Runnable work = () -> {
            QUEUE.removeIf(a -> a.getId().equals(activityId));
            if (currentActivity != null && currentActivity.getId().equals(activityId)) {
                Runnable onDismiss = currentActivity.getOnDismiss();
                if (onDismiss != null) {
                    runSafely(onDismiss);
                }
                advanceOrRestore();
            }
        };
        if (mc != null && !mc.isSameThread()) {
            mc.execute(work);
        } else {
            work.run();
        }
    }

    public static void dismissAll() {
        QUEUE.clear();
        if (currentActivity != null) {
            currentActivity = null;
            currentActivityStartMs = 0L;
            if (TouchBarBridge.isSupported()) {
                TouchBarBridge.hideLiveActivity();
            }
            TouchBarManager.onLiveActivityEnded();
        }
    }

    public static void onNativeDismiss() {
        if (currentActivity == null) return;
        Runnable onDismiss = currentActivity.getOnDismiss();
        if (onDismiss != null) {
            runSafely(onDismiss);
        }
        advanceOrRestore();
    }

    public static void onNativeButtonClick(int buttonIndex, String buttonId) {
        if (currentActivity == null) return;
        List<LiveActivityButton> buttons = currentActivity.getButtons();
        LiveActivityButton clicked = null;
        if (buttonIndex >= 0 && buttonIndex < buttons.size()) {
            clicked = buttons.get(buttonIndex);
        } else if (buttonId != null && !buttonId.isEmpty()) {
            for (LiveActivityButton b : buttons) {
                if (buttonId.equals(b.getId())) {
                    clicked = b;
                    break;
                }
            }
        }

        if (clicked != null) {
            if (clicked.getOnClick() != null) {
                runSafely(clicked.getOnClick());
            }
            if (clicked.isCloseOnClick()) {
                advanceOrRestore();
            }
        }
    }

    private static void advanceOrRestore() {
        if (!QUEUE.isEmpty()) {
            TouchBarLiveActivity next = QUEUE.remove(0);
            activateNow(next);
        } else {
            currentActivity = null;
            currentActivityStartMs = 0L;
            if (TouchBarBridge.isSupported()) {
                TouchBarBridge.hideLiveActivity();
            }
            TouchBarManager.onLiveActivityEnded();
        }
    }

    private static void runSafely(Runnable task) {
        try {
            task.run();
        } catch (Throwable t) {
            MinecraftTouchBar.LOGGER.error("Error running LiveActivity callback: " + t.getMessage(), t);
        }
    }

    public static boolean hasActiveActivity() {
        return currentActivity != null;
    }

    public static TouchBarLiveActivity getCurrentActivity() {
        return currentActivity;
    }

    public static long getCurrentActivityStartMs() {
        return currentActivityStartMs;
    }
}
