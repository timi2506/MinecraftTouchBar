package com.timi2506.minecrafttouchbar.client.liveactivity;

import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import com.timi2506.minecrafttouchbar.api.LiveActivityButton;
import com.timi2506.minecrafttouchbar.api.LiveActivityProgressStyle;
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
import java.util.Iterator;
import java.util.List;

/**
 * Manages registered TouchBar plugins, expanded &amp; minimized Live Activities (Apple Live Activity style),
 * auto-countdown progress updates, native Touch Bar transitions, and interactive button callbacks.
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

    public static final class ActiveEntry {
        public TouchBarLiveActivity activity;
        public long startMs;
        public long expandedAtMs;
        public float lastSentProgress = -2.0f;
        public String lastSentCompactLabel = null;

        ActiveEntry(TouchBarLiveActivity activity, long startMs) {
            this.activity = activity;
            this.startMs = startMs;
            this.expandedAtMs = startMs;
        }
    }

    private static final int MAX_MINIMIZED_ACTIVITIES = 6;
    private static boolean initialized = false;
    private static final List<PluginContainerInfo> PLUGINS = new ArrayList<>();
    private static final List<ActiveEntry> MINIMIZED_ENTRIES = new ArrayList<>();
    private static ActiveEntry expandedEntry = null;
    private static String currentInitializingModId = null;
    private static String currentInitializingModName = null;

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
        String resolvedModId = modId != null ? modId : "unknown";
        String resolvedModName = modName != null ? modName : "Unknown Mod";
        PLUGINS.add(new PluginContainerInfo(plugin, resolvedModId, resolvedModName));
        String prevModId = currentInitializingModId;
        String prevModName = currentInitializingModName;
        currentInitializingModId = resolvedModId;
        currentInitializingModName = resolvedModName;
        try {
            plugin.onInitializeTouchBar(TouchBarAPI.getInstance());
            MinecraftTouchBar.LOGGER.info("Initialized TouchBar plugin '{}' from {}", plugin.getPluginName(), resolvedModName);
        } catch (Throwable t) {
            MinecraftTouchBar.LOGGER.error("Error initializing TouchBar plugin '{}': {}", plugin.getPluginId(), t.getMessage(), t);
        } finally {
            currentInitializingModId = prevModId;
            currentInitializingModName = prevModName;
        }
    }

    public static String getCurrentInitializingModId() {
        return currentInitializingModId;
    }

    public static String getCurrentInitializingModName() {
        return currentInitializingModName;
    }

    public static PluginContainerInfo getPluginInfo(String pluginId) {
        if (pluginId == null || pluginId.isEmpty()) return null;
        for (PluginContainerInfo info : PLUGINS) {
            if (pluginId.equals(info.getPlugin().getPluginId())) {
                return info;
            }
        }
        return null;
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

        long now = System.currentTimeMillis();

        // Update existing expanded activity with same ID in-place
        if (expandedEntry != null && expandedEntry.activity.getId().equals(activity.getId())) {
            expandedEntry.activity = activity;
            expandedEntry.startMs = now;
            expandedEntry.expandedAtMs = now;
            pushExpandedToNative(expandedEntry);
            return;
        }

        // Check if already in minimized tray
        int existingMinIdx = findMinimizedIndex(activity.getId());
        if (existingMinIdx >= 0) {
            ActiveEntry existingMin = MINIMIZED_ENTRIES.get(existingMinIdx);
            if (activity.isStartMinimized()) {
                existingMin.activity = activity;
                existingMin.startMs = now;
                syncMinimizedTrayToNative();
                return;
            }
            MINIMIZED_ENTRIES.remove(existingMinIdx);
        }

        // Directly place in minimized tray if requested
        if (activity.isStartMinimized() && activity.isMinimizable()) {
            addMinimizedEntry(new ActiveEntry(activity, now));
            syncMinimizedTrayToNative();
            return;
        }

        if (expandedEntry == null) {
            expandedEntry = new ActiveEntry(activity, now);
            syncMinimizedTrayToNative();
            pushExpandedToNative(expandedEntry);
            return;
        }

        if (activity.getPriority().getLevel() >= expandedEntry.activity.getPriority().getLevel()) {
            // Auto-minimize previous expanded activity if it supports minimization
            if (expandedEntry.activity.isMinimizable()) {
                addMinimizedEntry(expandedEntry);
            }
            expandedEntry = new ActiveEntry(activity, now);
            syncMinimizedTrayToNative();
            pushExpandedToNative(expandedEntry);
        } else if (activity.isMinimizable()) {
            addMinimizedEntry(new ActiveEntry(activity, now));
            syncMinimizedTrayToNative();
        }
    }

    public static void updateActivity(TouchBarLiveActivity updated) {
        if (updated == null) return;
        Minecraft mc = Minecraft.getInstance();
        Runnable work = () -> {
            if (expandedEntry != null && expandedEntry.activity.getId().equals(updated.getId())) {
                expandedEntry.activity = updated;
                pushExpandedToNative(expandedEntry);
                return;
            }
            int minIdx = findMinimizedIndex(updated.getId());
            if (minIdx >= 0) {
                MINIMIZED_ENTRIES.get(minIdx).activity = updated;
                syncMinimizedTrayToNative();
                return;
            }
            showActivityInternal(updated);
        };
        if (mc != null && !mc.isSameThread()) {
            mc.execute(work);
        } else {
            work.run();
        }
    }

    public static void updateProgress(String activityId, float progress, String compactLabel, String subtitle) {
        if (activityId == null) return;
        Minecraft mc = Minecraft.getInstance();
        Runnable work = () -> {
            if (expandedEntry != null && expandedEntry.activity.getId().equals(activityId)) {
                expandedEntry.activity = expandedEntry.activity.withProgressUpdate(progress, compactLabel, subtitle);
                if (subtitle != null) {
                    pushExpandedToNative(expandedEntry);
                } else {
                    float effP = getEffectiveProgress(expandedEntry.activity, expandedEntry.startMs);
                    String effLbl = getEffectiveCompactLabel(expandedEntry.activity, expandedEntry.startMs);
                    expandedEntry.lastSentProgress = effP;
                    expandedEntry.lastSentCompactLabel = effLbl;
                    TouchBarBridge.updateLiveActivityProgress(activityId, effP, effLbl);
                }
                return;
            }
            int minIdx = findMinimizedIndex(activityId);
            if (minIdx >= 0) {
                ActiveEntry entry = MINIMIZED_ENTRIES.get(minIdx);
                entry.activity = entry.activity.withProgressUpdate(progress, compactLabel, subtitle);
                float effP = getEffectiveProgress(entry.activity, entry.startMs);
                String effLbl = getEffectiveCompactLabel(entry.activity, entry.startMs);
                entry.lastSentProgress = effP;
                entry.lastSentCompactLabel = effLbl;
                TouchBarBridge.updateLiveActivityProgress(activityId, effP, effLbl);
            }
        };
        if (mc != null && !mc.isSameThread()) {
            mc.execute(work);
        } else {
            work.run();
        }
    }

    public static void minimizeActivity(String activityId) {
        if (activityId == null) return;
        Minecraft mc = Minecraft.getInstance();
        Runnable work = () -> {
            if (expandedEntry != null && expandedEntry.activity.getId().equals(activityId)) {
                minimizeExpandedInternal();
            }
        };
        if (mc != null && !mc.isSameThread()) {
            mc.execute(work);
        } else {
            work.run();
        }
    }

    public static void onNativeMinimize() {
        minimizeExpandedInternal();
    }

    private static void minimizeExpandedInternal() {
        if (expandedEntry == null) return;
        ActiveEntry entry = expandedEntry;
        expandedEntry = null;
        if (entry.activity.isMinimizable()) {
            addMinimizedEntry(entry);
        }
        if (TouchBarBridge.isSupported()) {
            TouchBarBridge.hideLiveActivity();
        }
        TouchBarManager.onLiveActivityEnded();
        syncMinimizedTrayToNative();
    }

    public static void expandActivity(String activityId) {
        if (activityId == null) return;
        Minecraft mc = Minecraft.getInstance();
        Runnable work = () -> expandInternal(activityId);
        if (mc != null && !mc.isSameThread()) {
            mc.execute(work);
        } else {
            work.run();
        }
    }

    public static void onNativeExpand(String activityId) {
        expandInternal(activityId);
    }

    private static void expandInternal(String activityId) {
        if (activityId == null) return;
        int idx = findMinimizedIndex(activityId);
        if (idx < 0) return;

        ActiveEntry target = MINIMIZED_ENTRIES.remove(idx);
        if (expandedEntry != null && expandedEntry.activity.isMinimizable()) {
            addMinimizedEntry(expandedEntry);
        }
        expandedEntry = target;
        expandedEntry.expandedAtMs = System.currentTimeMillis();
        syncMinimizedTrayToNative();
        pushExpandedToNative(expandedEntry);
    }

    private static void addMinimizedEntry(ActiveEntry entry) {
        if (entry == null) return;
        MINIMIZED_ENTRIES.removeIf(e -> e.activity.getId().equals(entry.activity.getId()));
        MINIMIZED_ENTRIES.add(entry);
        while (MINIMIZED_ENTRIES.size() > MAX_MINIMIZED_ACTIVITIES) {
            MINIMIZED_ENTRIES.remove(0);
        }
    }

    private static int findMinimizedIndex(String activityId) {
        for (int i = 0; i < MINIMIZED_ENTRIES.size(); i++) {
            if (MINIMIZED_ENTRIES.get(i).activity.getId().equals(activityId)) {
                return i;
            }
        }
        return -1;
    }

    private static void pushExpandedToNative(ActiveEntry entry) {
        if (!TouchBarBridge.isSupported() || entry == null || entry.activity == null) {
            return;
        }
        TouchBarLiveActivity activity = entry.activity;
        TouchBarBridge.clearLiveActivityButtons();
        for (LiveActivityButton btn : activity.getButtons()) {
            TouchBarBridge.addLiveActivityButton(
                    btn.getId(),
                    btn.getNativeLabel(),
                    btn.getBackgroundColor(),
                    btn.getIconPng()
            );
        }
        float effProgress = getEffectiveProgress(activity, entry.startMs);
        entry.lastSentProgress = effProgress;
        entry.lastSentCompactLabel = getEffectiveCompactLabel(activity, entry.startMs);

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
                activity.isMinimizable(),
                effProgress,
                activity.getProgressStyle().getNativeCode(),
                activity.getProgressColor(),
                activity.getIconPng()
        );
    }

    public static void syncMinimizedTrayToNative() {
        if (!TouchBarBridge.isSupported()) return;
        TouchBarBridge.clearMinimizedActivities();
        for (ActiveEntry entry : MINIMIZED_ENTRIES) {
            TouchBarLiveActivity act = entry.activity;
            float effP = getEffectiveProgress(act, entry.startMs);
            String effLbl = getEffectiveCompactLabel(act, entry.startMs);
            entry.lastSentProgress = effP;
            entry.lastSentCompactLabel = effLbl;
            TouchBarBridge.addMinimizedActivity(
                    act.getId(),
                    effLbl,
                    act.getBackgroundColor(),
                    act.getTitleColor(),
                    effP,
                    act.getProgressStyle().getNativeCode(),
                    act.getProgressColor(),
                    act.getCompactIconPng()
            );
        }
        TouchBarBridge.commitMinimizedActivities();
    }

    public static void tick() {
        if (expandedEntry == null && MINIMIZED_ENTRIES.isEmpty()) return;

        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled || !cfg.enableLiveActivities) {
            dismissAll();
            return;
        }

        long now = System.currentTimeMillis();

        // Check expiration & auto-countdown on minimized activities
        boolean trayChanged = false;
        Iterator<ActiveEntry> it = MINIMIZED_ENTRIES.iterator();
        while (it.hasNext()) {
            ActiveEntry entry = it.next();
            long dur = entry.activity.getDurationMs();
            if (dur > 0 && (now - entry.startMs) >= dur) {
                it.remove();
                trayChanged = true;
                if (entry.activity.getOnDismiss() != null) {
                    runSafely(entry.activity.getOnDismiss());
                }
            } else {
                maybePushCountdownUpdate(entry);
            }
        }
        if (trayChanged) {
            syncMinimizedTrayToNative();
        }

        // Check expiration, auto-minimize & auto-countdown on expanded activity
        if (expandedEntry != null) {
            long dur = expandedEntry.activity.getDurationMs();
            if (dur > 0 && (now - expandedEntry.startMs) >= dur) {
                if (expandedEntry.activity.getOnDismiss() != null) {
                    runSafely(expandedEntry.activity.getOnDismiss());
                }
                expandedEntry = null;
                if (TouchBarBridge.isSupported()) {
                    TouchBarBridge.hideLiveActivity();
                }
                TouchBarManager.onLiveActivityEnded();
            } else {
                long autoMin = expandedEntry.activity.getAutoMinimizeAfterMs();
                if (autoMin > 0 && expandedEntry.activity.isMinimizable() && (now - expandedEntry.expandedAtMs) >= autoMin) {
                    minimizeExpandedInternal();
                } else {
                    maybePushCountdownUpdate(expandedEntry);
                }
            }
        }
    }

    private static void maybePushCountdownUpdate(ActiveEntry entry) {
        TouchBarLiveActivity act = entry.activity;
        if (!act.isAutoCountdownProgress() || act.getDurationMs() <= 0 || !TouchBarBridge.isSupported()) {
            return;
        }
        float effP = getEffectiveProgress(act, entry.startMs);
        String effLbl = getEffectiveCompactLabel(act, entry.startMs);
        if (Math.abs(effP - entry.lastSentProgress) >= 0.02f || !effLbl.equals(entry.lastSentCompactLabel)) {
            entry.lastSentProgress = effP;
            entry.lastSentCompactLabel = effLbl;
            TouchBarBridge.updateLiveActivityProgress(act.getId(), effP, effLbl);
        }
    }

    public static float getEffectiveProgress(TouchBarLiveActivity activity, long startMs) {
        if (activity == null) return -1.0f;
        if (activity.isAutoCountdownProgress() && activity.getDurationMs() > 0) {
            long elapsed = Math.max(0L, System.currentTimeMillis() - startMs);
            float frac = 1.0f - (float) elapsed / (float) activity.getDurationMs();
            return Math.max(0.0f, Math.min(1.0f, frac));
        }
        return activity.getProgress();
    }

    public static String getEffectiveCompactLabel(TouchBarLiveActivity activity, long startMs) {
        if (activity == null) return "";
        if (activity.getCompactLabel() != null && !activity.getCompactLabel().isEmpty()) {
            return activity.getCompactLabel();
        }
        if (activity.isAutoCountdownProgress() && activity.getDurationMs() > 0) {
            long remainingMs = Math.max(0L, activity.getDurationMs() - Math.max(0L, System.currentTimeMillis() - startMs));
            int secs = (int) Math.ceil(remainingMs / 1000.0);
            return secs + "s";
        }
        return "";
    }

    public static void dismissActivity(String activityId) {
        if (activityId == null) return;
        Minecraft mc = Minecraft.getInstance();
        Runnable work = () -> {
            boolean removedMin = false;
            Iterator<ActiveEntry> it = MINIMIZED_ENTRIES.iterator();
            while (it.hasNext()) {
                ActiveEntry entry = it.next();
                if (entry.activity.getId().equals(activityId)) {
                    it.remove();
                    removedMin = true;
                    if (entry.activity.getOnDismiss() != null) {
                        runSafely(entry.activity.getOnDismiss());
                    }
                }
            }
            if (removedMin) {
                syncMinimizedTrayToNative();
            }
            if (expandedEntry != null && expandedEntry.activity.getId().equals(activityId)) {
                Runnable onDismiss = expandedEntry.activity.getOnDismiss();
                if (onDismiss != null) {
                    runSafely(onDismiss);
                }
                expandedEntry = null;
                if (TouchBarBridge.isSupported()) {
                    TouchBarBridge.hideLiveActivity();
                }
                TouchBarManager.onLiveActivityEnded();
            }
        };
        if (mc != null && !mc.isSameThread()) {
            mc.execute(work);
        } else {
            work.run();
        }
    }

    public static void dismissAll() {
        boolean hadAny = (expandedEntry != null || !MINIMIZED_ENTRIES.isEmpty());
        MINIMIZED_ENTRIES.clear();
        expandedEntry = null;
        if (hadAny) {
            if (TouchBarBridge.isSupported()) {
                TouchBarBridge.clearMinimizedActivities();
                TouchBarBridge.commitMinimizedActivities();
                TouchBarBridge.hideLiveActivity();
            }
            TouchBarManager.onLiveActivityEnded();
        }
    }

    public static void onNativeDismiss() {
        if (expandedEntry == null) return;
        Runnable onDismiss = expandedEntry.activity.getOnDismiss();
        if (onDismiss != null) {
            runSafely(onDismiss);
        }
        expandedEntry = null;
        if (TouchBarBridge.isSupported()) {
            TouchBarBridge.hideLiveActivity();
        }
        TouchBarManager.onLiveActivityEnded();
    }

    public static void onNativeButtonClick(int buttonIndex, String buttonId) {
        if (expandedEntry == null) return;
        List<LiveActivityButton> buttons = expandedEntry.activity.getButtons();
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
                expandedEntry = null;
                if (TouchBarBridge.isSupported()) {
                    TouchBarBridge.hideLiveActivity();
                }
                TouchBarManager.onLiveActivityEnded();
            }
        }
    }

    private static void runSafely(Runnable task) {
        try {
            task.run();
        } catch (Throwable t) {
            MinecraftTouchBar.LOGGER.error("Error running LiveActivity callback: " + t.getMessage(), t);
        }
    }

    public static boolean hasExpandedActivity() {
        return expandedEntry != null;
    }

    public static boolean hasActiveActivity() {
        return expandedEntry != null;
    }

    public static boolean hasAnyActivity() {
        return expandedEntry != null || !MINIMIZED_ENTRIES.isEmpty();
    }

    public static TouchBarLiveActivity getCurrentActivity() {
        return expandedEntry != null ? expandedEntry.activity : null;
    }

    public static long getCurrentActivityStartMs() {
        return expandedEntry != null ? expandedEntry.startMs : 0L;
    }

    public static List<ActiveEntry> getMinimizedEntries() {
        return Collections.unmodifiableList(MINIMIZED_ENTRIES);
    }

    public static List<TouchBarLiveActivity> getMinimizedActivities() {
        List<TouchBarLiveActivity> list = new ArrayList<>(MINIMIZED_ENTRIES.size());
        for (ActiveEntry e : MINIMIZED_ENTRIES) {
            list.add(e.activity);
        }
        return Collections.unmodifiableList(list);
    }
}
