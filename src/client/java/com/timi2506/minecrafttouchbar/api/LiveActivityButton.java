package com.timi2506.minecrafttouchbar.api;

/**
 * Represents an interactive action button rendered on the right side of a Live Activity
 * (for example: "✔ Accept" and "✖ Deny" on a party invite dialogue).
 */
public class LiveActivityButton {
    private final String id;
    private final String label;
    private final String sfSymbol;
    private final int backgroundColor;
    private final byte[] iconPng;
    private final boolean closeOnClick;
    private final Runnable onClick;

    private LiveActivityButton(Builder builder) {
        this.id = builder.id;
        this.label = builder.label;
        this.sfSymbol = builder.sfSymbol;
        this.backgroundColor = builder.backgroundColor;
        this.iconPng = builder.iconPng;
        this.closeOnClick = builder.closeOnClick;
        this.onClick = builder.onClick;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getSfSymbol() {
        return sfSymbol;
    }

    public String getNativeLabel() {
        if (sfSymbol != null && !sfSymbol.isEmpty()) {
            return label.isEmpty() ? ("sf:" + sfSymbol) : ("sf:" + sfSymbol + "|" + label);
        }
        return label;
    }

    public String getPreviewLabel() {
        if (label != null && !label.isEmpty()) {
            return label;
        }
        if ("checkmark".equals(sfSymbol)) return "✔";
        if ("xmark".equals(sfSymbol)) return "✖";
        return sfSymbol != null ? sfSymbol : "";
    }

    public boolean isIconOnly() {
        return (label == null || label.isEmpty())
                && ((sfSymbol != null && !sfSymbol.isEmpty()) || (iconPng != null && iconPng.length > 0));
    }

    /**
     * Optional ARGB background color (e.g. 0xFF1E6B24). 0 uses the default Minecraft stone color.
     */
    public int getBackgroundColor() {
        return backgroundColor;
    }

    public byte[] getIconPng() {
        return iconPng;
    }

    public boolean isCloseOnClick() {
        return closeOnClick;
    }

    public Runnable getOnClick() {
        return onClick;
    }

    public static Builder builder(String id, String label) {
        return new Builder(id, label);
    }

    public static final class Builder {
        private final String id;
        private final String label;
        private String sfSymbol = "";
        private int backgroundColor = 0;
        private byte[] iconPng = null;
        private boolean closeOnClick = true;
        private Runnable onClick = null;

        private Builder(String id, String label) {
            this.id = id != null ? id : "btn";
            this.label = label != null ? label : "";
        }

        public Builder backgroundColor(int argbColor) {
            this.backgroundColor = argbColor;
            return this;
        }

        public Builder sfSymbol(String symbolName) {
            this.sfSymbol = symbolName != null ? symbolName.trim() : "";
            return this;
        }

        public Builder iconPng(byte[] iconPng) {
            this.iconPng = iconPng;
            return this;
        }

        public Builder iconItem(String itemId) {
            this.iconPng = TouchBarIcons.fromItemId(itemId);
            return this;
        }

        public Builder closeOnClick(boolean closeOnClick) {
            this.closeOnClick = closeOnClick;
            return this;
        }

        public Builder onClick(Runnable onClick) {
            this.onClick = onClick;
            return this;
        }

        public LiveActivityButton build() {
            return new LiveActivityButton(this);
        }
    }
}
