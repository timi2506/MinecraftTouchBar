package com.timi2506.minecrafttouchbar.api;

import java.util.List;
import java.util.function.Consumer;

/**
 * Defines a configurable option for a Touch Bar item (built-in widget, plugin control, or plugin).
 * Options appear when the user clicks the settings cog on that item in the configuration UI.
 */
public final class TouchBarControlOption {
    public enum OptionType {
        BOOLEAN,
        INT,
        STRING,
        CHOICE
    }

    private final String key;
    private final String label;
    private final String description;
    private final OptionType type;
    private final boolean defaultBoolean;
    private final int defaultInt;
    private final String defaultString;
    private final int min;
    private final int max;
    private final int step;
    private final List<String> choices;
    private final Consumer<Object> onChange;

    private TouchBarControlOption(
            String key,
            String label,
            String description,
            OptionType type,
            boolean defaultBoolean,
            int defaultInt,
            String defaultString,
            int min,
            int max,
            int step,
            List<String> choices,
            Consumer<Object> onChange
    ) {
        this.key = key;
        this.label = label;
        this.description = description != null ? description : "";
        this.type = type;
        this.defaultBoolean = defaultBoolean;
        this.defaultInt = defaultInt;
        this.defaultString = defaultString != null ? defaultString : "";
        this.min = min;
        this.max = max;
        this.step = Math.max(1, step);
        this.choices = choices != null ? List.copyOf(choices) : List.of();
        this.onChange = onChange;
    }

    public static TouchBarControlOption toggle(String key, String label, String description, boolean defaultValue) {
        return toggle(key, label, description, defaultValue, null);
    }

    public static TouchBarControlOption toggle(String key, String label, String description, boolean defaultValue, Consumer<Boolean> onChange) {
        return new TouchBarControlOption(
                key, label, description, OptionType.BOOLEAN,
                defaultValue, 0, "", 0, 1, 1, List.of(),
                onChange != null ? val -> onChange.accept(Boolean.TRUE.equals(val)) : null
        );
    }

    public static TouchBarControlOption integer(String key, String label, String description, int defaultValue, int min, int max, int step) {
        return integer(key, label, description, defaultValue, min, max, step, null);
    }

    public static TouchBarControlOption integer(String key, String label, String description, int defaultValue, int min, int max, int step, Consumer<Integer> onChange) {
        int lo = Math.min(min, max);
        int hi = Math.max(min, max);
        int clamped = Math.max(lo, Math.min(hi, defaultValue));
        return new TouchBarControlOption(
                key, label, description, OptionType.INT,
                false, clamped, "", lo, hi, Math.max(1, step), List.of(),
                onChange != null ? val -> {
                    if (val instanceof Number n) {
                        onChange.accept(n.intValue());
                    }
                } : null
        );
    }

    public static TouchBarControlOption text(String key, String label, String description, String defaultValue) {
        return text(key, label, description, defaultValue, null);
    }

    public static TouchBarControlOption text(String key, String label, String description, String defaultValue, Consumer<String> onChange) {
        return new TouchBarControlOption(
                key, label, description, OptionType.STRING,
                false, 0, defaultValue != null ? defaultValue : "", 0, 0, 1, List.of(),
                onChange != null ? val -> onChange.accept(val != null ? val.toString() : "") : null
        );
    }

    public static TouchBarControlOption choice(String key, String label, String description, String defaultValue, List<String> choices) {
        return choice(key, label, description, defaultValue, choices, null);
    }

    public static TouchBarControlOption choice(String key, String label, String description, String defaultValue, List<String> choices, Consumer<String> onChange) {
        List<String> safeChoices = (choices != null && !choices.isEmpty())
                ? List.copyOf(choices)
                : List.of(defaultValue != null ? defaultValue : "");
        String def = (defaultValue != null && safeChoices.contains(defaultValue))
                ? defaultValue
                : safeChoices.get(0);
        return new TouchBarControlOption(
                key, label, description, OptionType.CHOICE,
                false, 0, def, 0, 0, 1, safeChoices,
                onChange != null ? val -> onChange.accept(val != null ? val.toString() : def) : null
        );
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public OptionType getType() {
        return type;
    }

    public boolean getDefaultBoolean() {
        return defaultBoolean;
    }

    public int getDefaultInt() {
        return defaultInt;
    }

    public String getDefaultString() {
        return defaultString;
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }

    public int getStep() {
        return step;
    }

    public List<String> getChoices() {
        return choices;
    }

    public void notifyChange(Object newValue) {
        if (onChange != null) {
            onChange.accept(newValue);
        }
    }
}
