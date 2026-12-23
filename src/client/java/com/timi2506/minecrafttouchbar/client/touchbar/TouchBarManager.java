package com.timi2506.minecrafttouchbar.client.touchbar;

import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.config.MacroEntry;
import com.timi2506.minecrafttouchbar.client.config.MacroScope;
import com.timi2506.minecrafttouchbar.client.config.MenuEntry;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.gui.LiveActivitiesScreen;
import com.timi2506.minecrafttouchbar.client.gui.TouchBarConfigScreen;
import com.timi2506.minecrafttouchbar.client.integration.LitematicaIntegration;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TouchBarManager {
    private static int lastSelectedSlot = -1;
    private static float lastHealth = -1;
    private static int lastFood = -1;
    private static int lastArmor = -1;
    private static CameraType lastCameraType = null;
    private static final ItemStack[] lastHotbarStacks = new ItemStack[9];
    private static String lastWorldOrServer = "";
    private static int tickCounter = 0;
    private static boolean hudIconsLoaded = false;
    private static boolean wasInGame = false;
    private static boolean wasInConfigScreen = false;
    private static boolean lastShowEmptySlots = false;
    public static String currentMenuId = null;

    public static void init() {
        LiveActivityManager.init();
        if (TouchBarBridge.init()) {
            syncLayout();
        }
    }

    public static void onLiveActivityEnded() {
        if (!TouchBarBridge.isSupported()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        if (mc.gui != null && mc.gui.screen() instanceof TouchBarConfigScreen configScreen) {
            configScreen.syncPreviewFromManager();
            return;
        }
        if (mc.gui != null && mc.gui.screen() instanceof LiveActivitiesScreen liveScreen) {
            liveScreen.syncNormalPreviewToTouchBar();
            return;
        }
        syncLayout();
    }

    public static void openMenu(String menuId) {
        currentMenuId = menuId;
        syncLayout();
    }

    public static void closeMenu() {
        currentMenuId = null;
        syncLayout();
    }

    private static boolean isInGameTouchBarContext(Minecraft mc) {
        return mc.level != null && mc.player != null &&
                (mc.gui.screen() == null ||
                 mc.gui.screen() instanceof ChatScreen ||
                 mc.gui.screen() instanceof GameModeSwitcherScreen ||
                 VirtualKeyManager.hasHeldKeys());
    }

    public static void syncLayout() {
        if (!TouchBarBridge.isSupported()) return;

        Minecraft mc = Minecraft.getInstance();
        boolean inGame = isInGameTouchBarContext(mc);
        if (!inGame) {
            VirtualKeyManager.releaseAll();
            TouchBarBridge.setActiveItems("");
            TouchBarBridge.refresh();
            return;
        }

        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled) {
            TouchBarBridge.setActiveItems("");
            TouchBarBridge.refresh();
            return;
        }

        if (LiveActivityManager.hasActiveActivity()) {
            return;
        }

        TouchBarBridge.clearCustomButtons();
        TouchBarBridge.clearMacros();

        List<String> items = new ArrayList<>();
        List<String> widgetsToRender;

        if (currentMenuId != null) {
            MenuEntry currentMenu = cfg.getMenuById(currentMenuId);
            if (currentMenu == null) {
                currentMenuId = null;
                widgetsToRender = cfg.activeWidgetIds;
            } else {
                items.add("com.timi2506.touchbar.close_menu");
                widgetsToRender = currentMenu.activeWidgetIds;
            }
        } else {
            widgetsToRender = cfg.activeWidgetIds;
        }

        String currentWorld = ModConfig.getCurrentWorldOrServer();

        // Iterate through user-defined widget order
        for (String widgetId : widgetsToRender) {
            if ("hotbar".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.hotbar");
            } else if ("stats".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.stats");
            } else if ("perspective".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.perspective");
            } else if ("chat".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.chat");
            } else if (widgetId.startsWith("macro:")) {
                String mId = widgetId.substring("macro:".length());
                MacroEntry m = cfg.getMacroById(mId);
                if (m != null && m.command != null && !m.command.trim().isEmpty()) {
                    boolean isAvailable = (m.scope == MacroScope.GLOBAL) ||
                            (m.boundWorldOrServer.isEmpty() || m.boundWorldOrServer.equalsIgnoreCase(currentWorld));
                    if (isAvailable) {
                        String btnId = "com.timi2506.touchbar.custom.macro." + m.id;
                        byte[] iconPng = ItemTextureResolver.getItemTextureById(m.getIconItemId());
                        TouchBarBridge.registerButton(btnId, m.name, m.command, TouchBarBridge.ACTION_MACRO, 0, m.isIconOnly(), iconPng);
                        items.add(btnId);
                    }
                }
            } else if (widgetId.startsWith("menu:")) {
                String menuId = widgetId.substring("menu:".length());
                MenuEntry menu = cfg.getMenuById(menuId);
                if (menu != null) {
                    String btnId = "com.timi2506.touchbar.custom.menu." + menu.id;
                    byte[] iconPng = ItemTextureResolver.getItemTextureById(menu.getIconItemId());
                    TouchBarBridge.registerButton(btnId, menu.name, menu.id, TouchBarBridge.ACTION_MENU, 0, menu.isIconOnly(), iconPng);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("litematica:") && LitematicaIntegration.isInstalled()) {
                LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.litematica." + action.id();
                    byte[] iconPng = ItemTextureResolver.getItemTextureById(action.iconItemId());
                    TouchBarBridge.registerButton(btnId, action.touchBarLabel(), action.widgetId(), TouchBarBridge.ACTION_MOD_ACTION, 0, false, iconPng);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("debug:")) {
                VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.debug." + action.id();
                    if (action.holdable()) {
                        TouchBarBridge.registerHoldButton(btnId, action.touchBarLabel(), action.widgetId(), action.defaultGlfwKey(), 0xFF283442);
                    } else {
                        TouchBarBridge.registerButton(btnId, action.touchBarLabel(), action.widgetId(), TouchBarBridge.ACTION_DEBUG_COMBO, action.defaultGlfwKey(), false, null);
                    }
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("fn:")) {
                VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.fn." + action.id();
                    TouchBarBridge.registerHoldButton(btnId, action.label(), action.widgetId(), action.glfwKey(), 0xFF2C2C34);
                    items.add(btnId);
                }
            }
        }

        TouchBarBridge.setActiveItems(String.join(",", items));
        TouchBarBridge.refresh();

        // Reset caches so values immediately sync
        lastSelectedSlot = -1;
        lastHealth = -1;
        lastFood = -1;
        lastArmor = -1;
        lastCameraType = null;
        lastShowEmptySlots = !cfg.showEmptyHotbarSlots;
        Arrays.fill(lastHotbarStacks, null);
    }

    public static ItemStack[] getDemoOrPlayerHotbar(Minecraft mc) {
        ItemStack[] stacks = new ItemStack[9];
        if (mc.player != null) {
            boolean hasAny = false;
            for (int i = 0; i < 9; i++) {
                ItemStack s = mc.player.getInventory().getItem(i);
                stacks[i] = s;
                if (!s.isEmpty()) {
                    hasAny = true;
                }
            }
            if (hasAny) {
                return stacks;
            }
        }
        // Fallback demo items
        stacks[0] = McCompat.createItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
        stacks[1] = McCompat.createItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
        stacks[2] = McCompat.createItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 16);
        stacks[3] = McCompat.createItemStack(net.minecraft.world.item.Items.ENDER_PEARL, 16);
        stacks[4] = McCompat.createItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 64);
        stacks[5] = McCompat.createItemStack(net.minecraft.world.item.Items.BOW);
        stacks[6] = McCompat.createItemStack(net.minecraft.world.item.Items.ARROW, 64);
        stacks[7] = McCompat.createItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
        stacks[8] = McCompat.createItemStack(net.minecraft.world.item.Items.SHIELD);
        return stacks;
    }

    public static void syncPreview(List<String> widgetIds, boolean showEmptySlots) {
        syncPreview(widgetIds, showEmptySlots, false);
    }

    public static void syncPreview(List<String> widgetIds, boolean showEmptySlots, boolean isMenuPreview) {
        if (!TouchBarBridge.isSupported()) return;
        if (LiveActivityManager.hasActiveActivity()) return;

        Minecraft mc = Minecraft.getInstance();
        ModConfig cfg = ModConfig.get();

        TouchBarBridge.clearCustomButtons();
        TouchBarBridge.clearMacros();

        // 1. Build items list and register custom buttons
        List<String> items = new ArrayList<>();
        if (isMenuPreview) {
            items.add("com.timi2506.touchbar.close_menu");
        }

        for (String widgetId : widgetIds) {
            if ("hotbar".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.hotbar");
            } else if ("stats".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.stats");
            } else if ("perspective".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.perspective");
            } else if ("chat".equalsIgnoreCase(widgetId)) {
                items.add("com.timi2506.touchbar.chat");
            } else if (widgetId.startsWith("macro:")) {
                String mId = widgetId.substring("macro:".length());
                MacroEntry m = cfg.getMacroById(mId);
                if (m != null && m.command != null && !m.command.trim().isEmpty()) {
                    String btnId = "com.timi2506.touchbar.custom.macro." + m.id;
                    byte[] iconPng = ItemTextureResolver.getItemTextureById(m.getIconItemId());
                    TouchBarBridge.registerButton(btnId, m.name, m.command, TouchBarBridge.ACTION_MACRO, 0, m.isIconOnly(), iconPng);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("menu:")) {
                String menuId = widgetId.substring("menu:".length());
                MenuEntry menu = cfg.getMenuById(menuId);
                if (menu != null) {
                    String btnId = "com.timi2506.touchbar.custom.menu." + menu.id;
                    byte[] iconPng = ItemTextureResolver.getItemTextureById(menu.getIconItemId());
                    TouchBarBridge.registerButton(btnId, menu.name, menu.id, TouchBarBridge.ACTION_MENU, 0, menu.isIconOnly(), iconPng);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("litematica:") && LitematicaIntegration.isInstalled()) {
                LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.litematica." + action.id();
                    byte[] iconPng = ItemTextureResolver.getItemTextureById(action.iconItemId());
                    TouchBarBridge.registerButton(btnId, action.touchBarLabel(), action.widgetId(), TouchBarBridge.ACTION_MOD_ACTION, 0, false, iconPng);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("debug:")) {
                VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.debug." + action.id();
                    if (action.holdable()) {
                        TouchBarBridge.registerHoldButton(btnId, action.touchBarLabel(), action.widgetId(), action.defaultGlfwKey(), 0xFF283442);
                    } else {
                        TouchBarBridge.registerButton(btnId, action.touchBarLabel(), action.widgetId(), TouchBarBridge.ACTION_DEBUG_COMBO, action.defaultGlfwKey(), false, null);
                    }
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("fn:")) {
                VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.fn." + action.id();
                    TouchBarBridge.registerHoldButton(btnId, action.label(), action.widgetId(), action.glfwKey(), 0xFF2C2C34);
                    items.add(btnId);
                }
            }
        }

        TouchBarBridge.setActiveItems(String.join(",", items));
        TouchBarBridge.refresh();

        // 2. Ensure HUD icons are loaded
        if (!hudIconsLoaded && mc.getResourceManager() != null) {
            byte[] heart = ItemTextureResolver.getHudHeart(mc);
            byte[] food = ItemTextureResolver.getHudFood(mc);
            byte[] armor = ItemTextureResolver.getHudArmor(mc);
            if (heart != null && food != null && armor != null) {
                TouchBarBridge.setHudIcons(heart, food, armor);
                hudIconsLoaded = true;
            }
        }

        // 3. Populate demo hotbar
        if (widgetIds.contains("hotbar")) {
            TouchBarBridge.clearHotbarSlots();
            ItemStack[] demoStacks = getDemoOrPlayerHotbar(mc);
            int currentSlot = (mc.player != null) ? mc.player.getInventory().getSelectedSlot() : 0;
            for (int i = 0; i < 9; i++) {
                ItemStack stack = demoStacks[i];
                if (showEmptySlots || (stack != null && !stack.isEmpty())) {
                    byte[] png = (stack != null && !stack.isEmpty()) ? ItemTextureResolver.getItemTexture(stack) : null;
                    int count = (stack != null && !stack.isEmpty()) ? stack.getCount() : 0;
                    TouchBarBridge.addHotbarSlot(i, i == currentSlot, count, png);
                }
            }
        }

        // 4. Populate demo stats
        if (widgetIds.contains("stats")) {
            float hp = (mc.player != null) ? mc.player.getHealth() : 20.0f;
            float maxHp = (mc.player != null) ? mc.player.getMaxHealth() : 20.0f;
            int food = (mc.player != null) ? mc.player.getFoodData().getFoodLevel() : 20;
            int armor = (mc.player != null) ? mc.player.getArmorValue() : 4;
            TouchBarBridge.setStatsValues(hp, maxHp, food, armor);
        }

        // 5. Populate demo perspective
        if (widgetIds.contains("perspective")) {
            String camStr = (mc.options != null) ? switch (mc.options.getCameraType()) {
                case FIRST_PERSON -> "1st";
                case THIRD_PERSON_BACK -> "3rd";
                case THIRD_PERSON_FRONT -> "Front";
            } : "1st";
            TouchBarBridge.setPerspective(camStr);
        }
    }

    public static void tick(Minecraft mc) {
        LiveActivityManager.tick();
        if (!TouchBarBridge.isSupported()) return;

        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled) {
            if (wasInGame || wasInConfigScreen) {
                wasInGame = false;
                wasInConfigScreen = false;
                VirtualKeyManager.releaseAll();
                LiveActivityManager.dismissAll();
                TouchBarBridge.setActiveItems("");
                TouchBarBridge.refresh();
            }
            return;
        }

        // Check if currently inside the configuration or live activities editor
        boolean inConfigScreen = mc.gui != null && (mc.gui.screen() instanceof TouchBarConfigScreen || mc.gui.screen() instanceof LiveActivitiesScreen);
        if (inConfigScreen) {
            wasInConfigScreen = true;
            return;
        } else if (wasInConfigScreen) {
            wasInConfigScreen = false;
            boolean inGame = isInGameTouchBarContext(mc);
            if (inGame) {
                wasInGame = true;
                syncLayout();
            } else {
                wasInGame = false;
                VirtualKeyManager.releaseAll();
                LiveActivityManager.dismissAll();
                TouchBarBridge.setActiveItems("");
                TouchBarBridge.refresh();
            }
            return;
        }

        // Only appear while in-game (not in main menu, pause menu, options, etc.)
        boolean inGame = isInGameTouchBarContext(mc);
        if (!inGame) {
            if (wasInGame) {
                wasInGame = false;
                VirtualKeyManager.releaseAll();
                LiveActivityManager.dismissAll();
                TouchBarBridge.setActiveItems("");
                TouchBarBridge.refresh();
            }
            return;
        }

        if (!wasInGame) {
            wasInGame = true;
            syncLayout();
        }

        if (LiveActivityManager.hasActiveActivity()) {
            return;
        }

        // Ensure HUD icons (hearts, food, armor) are loaded once resource manager is ready
        if (!hudIconsLoaded && mc.getResourceManager() != null) {
            byte[] heart = ItemTextureResolver.getHudHeart(mc);
            byte[] food = ItemTextureResolver.getHudFood(mc);
            byte[] armor = ItemTextureResolver.getHudArmor(mc);
            if (heart != null && food != null && armor != null) {
                TouchBarBridge.setHudIcons(heart, food, armor);
                hudIconsLoaded = true;
            }
        }

        tickCounter++;

        // Periodic check for world / server change every 20 ticks (1 second)
        if (tickCounter % 20 == 0) {
            String currentWorld = ModConfig.getCurrentWorldOrServer();
            if (!currentWorld.equals(lastWorldOrServer)) {
                lastWorldOrServer = currentWorld;
                syncLayout();
            }
        }

        // Hotbar update
        boolean hasHotbar = cfg.activeWidgetIds.contains("hotbar");
        if (hasHotbar) {
            boolean showEmpty = cfg.showEmptyHotbarSlots;
            boolean hotbarChanged = (showEmpty != lastShowEmptySlots);
            lastShowEmptySlots = showEmpty;

            for (int i = 0; i < 9; i++) {
                ItemStack current = mc.player.getInventory().getItem(i);
                ItemStack prev = lastHotbarStacks[i];
                if (prev == null || !ItemStack.matches(current, prev)) {
                    hotbarChanged = true;
                    lastHotbarStacks[i] = current.copy();
                }
            }

            int currentSlot = mc.player.getInventory().getSelectedSlot();

            if (hotbarChanged) {
                TouchBarBridge.clearHotbarSlots();
                for (int i = 0; i < 9; i++) {
                    ItemStack stack = mc.player.getInventory().getItem(i);
                    if (showEmpty || !stack.isEmpty()) {
                        byte[] png = stack.isEmpty() ? null : ItemTextureResolver.getItemTexture(stack);
                        TouchBarBridge.addHotbarSlot(i, i == currentSlot, stack.getCount(), png);
                    }
                }
                lastSelectedSlot = currentSlot;
            } else if (currentSlot != lastSelectedSlot) {
                lastSelectedSlot = currentSlot;
                TouchBarBridge.updateHotbarSelection(currentSlot);
            }
        }

        // Stats (Health, Food, Armor)
        boolean hasStats = cfg.activeWidgetIds.contains("stats");
        if (hasStats) {
            float hp = mc.player.getHealth();
            float maxHp = mc.player.getMaxHealth();
            int food = mc.player.getFoodData().getFoodLevel();
            int armor = mc.player.getArmorValue();

            if (hp != lastHealth || food != lastFood || armor != lastArmor) {
                lastHealth = hp;
                lastFood = food;
                lastArmor = armor;
                TouchBarBridge.setStatsValues(hp, maxHp, food, armor);
            }
        }

        // Perspective
        boolean hasPerspective = cfg.activeWidgetIds.contains("perspective");
        if (hasPerspective && mc.options != null) {
            CameraType cam = mc.options.getCameraType();
            if (cam != lastCameraType) {
                lastCameraType = cam;
                String camStr = switch (cam) {
                    case FIRST_PERSON -> "1st";
                    case THIRD_PERSON_BACK -> "3rd";
                    case THIRD_PERSON_FRONT -> "Front";
                };
                TouchBarBridge.setPerspective(camStr);
            }
        }
    }

    private static long lastMacroTime = 0;
    private static String lastMacroCommand = "";

    public static void handleAction(int actionType, int intValue, String strValue) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (actionType == TouchBarBridge.ACTION_LIVE_ACTIVITY_DISMISS) {
                LiveActivityManager.onNativeDismiss();
                return;
            }
            if (actionType == TouchBarBridge.ACTION_LIVE_ACTIVITY_BUTTON) {
                LiveActivityManager.onNativeButtonClick(intValue, strValue);
                return;
            }
            if (actionType == TouchBarBridge.ACTION_KEY_RELEASE) {
                if ("debug:f3_f4".equals(strValue)) {
                    VirtualKeyManager.releaseDebugGameModeSwitcher();
                } else if (intValue > 0) {
                    VirtualKeyManager.releaseKey(intValue);
                }
                return;
            }
            if (mc.player == null) return;

            switch (actionType) {
                case TouchBarBridge.ACTION_HOTBAR -> {
                    if (intValue >= 0 && intValue < 9) {
                        mc.player.getInventory().setSelectedSlot(intValue);
                        TouchBarBridge.updateHotbarSelection(intValue);
                    }
                }
                case TouchBarBridge.ACTION_PERSPECTIVE -> {
                    if (mc.options != null) {
                        mc.options.setCameraType(mc.options.getCameraType().cycle());
                    }
                }
                case TouchBarBridge.ACTION_CHAT -> {
                    mc.gui.setScreen(new ChatScreen("", false));
                }
                case TouchBarBridge.ACTION_MENU -> {
                    if (strValue != null && !strValue.isEmpty()) {
                        openMenu(strValue);
                    }
                }
                case TouchBarBridge.ACTION_CLOSE_MENU -> {
                    closeMenu();
                }
                case TouchBarBridge.ACTION_MOD_ACTION -> {
                    if (strValue != null && strValue.startsWith("litematica:")) {
                        LitematicaIntegration.execute(strValue);
                    }
                }
                case TouchBarBridge.ACTION_KEY_PRESS -> {
                    if ("debug:f3_f4".equals(strValue)) {
                        VirtualKeyManager.pressDebugGameModeSwitcher();
                    } else if (intValue > 0) {
                        VirtualKeyManager.pressKey(intValue);
                    }
                }
                case TouchBarBridge.ACTION_DEBUG_COMBO -> {
                    if (strValue != null && strValue.startsWith("debug:")) {
                        VirtualKeyManager.triggerDebugCombo(strValue);
                    }
                }
                case TouchBarBridge.ACTION_MACRO -> {
                    if (strValue != null && !strValue.trim().isEmpty()) {
                        String cmd = strValue.trim();
                        long now = System.currentTimeMillis();
                        if (now - lastMacroTime < 300 && cmd.equals(lastMacroCommand)) {
                            return;
                        }
                        lastMacroTime = now;
                        lastMacroCommand = cmd;

                        if (mc.getConnection() != null) {
                            if (cmd.startsWith("/")) {
                                mc.getConnection().sendCommand(cmd.substring(1));
                            } else {
                                mc.getConnection().sendChat(cmd);
                            }
                        }
                    }
                }
            }
        });
    }
}
