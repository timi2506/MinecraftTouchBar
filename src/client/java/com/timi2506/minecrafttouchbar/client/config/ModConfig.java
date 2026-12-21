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
import java.util.List;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("minecrafttouchbar.json").toFile();

    private static ModConfig INSTANCE;

    public boolean enabled = true;
    public boolean showEmptyHotbarSlots = false;
    public boolean enableLiveActivities = true;
    public List<String> disabledPluginIds = new ArrayList<>();
    public List<String> activeWidgetIds = new ArrayList<>(List.of("hotbar", "stats", "perspective", "chat"));
    public List<MacroEntry> macros = new ArrayList<>();
    public List<MenuEntry> menus = new ArrayList<>();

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
                    return cfg;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        ModConfig defaultCfg = new ModConfig();
        defaultCfg.macros.add(new MacroEntry("Home", "/home", MacroScope.GLOBAL, "", 1));
        defaultCfg.macros.add(new MacroEntry("Spawn", "/spawn", MacroScope.GLOBAL, "", 1));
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
