package com.timi2506.minecrafttouchbar.client.touchbar;

import com.timi2506.minecrafttouchbar.api.TouchBarControl;
import com.timi2506.minecrafttouchbar.api.TouchBarControlKind;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.config.MacroEntry;
import com.timi2506.minecrafttouchbar.client.config.MacroScope;
import com.timi2506.minecrafttouchbar.client.config.MenuEntry;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.config.ProfileEntry;
import com.timi2506.minecrafttouchbar.client.gui.LiveActivitiesScreen;
import com.timi2506.minecrafttouchbar.client.gui.TouchBarConfigScreen;
import com.timi2506.minecrafttouchbar.client.integration.LitematicaIntegration;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.plugin.CustomControlRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.debug.DebugOptionsScreen;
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
    private static String lastEffectiveProfileId = "";
    private static int tickCounter = 0;
    private static boolean hudIconsLoaded = false;
    private static boolean wasInGame = false;
    private static boolean wasInConfigScreen = false;
    private static boolean lastShowEmptySlots = false;
    private static boolean lastShowItemCounts = true;
    private static boolean lastStatsShowHealth = true;
    private static boolean lastStatsShowFood = true;
    private static boolean lastStatsShowArmor = true;
    private static boolean lastPerspectiveIconOnly = false;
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
                 mc.gui.screen() instanceof DebugOptionsScreen ||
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

        if (LiveActivityManager.hasExpandedActivity()) {
            return;
        }

        TouchBarBridge.clearCustomButtons();
        TouchBarBridge.clearMacros();
        CustomControlRegistry.clearVisibleControls();

        List<String> items = new ArrayList<>();
        List<String> widgetsToRender;
        String currentWorld = ModConfig.getCurrentWorldOrServer();
        ProfileEntry effectiveProfile = cfg.getEffectiveProfile(currentWorld);
        lastEffectiveProfileId = effectiveProfile != null ? effectiveProfile.id : "";
        List<String> profileWidgets = cfg.getEffectiveWidgetIds(currentWorld);

        if (currentMenuId != null) {
            MenuEntry currentMenu = cfg.getMenuById(currentMenuId);
            if (currentMenu == null) {
                currentMenuId = null;
                widgetsToRender = profileWidgets;
            } else {
                items.add("com.timi2506.touchbar.close_menu");
                widgetsToRender = currentMenu.activeWidgetIds;
            }
        } else {
            widgetsToRender = profileWidgets;
        }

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
                    TouchBarBridge.registerButton(btnId, action.touchBarLabel(), action.widgetId(), TouchBarBridge.ACTION_DEBUG_COMBO, action.defaultGlfwKey(), false, null);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("fn:")) {
                VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.fn." + action.id();
                    TouchBarBridge.registerHoldButton(btnId, action.label(), action.widgetId(), action.glfwKey(), 0xFF2C2C34);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("plugin:")) {
                registerPluginWidget(widgetId, items);
            }
        }

        boolean centerAlign = "center".equalsIgnoreCase(cfg.getEffectiveAlignment(currentWorld));
        TouchBarBridge.setActiveItems(String.join(",", items));
        TouchBarBridge.setAlignment(centerAlign);
        TouchBarBridge.refresh();
        LiveActivityManager.syncMinimizedTrayToNative();

        String chatLbl = cfg.chatIconOnly ? "" : (cfg.chatLabel == null || cfg.chatLabel.isBlank() ? "Chat" : cfg.chatLabel);
        TouchBarBridge.setChatLabel(chatLbl);
        TouchBarBridge.setAlignment(centerAlign);

        // Reset caches so values immediately sync
        lastSelectedSlot = -1;
        lastHealth = -1;
        lastFood = -1;
        lastArmor = -1;
        lastCameraType = null;
        lastShowEmptySlots = !cfg.showEmptyHotbarSlots;
        lastShowItemCounts = !cfg.hotbarShowItemCounts;
        lastStatsShowHealth = !cfg.statsShowHealth;
        lastStatsShowFood = !cfg.statsShowFood;
        lastStatsShowArmor = !cfg.statsShowArmor;
        lastPerspectiveIconOnly = !cfg.perspectiveIconOnly;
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
        syncPreview(widgetIds, showEmptySlots, false, null);
    }

    public static void syncPreview(List<String> widgetIds, boolean showEmptySlots, boolean isMenuPreview) {
        syncPreview(widgetIds, showEmptySlots, isMenuPreview, null);
    }

    public static void syncPreview(List<String> widgetIds, boolean showEmptySlots, boolean isMenuPreview, String alignmentOverride) {
        if (!TouchBarBridge.isSupported()) return;
        if (LiveActivityManager.hasExpandedActivity()) return;

        Minecraft mc = Minecraft.getInstance();
        ModConfig cfg = ModConfig.get();

        TouchBarBridge.clearCustomButtons();
        TouchBarBridge.clearMacros();
        CustomControlRegistry.clearVisibleControls();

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
                    TouchBarBridge.registerButton(btnId, action.touchBarLabel(), action.widgetId(), TouchBarBridge.ACTION_DEBUG_COMBO, action.defaultGlfwKey(), false, null);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("fn:")) {
                VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(widgetId);
                if (action != null) {
                    String btnId = "com.timi2506.touchbar.custom.fn." + action.id();
                    TouchBarBridge.registerHoldButton(btnId, action.label(), action.widgetId(), action.glfwKey(), 0xFF2C2C34);
                    items.add(btnId);
                }
            } else if (widgetId.startsWith("plugin:")) {
                registerPluginWidget(widgetId, items);
            }
        }

        String align = (alignmentOverride != null && !alignmentOverride.isBlank()) ? alignmentOverride : cfg.touchBarAlignment;
        TouchBarBridge.setActiveItems(String.join(",", items));
        TouchBarBridge.setAlignment("center".equalsIgnoreCase(align));
        TouchBarBridge.refresh();
        LiveActivityManager.syncMinimizedTrayToNative();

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
                    int count = (cfg.hotbarShowItemCounts && stack != null && !stack.isEmpty()) ? stack.getCount() : 0;
                    TouchBarBridge.addHotbarSlot(i, i == currentSlot, count, png);
                }
            }
        }

        // 4. Populate demo stats
        if (widgetIds.contains("stats")) {
            float hp = cfg.statsShowHealth ? ((mc.player != null) ? mc.player.getHealth() : 20.0f) : -1.0f;
            float maxHp = (mc.player != null) ? mc.player.getMaxHealth() : 20.0f;
            int food = cfg.statsShowFood ? ((mc.player != null) ? mc.player.getFoodData().getFoodLevel() : 20) : -1;
            int armor = cfg.statsShowArmor ? ((mc.player != null) ? mc.player.getArmorValue() : 4) : 0;
            TouchBarBridge.setStatsValues(hp, maxHp, food, armor);
        }

        // 5. Populate demo perspective
        if (widgetIds.contains("perspective")) {
            String camStr = "";
            if (!cfg.perspectiveIconOnly) {
                camStr = (mc.options != null) ? switch (mc.options.getCameraType()) {
                    case FIRST_PERSON -> "1st";
                    case THIRD_PERSON_BACK -> "3rd";
                    case THIRD_PERSON_FRONT -> "Front";
                } : "1st";
            }
            TouchBarBridge.setPerspective(camStr);
        }

        // 6. Populate chat label
        if (widgetIds.contains("chat")) {
            String chatLbl = cfg.chatIconOnly ? "" : (cfg.chatLabel == null || cfg.chatLabel.isBlank() ? "Chat" : cfg.chatLabel);
            TouchBarBridge.setChatLabel(chatLbl);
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

        if (LiveActivityManager.hasExpandedActivity()) {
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

        if (tickCounter % 4 == 0) {
            CustomControlRegistry.tickDynamicControls();
        }

        // Periodic check for world / server / auto-apply profile change every 20 ticks (1 second)
        if (tickCounter % 20 == 0) {
            String currentWorld = ModConfig.getCurrentWorldOrServer();
            ProfileEntry effProfile = ModConfig.get().getEffectiveProfile(currentWorld);
            String effId = effProfile != null ? effProfile.id : "";
            if (!currentWorld.equals(lastWorldOrServer) || !effId.equals(lastEffectiveProfileId)) {
                lastWorldOrServer = currentWorld;
                lastEffectiveProfileId = effId;
                syncLayout();
            }
        }

        List<String> activeWidgets = cfg.getEffectiveWidgetIds(ModConfig.getCurrentWorldOrServer());
        if (currentMenuId != null) {
            MenuEntry currentMenu = cfg.getMenuById(currentMenuId);
            if (currentMenu != null) {
                activeWidgets = currentMenu.activeWidgetIds;
            }
        }

        // Hotbar update
        boolean hasHotbar = activeWidgets.contains("hotbar");
        if (hasHotbar) {
            boolean showEmpty = cfg.showEmptyHotbarSlots;
            boolean showCounts = cfg.hotbarShowItemCounts;
            boolean hotbarChanged = (showEmpty != lastShowEmptySlots) || (showCounts != lastShowItemCounts);
            lastShowEmptySlots = showEmpty;
            lastShowItemCounts = showCounts;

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
                        int cnt = (showCounts && !stack.isEmpty()) ? stack.getCount() : 0;
                        TouchBarBridge.addHotbarSlot(i, i == currentSlot, cnt, png);
                    }
                }
                lastSelectedSlot = currentSlot;
            } else if (currentSlot != lastSelectedSlot) {
                lastSelectedSlot = currentSlot;
                TouchBarBridge.updateHotbarSelection(currentSlot);
            }
        }

        // Stats (Health, Food, Armor)
        boolean hasStats = activeWidgets.contains("stats");
        if (hasStats) {
            float hp = cfg.statsShowHealth ? mc.player.getHealth() : -1.0f;
            float maxHp = mc.player.getMaxHealth();
            int food = cfg.statsShowFood ? mc.player.getFoodData().getFoodLevel() : -1;
            int armor = cfg.statsShowArmor ? mc.player.getArmorValue() : 0;

            if (hp != lastHealth || food != lastFood || armor != lastArmor
                    || cfg.statsShowHealth != lastStatsShowHealth
                    || cfg.statsShowFood != lastStatsShowFood
                    || cfg.statsShowArmor != lastStatsShowArmor) {
                lastHealth = hp;
                lastFood = food;
                lastArmor = armor;
                lastStatsShowHealth = cfg.statsShowHealth;
                lastStatsShowFood = cfg.statsShowFood;
                lastStatsShowArmor = cfg.statsShowArmor;
                TouchBarBridge.setStatsValues(hp, maxHp, food, armor);
            }
        }

        // Perspective
        boolean hasPerspective = activeWidgets.contains("perspective");
        if (hasPerspective && mc.options != null) {
            CameraType cam = mc.options.getCameraType();
            if (cam != lastCameraType || cfg.perspectiveIconOnly != lastPerspectiveIconOnly) {
                lastCameraType = cam;
                lastPerspectiveIconOnly = cfg.perspectiveIconOnly;
                String camStr = cfg.perspectiveIconOnly ? "" : switch (cam) {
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
            if (actionType == TouchBarBridge.ACTION_LIVE_ACTIVITY_MINIMIZE) {
                LiveActivityManager.onNativeMinimize();
                return;
            }
            if (actionType == TouchBarBridge.ACTION_LIVE_ACTIVITY_EXPAND) {
                LiveActivityManager.onNativeExpand(strValue);
                return;
            }
            if (actionType == TouchBarBridge.ACTION_LIVE_ACTIVITY_BUTTON) {
                LiveActivityManager.onNativeButtonClick(intValue, strValue);
                return;
            }
            if (actionType == TouchBarBridge.ACTION_PLUGIN_CONTROL_CLICK) {
                CustomControlRegistry.handleClick(strValue);
                return;
            }
            if (actionType == TouchBarBridge.ACTION_PLUGIN_CONTROL_PRESS) {
                CustomControlRegistry.handlePress(strValue);
                return;
            }
            if (actionType == TouchBarBridge.ACTION_PLUGIN_CONTROL_RELEASE) {
                CustomControlRegistry.handleRelease(strValue);
                return;
            }
            if (actionType == TouchBarBridge.ACTION_KEY_RELEASE) {
                if (intValue > 0) {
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
                    if (intValue > 0) {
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

    private static void registerPluginWidget(String widgetId, List<String> items) {
        CustomControlRegistry.RegisteredControl rc = CustomControlRegistry.getEntryByWidgetId(widgetId);
        if (rc == null) return;
        TouchBarControl ctrl = rc.getControl();
        if (!CustomControlRegistry.isControlEnabled(ctrl)) return;

        String btnId = "com.timi2506.touchbar.plugin." + ctrl.getId();
        String label = CustomControlRegistry.evaluateLabel(rc);
        if (ctrl.getKind() == TouchBarControlKind.HOLD_KEY) {
            TouchBarBridge.registerPluginHoldButton(btnId, label, ctrl.getId(), ctrl.getBackgroundColor());
        } else {
            boolean active = CustomControlRegistry.evaluateActive(rc);
            float progress = CustomControlRegistry.evaluateProgress(rc);
            TouchBarBridge.registerPluginButton(
                    btnId, label, ctrl.getId(), ctrl.isIconOnly(),
                    ctrl.getBackgroundColor(), ctrl.getActiveColor(),
                    active, progress, ctrl.getProgressColor(), ctrl.getIconPng()
            );
        }
        CustomControlRegistry.markVisible(ctrl.getId(), btnId);
        items.add(btnId);
    }
}
