package com.timi2506.minecrafttouchbar.client.integration;

import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Optional runtime integration for Litematica (auto-detected via FabricLoader).
 * Uses reflection so MinecraftTouchBar has zero hard dependency on Litematica or MaLiLib.
 */
public final class LitematicaIntegration {
    public record LitematicaAction(
            String id,
            String widgetId,
            String displayName,
            String touchBarLabel,
            String iconItemId,
            Item previewItem
    ) {
    }

    private static final List<LitematicaAction> ACTIONS = List.of(
            new LitematicaAction("menu", "litematica:menu", "Main Menu", "Litematica", "minecraft:stick", Items.STICK),
            new LitematicaAction("settings", "litematica:settings", "Settings", "Settings", "minecraft:comparator", Items.COMPARATOR),
            new LitematicaAction("load", "litematica:load", "Load Schem", "Load", "minecraft:writable_book", Items.WRITABLE_BOOK),
            new LitematicaAction("placements", "litematica:placements", "Placements", "Placements", "minecraft:scaffolding", Items.SCAFFOLDING),
            new LitematicaAction("loaded", "litematica:loaded", "Loaded List", "Loaded", "minecraft:bookshelf", Items.BOOKSHELF),
            new LitematicaAction("materials", "litematica:materials", "Material List", "Materials", "minecraft:chest", Items.CHEST),
            new LitematicaAction("layers", "litematica:layers", "Render Layers", "Layers", "minecraft:glass", Items.GLASS),
            new LitematicaAction("areas", "litematica:areas", "Area Select", "Areas", "minecraft:wooden_axe", Items.WOODEN_AXE),
            new LitematicaAction("toggle_render", "litematica:toggle_render", "Toggle Render", "Render", "minecraft:ender_eye", Items.ENDER_EYE),
            new LitematicaAction("easy_place", "litematica:easy_place", "Easy Place", "EasyPlace", "minecraft:piston", Items.PISTON),
            new LitematicaAction("layer_up", "litematica:layer_up", "Layer +1", "Layer +", "minecraft:emerald", Items.EMERALD),
            new LitematicaAction("layer_down", "litematica:layer_down", "Layer -1", "Layer -", "minecraft:redstone", Items.REDSTONE)
    );

    private LitematicaIntegration() {
    }

    public static boolean isInstalled() {
        return FabricLoader.getInstance().isModLoaded("litematica");
    }

    public static List<LitematicaAction> getActions() {
        return ACTIONS;
    }

    public static LitematicaAction getByWidgetId(String widgetId) {
        if (widgetId == null) return null;
        for (LitematicaAction action : ACTIONS) {
            if (action.widgetId().equalsIgnoreCase(widgetId)) {
                return action;
            }
        }
        return null;
    }

    public static List<String> getDefaultSubMenuWidgetIds() {
        return List.of(
                "litematica:menu",
                "litematica:settings",
                "litematica:load",
                "litematica:placements",
                "litematica:materials",
                "litematica:layers",
                "litematica:toggle_render",
                "litematica:easy_place",
                "litematica:layer_up",
                "litematica:layer_down"
        );
    }

    public static void execute(String widgetId) {
        if (!isInstalled() || widgetId == null) {
            return;
        }

        try {
            switch (widgetId) {
                case "litematica:menu" -> openSimpleGui("fi.dy.masa.litematica.gui.GuiMainMenu");
                case "litematica:settings" -> openSettingsGui();
                case "litematica:load" -> openSimpleGui("fi.dy.masa.litematica.gui.GuiSchematicLoad");
                case "litematica:placements" -> openSimpleGui("fi.dy.masa.litematica.gui.GuiSchematicPlacementsList");
                case "litematica:loaded" -> openSimpleGui("fi.dy.masa.litematica.gui.GuiSchematicLoadedList");
                case "litematica:layers" -> openSimpleGui("fi.dy.masa.litematica.gui.GuiRenderLayer");
                case "litematica:areas" -> openSimpleGui("fi.dy.masa.litematica.gui.GuiAreaSelectionManager");
                case "litematica:materials" -> openMaterialListGui();
                case "litematica:toggle_render" -> toggleMainRendering();
                case "litematica:easy_place" -> toggleEasyPlace();
                case "litematica:layer_up" -> moveRenderLayer(1);
                case "litematica:layer_down" -> moveRenderLayer(-1);
                default -> MinecraftTouchBar.LOGGER.warn("Unknown Litematica widget action: {}", widgetId);
            }
        } catch (Throwable t) {
            MinecraftTouchBar.LOGGER.error("Failed to execute Litematica TouchBar action '{}': {}", widgetId, t.getMessage(), t);
        }
    }

    private static void openMalilibGui(Screen screen) throws Exception {
        Class<?> guiBaseClass = Class.forName("fi.dy.masa.malilib.gui.GuiBase");
        Method openGui = guiBaseClass.getMethod("openGui", Screen.class);
        openGui.invoke(null, screen);
    }

    private static void openSimpleGui(String className) throws Exception {
        Class<?> guiClass = Class.forName(className);
        Screen screen = (Screen) guiClass.getConstructor().newInstance();
        openMalilibGui(screen);
    }

    private static void openSettingsGui() throws Exception {
        Class<?> dataManagerClass = Class.forName("fi.dy.masa.litematica.data.DataManager");
        Class<?> tabClass = Class.forName("fi.dy.masa.litematica.gui.GuiConfigs$ConfigGuiTab");

        Object currentTab = dataManagerClass.getMethod("getConfigGuiTab").invoke(null);
        Object renderLayersTab = Enum.valueOf(tabClass.asSubclass(Enum.class), "RENDER_LAYERS");
        if (currentTab == renderLayersTab) {
            Object genericTab = Enum.valueOf(tabClass.asSubclass(Enum.class), "GENERIC");
            dataManagerClass.getMethod("setConfigGuiTab", tabClass).invoke(null, genericTab);
        }

        openSimpleGui("fi.dy.masa.litematica.gui.GuiConfigs");
    }

    private static void openMaterialListGui() throws Exception {
        Class<?> dataManagerClass = Class.forName("fi.dy.masa.litematica.data.DataManager");
        Object materialList = dataManagerClass.getMethod("getMaterialList").invoke(null);

        if (materialList == null) {
            Object placementManager = dataManagerClass.getMethod("getSchematicPlacementManager").invoke(null);
            if (placementManager != null) {
                Object selectedPlacement = placementManager.getClass().getMethod("getSelectedSchematicPlacement").invoke(placementManager);
                if (selectedPlacement != null) {
                    materialList = selectedPlacement.getClass().getMethod("getMaterialList").invoke(selectedPlacement);
                    if (materialList != null) {
                        materialList.getClass().getMethod("reCreateMaterialList").invoke(materialList);
                    }
                }
            }
        }

        if (materialList != null) {
            Class<?> matBaseClass = Class.forName("fi.dy.masa.litematica.materials.MaterialListBase");
            Class<?> guiMatClass = Class.forName("fi.dy.masa.litematica.gui.GuiMaterialList");
            Constructor<?> ctor = guiMatClass.getConstructor(matBaseClass);
            Screen screen = (Screen) ctor.newInstance(materialList);
            openMalilibGui(screen);
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendOverlayMessage(Component.literal("§cNo Litematica placement selected for Material List"));
            }
        }
    }

    private static void toggleMainRendering() throws Exception {
        Class<?> visualsClass = Class.forName("fi.dy.masa.litematica.config.Configs$Visuals");
        Field enableRenderingField = visualsClass.getField("ENABLE_RENDERING");
        Object cfg = enableRenderingField.get(null);

        cfg.getClass().getMethod("toggleBooleanValue").invoke(cfg);
        boolean enabled = (Boolean) cfg.getClass().getMethod("getBooleanValue").invoke(cfg);

        Class<?> dataManagerClass = Class.forName("fi.dy.masa.litematica.data.DataManager");
        Object placementManager = dataManagerClass.getMethod("getSchematicPlacementManager").invoke(null);
        if (placementManager != null) {
            placementManager.getClass().getMethod("onToggleMainRendering", boolean.class).invoke(placementManager, enabled);
        }

        if (enabled) {
            Class<?> refresherClass = Class.forName("fi.dy.masa.litematica.util.SchematicWorldRefresher");
            Object refresher = refresherClass.getField("INSTANCE").get(null);
            refresherClass.getMethod("updateAll").invoke(refresher);
        }

        printBooleanToggleMessage(cfg, enabled);
    }

    private static void toggleEasyPlace() throws Exception {
        Class<?> genericClass = Class.forName("fi.dy.masa.litematica.config.Configs$Generic");
        Field easyPlaceField = genericClass.getField("EASY_PLACE_MODE");
        Object cfg = easyPlaceField.get(null);

        cfg.getClass().getMethod("toggleBooleanValue").invoke(cfg);
        boolean enabled = (Boolean) cfg.getClass().getMethod("getBooleanValue").invoke(cfg);

        printBooleanToggleMessage(cfg, enabled);
    }

    private static void printBooleanToggleMessage(Object cfg, boolean enabled) throws Exception {
        String prettyName = (String) cfg.getClass().getMethod("getPrettyName").invoke(cfg);
        Class<?> infoUtilsClass = Class.forName("fi.dy.masa.malilib.util.InfoUtils");
        infoUtilsClass.getMethod("printBooleanConfigToggleMessage", String.class, boolean.class)
                .invoke(null, prettyName, enabled);
    }

    private static void moveRenderLayer(int delta) throws Exception {
        Class<?> dataManagerClass = Class.forName("fi.dy.masa.litematica.data.DataManager");
        Object layerRange = dataManagerClass.getMethod("getRenderLayerRange").invoke(null);
        if (layerRange != null) {
            layerRange.getClass().getMethod("moveLayer", int.class).invoke(layerRange, delta);
            String layerStr = (String) layerRange.getClass().getMethod("getCurrentLayerString").invoke(layerRange);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendOverlayMessage(Component.literal("§bLitematica Layer: §f" + layerStr));
            }
        }
    }
}
