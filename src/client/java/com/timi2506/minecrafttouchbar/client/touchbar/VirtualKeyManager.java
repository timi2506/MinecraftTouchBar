package com.timi2506.minecrafttouchbar.client.touchbar;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.mixin.KeyboardHandlerAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages virtual key press/hold/release events and F3 debug combinations
 * triggered from the MacBook Touch Bar.
 */
public final class VirtualKeyManager {
    public record DebugAction(
            String id,
            String widgetId,
            String displayName,
            String touchBarLabel,
            int defaultGlfwKey,
            boolean holdable,
            Item previewItem
    ) {
    }

    public record FnKeyAction(
            String id,
            String widgetId,
            String label,
            int glfwKey
    ) {
    }

    private static final List<DebugAction> DEBUG_ACTIONS = List.of(
            new DebugAction("f3_g", "debug:f3_g", "F3+G Chunks", "F3+G", McCompat.inputConstant("KEY_G", 71), false, Items.SCAFFOLDING),
            new DebugAction("f3_b", "debug:f3_b", "F3+B Hitbox", "F3+B", McCompat.inputConstant("KEY_B", 66), false, Items.GLASS),
            new DebugAction("f3_h", "debug:f3_h", "F3+H Tooltips", "F3+H", McCompat.inputConstant("KEY_H", 72), false, Items.NAME_TAG),
            new DebugAction("f3_a", "debug:f3_a", "F3+A Reload", "F3+A", McCompat.inputConstant("KEY_A", 65), false, Items.CLOCK),
            new DebugAction("f3_d", "debug:f3_d", "F3+D ClearChat", "F3+D", McCompat.inputConstant("KEY_D", 68), false, Items.PAPER),
            new DebugAction("f3_n", "debug:f3_n", "F3+N Spec/Cre", "F3+N", McCompat.inputConstant("KEY_N", 78), false, Items.ENDER_EYE),
            new DebugAction("f3_t", "debug:f3_t", "F3+T Packs", "F3+T", McCompat.inputConstant("KEY_T", 84), false, Items.PAINTING),
            new DebugAction("f3_p", "debug:f3_p", "F3+P AutoPause", "F3+P", McCompat.inputConstant("KEY_P", 80), false, Items.SHIELD),
            new DebugAction("f3_c", "debug:f3_c", "F3+C Coords", "F3+C", McCompat.inputConstant("KEY_C", 67), false, Items.MAP),
            new DebugAction("f3_i", "debug:f3_i", "F3+I CopyData", "F3+I", McCompat.inputConstant("KEY_I", 73), false, Items.COMMAND_BLOCK),
            new DebugAction("f3_f4", "debug:f3_f4", "F3+F4 Mode", "F3+F4", McCompat.inputConstant("KEY_F4", 293), false, Items.NETHER_STAR),
            new DebugAction("f3_f6", "debug:f3_f6", "F3+F6 Opts", "F3+F6", McCompat.inputConstant("KEY_F6", 295), false, Items.COMPARATOR)
    );

    private static final List<FnKeyAction> FN_KEY_ACTIONS = List.of(
            new FnKeyAction("f1", "fn:f1", "F1", McCompat.inputConstant("KEY_F1", 290)),
            new FnKeyAction("f2", "fn:f2", "F2", McCompat.inputConstant("KEY_F2", 291)),
            new FnKeyAction("f3", "fn:f3", "F3", McCompat.inputConstant("KEY_F3", 292)),
            new FnKeyAction("f4", "fn:f4", "F4", McCompat.inputConstant("KEY_F4", 293)),
            new FnKeyAction("f5", "fn:f5", "F5", McCompat.inputConstant("KEY_F5", 294)),
            new FnKeyAction("f6", "fn:f6", "F6", McCompat.inputConstant("KEY_F6", 295)),
            new FnKeyAction("f7", "fn:f7", "F7", McCompat.inputConstant("KEY_F7", 296)),
            new FnKeyAction("f8", "fn:f8", "F8", McCompat.inputConstant("KEY_F8", 297)),
            new FnKeyAction("f9", "fn:f9", "F9", McCompat.inputConstant("KEY_F9", 298)),
            new FnKeyAction("f10", "fn:f10", "F10", McCompat.inputConstant("KEY_F10", 299)),
            new FnKeyAction("f11", "fn:f11", "F11", McCompat.inputConstant("KEY_F11", 300)),
            new FnKeyAction("f12", "fn:f12", "F12", McCompat.inputConstant("KEY_F12", 301))
    );

    private static final int SYNTHETIC_DEBUG_KEY = 0x5442;
    private static final Set<Integer> HELD_KEYS = ConcurrentHashMap.newKeySet();

    private VirtualKeyManager() {
    }

    public static List<DebugAction> getDebugActions() {
        return DEBUG_ACTIONS;
    }

    public static DebugAction getDebugActionByWidgetId(String widgetId) {
        if (widgetId == null) return null;
        for (DebugAction action : DEBUG_ACTIONS) {
            if (action.widgetId().equalsIgnoreCase(widgetId)) {
                return action;
            }
        }
        return null;
    }

    public static List<FnKeyAction> getFnKeyActions() {
        return FN_KEY_ACTIONS;
    }

    public static FnKeyAction getFnKeyActionByWidgetId(String widgetId) {
        if (widgetId == null) return null;
        for (FnKeyAction action : FN_KEY_ACTIONS) {
            if (action.widgetId().equalsIgnoreCase(widgetId)) {
                return action;
            }
        }
        return null;
    }

    public static List<String> getDefaultDebugMenuWidgetIds() {
        return List.of(
                "debug:f3_g",
                "debug:f3_b",
                "debug:f3_h",
                "debug:f3_a",
                "debug:f3_n",
                "debug:f3_f4",
                "debug:f3_c",
                "debug:f3_t",
                "debug:f3_d"
        );
    }

    public static List<String> getDefaultFnMenuWidgetIds() {
        List<String> ids = new ArrayList<>(FN_KEY_ACTIONS.size());
        for (FnKeyAction fn : FN_KEY_ACTIONS) {
            ids.add(fn.widgetId());
        }
        return ids;
    }

    public static boolean isKeyHeld(int glfwKey) {
        return HELD_KEYS.contains(glfwKey);
    }

    public static boolean hasHeldKeys() {
        return !HELD_KEYS.isEmpty();
    }

    public static void pressKey(int glfwKey) {
        if (glfwKey <= 0) return;
        HELD_KEYS.add(glfwKey);

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null || mc.keyboardHandler == null) return;

        Window window = mc.getWindow();
        int scancode = McCompat.resolveScancode(glfwKey);
        int mods = computeModifiers(window);
        ((KeyboardHandlerAccessor) mc.keyboardHandler).minecrafttouchbar$invokeKeyPress(
                window.handle(), McCompat.ACTION_PRESS, McCompat.createKeyEvent(glfwKey, scancode, mods)
        );
    }

    public static void releaseKey(int glfwKey) {
        if (glfwKey <= 0) return;
        if (!HELD_KEYS.remove(glfwKey)) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null || mc.keyboardHandler == null) return;

        Window window = mc.getWindow();
        int scancode = McCompat.resolveScancode(glfwKey);
        int mods = computeModifiers(window);
        ((KeyboardHandlerAccessor) mc.keyboardHandler).minecrafttouchbar$invokeKeyPress(
                window.handle(), McCompat.ACTION_RELEASE, McCompat.createKeyEvent(glfwKey, scancode, mods)
        );
    }

    public static void tapKey(int glfwKey) {
        pressKey(glfwKey);
        releaseKey(glfwKey);
    }

    public static void releaseAll() {
        if (HELD_KEYS.isEmpty()) return;
        List<Integer> snapshot = new ArrayList<>(HELD_KEYS);
        for (int key : snapshot) {
            releaseKey(key);
        }
    }

    public static void triggerDebugCombo(String widgetId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null || mc.getWindow() == null || mc.keyboardHandler == null) return;

        Options opts = mc.options;
        KeyMapping mapping = switch (widgetId) {
            case "debug:f3_g" -> opts.keyDebugShowChunkBorders;
            case "debug:f3_b" -> opts.keyDebugShowHitboxes;
            case "debug:f3_h" -> opts.keyDebugShowAdvancedTooltips;
            case "debug:f3_a" -> opts.keyDebugReloadChunk;
            case "debug:f3_d" -> opts.keyDebugClearChat;
            case "debug:f3_n" -> opts.keyDebugSpectate;
            case "debug:f3_t" -> opts.keyDebugReloadResourcePacks;
            case "debug:f3_p" -> opts.keyDebugFocusPause;
            case "debug:f3_c" -> opts.keyDebugCopyLocation;
            case "debug:f3_i" -> opts.keyDebugCopyRecreateCommand;
            case "debug:f3_f4" -> opts.keyDebugSwitchGameMode;
            case "debug:f3_f6" -> opts.keyDebugDebugOptions;
            default -> null;
        };
        if (mapping == null) return;

        InputConstants.Key originalKey = InputConstants.UNKNOWN;
        try {
            originalKey = InputConstants.getKey(mapping.saveString());
        } catch (Throwable ignored) {
        }

        InputConstants.Key syntheticKey = McCompat.getKeyboardType().getOrCreate(SYNTHETIC_DEBUG_KEY);
        KeyEvent event = McCompat.createKeyEvent(SYNTHETIC_DEBUG_KEY, 0, computeModifiers(mc.getWindow()));

        mapping.setKey(syntheticKey);
        try {
            if ("debug:f3_f4".equals(widgetId) && mc.gui != null && mc.gui.screen() instanceof GameModeSwitcherScreen screen) {
                screen.keyPressed(event);
            } else {
                ((KeyboardHandlerAccessor) mc.keyboardHandler).minecrafttouchbar$invokeHandleDebugKeys(event);
            }
        } catch (Throwable t) {
            MinecraftTouchBar.LOGGER.error("Failed to trigger debug combo '{}': {}", widgetId, t.getMessage(), t);
        } finally {
            mapping.setKey(originalKey);
        }
    }

    private static int computeModifiers(Window window) {
        int mods = 0;
        if (McCompat.isKeyDown(window, McCompat.KEY_LSHIFT) || McCompat.isKeyDown(window, McCompat.KEY_RSHIFT)) {
            mods |= McCompat.MOD_SHIFT;
        }
        if (McCompat.isKeyDown(window, McCompat.KEY_LCONTROL) || McCompat.isKeyDown(window, McCompat.KEY_RCONTROL)) {
            mods |= McCompat.MOD_CONTROL;
        }
        if (McCompat.isKeyDown(window, McCompat.KEY_LALT) || McCompat.isKeyDown(window, McCompat.KEY_RALT)) {
            mods |= McCompat.MOD_ALT;
        }
        if (McCompat.isKeyDown(window, McCompat.KEY_LSUPER) || McCompat.isKeyDown(window, McCompat.KEY_RSUPER)) {
            mods |= McCompat.MOD_SUPER;
        }
        return mods;
    }
}
