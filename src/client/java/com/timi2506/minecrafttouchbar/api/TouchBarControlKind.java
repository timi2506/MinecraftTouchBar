package com.timi2506.minecrafttouchbar.api;

/**
 * Interaction behavior for a third-party custom Touch Bar control.
 */
public enum TouchBarControlKind {
    /**
     * Standard push button that fires {@code onClick} when tapped.
     */
    BUTTON,
    /**
     * Toggle button that tracks an active/inactive boolean state and fires {@code onToggle}.
     */
    TOGGLE,
    /**
     * Holdable key/control that fires {@code onPress} on touch-down and {@code onRelease} on lift.
     */
    HOLD_KEY,
    /**
     * Dynamic status readout / pill that updates its label, state, or progress automatically.
     */
    STATUS_BADGE
}
