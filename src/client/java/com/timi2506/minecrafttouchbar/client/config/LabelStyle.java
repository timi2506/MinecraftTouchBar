package com.timi2506.minecrafttouchbar.client.config;

import com.timi2506.minecrafttouchbar.api.TouchBarControlOption;

import java.util.List;
import java.util.Locale;

/**
 * Display style for Touch Bar buttons: Icon + Text, Icon only, or Text only.
 */
public enum LabelStyle {
    ICON_TEXT("Icon + Text"),
    ICON("Icon"),
    TEXT("Text");

    public static final String OPTION_KEY = "labelStyle";
    public static final List<String> CHOICES = List.of(
            ICON_TEXT.displayName,
            ICON.displayName,
            TEXT.displayName
    );

    private final String displayName;

    LabelStyle(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public boolean showIcon() {
        return this != TEXT;
    }

    public boolean showText() {
        return this != ICON;
    }

    public static LabelStyle parse(String raw, LabelStyle fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback != null ? fallback : ICON_TEXT;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        return switch (norm) {
            case "icon + text", "icon_text", "icontext", "both" -> ICON_TEXT;
            case "icon", "icon_only", "icon only" -> ICON;
            case "text", "text_only", "text only" -> TEXT;
            default -> fallback != null ? fallback : ICON_TEXT;
        };
    }

    public static TouchBarControlOption createOption(LabelStyle defaultStyle) {
        LabelStyle def = defaultStyle != null ? defaultStyle : ICON_TEXT;
        return TouchBarControlOption.choice(
                OPTION_KEY,
                "Label Style",
                "Display icon, text, or both on the Touch Bar",
                def.displayName(),
                CHOICES
        );
    }
}
