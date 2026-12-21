package com.timi2506.minecrafttouchbar.client.config;

public enum MacroScope {
    GLOBAL("Global (All Worlds & Servers)"),
    WORLD_ONLY("Current World / Server Only");

    private final String displayName;

    MacroScope(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
