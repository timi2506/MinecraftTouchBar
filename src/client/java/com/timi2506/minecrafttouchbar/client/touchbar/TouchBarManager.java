package com.timi2506.minecrafttouchbar.client.touchbar;

import com.timi2506.minecrafttouchbar.api.TouchBarControl;
import com.timi2506.minecrafttouchbar.api.TouchBarControlKind;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.config.LabelStyle;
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
import net.minecraft.client.gui.screens.Screen;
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
    private static Object lastResourceManager = null;
    private static boolean wasInGame = false;
    private static boolean wasInConfigScreen = false;
    private static boolean lastShowEmptySlots = false;
    private static boolean lastShowItemCounts = true;
    private static boolean lastStatsShowHealth = true;
    private static boolean lastStatsShowFood = true;
    private static boolean lastStatsShowArmor = true;
    private static LabelStyle lastPerspectiveLabelStyle = null;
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
        Screen currentScreen = McCompat.getScreen(mc);
        if (currentScreen instanceof TouchBarConfigScreen configScreen) {
            configScreen.syncPreviewFromManager();
            return;
        }
        if (currentScreen instanceof LiveActivitiesScreen liveScreen) {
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
        Screen screen = McCompat.getScreen(mc);
        return mc.level != null && mc.player != null &&
                (screen == null ||
                 screen instanceof ChatScreen ||
                 screen instanceof GameModeSwitcherScreen ||
                 screen instanceof DebugOptionsScreen ||
                 VirtualKeyManager.hasHeldKeys());
    }

    public static boolean isWidgetCurrentlyVisibleOnTouchBar(String widgetId) {
        if (widgetId == null || !TouchBarBridge.isSupported()) {
            return false;
        }
        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled || LiveActivityManager.hasExpandedActivity()) {
            return false;
        }
        List<String> activeWidgets;
        if (currentMenuId != null) {
            MenuEntry menu = cfg.getMenuById(currentMenuId);
            activeWidgets = (menu != null) ? menu.activeWidgetIds : cfg.getEffectiveWidgetIds(ModConfig.getCurrentWorldOrServer());
        } else {
            activeWidgets = cfg.getEffectiveWidgetIds(ModConfig.getCurrentWorldOrServer());
        }
        if (activeWidgets == null) return false;
        for (String id : activeWidgets) {
            if (widgetId.equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    public static boolean shouldHideDefaultHotbar() {
        return ModConfig.get().hotbarHideDefault && isWidgetCurrentlyVisibleOnTouchBar("hotbar");
    }

    public static boolean shouldHideDefaultHearts() {
        ModConfig cfg = ModConfig.get();
        return cfg.statsHideDefault && cfg.statsShowHealth && isWidgetCurrentlyVisibleOnTouchBar("stats");
    }

    public static boolean shouldHideDefaultFood() {
        ModConfig cfg = ModConfig.get();
        return cfg.statsHideDefault && cfg.statsShowFood && isWidgetCurrentlyVisibleOnTouchBar("stats");
    }

    public static boolean shouldHideDefaultArmor() {
        ModConfig cfg = ModConfig.get();
        return cfg.statsHideDefault && cfg.statsShowArmor && isWidgetCurrentlyVisibleOnTouchBar("stats");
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
            registerWidgetForBar(widgetId, cfg, currentWorld, true, items);
        }

        boolean centerAlign = "center".equalsIgnoreCase(cfg.getEffectiveAlignment(currentWorld));
        TouchBarBridge.setActiveItems(String.join(",", items));
        TouchBarBridge.setAlignment(centerAlign);
        TouchBarBridge.refresh();
        LiveActivityManager.syncMinimizedTrayToNative();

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
        lastPerspectiveLabelStyle = null;
        Arrays.fill(lastHotbarStacks, null);
    }

    private static void registerWidgetForBar(String widgetId, ModConfig cfg, String currentWorld, boolean checkMacroScope, List<String> items) {
        if ("hotbar".equalsIgnoreCase(widgetId)) {
            items.add("com.timi2506.touchbar.hotbar");
        } else if ("stats".equalsIgnoreCase(widgetId)) {
            items.add("com.timi2506.touchbar.stats");
        } else if ("perspective".equalsIgnoreCase(widgetId)) {
            items.add("com.timi2506.touchbar.perspective");
        } else if ("chat".equalsIgnoreCase(widgetId)) {
            LabelStyle style = cfg.getLabelStyle("chat", LabelStyle.ICON_TEXT);
            String chatLbl = (cfg.chatLabel == null || cfg.chatLabel.isBlank()) ? "Chat" : cfg.chatLabel;
            byte[] iconPng = style.showIcon() ? ItemTextureResolver.getItemTextureById("minecraft:writable_book") : null;
            String btnId = "com.timi2506.touchbar.custom.chat";
            TouchBarBridge.registerButton(btnId, style.showText() ? chatLbl : "", "chat",
                    TouchBarBridge.ACTION_CHAT, 0, style == LabelStyle.ICON, iconPng);
            items.add(btnId);
        } else if ("settings".equalsIgnoreCase(widgetId)) {
            LabelStyle style = cfg.getLabelStyle("settings", LabelStyle.ICON_TEXT);
            String lbl = (cfg.settingsLabel == null || cfg.settingsLabel.isBlank()) ? "Settings" : cfg.settingsLabel;
            byte[] iconPng = style.showIcon() ? ItemTextureResolver.getItemTextureById("minecraft:comparator") : null;
            String btnId = "com.timi2506.touchbar.custom.settings";
            TouchBarBridge.registerButton(btnId, style.showText() ? lbl : "", "builtin:settings",
                    TouchBarBridge.ACTION_MOD_ACTION, 0, style == LabelStyle.ICON, iconPng);
            items.add(btnId);
        } else if (widgetId.startsWith("macro:")) {
            String mId = widgetId.substring("macro:".length());
            MacroEntry m = cfg.getMacroById(mId);
            if (m != null && m.command != null && !m.command.trim().isEmpty()) {
                boolean isAvailable = !checkMacroScope
                        || (m.scope == MacroScope.GLOBAL)
                        || (m.boundWorldOrServer.isEmpty() || m.boundWorldOrServer.equalsIgnoreCase(currentWorld));
                if (isAvailable) {
                    LabelStyle style = m.getLabelStyle();
                    String iconId = m.getIconItemId();
                    if (style == LabelStyle.ICON && iconId.isEmpty()) {
                        iconId = "minecraft:command_block";
                    }
                    byte[] iconPng = style.showIcon() ? ItemTextureResolver.getItemTextureById(iconId) : null;
                    String btnId = "com.timi2506.touchbar.custom.macro." + m.id;
                    TouchBarBridge.registerButton(btnId, style.showText() ? m.name : "", m.command,
                            TouchBarBridge.ACTION_MACRO, 0, style == LabelStyle.ICON, iconPng);
                    items.add(btnId);
                }
            }
        } else if (widgetId.startsWith("menu:")) {
            String menuId = widgetId.substring("menu:".length());
            MenuEntry menu = cfg.getMenuById(menuId);
            if (menu != null) {
                LabelStyle style = menu.getLabelStyle();
                byte[] iconPng = style.showIcon() ? ItemTextureResolver.getItemTextureById(menu.getIconItemId()) : null;
                String btnId = "com.timi2506.touchbar.custom.menu." + menu.id;
                TouchBarBridge.registerButton(btnId, style.showText() ? menu.name : "", menu.id,
                        TouchBarBridge.ACTION_MENU, 0, style == LabelStyle.ICON, iconPng);
                items.add(btnId);
            }
        } else if (widgetId.startsWith("litematica:") && LitematicaIntegration.isInstalled()) {
            LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(widgetId);
            if (action != null) {
                LabelStyle style = cfg.getLabelStyle(action.widgetId(), LabelStyle.ICON_TEXT);
                byte[] iconPng = style.showIcon() ? ItemTextureResolver.getItemTextureById(action.iconItemId()) : null;
                String btnId = "com.timi2506.touchbar.custom.litematica." + action.id();
                TouchBarBridge.registerButton(btnId, style.showText() ? action.touchBarLabel() : "", action.widgetId(),
                        TouchBarBridge.ACTION_MOD_ACTION, 0, style == LabelStyle.ICON, iconPng);
                items.add(btnId);
            }
        } else if (widgetId.startsWith("debug:")) {
            VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(widgetId);
            if (action != null) {
                LabelStyle style = cfg.getLabelStyle(action.widgetId(), LabelStyle.TEXT);
                byte[] iconPng = style.showIcon() ? ItemTextureResolver.getItemTexture(McCompat.createItemStack(action.previewItem())) : null;
                String btnId = "com.timi2506.touchbar.custom.debug." + action.id();
                TouchBarBridge.registerButton(btnId, style.showText() ? action.touchBarLabel() : "", action.widgetId(),
                        TouchBarBridge.ACTION_DEBUG_COMBO, action.defaultGlfwKey(), style == LabelStyle.ICON, iconPng);
                items.add(btnId);
            }
        } else if (widgetId.startsWith("plugin:")) {
            registerPluginWidget(widgetId, items);
        }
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
            registerWidgetForBar(widgetId, cfg, "", false, items);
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
            LabelStyle pStyle = cfg.getLabelStyle("perspective", LabelStyle.ICON_TEXT);
            String base = (mc.options != null) ? switch (mc.options.getCameraType()) {
                case FIRST_PERSON -> "1st";
                case THIRD_PERSON_BACK -> "3rd";
                case THIRD_PERSON_FRONT -> "Front";
            } : "1st";
            String camStr = switch (pStyle) {
                case ICON -> "";
                case TEXT -> "\u0001" + base;
                case ICON_TEXT -> base;
            };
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

        Object rm = mc.getResourceManager();
        if (rm != null && rm != lastResourceManager) {
            boolean hadPrevious = (lastResourceManager != null);
            lastResourceManager = rm;
            if (hadPrevious) {
                ItemTextureResolver.clearCache();
                hudIconsLoaded = false;
                if (McCompat.getScreen(mc) instanceof TouchBarConfigScreen configScreen) {
                    configScreen.syncPreviewFromManager();
                } else if (isInGameTouchBarContext(mc)) {
                    syncLayout();
                }
            }
        }

        // Check if currently inside the configuration or live activities editor
        Screen activeScreen = McCompat.getScreen(mc);
        boolean inConfigScreen = (activeScreen instanceof TouchBarConfigScreen || activeScreen instanceof LiveActivitiesScreen);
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
            LabelStyle pStyle = cfg.getLabelStyle("perspective", LabelStyle.ICON_TEXT);
            if (cam != lastCameraType || pStyle != lastPerspectiveLabelStyle) {
                lastCameraType = cam;
                lastPerspectiveLabelStyle = pStyle;
                String base = switch (cam) {
                    case FIRST_PERSON -> "1st";
                    case THIRD_PERSON_BACK -> "3rd";
                    case THIRD_PERSON_FRONT -> "Front";
                };
                String camStr = switch (pStyle) {
                    case ICON -> "";
                    case TEXT -> "\u0001" + base;
                    case ICON_TEXT -> base;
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
                    McCompat.setScreen(mc, new ChatScreen("", false));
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
                    if ("builtin:settings".equals(strValue)) {
                        McCompat.setScreen(mc, new TouchBarConfigScreen(McCompat.getScreen(mc)));
                    } else if (strValue != null && strValue.startsWith("litematica:")) {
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
        LabelStyle defaultStyle = ctrl.isIconOnly() ? LabelStyle.ICON : LabelStyle.ICON_TEXT;
        LabelStyle style = ModConfig.get().getLabelStyle(ctrl.getWidgetId(), defaultStyle);
        String label = style.showText() ? CustomControlRegistry.evaluateLabel(rc) : "";
        byte[] rawIcon = ctrl.getIconPng();
        if ((rawIcon == null || rawIcon.length == 0) && ctrl.getPreviewItem() != null && !ctrl.getPreviewItem().isEmpty()) {
            rawIcon = ItemTextureResolver.getItemTexture(ctrl.getPreviewItem());
        }
        byte[] iconPng = style.showIcon() ? rawIcon : null;
        boolean iconOnly = (style == LabelStyle.ICON);

        if (ctrl.getKind() == TouchBarControlKind.HOLD_KEY) {
            TouchBarBridge.registerPluginHoldButton(btnId, label, ctrl.getId(), ctrl.getBackgroundColor());
        } else {
            boolean active = CustomControlRegistry.evaluateActive(rc);
            float progress = CustomControlRegistry.evaluateProgress(rc);
            TouchBarBridge.registerPluginButton(
                    btnId, label, ctrl.getId(), iconOnly,
                    ctrl.getBackgroundColor(), ctrl.getActiveColor(),
                    active, progress, ctrl.getProgressColor(), iconPng
            );
        }
        CustomControlRegistry.markVisible(ctrl.getId(), btnId);
        items.add(btnId);
    }
}
