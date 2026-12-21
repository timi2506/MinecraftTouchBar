package com.timi2506.minecrafttouchbar.client.config;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MenuEntry {
    public String id;
    public String name;
    public String iconItemId; // e.g. "minecraft:chest", "minecraft:compass"
    public boolean iconOnly;  // true = Only Icon, false = Icon & Text
    public List<String> activeWidgetIds = new ArrayList<>();

    public MenuEntry() {
        this("Menu", "minecraft:chest", false);
    }

    public MenuEntry(String name, String iconItemId, boolean iconOnly) {
        this(UUID.randomUUID().toString().substring(0, 8), name, iconItemId, iconOnly, new ArrayList<>());
    }

    public MenuEntry(String id, String name, String iconItemId, boolean iconOnly, List<String> activeWidgetIds) {
        this.id = id != null ? id : UUID.randomUUID().toString().substring(0, 8);
        this.name = name != null && !name.isEmpty() ? name : "Menu";
        this.iconItemId = iconItemId != null ? iconItemId : "minecraft:chest";
        this.iconOnly = iconOnly;
        this.activeWidgetIds = activeWidgetIds != null ? new ArrayList<>(activeWidgetIds) : new ArrayList<>();
    }

    public String getIconItemId() {
        return iconItemId != null ? iconItemId : "minecraft:chest";
    }

    public boolean isIconOnly() {
        return iconOnly;
    }
}
