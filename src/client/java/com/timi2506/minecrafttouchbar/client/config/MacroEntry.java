package com.timi2506.minecrafttouchbar.client.config;

import java.util.UUID;

public class MacroEntry {
    public String id;
    public String name;
    public String command;
    public MacroScope scope;
    public String boundWorldOrServer;
    public int width;
    public String iconItemId; // e.g. "minecraft:diamond_sword"
    public boolean iconOnly;  // true = Only Icon, false = Icon & Text
    public String labelStyle; // "Icon + Text", "Icon", or "Text"

    public MacroEntry() {
        this("Home", "/home", MacroScope.GLOBAL, "", 1, "", false);
    }

    public MacroEntry(String name, String command, MacroScope scope, String boundWorldOrServer, int width) {
        this(UUID.randomUUID().toString().substring(0, 8), name, command, scope, boundWorldOrServer, width, "", false);
    }

    public MacroEntry(String name, String command, MacroScope scope, String boundWorldOrServer, int width, String iconItemId, boolean iconOnly) {
        this(UUID.randomUUID().toString().substring(0, 8), name, command, scope, boundWorldOrServer, width, iconItemId, iconOnly);
    }

    public MacroEntry(String id, String name, String command, MacroScope scope, String boundWorldOrServer, int width, String iconItemId, boolean iconOnly) {
        this.id = id != null ? id : UUID.randomUUID().toString().substring(0, 8);
        this.name = name != null ? name : "Macro";
        this.command = command != null ? command : "/help";
        this.scope = scope != null ? scope : MacroScope.GLOBAL;
        this.boundWorldOrServer = boundWorldOrServer != null ? boundWorldOrServer : "";
        this.width = Math.max(1, width);
        this.iconItemId = iconItemId != null ? iconItemId : "";
        this.iconOnly = iconOnly;
    }

    public String getIconItemId() {
        return iconItemId != null ? iconItemId : "";
    }

    public boolean isIconOnly() {
        return getLabelStyle() == LabelStyle.ICON;
    }

    public LabelStyle getLabelStyle() {
        return LabelStyle.parse(this.labelStyle, this.iconOnly ? LabelStyle.ICON : LabelStyle.ICON_TEXT);
    }

    public void setLabelStyle(LabelStyle style) {
        LabelStyle resolved = style != null ? style : LabelStyle.ICON_TEXT;
        this.labelStyle = resolved.displayName();
        this.iconOnly = (resolved == LabelStyle.ICON);
    }
}
