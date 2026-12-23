package com.timi2506.minecrafttouchbar.api;

/**
 * Progress indicator style for Touch Bar Live Activities.
 */
public enum LiveActivityProgressStyle {
    /**
     * No progress indicator is rendered.
     */
    NONE(0),
    /**
     * Apple-style circular progress ring on the right of minimized pills
     * (and a slim progress bar along the bottom edge when expanded).
     */
    RING(1),
    /**
     * Horizontal pill progress bar on the right of minimized pills
     * (and a slim progress bar along the bottom edge when expanded).
     */
    BAR(2);

    private final int nativeCode;

    LiveActivityProgressStyle(int nativeCode) {
        this.nativeCode = nativeCode;
    }

    public int getNativeCode() {
        return nativeCode;
    }
}
