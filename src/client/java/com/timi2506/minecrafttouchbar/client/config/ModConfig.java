package com.timi2506.minecrafttouchbar.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.timi2506.minecrafttouchbar.client.gui.TouchBarConfigScreen;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("minecrafttouchbar.json").toFile();

    private static ModConfig INSTANCE;

    public boolean enabled = true;
    public boolean showEmptyHotbarSlots = false;
    public boolean hotbarShowItemCounts = true;
    public boolean hotbarHideDefault = false;
    public boolean statsShowHealth = true;
    public boolean statsShowFood = true;
    public boolean statsShowArmor = true;
    public boolean statsHideDefault = false;
    public boolean perspectiveIconOnly = false;
    public boolean chatIconOnly = false;
    public String chatLabel = "Chat";
    public String settingsLabel = "Settings";
    public boolean enableLiveActivities = true;
    public boolean enableDebug = false;
    public String touchBarAlignment = "left";
    public List<String> disabledPluginIds = new ArrayList<>();
    public List<String> activeWidgetIds = new ArrayList<>(List.of("hotbar", "stats", "perspective", "chat"));
    public List<MacroEntry> macros = new ArrayList<>();
    public List<MenuEntry> menus = new ArrayList<>();
    public Map<String, Map<String, String>> itemSettings = new LinkedHashMap<>();
    public List<ProfileEntry> profiles = new ArrayList<>();
    public String selectedProfileId = "default";

    public static ModConfig get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    public static ModConfig load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                ModConfig cfg = GSON.fromJson(reader, ModConfig.class);
                if (cfg != null) {
                    if (cfg.macros == null) {
                        cfg.macros = new ArrayList<>();
                    }
                    if (cfg.menus == null) {
                        cfg.menus = new ArrayList<>();
                    }
                    if (cfg.disabledPluginIds == null) {
                        cfg.disabledPluginIds = new ArrayList<>();
                    }
                    if (cfg.itemSettings == null) {
                        cfg.itemSettings = new LinkedHashMap<>();
                    }
                    if (cfg.chatLabel == null) {
                        cfg.chatLabel = "Chat";
                    }
                    if (cfg.touchBarAlignment == null || cfg.touchBarAlignment.isBlank()) {
                        cfg.touchBarAlignment = "left";
                    }
                    if (cfg.activeWidgetIds == null || cfg.activeWidgetIds.isEmpty()) {
                        cfg.activeWidgetIds = new ArrayList<>(List.of("hotbar", "stats", "perspective", "chat"));
                    }
                    // Ensure all macros have valid IDs
                    for (MacroEntry m : cfg.macros) {
                        if (m.id == null || m.id.isEmpty()) {
                            m.id = java.util.UUID.randomUUID().toString().substring(0, 8);
                        }
                    }
                    // Ensure all menus have valid IDs
                    for (MenuEntry menu : cfg.menus) {
                        if (menu.id == null || menu.id.isEmpty()) {
                            menu.id = java.util.UUID.randomUUID().toString().substring(0, 8);
                        }
                        if (menu.activeWidgetIds == null) {
                            menu.activeWidgetIds = new ArrayList<>();
                        }
                    }
                    // Ensure profiles list is initialized and has at least a Default profile
                    if (cfg.profiles == null) {
                        cfg.profiles = new ArrayList<>();
                    }
                    for (ProfileEntry p : cfg.profiles) {
                        if (p.id == null || p.id.isEmpty()) {
                            p.id = java.util.UUID.randomUUID().toString().substring(0, 8);
                        }
                        if (p.name == null || p.name.isBlank()) {
                            p.name = "Profile";
                        }
                        if (p.activeWidgetIds == null) {
                            p.activeWidgetIds = new ArrayList<>();
                        }
                        if (p.autoApplyServers == null) {
                            p.autoApplyServers = new ArrayList<>();
                        }
                        if (p.touchBarAlignment == null) {
                            p.touchBarAlignment = "";
                        }
                    }
                    if (cfg.profiles.isEmpty()) {
                        cfg.profiles.add(new ProfileEntry("default", "Default", cfg.activeWidgetIds, new ArrayList<>(), ""));
                        cfg.selectedProfileId = "default";
                    } else if (cfg.selectedProfileId == null || cfg.getProfileById(cfg.selectedProfileId) == null) {
                        cfg.selectedProfileId = cfg.profiles.get(0).id;
                    }
                    // Strip removed holdable debug:f3 and fn:* widgets from legacy/menu/profile lists
                    if (cfg.activeWidgetIds != null) {
                        cfg.activeWidgetIds.removeIf(id -> "debug:f3".equals(id) || (id != null && id.startsWith("fn:")));
                    }
                    for (MenuEntry menu : cfg.menus) {
                        if (menu.activeWidgetIds != null) {
                            menu.activeWidgetIds.removeIf(id -> "debug:f3".equals(id) || (id != null && id.startsWith("fn:")));
                        }
                    }
                    for (ProfileEntry p : cfg.profiles) {
                        if (p.activeWidgetIds != null) {
                            p.activeWidgetIds.removeIf(id -> "debug:f3".equals(id) || (id != null && id.startsWith("fn:")));
                        }
                    }
                    cfg.syncLegacyActiveWidgets();
                    return cfg;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        ModConfig defaultCfg = new ModConfig();
        defaultCfg.macros.add(new MacroEntry("Home", "/home", MacroScope.GLOBAL, "", 1));
        defaultCfg.macros.add(new MacroEntry("Spawn", "/spawn", MacroScope.GLOBAL, "", 1));
        defaultCfg.profiles.add(new ProfileEntry("default", "Default", defaultCfg.activeWidgetIds, new ArrayList<>(), ""));
        defaultCfg.selectedProfileId = "default";
        defaultCfg.save();
        return defaultCfg;
    }

    public void save() {
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public MacroEntry getMacroById(String id) {
        if (id == null || macros == null) return null;
        for (MacroEntry m : macros) {
            if (id.equals(m.id)) {
                return m;
            }
        }
        return null;
    }

    public MenuEntry getMenuById(String id) {
        if (id == null || menus == null) return null;
        for (MenuEntry m : menus) {
            if (id.equals(m.id)) {
                return m;
            }
        }
        return null;
    }

    public ProfileEntry getProfileById(String id) {
        if (id == null || profiles == null) return null;
        for (ProfileEntry p : profiles) {
            if (id.equals(p.id)) {
                return p;
            }
        }
        return null;
    }

    public ProfileEntry getSelectedProfile() {
        ProfileEntry p = getProfileById(selectedProfileId);
        if (p != null) return p;
        if (profiles != null && !profiles.isEmpty()) return profiles.get(0);
        return null;
    }

    public ProfileEntry getMatchingAutoProfile(String worldOrServer) {
        if (profiles == null || worldOrServer == null || worldOrServer.isBlank() || "current".equals(worldOrServer)) {
            return null;
        }
        for (ProfileEntry p : profiles) {
            if (p.matchesServer(worldOrServer)) {
                return p;
            }
        }
        return null;
    }

    public ProfileEntry getEffectiveProfile(String worldOrServer) {
        ProfileEntry auto = getMatchingAutoProfile(worldOrServer);
        if (auto != null) return auto;
        return getSelectedProfile();
    }

    public List<String> getEffectiveWidgetIds(String worldOrServer) {
        ProfileEntry p = getEffectiveProfile(worldOrServer);
        if (p != null && p.activeWidgetIds != null) {
            return p.activeWidgetIds;
        }
        return activeWidgetIds != null ? activeWidgetIds : new ArrayList<>();
    }

    public String getEffectiveAlignment(String worldOrServer) {
        ProfileEntry p = getEffectiveProfile(worldOrServer);
        if (p != null && p.touchBarAlignment != null && !p.touchBarAlignment.isBlank()) {
            return p.touchBarAlignment;
        }
        return touchBarAlignment != null ? touchBarAlignment : "left";
    }

    public void syncLegacyActiveWidgets() {
        ProfileEntry p = getSelectedProfile();
        if (p != null && p.activeWidgetIds != null) {
            this.activeWidgetIds = new ArrayList<>(p.activeWidgetIds);
        }
    }

    public boolean isPluginEnabled(String pluginId) {
        if (pluginId == null || pluginId.isEmpty() || disabledPluginIds == null) {
            return true;
        }
        return !disabledPluginIds.contains(pluginId);
    }

    public void setPluginEnabled(String pluginId, boolean enabledState) {
        if (pluginId == null || pluginId.isEmpty()) return;
        if (disabledPluginIds == null) {
            disabledPluginIds = new ArrayList<>();
        }
        if (enabledState) {
            disabledPluginIds.remove(pluginId);
        } else if (!disabledPluginIds.contains(pluginId)) {
            disabledPluginIds.add(pluginId);
        }
        save();
    }

    public String getItemOption(String itemKey, String optKey, String defaultValue) {
        if (itemKey == null || optKey == null || itemSettings == null) {
            return defaultValue;
        }
        Map<String, String> map = itemSettings.get(itemKey);
        if (map == null || !map.containsKey(optKey)) {
            return defaultValue;
        }
        String val = map.get(optKey);
        return val != null ? val : defaultValue;
    }

    public boolean getItemBooleanOption(String itemKey, String optKey, boolean defaultValue) {
        String raw = getItemOption(itemKey, optKey, null);
        if (raw == null) return defaultValue;
        return Boolean.parseBoolean(raw);
    }

    public int getItemIntOption(String itemKey, String optKey, int defaultValue) {
        String raw = getItemOption(itemKey, optKey, null);
        if (raw == null) return defaultValue;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    public void setItemOption(String itemKey, String optKey, String value) {
        if (itemKey == null || itemKey.isEmpty() || optKey == null || optKey.isEmpty()) {
            return;
        }
        if (itemSettings == null) {
            itemSettings = new LinkedHashMap<>();
        }
        Map<String, String> map = itemSettings.computeIfAbsent(itemKey, k -> new LinkedHashMap<>());
        map.put(optKey, value != null ? value : "");
        save();
    }

    public LabelStyle getLabelStyle(String itemKey, LabelStyle defaultStyle) {
        String raw = getItemOption(itemKey, LabelStyle.OPTION_KEY, null);
        if (raw != null && !raw.isBlank()) {
            return LabelStyle.parse(raw, defaultStyle);
        }
        if ("perspective".equalsIgnoreCase(itemKey)) {
            return perspectiveIconOnly ? LabelStyle.ICON : LabelStyle.ICON_TEXT;
        }
        if ("chat".equalsIgnoreCase(itemKey)) {
            return chatIconOnly ? LabelStyle.ICON : LabelStyle.ICON_TEXT;
        }
        return defaultStyle != null ? defaultStyle : LabelStyle.ICON_TEXT;
    }

    public void setLabelStyle(String itemKey, LabelStyle style) {
        LabelStyle resolved = style != null ? style : LabelStyle.ICON_TEXT;
        if ("perspective".equalsIgnoreCase(itemKey)) {
            perspectiveIconOnly = (resolved == LabelStyle.ICON);
        } else if ("chat".equalsIgnoreCase(itemKey)) {
            chatIconOnly = (resolved == LabelStyle.ICON);
        }
        setItemOption(itemKey, LabelStyle.OPTION_KEY, resolved.displayName());
    }

    public static Screen createConfigScreen(Screen parent) {
        return new TouchBarConfigScreen(parent);
    }

    public static String getCurrentWorldOrServer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCurrentServer() != null && mc.getCurrentServer().ip != null) {
            return mc.getCurrentServer().ip;
        } else if (mc.getSingleplayerServer() != null) {
            return "singleplayer:" + mc.getSingleplayerServer().getWorldData().getLevelName();
        }
        return "current";
    }
}
