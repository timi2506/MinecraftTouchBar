package com.timi2506.minecrafttouchbar.client.touchbar;

import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.InputStream;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class TouchBarBridge {
    public static final int ACTION_HOTBAR = 1;
    public static final int ACTION_PERSPECTIVE = 2;
    public static final int ACTION_CHAT = 3;
    public static final int ACTION_MACRO = 4;
    public static final int ACTION_MENU = 5;
    public static final int ACTION_CLOSE_MENU = 6;
    public static final int ACTION_LIVE_ACTIVITY_DISMISS = 7;
    public static final int ACTION_LIVE_ACTIVITY_BUTTON = 8;
    public static final int ACTION_MOD_ACTION = 9;
    public static final int ACTION_KEY_PRESS = 10;
    public static final int ACTION_KEY_RELEASE = 11;
    public static final int ACTION_DEBUG_COMBO = 12;
    public static final int ACTION_LIVE_ACTIVITY_MINIMIZE = 13;
    public static final int ACTION_LIVE_ACTIVITY_EXPAND = 14;
    public static final int ACTION_PLUGIN_CONTROL_CLICK = 15;
    public static final int ACTION_PLUGIN_CONTROL_PRESS = 16;
    public static final int ACTION_PLUGIN_CONTROL_RELEASE = 17;

    private static boolean isMac = false;
    private static boolean isLoaded = false;

    private static MethodHandle mhInit;
    private static MethodHandle mhClearHotbarSlots;
    private static MethodHandle mhAddHotbarSlot;
    private static MethodHandle mhUpdateHotbarSelection;
    private static MethodHandle mhSetHudIcons;
    private static MethodHandle mhSetStatsValues;
    private static MethodHandle mhSetPerspective;
    private static MethodHandle mhSetChatLabel;
    private static MethodHandle mhSetAlignment;
    private static MethodHandle mhSetPreviewWindowVisible;
    private static MethodHandle mhIsPreviewWindowVisible;
    private static MethodHandle mhClearMacros;
    private static MethodHandle mhAddMacro;
    private static MethodHandle mhClearCustomButtons;
    private static MethodHandle mhRegisterButton;
    private static MethodHandle mhRegisterHoldButton;
    private static MethodHandle mhSetActiveItems;
    private static MethodHandle mhRefresh;
    private static MethodHandle mhClearLiveActivityButtons;
    private static MethodHandle mhAddLiveActivityButton;
    private static MethodHandle mhShowLiveActivity;
    private static MethodHandle mhHideLiveActivity;
    private static MethodHandle mhClearMinimizedActivities;
    private static MethodHandle mhAddMinimizedActivity;
    private static MethodHandle mhCommitMinimizedActivities;
    private static MethodHandle mhUpdateLiveActivityProgress;
    private static MethodHandle mhRegisterPluginButton;
    private static MethodHandle mhRegisterPluginHoldButton;
    private static MethodHandle mhUpdatePluginButton;

    public static boolean init() {
        String os = System.getProperty("os.name").toLowerCase();
        isMac = os.contains("mac");
        if (!isMac) {
            MinecraftTouchBar.LOGGER.info("Non-macOS system detected; TouchBar integration disabled.");
            return false;
        }

        try {
            File tempLib = extractNativeDylib();
            System.load(tempLib.getAbsolutePath());

            Linker linker = Linker.nativeLinker();
            SymbolLookup lookup = SymbolLookup.loaderLookup();

            // Link functions
            mhInit = linker.downcallHandle(lookup.find("touchbar_init").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
            mhClearHotbarSlots = linker.downcallHandle(lookup.find("touchbar_clear_hotbar_slots").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhAddHotbarSlot = linker.downcallHandle(lookup.find("touchbar_add_hotbar_slot").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                                              ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            mhUpdateHotbarSelection = linker.downcallHandle(lookup.find("touchbar_update_hotbar_selection").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));
            mhSetHudIcons = linker.downcallHandle(lookup.find("touchbar_set_hud_icons").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                                              ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                                              ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            mhSetStatsValues = linker.downcallHandle(lookup.find("touchbar_set_stats_values").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
            mhSetPerspective = linker.downcallHandle(lookup.find("touchbar_set_perspective").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
            mhSetChatLabel = linker.downcallHandle(lookup.find("touchbar_set_chat_label").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
            mhSetAlignment = linker.downcallHandle(lookup.find("touchbar_set_alignment").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));
            mhSetPreviewWindowVisible = linker.downcallHandle(lookup.find("touchbar_set_preview_window_visible").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));
            mhIsPreviewWindowVisible = linker.downcallHandle(lookup.find("touchbar_is_preview_window_visible").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT));
            mhClearMacros = linker.downcallHandle(lookup.find("touchbar_clear_macros").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhAddMacro = linker.downcallHandle(lookup.find("touchbar_add_macro").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            mhClearCustomButtons = linker.downcallHandle(lookup.find("touchbar_clear_custom_buttons").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhRegisterButton = linker.downcallHandle(lookup.find("touchbar_register_button").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            mhRegisterHoldButton = linker.downcallHandle(lookup.find("touchbar_register_hold_button").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
            mhSetActiveItems = linker.downcallHandle(lookup.find("touchbar_set_active_items").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
            mhRefresh = linker.downcallHandle(lookup.find("touchbar_refresh").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhClearLiveActivityButtons = linker.downcallHandle(lookup.find("touchbar_clear_live_activity_buttons").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhAddLiveActivityButton = linker.downcallHandle(lookup.find("touchbar_add_live_activity_button").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            mhShowLiveActivity = linker.downcallHandle(lookup.find("touchbar_show_live_activity").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            mhHideLiveActivity = linker.downcallHandle(lookup.find("touchbar_hide_live_activity").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhClearMinimizedActivities = linker.downcallHandle(lookup.find("touchbar_clear_minimized_activities").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhAddMinimizedActivity = linker.downcallHandle(lookup.find("touchbar_add_minimized_activity").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            mhCommitMinimizedActivities = linker.downcallHandle(lookup.find("touchbar_commit_minimized_activities").orElseThrow(),
                    FunctionDescriptor.ofVoid());
            mhUpdateLiveActivityProgress = linker.downcallHandle(lookup.find("touchbar_update_live_activity_progress").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_FLOAT, ValueLayout.ADDRESS));
            mhRegisterPluginButton = linker.downcallHandle(lookup.find("touchbar_register_plugin_button").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            mhRegisterPluginHoldButton = linker.downcallHandle(lookup.find("touchbar_register_plugin_hold_button").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT));
            mhUpdatePluginButton = linker.downcallHandle(lookup.find("touchbar_update_plugin_button").orElseThrow(),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_FLOAT));

            // Register callback
            MethodHandle cbHandle = MethodHandles.lookup().findStatic(
                    TouchBarBridge.class,
                    "onNativeCallback",
                    MethodType.methodType(void.class, int.class, int.class, MemorySegment.class)
            );
            FunctionDescriptor cbDesc = FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS
            );
            MemorySegment upcallStub = linker.upcallStub(cbHandle, cbDesc, Arena.global());

            mhInit.invoke(upcallStub);
            isLoaded = true;
            MinecraftTouchBar.LOGGER.info("Successfully loaded and initialized native macOS TouchBar custom UI.");
            return true;
        } catch (Throwable t) {
            MinecraftTouchBar.LOGGER.error("Failed to initialize native TouchBar bridge: " + t.getMessage(), t);
            return false;
        }
    }

    private static File extractNativeDylib() throws Exception {
        String resPath = "/assets/minecrafttouchbar/natives/libminecrafttouchbar.dylib";
        File targetFile = FabricLoader.getInstance().getGameDir().resolve(".minecrafttouchbar_native.dylib").toFile();

        try (InputStream in = TouchBarBridge.class.getResourceAsStream(resPath)) {
            if (in == null) {
                File localDevFile = new File("build/generated/natives/assets/minecrafttouchbar/natives/libminecrafttouchbar.dylib");
                if (localDevFile.exists()) {
                    return localDevFile;
                }
                throw new IllegalStateException("Native library resource not found at " + resPath);
            }
            Files.copy(in, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return targetFile;
    }

    public static void onNativeCallback(int actionType, int intValue, MemorySegment strSegment) {
        String str = "";
        if (strSegment != null && !strSegment.equals(MemorySegment.NULL)) {
            try {
                str = strSegment.reinterpret(2048).getString(0);
            } catch (Exception ignored) {
            }
        }
        TouchBarManager.handleAction(actionType, intValue, str);
    }

    public static void clearHotbarSlots() {
        if (!isLoaded) return;
        try {
            mhClearHotbarSlots.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void addHotbarSlot(int slotIndex, boolean isSelected, int count, byte[] pngBytes) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            if (pngBytes != null && pngBytes.length > 0) {
                MemorySegment seg = arena.allocate(pngBytes.length);
                MemorySegment.copy(pngBytes, 0, seg, ValueLayout.JAVA_BYTE, 0, pngBytes.length);
                mhAddHotbarSlot.invoke(slotIndex, isSelected ? 1 : 0, count, seg, pngBytes.length);
            } else {
                mhAddHotbarSlot.invoke(slotIndex, isSelected ? 1 : 0, count, MemorySegment.NULL, 0);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void updateHotbarSelection(int selectedSlot) {
        if (!isLoaded) return;
        try {
            mhUpdateHotbarSelection.invoke(selectedSlot);
        } catch (Throwable ignored) {
        }
    }

    public static void setHudIcons(byte[] heartBytes, byte[] foodBytes, byte[] armorBytes) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment hSeg = MemorySegment.NULL;
            int hLen = 0;
            if (heartBytes != null && heartBytes.length > 0) {
                hSeg = arena.allocate(heartBytes.length);
                MemorySegment.copy(heartBytes, 0, hSeg, ValueLayout.JAVA_BYTE, 0, heartBytes.length);
                hLen = heartBytes.length;
            }

            MemorySegment fSeg = MemorySegment.NULL;
            int fLen = 0;
            if (foodBytes != null && foodBytes.length > 0) {
                fSeg = arena.allocate(foodBytes.length);
                MemorySegment.copy(foodBytes, 0, fSeg, ValueLayout.JAVA_BYTE, 0, foodBytes.length);
                fLen = foodBytes.length;
            }

            MemorySegment aSeg = MemorySegment.NULL;
            int aLen = 0;
            if (armorBytes != null && armorBytes.length > 0) {
                aSeg = arena.allocate(armorBytes.length);
                MemorySegment.copy(armorBytes, 0, aSeg, ValueLayout.JAVA_BYTE, 0, armorBytes.length);
                aLen = armorBytes.length;
            }

            mhSetHudIcons.invoke(hSeg, hLen, fSeg, fLen, aSeg, aLen);
        } catch (Throwable ignored) {
        }
    }

    public static void setStatsValues(float health, float maxHealth, int food, int armor) {
        if (!isLoaded) return;
        try {
            mhSetStatsValues.invoke(health, maxHealth, food, armor);
        } catch (Throwable ignored) {
        }
    }

    public static void setPerspective(String perspective) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment cStr = arena.allocateFrom(perspective != null ? perspective : "");
            mhSetPerspective.invoke(cStr);
        } catch (Throwable ignored) {
        }
    }

    public static void setChatLabel(String label) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment cStr = arena.allocateFrom(label != null ? label : "");
            mhSetChatLabel.invoke(cStr);
        } catch (Throwable ignored) {
        }
    }

    public static void setAlignment(boolean centered) {
        if (!isLoaded) return;
        try {
            mhSetAlignment.invoke(centered ? 1 : 0);
        } catch (Throwable ignored) {
        }
    }

    public static void setPreviewWindowVisible(boolean visible) {
        if (!isLoaded) return;
        try {
            mhSetPreviewWindowVisible.invoke(visible ? 1 : 0);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isPreviewWindowVisible() {
        if (!isLoaded) return false;
        try {
            return ((int) mhIsPreviewWindowVisible.invoke()) != 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void clearMacros() {
        if (!isLoaded) return;
        try {
            mhClearMacros.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void addMacro(String label, String command) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment lblStr = arena.allocateFrom(label != null ? label : "");
            MemorySegment cmdStr = arena.allocateFrom(command != null ? command : "");
            mhAddMacro.invoke(lblStr, cmdStr);
        } catch (Throwable ignored) {
        }
    }

    public static void clearCustomButtons() {
        if (!isLoaded) return;
        try {
            mhClearCustomButtons.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void registerButton(String identifier, String label, String payload,
                                      int actionType, int intValue, boolean iconOnly, byte[] pngBytes) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(identifier != null ? identifier : "");
            MemorySegment lblStr = arena.allocateFrom(label != null ? label : "");
            MemorySegment payStr = arena.allocateFrom(payload != null ? payload : "");
            MemorySegment iconSeg = MemorySegment.NULL;
            int iconLen = 0;
            if (pngBytes != null && pngBytes.length > 0) {
                iconSeg = arena.allocate(pngBytes.length);
                MemorySegment.copy(pngBytes, 0, iconSeg, ValueLayout.JAVA_BYTE, 0, pngBytes.length);
                iconLen = pngBytes.length;
            }
            mhRegisterButton.invoke(idStr, lblStr, payStr, actionType, intValue, iconOnly ? 1 : 0, iconSeg, iconLen);
        } catch (Throwable ignored) {
        }
    }

    public static void registerHoldButton(String identifier, String label, String payload, int intValue, int bgColorArgb) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(identifier != null ? identifier : "");
            MemorySegment lblStr = arena.allocateFrom(label != null ? label : "");
            MemorySegment payStr = arena.allocateFrom(payload != null ? payload : "");
            mhRegisterHoldButton.invoke(idStr, lblStr, payStr, intValue, bgColorArgb);
        } catch (Throwable ignored) {
        }
    }

    public static void setActiveItems(String itemsCsv) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment cStr = arena.allocateFrom(itemsCsv != null ? itemsCsv : "");
            mhSetActiveItems.invoke(cStr);
        } catch (Throwable ignored) {
        }
    }

    public static void refresh() {
        if (!isLoaded) return;
        try {
            mhRefresh.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void clearLiveActivityButtons() {
        if (!isLoaded) return;
        try {
            mhClearLiveActivityButtons.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void addLiveActivityButton(String btnId, String label, int bgColorArgb, byte[] iconPngBytes) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(btnId != null ? btnId : "");
            MemorySegment lblStr = arena.allocateFrom(label != null ? label : "");
            MemorySegment iconSeg = MemorySegment.NULL;
            int iconLen = 0;
            if (iconPngBytes != null && iconPngBytes.length > 0) {
                iconSeg = arena.allocate(iconPngBytes.length);
                MemorySegment.copy(iconPngBytes, 0, iconSeg, ValueLayout.JAVA_BYTE, 0, iconPngBytes.length);
                iconLen = iconPngBytes.length;
            }
            mhAddLiveActivityButton.invoke(idStr, lblStr, bgColorArgb, iconSeg, iconLen);
        } catch (Throwable ignored) {
        }
    }

    public static void showLiveActivity(String activityId, String title, String subtitle,
                                        int titleColorArgb, int subtitleColorArgb,
                                        int bgColorArgb, int flashColorArgb,
                                        int flashCount, boolean dismissible, boolean minimizable,
                                        float progress, int progressStyle, int progressColorArgb,
                                        byte[] iconPngBytes) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(activityId != null ? activityId : "");
            MemorySegment ttlStr = arena.allocateFrom(title != null ? title : "");
            MemorySegment subStr = arena.allocateFrom(subtitle != null ? subtitle : "");
            MemorySegment iconSeg = MemorySegment.NULL;
            int iconLen = 0;
            if (iconPngBytes != null && iconPngBytes.length > 0) {
                iconSeg = arena.allocate(iconPngBytes.length);
                MemorySegment.copy(iconPngBytes, 0, iconSeg, ValueLayout.JAVA_BYTE, 0, iconPngBytes.length);
                iconLen = iconPngBytes.length;
            }
            mhShowLiveActivity.invoke(idStr, ttlStr, subStr, titleColorArgb, subtitleColorArgb,
                    bgColorArgb, flashColorArgb, flashCount, dismissible ? 1 : 0, minimizable ? 1 : 0,
                    progress, progressStyle, progressColorArgb, iconSeg, iconLen);
        } catch (Throwable ignored) {
        }
    }

    public static void hideLiveActivity() {
        if (!isLoaded) return;
        try {
            mhHideLiveActivity.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void clearMinimizedActivities() {
        if (!isLoaded) return;
        try {
            mhClearMinimizedActivities.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void addMinimizedActivity(String activityId, String compactLabel, int bgColorArgb,
                                            int accentColorArgb, float progress, int progressStyle,
                                            int progressColorArgb, byte[] iconPngBytes) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(activityId != null ? activityId : "");
            MemorySegment lblStr = arena.allocateFrom(compactLabel != null ? compactLabel : "");
            MemorySegment iconSeg = MemorySegment.NULL;
            int iconLen = 0;
            if (iconPngBytes != null && iconPngBytes.length > 0) {
                iconSeg = arena.allocate(iconPngBytes.length);
                MemorySegment.copy(iconPngBytes, 0, iconSeg, ValueLayout.JAVA_BYTE, 0, iconPngBytes.length);
                iconLen = iconPngBytes.length;
            }
            mhAddMinimizedActivity.invoke(idStr, lblStr, bgColorArgb, accentColorArgb,
                    progress, progressStyle, progressColorArgb, iconSeg, iconLen);
        } catch (Throwable ignored) {
        }
    }

    public static void commitMinimizedActivities() {
        if (!isLoaded) return;
        try {
            mhCommitMinimizedActivities.invoke();
        } catch (Throwable ignored) {
        }
    }

    public static void updateLiveActivityProgress(String activityId, float progress, String compactLabel) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(activityId != null ? activityId : "");
            MemorySegment lblStr = arena.allocateFrom(compactLabel != null ? compactLabel : "");
            mhUpdateLiveActivityProgress.invoke(idStr, progress, lblStr);
        } catch (Throwable ignored) {
        }
    }

    public static void registerPluginButton(String identifier, String label, String controlId,
                                            boolean iconOnly, int bgColorArgb, int activeColorArgb,
                                            boolean toggleActive, float progress, int progressColorArgb,
                                            byte[] pngBytes) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(identifier != null ? identifier : "");
            MemorySegment lblStr = arena.allocateFrom(label != null ? label : "");
            MemorySegment ctrlStr = arena.allocateFrom(controlId != null ? controlId : "");
            MemorySegment iconSeg = MemorySegment.NULL;
            int iconLen = 0;
            if (pngBytes != null && pngBytes.length > 0) {
                iconSeg = arena.allocate(pngBytes.length);
                MemorySegment.copy(pngBytes, 0, iconSeg, ValueLayout.JAVA_BYTE, 0, pngBytes.length);
                iconLen = pngBytes.length;
            }
            mhRegisterPluginButton.invoke(idStr, lblStr, ctrlStr, iconOnly ? 1 : 0, bgColorArgb, activeColorArgb,
                    toggleActive ? 1 : 0, progress, progressColorArgb, iconSeg, iconLen);
        } catch (Throwable ignored) {
        }
    }

    public static void registerPluginHoldButton(String identifier, String label, String controlId, int bgColorArgb) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(identifier != null ? identifier : "");
            MemorySegment lblStr = arena.allocateFrom(label != null ? label : "");
            MemorySegment ctrlStr = arena.allocateFrom(controlId != null ? controlId : "");
            mhRegisterPluginHoldButton.invoke(idStr, lblStr, ctrlStr, bgColorArgb);
        } catch (Throwable ignored) {
        }
    }

    public static void updatePluginButton(String identifier, String label, boolean toggleActive, float progress) {
        if (!isLoaded) return;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idStr = arena.allocateFrom(identifier != null ? identifier : "");
            MemorySegment lblStr = arena.allocateFrom(label != null ? label : "");
            mhUpdatePluginButton.invoke(idStr, lblStr, toggleActive ? 1 : 0, progress);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isSupported() {
        return isLoaded;
    }
}
