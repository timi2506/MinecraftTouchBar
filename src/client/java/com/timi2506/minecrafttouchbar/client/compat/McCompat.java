package com.timi2506.minecrafttouchbar.client.compat;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Runtime compatibility helpers bridging API differences across Minecraft 26.1, 26.2, 26.3, and 26.4/26.4.1.
 */
public final class McCompat {
    private static final Method IS_KEY_DOWN_MODERN;
    private static final Method IS_KEY_DOWN_LEGACY;

    private static final Constructor<KeyEvent> KEY_EVENT_4;
    private static final Constructor<KeyEvent> KEY_EVENT_3;

    private static final Method DISPLAY_SHOW_TOAST;
    private static final Method DISPLAY_TYPE;
    private static final Method DISPLAY_TITLE;
    private static final Method DISPLAY_ICON;

    private static final Method GFX_MOUSE_X;
    private static final Method GFX_MOUSE_Y;
    private static final Method GFX_PARTIAL_TICKS;

    private static final Method TEXTURE_MANAGER_GET;
    private static final Method HOLDER_ARE_COMPONENTS_BOUND;

    private static final Method GUI_GET_SCREEN;
    private static final Method GUI_SET_SCREEN;
    private static final Field MC_SCREEN_FIELD;
    private static final Method MC_SET_SCREEN;

    public static final int MOUSE_BUTTON_LEFT = inputConstant("MOUSE_BUTTON_LEFT", 0);
    public static final int ACTION_PRESS = inputConstant("PRESS", 1);
    public static final int ACTION_RELEASE = inputConstant("RELEASE", 0);

    public static final int MOD_SHIFT = inputConstant("MOD_SHIFT", 1);
    public static final int MOD_CONTROL = inputConstant("MOD_CONTROL", 2);
    public static final int MOD_ALT = inputConstant("MOD_ALT", 4);
    public static final int MOD_SUPER = inputConstant("MOD_SUPER", 8);

    public static final int KEY_K = inputConstant("KEY_K", 75);
    public static final int KEY_RETURN = inputConstant("KEY_RETURN", 257);
    public static final int KEY_NUMPADENTER = inputConstant("KEY_NUMPADENTER", 335);
    public static final int KEY_LSHIFT = inputConstant("KEY_LSHIFT", 340);
    public static final int KEY_RSHIFT = inputConstant("KEY_RSHIFT", 344);
    public static final int KEY_LCONTROL = inputConstant("KEY_LCONTROL", 341);
    public static final int KEY_RCONTROL = inputConstant("KEY_RCONTROL", 345);
    public static final int KEY_LALT = inputConstant("KEY_LALT", 342);
    public static final int KEY_RALT = inputConstant("KEY_RALT", 346);
    public static final int KEY_LSUPER = inputConstant(343, "KEY_LSUPER", "KEY_LGUI");
    public static final int KEY_RSUPER = inputConstant(347, "KEY_RSUPER", "KEY_RGUI");

    static {
        Method isKeyDownModern = null;
        Method isKeyDownLegacy = null;
        try {
            isKeyDownModern = InputConstants.class.getMethod("isKeyDown", int.class);
        } catch (Throwable ignored) {
        }
        try {
            isKeyDownLegacy = InputConstants.class.getMethod("isKeyDown", Window.class, int.class);
        } catch (Throwable ignored) {
        }
        IS_KEY_DOWN_MODERN = isKeyDownModern;
        IS_KEY_DOWN_LEGACY = isKeyDownLegacy;

        Constructor<KeyEvent> ke4 = null;
        Constructor<KeyEvent> ke3 = null;
        try {
            ke4 = KeyEvent.class.getConstructor(int.class, int.class, int.class, boolean.class);
        } catch (Throwable ignored) {
        }
        try {
            ke3 = KeyEvent.class.getConstructor(int.class, int.class, int.class);
        } catch (Throwable ignored) {
        }
        KEY_EVENT_4 = ke4;
        KEY_EVENT_3 = ke3;

        DISPLAY_SHOW_TOAST = findMethod(DisplayInfo.class, "showToast", "shouldShowToast");
        DISPLAY_TYPE = findMethod(DisplayInfo.class, "type", "getType");
        DISPLAY_TITLE = findMethod(DisplayInfo.class, "title", "getTitle");
        DISPLAY_ICON = findMethod(DisplayInfo.class, "icon", "getIcon");

        GFX_MOUSE_X = findMethod(GuiGraphicsExtractor.class, "mouseX");
        GFX_MOUSE_Y = findMethod(GuiGraphicsExtractor.class, "mouseY");
        GFX_PARTIAL_TICKS = findMethod(GuiGraphicsExtractor.class, "partialTicks");

        Method texGet = null;
        try {
            texGet = Minecraft.getInstance().getTextureManager().getClass().getMethod("getTexture", Identifier.class);
        } catch (Throwable ignored) {
        }
        TEXTURE_MANAGER_GET = texGet;
        HOLDER_ARE_COMPONENTS_BOUND = findMethod(Holder.Reference.class, "areComponentsBound");

        GUI_GET_SCREEN = findMethod(Gui.class, "screen");
        Method guiSetScreen = null;
        try {
            guiSetScreen = Gui.class.getMethod("setScreen", Screen.class);
        } catch (Throwable ignored) {
        }
        GUI_SET_SCREEN = guiSetScreen;

        Field mcScreenField = null;
        try {
            mcScreenField = Minecraft.class.getField("screen");
        } catch (Throwable ignored) {
        }
        MC_SCREEN_FIELD = mcScreenField;

        Method mcSetScreen = null;
        try {
            mcSetScreen = Minecraft.class.getMethod("setScreen", Screen.class);
        } catch (Throwable ignored) {
        }
        MC_SET_SCREEN = mcSetScreen;
    }

    private McCompat() {
    }

    private static Method findMethod(Class<?> owner, String... names) {
        for (String name : names) {
            try {
                return owner.getMethod(name);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static boolean isKeyDown(Window window, int glfwKey) {
        try {
            if (IS_KEY_DOWN_MODERN != null) {
                return (boolean) IS_KEY_DOWN_MODERN.invoke(null, glfwKey);
            }
            if (IS_KEY_DOWN_LEGACY != null) {
                return (boolean) IS_KEY_DOWN_LEGACY.invoke(null, window, glfwKey);
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean isKeyboardType(InputConstants.Type type) {
        if (type == null) return false;
        String name = type.name();
        return "KEYSYM".equals(name) || "KEYBOARD".equals(name);
    }

    public static InputConstants.Type getKeyboardType() {
        for (InputConstants.Type type : InputConstants.Type.values()) {
            if (isKeyboardType(type)) {
                return type;
            }
        }
        return InputConstants.Type.values()[0];
    }

    public static KeyEvent createKeyEvent(int glfwKey, int scancode, int modifiers) {
        try {
            if (KEY_EVENT_4 != null) {
                return KEY_EVENT_4.newInstance(glfwKey, scancode, modifiers, false);
            }
            if (KEY_EVENT_3 != null) {
                return KEY_EVENT_3.newInstance(glfwKey, scancode, modifiers);
            }
        } catch (Throwable t) {
            throw new RuntimeException("Failed to construct KeyEvent", t);
        }
        throw new IllegalStateException("No compatible KeyEvent constructor found");
    }

    public static boolean shouldShowToast(DisplayInfo info) {
        if (info == null || DISPLAY_SHOW_TOAST == null) return false;
        try {
            return (boolean) DISPLAY_SHOW_TOAST.invoke(info);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static AdvancementType getAdvancementType(DisplayInfo info) {
        if (info == null || DISPLAY_TYPE == null) return AdvancementType.TASK;
        try {
            AdvancementType t = (AdvancementType) DISPLAY_TYPE.invoke(info);
            return t != null ? t : AdvancementType.TASK;
        } catch (Throwable ignored) {
            return AdvancementType.TASK;
        }
    }

    public static Component getAdvancementTitle(DisplayInfo info) {
        if (info == null || DISPLAY_TITLE == null) return Component.empty();
        try {
            Component c = (Component) DISPLAY_TITLE.invoke(info);
            return c != null ? c : Component.empty();
        } catch (Throwable ignored) {
            return Component.empty();
        }
    }

    public static ItemStack getAdvancementIcon(DisplayInfo info) {
        if (info == null || DISPLAY_ICON == null) return ItemStack.EMPTY;
        try {
            Object raw = DISPLAY_ICON.invoke(info);
            if (raw instanceof ItemStackTemplate template) {
                return template.create();
            }
            if (raw instanceof ItemStack stack) {
                return stack;
            }
        } catch (Throwable ignored) {
        }
        return ItemStack.EMPTY;
    }

    public static int getMouseX(GuiGraphicsExtractor extractor) {
        if (extractor == null || GFX_MOUSE_X == null) return 0;
        try {
            return (int) GFX_MOUSE_X.invoke(extractor);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static int getMouseY(GuiGraphicsExtractor extractor) {
        if (extractor == null || GFX_MOUSE_Y == null) return 0;
        try {
            return (int) GFX_MOUSE_Y.invoke(extractor);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static float getPartialTicks(GuiGraphicsExtractor extractor) {
        if (extractor == null || GFX_PARTIAL_TICKS == null) return 0.0f;
        try {
            return (float) GFX_PARTIAL_TICKS.invoke(extractor);
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    public static NativeImage tryReadDynamicTexturePixels(Minecraft mc, Identifier texturePath) {
        if (mc == null || texturePath == null || mc.getTextureManager() == null) {
            return null;
        }
        try {
            Method getTex = TEXTURE_MANAGER_GET != null
                    ? TEXTURE_MANAGER_GET
                    : mc.getTextureManager().getClass().getMethod("getTexture", Identifier.class);
            Object tex = getTex.invoke(mc.getTextureManager(), texturePath);
            if (tex != null) {
                Method getPixels = tex.getClass().getMethod("getPixels");
                Object res = getPixels.invoke(tex);
                if (res instanceof NativeImage img) {
                    return img;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static boolean areItemComponentsBound(Item item) {
        if (item == null || item == Items.AIR) return false;
        if (HOLDER_ARE_COMPONENTS_BOUND == null) return true;
        try {
            return (boolean) HOLDER_ARE_COMPONENTS_BOUND.invoke(item.builtInRegistryHolder());
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static ItemStack createItemStack(Item item) {
        return createItemStack(item, 1);
    }

    public static ItemStack createItemStack(Item item, int count) {
        if (item == null || item == Items.AIR || count <= 0) {
            return ItemStack.EMPTY;
        }
        if (areItemComponentsBound(item)) {
            try {
                return new ItemStack(item, count);
            } catch (Throwable ignored) {
            }
        }
        try {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            DataComponentPatch patch = DataComponentPatch.builder()
                    .set(DataComponents.ITEM_MODEL, id)
                    .set(DataComponents.ITEM_NAME, Component.translatable(item.getDescriptionId()))
                    .build();
            return new ItemStack(Holder.direct(item), count, patch);
        } catch (Throwable ignored) {
            return ItemStack.EMPTY;
        }
    }

    public static String getItemDisplayName(Item item) {
        if (item == null || item == Items.AIR) {
            return "None";
        }
        return Component.translatable(item.getDescriptionId()).getString();
    }

    public static int inputConstant(String fieldName, int fallback) {
        return inputConstant(fallback, fieldName);
    }

    public static int inputConstant(int fallback, String... fieldNames) {
        for (String name : fieldNames) {
            try {
                Field f = InputConstants.class.getField(name);
                return f.getInt(null);
            } catch (Throwable ignored) {
            }
        }
        return fallback;
    }

    public static boolean isSdlInput() {
        return MOUSE_BUTTON_LEFT == 1;
    }

    public static boolean isLeftClick(MouseButtonEvent event) {
        return event != null && event.button() == MOUSE_BUTTON_LEFT;
    }

    public static boolean isEnterKey(KeyEvent event) {
        return event != null && (event.key() == KEY_RETURN || event.key() == KEY_NUMPADENTER);
    }

    public static Screen getScreen(Minecraft mc) {
        if (mc == null) {
            return null;
        }
        try {
            if (GUI_GET_SCREEN != null && mc.gui != null) {
                return (Screen) GUI_GET_SCREEN.invoke(mc.gui);
            }
            if (MC_SCREEN_FIELD != null) {
                return (Screen) MC_SCREEN_FIELD.get(mc);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        if (mc == null) {
            return;
        }
        try {
            if (GUI_SET_SCREEN != null && mc.gui != null) {
                GUI_SET_SCREEN.invoke(mc.gui, screen);
                return;
            }
            if (MC_SET_SCREEN != null) {
                MC_SET_SCREEN.invoke(mc, screen);
            }
        } catch (Throwable t) {
            throw new RuntimeException("Failed to set screen", t);
        }
    }

    public static int resolveScancode(int keyCode) {
        if (isSdlInput() || keyCode <= 0) {
            return 0;
        }
        try {
            return GLFW.glfwGetKeyScancode(keyCode);
        } catch (Throwable ignored) {
            return 0;
        }
    }
}
