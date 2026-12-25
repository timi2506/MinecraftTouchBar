package com.timi2506.minecrafttouchbar.client.config;

import com.timi2506.minecrafttouchbar.api.TouchBarControlOption;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Per-item configuration definitions for built-in Touch Bar widgets.
 */
public final class BuiltInWidgetSettings {
    private static final List<TouchBarControlOption> HOTBAR_OPTIONS = List.of(
            TouchBarControlOption.toggle(
                    "showEmptySlots",
                    "Show Empty Hotbar Slots",
                    "Render all 9 hotbar slots even when empty",
                    false
            ),
            TouchBarControlOption.toggle(
                    "showItemCounts",
                    "Show Item Counts",
                    "Display stack count numbers on hotbar slots",
                    true
            ),
            TouchBarControlOption.toggle(
                    "hideDefaultHotbar",
                    "Hide Default Hotbar",
                    "Hide the in-game hotbar while the Touch Bar hotbar is visible",
                    false
            )
    );

    private static final List<TouchBarControlOption> STATS_OPTIONS = List.of(
            TouchBarControlOption.toggle(
                    "showHealth",
                    "Show Health",
                    "Display heart icon and current health points",
                    true
            ),
            TouchBarControlOption.toggle(
                    "showFood",
                    "Show Hunger",
                    "Display food icon and saturation/hunger level",
                    true
            ),
            TouchBarControlOption.toggle(
                    "showArmor",
                    "Show Armor",
                    "Display armor icon and defense points when wearing armor",
                    true
            ),
            TouchBarControlOption.toggle(
                    "hideDefaultStatusHud",
                    "Hide Default Status HUD",
                    "Hide in-game hearts, hunger & armor while Touch Bar Status HUD is visible",
                    false
            )
    );

    private static final List<TouchBarControlOption> PERSPECTIVE_OPTIONS = List.of(
            LabelStyle.createOption(LabelStyle.ICON_TEXT)
    );

    private static final List<TouchBarControlOption> CHAT_OPTIONS = List.of(
            LabelStyle.createOption(LabelStyle.ICON_TEXT),
            TouchBarControlOption.text(
                    "label",
                    "Button Label",
                    "Custom text shown next to the chat icon",
                    "Chat"
            )
    );

    private static final List<TouchBarControlOption> SETTINGS_OPTIONS = List.of(
            LabelStyle.createOption(LabelStyle.ICON_TEXT),
            TouchBarControlOption.text(
                    "label",
                    "Button Label",
                    "Custom text shown on the TouchBar Settings button",
                    "Settings"
            )
    );

    private BuiltInWidgetSettings() {
    }

    public static boolean hasSettings(String widgetId) {
        return !getOptions(widgetId).isEmpty();
    }

    public static List<TouchBarControlOption> getOptions(String widgetId) {
        if (widgetId == null) return List.of();
        return switch (widgetId.toLowerCase()) {
            case "hotbar" -> HOTBAR_OPTIONS;
            case "stats" -> STATS_OPTIONS;
            case "perspective" -> PERSPECTIVE_OPTIONS;
            case "chat" -> CHAT_OPTIONS;
            case "settings" -> SETTINGS_OPTIONS;
            default -> List.of();
        };
    }

    public static String getTitle(String widgetId) {
        if (widgetId == null) return "Widget Settings";
        return switch (widgetId.toLowerCase()) {
            case "hotbar" -> "Hotbar Settings";
            case "stats" -> "Status HUD Settings";
            case "perspective" -> "Perspective Settings";
            case "chat" -> "Chat Button Settings";
            case "settings" -> "TouchBar Settings";
            default -> "Widget Settings";
        };
    }

    public static ItemStack getPreviewIcon(String widgetId) {
        if (widgetId == null) return ItemStack.EMPTY;
        return switch (widgetId.toLowerCase()) {
            case "hotbar" -> McCompat.createItemStack(Items.CRAFTING_TABLE);
            case "stats" -> McCompat.createItemStack(Items.GOLDEN_APPLE);
            case "perspective" -> McCompat.createItemStack(Items.SPYGLASS);
            case "chat" -> McCompat.createItemStack(Items.WRITABLE_BOOK);
            case "settings" -> McCompat.createItemStack(Items.COMPARATOR);
            default -> ItemStack.EMPTY;
        };
    }

    public static Object getValue(String widgetId, TouchBarControlOption opt) {
        ModConfig cfg = ModConfig.get();
        if (widgetId == null || opt == null) return null;
        String w = widgetId.toLowerCase();
        String k = opt.getKey();
        return switch (w) {
            case "hotbar" -> switch (k) {
                case "showEmptySlots" -> cfg.showEmptyHotbarSlots;
                case "showItemCounts" -> cfg.hotbarShowItemCounts;
                case "hideDefaultHotbar" -> cfg.hotbarHideDefault;
                default -> opt.getDefaultBoolean();
            };
            case "stats" -> switch (k) {
                case "showHealth" -> cfg.statsShowHealth;
                case "showFood" -> cfg.statsShowFood;
                case "showArmor" -> cfg.statsShowArmor;
                case "hideDefaultStatusHud" -> cfg.statsHideDefault;
                default -> opt.getDefaultBoolean();
            };
            case "perspective" -> switch (k) {
                case LabelStyle.OPTION_KEY -> cfg.getLabelStyle("perspective", LabelStyle.ICON_TEXT).displayName();
                default -> opt.getDefaultString();
            };
            case "chat" -> switch (k) {
                case LabelStyle.OPTION_KEY -> cfg.getLabelStyle("chat", LabelStyle.ICON_TEXT).displayName();
                case "label" -> cfg.chatLabel != null ? cfg.chatLabel : "Chat";
                default -> opt.getDefaultString();
            };
            case "settings" -> switch (k) {
                case LabelStyle.OPTION_KEY -> cfg.getLabelStyle("settings", LabelStyle.ICON_TEXT).displayName();
                case "label" -> cfg.settingsLabel != null ? cfg.settingsLabel : "Settings";
                default -> opt.getDefaultString();
            };
            default -> null;
        };
    }

    public static void setValue(String widgetId, TouchBarControlOption opt, Object value) {
        ModConfig cfg = ModConfig.get();
        if (widgetId == null || opt == null) return;
        String w = widgetId.toLowerCase();
        String k = opt.getKey();
        switch (w) {
            case "hotbar" -> {
                if ("showEmptySlots".equals(k)) cfg.showEmptyHotbarSlots = Boolean.TRUE.equals(value);
                else if ("showItemCounts".equals(k)) cfg.hotbarShowItemCounts = Boolean.TRUE.equals(value);
                else if ("hideDefaultHotbar".equals(k)) cfg.hotbarHideDefault = Boolean.TRUE.equals(value);
            }
            case "stats" -> {
                if ("showHealth".equals(k)) cfg.statsShowHealth = Boolean.TRUE.equals(value);
                else if ("showFood".equals(k)) cfg.statsShowFood = Boolean.TRUE.equals(value);
                else if ("showArmor".equals(k)) cfg.statsShowArmor = Boolean.TRUE.equals(value);
                else if ("hideDefaultStatusHud".equals(k)) cfg.statsHideDefault = Boolean.TRUE.equals(value);
            }
            case "perspective" -> {
                if (LabelStyle.OPTION_KEY.equals(k)) {
                    cfg.setLabelStyle("perspective", LabelStyle.parse(value != null ? value.toString() : null, LabelStyle.ICON_TEXT));
                }
            }
            case "chat" -> {
                if (LabelStyle.OPTION_KEY.equals(k)) {
                    cfg.setLabelStyle("chat", LabelStyle.parse(value != null ? value.toString() : null, LabelStyle.ICON_TEXT));
                } else if ("label".equals(k)) {
                    cfg.chatLabel = value != null ? value.toString() : "Chat";
                }
            }
            case "settings" -> {
                if (LabelStyle.OPTION_KEY.equals(k)) {
                    cfg.setLabelStyle("settings", LabelStyle.parse(value != null ? value.toString() : null, LabelStyle.ICON_TEXT));
                } else if ("label".equals(k)) {
                    cfg.settingsLabel = value != null ? value.toString() : "Settings";
                }
            }
        }
        cfg.save();
        opt.notifyChange(value);
    }
}
