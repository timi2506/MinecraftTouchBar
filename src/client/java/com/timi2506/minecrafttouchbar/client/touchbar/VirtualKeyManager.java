package com.timi2506.minecrafttouchbar.client.touchbar;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.mixin.KeyboardHandlerAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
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
            new DebugAction("f3", "debug:f3", "F3 Overlay", "F3", McCompat.inputConstant("KEY_F3", 292), true, Items.COMPASS),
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
            new DebugAction("f3_f4", "debug:f3_f4", "F3+F4 Mode", "F3+F4", McCompat.inputConstant("KEY_F4", 293), true, Items.NETHER_STAR),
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

    private static final Set<Integer> HELD_KEYS = ConcurrentHashMap.newKeySet();
    private static int heldGameModeF3Key = -1;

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
                "debug:f3",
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
        heldGameModeF3Key = -1;
    }

    public static void pressDebugGameModeSwitcher() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) return;

        int f3Key = resolveKeyCode(mc.options.keyDebugModifier, McCompat.inputConstant("KEY_F3", 292));
        int f4Key = resolveKeyCode(mc.options.keyDebugSwitchGameMode, McCompat.inputConstant("KEY_F4", 293));

        heldGameModeF3Key = f3Key;
        pressKey(f3Key);
        tapKey(f4Key);
    }

    public static void releaseDebugGameModeSwitcher() {
        if (heldGameModeF3Key > 0) {
            int f3Key = heldGameModeF3Key;
            heldGameModeF3Key = -1;
            releaseKey(f3Key);
        } else {
            Minecraft mc = Minecraft.getInstance();
            int f3Key = (mc != null && mc.options != null)
                    ? resolveKeyCode(mc.options.keyDebugModifier, McCompat.inputConstant("KEY_F3", 292))
                    : McCompat.inputConstant("KEY_F3", 292);
            releaseKey(f3Key);
        }
    }

    public static void triggerDebugCombo(String widgetId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null || mc.getWindow() == null || mc.keyboardHandler == null) return;

        Options opts = mc.options;
        int keyCode = switch (widgetId) {
            case "debug:f3_g" -> resolveKeyCode(opts.keyDebugShowChunkBorders, McCompat.inputConstant("KEY_G", 71));
            case "debug:f3_b" -> resolveKeyCode(opts.keyDebugShowHitboxes, McCompat.inputConstant("KEY_B", 66));
            case "debug:f3_h" -> resolveKeyCode(opts.keyDebugShowAdvancedTooltips, McCompat.inputConstant("KEY_H", 72));
            case "debug:f3_a" -> resolveKeyCode(opts.keyDebugReloadChunk, McCompat.inputConstant("KEY_A", 65));
            case "debug:f3_d" -> resolveKeyCode(opts.keyDebugClearChat, McCompat.inputConstant("KEY_D", 68));
            case "debug:f3_n" -> resolveKeyCode(opts.keyDebugSpectate, McCompat.inputConstant("KEY_N", 78));
            case "debug:f3_t" -> resolveKeyCode(opts.keyDebugReloadResourcePacks, McCompat.inputConstant("KEY_T", 84));
            case "debug:f3_p" -> resolveKeyCode(opts.keyDebugFocusPause, McCompat.inputConstant("KEY_P", 80));
            case "debug:f3_c" -> resolveKeyCode(opts.keyDebugCopyLocation, McCompat.inputConstant("KEY_C", 67));
            case "debug:f3_i" -> resolveKeyCode(opts.keyDebugCopyRecreateCommand, McCompat.inputConstant("KEY_I", 73));
            case "debug:f3_f4" -> resolveKeyCode(opts.keyDebugSwitchGameMode, McCompat.inputConstant("KEY_F4", 293));
            case "debug:f3_f6" -> resolveKeyCode(opts.keyDebugDebugOptions, McCompat.inputConstant("KEY_F6", 295));
            default -> {
                DebugAction act = getDebugActionByWidgetId(widgetId);
                yield act != null ? act.defaultGlfwKey() : -1;
            }
        };

        if (keyCode <= 0) return;
        int scancode = McCompat.resolveScancode(keyCode);
        int mods = computeModifiers(mc.getWindow());
        ((KeyboardHandlerAccessor) mc.keyboardHandler).minecrafttouchbar$invokeHandleDebugKeys(
                McCompat.createKeyEvent(keyCode, scancode, mods)
        );
    }

    private static int resolveKeyCode(KeyMapping mapping, int fallbackGlfwKey) {
        if (mapping != null && !mapping.isUnbound()) {
            InputConstants.Key key = InputConstants.getKey(mapping.saveString());
            if (McCompat.isKeyboardType(key.getType()) && key.getValue() > 0) {
                return key.getValue();
            }
        }
        return fallbackGlfwKey;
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
