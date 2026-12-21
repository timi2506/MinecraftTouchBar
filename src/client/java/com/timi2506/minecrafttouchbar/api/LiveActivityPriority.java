package com.timi2506.minecrafttouchbar.api;

/**
 * Priority level for a Touch Bar Live Activity.
 * Higher-priority activities can preempt lower-priority ones currently displayed.
 */
public enum LiveActivityPriority {
    LOW(0),
    NORMAL(10),
    HIGH(20),
    CRITICAL(30);

    private final int level;

    LiveActivityPriority(int level) {
        this.level = level;
    }

    public int getLevel() {
        return level;
    }
}
