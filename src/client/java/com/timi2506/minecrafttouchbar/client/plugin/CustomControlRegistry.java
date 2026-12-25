package com.timi2506.minecrafttouchbar.client.plugin;

import com.timi2506.minecrafttouchbar.MinecraftTouchBar;
import com.timi2506.minecrafttouchbar.api.TouchBarControl;
import com.timi2506.minecrafttouchbar.api.TouchBarControlKind;
import com.timi2506.minecrafttouchbar.client.config.LabelStyle;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarBridge;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Registry and runtime state manager for third-party custom Touch Bar controls and preset menus.
 */
public final class CustomControlRegistry {
    public record PresetMenu(String pluginId, String ownerModId, String ownerModName, String name, String iconItemId, List<String> controlWidgetIds) {
        public PresetMenu(String pluginId, String name, String iconItemId, List<String> controlWidgetIds) {
            this(pluginId, "", "", name, iconItemId, controlWidgetIds);
        }
    }

    public record ModControlGroup(String modId, String modName, List<TouchBarControl> controls, List<PresetMenu> presetMenus) {
    }

    public static final class RegisteredControl {
        private TouchBarControl control;
        private final String ownerModId;
        private final String ownerModName;
        private boolean activeState;
        private String lastSentLabel;
        private boolean lastSentActive;
        private float lastSentProgress;
        private String visibleNativeId;

        RegisteredControl(TouchBarControl control, String ownerModId, String ownerModName) {
            this.control = control;
            this.ownerModId = ownerModId;
            this.ownerModName = ownerModName;
            this.activeState = control.isInitialActive();
            this.lastSentLabel = control.getLabel();
            this.lastSentActive = this.activeState;
            this.lastSentProgress = -1.0f;
            this.visibleNativeId = null;
        }

        public TouchBarControl getControl() {
            return control;
        }

        public String getOwnerModId() {
            return ownerModId;
        }

        public String getOwnerModName() {
            return ownerModName;
        }

        public boolean isActiveState() {
            return activeState;
        }
    }

    private static final Map<String, RegisteredControl> CONTROLS = new LinkedHashMap<>();
    private static final List<PresetMenu> PRESET_MENUS = new ArrayList<>();

    private CustomControlRegistry() {
    }

    private static String[] resolveModOwner(String pluginId, String fallbackCategory) {
        if (pluginId != null && !pluginId.isEmpty()) {
            LiveActivityManager.PluginContainerInfo info = LiveActivityManager.getPluginInfo(pluginId);
            if (info != null) {
                return new String[]{info.getModId(), info.getModName()};
            }
            Optional<ModContainer> mc = FabricLoader.getInstance().getModContainer(pluginId);
            if (mc.isPresent()) {
                return new String[]{mc.get().getMetadata().getId(), mc.get().getMetadata().getName()};
            }
        }
        String initModId = LiveActivityManager.getCurrentInitializingModId();
        if (initModId != null && !initModId.isEmpty()) {
            String initModName = LiveActivityManager.getCurrentInitializingModName();
            return new String[]{initModId, (initModName != null && !initModName.isEmpty()) ? initModName : initModId};
        }
        if (pluginId != null && !pluginId.isEmpty()) {
            String name = (fallbackCategory != null && !fallbackCategory.isBlank() && !"Custom".equalsIgnoreCase(fallbackCategory))
                    ? fallbackCategory
                    : pluginId;
            return new String[]{pluginId, name};
        }
        return new String[]{"other", "Other Mods"};
    }

    public static synchronized void register(TouchBarControl control) {
        if (control == null || control.getId() == null || control.getId().isEmpty()) {
            return;
        }
        RegisteredControl existing = CONTROLS.get(control.getId());
        if (existing != null) {
            existing.control = control;
        } else {
            String[] owner = resolveModOwner(control.getPluginId(), control.getCategory());
            CONTROLS.put(control.getId(), new RegisteredControl(control, owner[0], owner[1]));
        }
        MinecraftTouchBar.LOGGER.info("Registered custom TouchBar control '{}' ({})", control.getDisplayName(), control.getWidgetId());
        refreshLayoutIfReady();
    }

    public static synchronized void unregister(String controlId) {
        if (controlId == null) return;
        if (CONTROLS.remove(controlId) != null) {
            refreshLayoutIfReady();
        }
    }

    public static synchronized void update(TouchBarControl control) {
        if (control == null || control.getId() == null) return;
        RegisteredControl entry = CONTROLS.get(control.getId());
        if (entry == null) {
            register(control);
            return;
        }
        entry.control = control;
        pushControlUpdate(entry, true);
    }

    public static synchronized void refresh(String controlId) {
        if (controlId == null) return;
        RegisteredControl entry = CONTROLS.get(controlId);
        if (entry != null) {
            pushControlUpdate(entry, true);
        }
    }

    public static synchronized void registerPresetMenu(String pluginId, String menuName, String iconItemId, List<String> controlIds) {
        if (menuName == null || menuName.trim().isEmpty() || controlIds == null || controlIds.isEmpty()) {
            return;
        }
        List<String> widgetIds = new ArrayList<>(controlIds.size());
        for (String id : controlIds) {
            if (id == null || id.trim().isEmpty()) continue;
            widgetIds.add(id.startsWith("plugin:") ? id : ("plugin:" + id.trim()));
        }
        if (widgetIds.isEmpty()) return;

        PRESET_MENUS.removeIf(p -> p.name().equalsIgnoreCase(menuName.trim())
                && (pluginId == null || pluginId.equals(p.pluginId())));
        String[] owner = resolveModOwner(pluginId, menuName);
        PRESET_MENUS.add(new PresetMenu(
                pluginId != null ? pluginId : "",
                owner[0],
                owner[1],
                menuName.trim(),
                (iconItemId != null && !iconItemId.isEmpty()) ? iconItemId : "minecraft:chest",
                Collections.unmodifiableList(widgetIds)
        ));
    }

    public static synchronized List<PresetMenu> getPresetMenus() {
        List<PresetMenu> out = new ArrayList<>();
        ModConfig cfg = ModConfig.get();
        for (PresetMenu pm : PRESET_MENUS) {
            if (pm.pluginId().isEmpty() || cfg.isPluginEnabled(pm.pluginId())) {
                out.add(pm);
            }
        }
        return out;
    }

    public static synchronized TouchBarControl getByWidgetId(String widgetId) {
        if (widgetId == null || !widgetId.startsWith("plugin:")) {
            return null;
        }
        RegisteredControl entry = CONTROLS.get(widgetId.substring("plugin:".length()));
        return entry != null ? entry.control : null;
    }

    public static synchronized RegisteredControl getEntryByWidgetId(String widgetId) {
        if (widgetId == null || !widgetId.startsWith("plugin:")) {
            return null;
        }
        return CONTROLS.get(widgetId.substring("plugin:".length()));
    }

    public static synchronized List<TouchBarControl> getAllControls() {
        List<TouchBarControl> list = new ArrayList<>(CONTROLS.size());
        for (RegisteredControl rc : CONTROLS.values()) {
            list.add(rc.control);
        }
        return list;
    }

    public static synchronized List<TouchBarControl> getEnabledControls() {
        ModConfig cfg = ModConfig.get();
        List<TouchBarControl> list = new ArrayList<>();
        for (RegisteredControl rc : CONTROLS.values()) {
            String pid = rc.control.getPluginId();
            if (pid == null || pid.isEmpty() || cfg.isPluginEnabled(pid)) {
                list.add(rc.control);
            }
        }
        return list;
    }

    public static synchronized List<ModControlGroup> getEnabledModGroups() {
        ModConfig cfg = ModConfig.get();
        Map<String, String> modNames = new LinkedHashMap<>();
        Map<String, List<TouchBarControl>> controlsByMod = new LinkedHashMap<>();
        Map<String, List<PresetMenu>> presetsByMod = new LinkedHashMap<>();

        for (RegisteredControl rc : CONTROLS.values()) {
            String pid = rc.control.getPluginId();
            if (pid != null && !pid.isEmpty() && !cfg.isPluginEnabled(pid)) {
                continue;
            }
            String modId = rc.ownerModId != null ? rc.ownerModId : "other";
            modNames.putIfAbsent(modId, rc.ownerModName != null ? rc.ownerModName : modId);
            controlsByMod.computeIfAbsent(modId, k -> new ArrayList<>()).add(rc.control);
        }

        for (PresetMenu pm : PRESET_MENUS) {
            if (!pm.pluginId().isEmpty() && !cfg.isPluginEnabled(pm.pluginId())) {
                continue;
            }
            String modId = (pm.ownerModId() != null && !pm.ownerModId().isEmpty()) ? pm.ownerModId() : "other";
            modNames.putIfAbsent(modId, (pm.ownerModName() != null && !pm.ownerModName().isEmpty()) ? pm.ownerModName() : modId);
            presetsByMod.computeIfAbsent(modId, k -> new ArrayList<>()).add(pm);
        }

        List<ModControlGroup> groups = new ArrayList<>(modNames.size());
        for (Map.Entry<String, String> entry : modNames.entrySet()) {
            String modId = entry.getKey();
            groups.add(new ModControlGroup(
                    modId,
                    entry.getValue(),
                    Collections.unmodifiableList(controlsByMod.getOrDefault(modId, List.of())),
                    Collections.unmodifiableList(presetsByMod.getOrDefault(modId, List.of()))
            ));
        }
        return groups;
    }

    public static synchronized ModControlGroup getEnabledModGroup(String modId) {
        if (modId == null) return null;
        for (ModControlGroup group : getEnabledModGroups()) {
            if (modId.equals(group.modId())) {
                return group;
            }
        }
        return null;
    }

    public static boolean isControlEnabled(TouchBarControl control) {
        if (control == null) return false;
        String pid = control.getPluginId();
        return pid == null || pid.isEmpty() || ModConfig.get().isPluginEnabled(pid);
    }

    public static synchronized void clearVisibleControls() {
        for (RegisteredControl rc : CONTROLS.values()) {
            rc.visibleNativeId = null;
        }
    }

    public static synchronized void markVisible(String controlId, String nativeIdentifier) {
        RegisteredControl rc = CONTROLS.get(controlId);
        if (rc != null) {
            rc.visibleNativeId = nativeIdentifier;
            rc.lastSentLabel = evaluateLabel(rc);
            rc.lastSentActive = evaluateActive(rc);
            rc.lastSentProgress = evaluateProgress(rc);
        }
    }

    public static String evaluateLabel(RegisteredControl rc) {
        TouchBarControl c = rc.control;
        if (c.getLabelSupplier() != null) {
            try {
                String supplied = c.getLabelSupplier().get();
                if (supplied != null) return supplied;
            } catch (Throwable ignored) {
            }
        }
        return c.getLabel();
    }

    public static boolean evaluateActive(RegisteredControl rc) {
        TouchBarControl c = rc.control;
        if (c.getStateSupplier() != null) {
            try {
                rc.activeState = c.getStateSupplier().getAsBoolean();
            } catch (Throwable ignored) {
            }
        }
        return rc.activeState;
    }

    public static float evaluateProgress(RegisteredControl rc) {
        TouchBarControl c = rc.control;
        if (c.getProgressSupplier() != null) {
            try {
                double val = c.getProgressSupplier().getAsDouble();
                if (val < 0.0 || Double.isNaN(val)) return -1.0f;
                return (float) Math.max(0.0, Math.min(1.0, val));
            } catch (Throwable ignored) {
            }
        }
        return -1.0f;
    }

    public static synchronized void handleClick(String controlId) {
        RegisteredControl rc = CONTROLS.get(controlId);
        if (rc == null || !isControlEnabled(rc.control)) return;
        TouchBarControl c = rc.control;

        if (c.getKind() == TouchBarControlKind.TOGGLE) {
            boolean next = !evaluateActive(rc);
            rc.activeState = next;
            if (c.getOnToggle() != null) {
                try {
                    c.getOnToggle().accept(next);
                } catch (Throwable t) {
                    MinecraftTouchBar.LOGGER.error("Error in TouchBarControl onToggle '{}': {}", c.getId(), t.getMessage(), t);
                }
            }
        }
        if (c.getOnClick() != null) {
            try {
                c.getOnClick().run();
            } catch (Throwable t) {
                MinecraftTouchBar.LOGGER.error("Error in TouchBarControl onClick '{}': {}", c.getId(), t.getMessage(), t);
            }
        }
        pushControlUpdate(rc, true);
    }

    public static synchronized void handlePress(String controlId) {
        RegisteredControl rc = CONTROLS.get(controlId);
        if (rc == null || !isControlEnabled(rc.control)) return;
        if (rc.control.getOnPress() != null) {
            try {
                rc.control.getOnPress().run();
            } catch (Throwable t) {
                MinecraftTouchBar.LOGGER.error("Error in TouchBarControl onPress '{}': {}", controlId, t.getMessage(), t);
            }
        }
    }

    public static synchronized void handleRelease(String controlId) {
        RegisteredControl rc = CONTROLS.get(controlId);
        if (rc == null) return;
        if (rc.control.getOnRelease() != null) {
            try {
                rc.control.getOnRelease().run();
            } catch (Throwable t) {
                MinecraftTouchBar.LOGGER.error("Error in TouchBarControl onRelease '{}': {}", controlId, t.getMessage(), t);
            }
        }
    }

    public static synchronized void tickDynamicControls() {
        if (!TouchBarBridge.isSupported()) return;
        for (RegisteredControl rc : CONTROLS.values()) {
            if (rc.visibleNativeId != null && rc.control.getKind() != TouchBarControlKind.HOLD_KEY) {
                pushControlUpdate(rc, false);
            }
        }
    }

    private static void pushControlUpdate(RegisteredControl rc, boolean force) {
        if (rc.visibleNativeId == null || !TouchBarBridge.isSupported()) {
            return;
        }
        LabelStyle defaultStyle = rc.control.isIconOnly() ? LabelStyle.ICON : LabelStyle.ICON_TEXT;
        LabelStyle style = ModConfig.get().getLabelStyle(rc.control.getWidgetId(), defaultStyle);
        boolean hasIcon = (rc.control.getIconPng() != null && rc.control.getIconPng().length > 0)
                || (rc.control.getPreviewItem() != null && !rc.control.getPreviewItem().isEmpty());
        String label = (style == LabelStyle.ICON && hasIcon) ? "" : evaluateLabel(rc);
        boolean active = evaluateActive(rc);
        float progress = evaluateProgress(rc);

        if (!force && label.equals(rc.lastSentLabel) && active == rc.lastSentActive
                && Math.abs(progress - rc.lastSentProgress) < 0.015f) {
            return;
        }

        rc.lastSentLabel = label;
        rc.lastSentActive = active;
        rc.lastSentProgress = progress;
        TouchBarBridge.updatePluginButton(rc.visibleNativeId, label, active, progress);
    }

    private static void refreshLayoutIfReady() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.isSameThread() && TouchBarBridge.isSupported()) {
            TouchBarManager.syncLayout();
        }
    }
}
