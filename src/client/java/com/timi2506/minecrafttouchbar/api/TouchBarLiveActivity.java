package com.timi2506.minecrafttouchbar.api;

import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.liveactivity.PngEncoder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable specification for a Touch Bar Live Activity (supports both full-width expanded
 * banners and compact Apple-style minimized pills in the reserved right-hand Touch Bar tray).
 */
public class TouchBarLiveActivity {
    private final String id;
    private final String pluginId;
    private final String title;
    private final String subtitle;
    private final int titleColor;
    private final int subtitleColor;
    private final int backgroundColor;
    private final int flashColor;
    private final int flashCount;
    private final boolean dismissible;
    private final boolean minimizable;
    private final boolean startMinimized;
    private final String compactLabel;
    private final byte[] compactIconPng;
    private final String compactIconItemId;
    private final float progress;
    private final LiveActivityProgressStyle progressStyle;
    private final int progressColor;
    private final boolean autoCountdownProgress;
    private final byte[] iconPng;
    private final String iconItemId;
    private final ItemStack previewItem;
    private final int[] previewFace8x8;
    private final long durationMs;
    private final long autoMinimizeAfterMs;
    private final LiveActivityPriority priority;
    private final List<LiveActivityButton> buttons;
    private final Runnable onDismiss;

    private TouchBarLiveActivity(Builder builder) {
        this.id = builder.id;
        this.pluginId = builder.pluginId;
        this.title = builder.title;
        this.subtitle = builder.subtitle;
        this.titleColor = builder.titleColor;
        this.subtitleColor = builder.subtitleColor;
        this.backgroundColor = builder.backgroundColor;
        this.flashColor = builder.flashColor;
        this.flashCount = builder.flashCount;
        this.dismissible = builder.dismissible;
        this.minimizable = builder.minimizable;
        this.startMinimized = builder.startMinimized;
        this.compactLabel = builder.compactLabel;
        this.compactIconPng = builder.compactIconPng != null ? builder.compactIconPng : builder.iconPng;
        this.compactIconItemId = (builder.compactIconItemId != null && !builder.compactIconItemId.isEmpty())
                ? builder.compactIconItemId
                : builder.iconItemId;
        this.progress = builder.progress;
        this.autoCountdownProgress = builder.autoCountdownProgress;
        if (builder.progressStyle == LiveActivityProgressStyle.NONE
                && (builder.progress >= 0.0f || builder.autoCountdownProgress)) {
            this.progressStyle = LiveActivityProgressStyle.RING;
        } else {
            this.progressStyle = builder.progressStyle;
        }
        this.progressColor = builder.progressColor != 0 ? builder.progressColor : builder.titleColor;
        this.iconPng = builder.iconPng;
        this.iconItemId = builder.iconItemId;
        this.previewItem = builder.previewItem;
        this.previewFace8x8 = builder.previewFace8x8;
        this.durationMs = builder.durationMs;
        this.autoMinimizeAfterMs = builder.autoMinimizeAfterMs;
        this.priority = builder.priority;
        this.buttons = Collections.unmodifiableList(new ArrayList<>(builder.buttons));
        this.onDismiss = builder.onDismiss;
    }

    public String getId() {
        return id;
    }

    public String getPluginId() {
        return pluginId;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public int getTitleColor() {
        return titleColor;
    }

    public int getSubtitleColor() {
        return subtitleColor;
    }

    public int getBackgroundColor() {
        return backgroundColor;
    }

    public int getFlashColor() {
        return flashColor;
    }

    public int getFlashCount() {
        return flashCount;
    }

    public boolean isDismissible() {
        return dismissible;
    }

    public boolean isMinimizable() {
        return minimizable;
    }

    public boolean isStartMinimized() {
        return startMinimized;
    }

    public String getCompactLabel() {
        return compactLabel;
    }

    public byte[] getCompactIconPng() {
        if (compactIconPng != null && compactIconPng.length > 0) {
            return compactIconPng;
        }
        if (compactIconItemId != null && !compactIconItemId.isEmpty()) {
            byte[] resolved = TouchBarIcons.fromItemId(compactIconItemId);
            if (resolved != null && resolved.length > 0) {
                return resolved;
            }
        }
        return getIconPng();
    }

    public float getProgress() {
        return progress;
    }

    public LiveActivityProgressStyle getProgressStyle() {
        return progressStyle;
    }

    public int getProgressColor() {
        return progressColor;
    }

    public boolean isAutoCountdownProgress() {
        return autoCountdownProgress;
    }

    public byte[] getIconPng() {
        if (iconPng != null && iconPng.length > 0) {
            return iconPng;
        }
        if (iconItemId != null && !iconItemId.isEmpty()) {
            byte[] resolved = TouchBarIcons.fromItemId(iconItemId);
            if (resolved != null && resolved.length > 0) {
                return resolved;
            }
        }
        if (previewItem != null && !previewItem.isEmpty()) {
            return TouchBarIcons.fromItemStack(previewItem);
        }
        return null;
    }

    public ItemStack getPreviewItem() {
        return previewItem;
    }

    public int[] getPreviewFace8x8() {
        return previewFace8x8;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public long getAutoMinimizeAfterMs() {
        return autoMinimizeAfterMs;
    }

    public LiveActivityPriority getPriority() {
        return priority;
    }

    public List<LiveActivityButton> getButtons() {
        return buttons;
    }

    public Runnable getOnDismiss() {
        return onDismiss;
    }

    public TouchBarLiveActivity withProgressUpdate(float newProgress, String newCompactLabel, String newSubtitle) {
        Builder b = builder(this.id)
                .pluginId(this.pluginId)
                .title(this.title)
                .subtitle(newSubtitle != null ? newSubtitle : this.subtitle)
                .titleColor(this.titleColor)
                .subtitleColor(this.subtitleColor)
                .backgroundColor(this.backgroundColor)
                .flashColor(this.flashColor)
                .flashCount(this.flashCount)
                .dismissible(this.dismissible)
                .minimizable(this.minimizable)
                .startMinimized(this.startMinimized)
                .compactLabel(newCompactLabel != null ? newCompactLabel : this.compactLabel)
                .progress(newProgress)
                .progressStyle(this.progressStyle)
                .progressColor(this.progressColor)
                .autoCountdownProgress(this.autoCountdownProgress)
                .iconPng(this.iconPng)
                .durationMs(this.durationMs)
                .autoMinimizeAfterMs(this.autoMinimizeAfterMs)
                .priority(this.priority)
                .onDismiss(this.onDismiss);
        b.compactIconPng = this.compactIconPng;
        b.compactIconItemId = this.compactIconItemId;
        b.iconItemId = this.iconItemId;
        b.previewItem = this.previewItem;
        b.previewFace8x8 = this.previewFace8x8;
        b.buttons.addAll(this.buttons);
        return b.build();
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public static final class Builder {
        private final String id;
        private String pluginId = "";
        private String title = "";
        private String subtitle = "";
        private int titleColor = 0xFFFFFF00;
        private int subtitleColor = 0xFFFFFFFF;
        private int backgroundColor = 0xFF212121;
        private int flashColor = 0xFF555555;
        private int flashCount = 0;
        private boolean dismissible = false;
        private boolean minimizable = false;
        private boolean startMinimized = false;
        private String compactLabel = "";
        private byte[] compactIconPng = null;
        private String compactIconItemId = "";
        private float progress = -1.0f;
        private LiveActivityProgressStyle progressStyle = LiveActivityProgressStyle.NONE;
        private int progressColor = 0;
        private boolean autoCountdownProgress = false;
        private byte[] iconPng = null;
        private String iconItemId = "";
        private ItemStack previewItem = ItemStack.EMPTY;
        private int[] previewFace8x8 = null;
        private long durationMs = 5000;
        private long autoMinimizeAfterMs = 0;
        private LiveActivityPriority priority = LiveActivityPriority.NORMAL;
        private final List<LiveActivityButton> buttons = new ArrayList<>();
        private Runnable onDismiss = null;

        private Builder(String id) {
            this.id = (id != null && !id.isEmpty()) ? id : "live_" + System.nanoTime();
        }

        public Builder pluginId(String pluginId) {
            this.pluginId = pluginId != null ? pluginId : "";
            return this;
        }

        public Builder title(String title) {
            this.title = title != null ? title : "";
            return this;
        }

        public Builder subtitle(String subtitle) {
            this.subtitle = subtitle != null ? subtitle : "";
            return this;
        }

        public Builder titleColor(int argbColor) {
            this.titleColor = argbColor;
            return this;
        }

        public Builder subtitleColor(int argbColor) {
            this.subtitleColor = argbColor;
            return this;
        }

        public Builder backgroundColor(int argbColor) {
            this.backgroundColor = argbColor;
            return this;
        }

        public Builder flashColor(int argbColor) {
            this.flashColor = argbColor;
            return this;
        }

        public Builder flashCount(int flashCount) {
            this.flashCount = Math.max(0, flashCount);
            return this;
        }

        public Builder dismissible(boolean dismissible) {
            this.dismissible = dismissible;
            return this;
        }

        public Builder minimizable(boolean minimizable) {
            this.minimizable = minimizable;
            return this;
        }

        public Builder startMinimized(boolean startMinimized) {
            this.startMinimized = startMinimized;
            if (startMinimized) {
                this.minimizable = true;
            }
            return this;
        }

        public Builder compactLabel(String compactLabel) {
            this.compactLabel = compactLabel != null ? compactLabel : "";
            return this;
        }

        public Builder compactIconPng(byte[] pngBytes) {
            this.compactIconPng = pngBytes;
            this.compactIconItemId = "";
            return this;
        }

        public Builder compactIconItem(String itemId) {
            this.compactIconItemId = itemId != null ? itemId.trim() : "";
            this.compactIconPng = null;
            return this;
        }

        public Builder compactIconItemStack(ItemStack stack) {
            if (stack != null && !stack.isEmpty()) {
                this.compactIconItemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                this.compactIconPng = null;
            }
            return this;
        }

        public Builder compactIconPlayerHead(String playerName) {
            int[] face = TouchBarIcons.extractPlayerFace8x8(playerName);
            this.compactIconPng = PngEncoder.scaleAndEncodeArgb(8, 8, face, 2);
            return this;
        }

        /**
         * Progress fraction in [0.0, 1.0]. Pass &lt; 0 to hide the progress indicator.
         */
        public Builder progress(float progress) {
            this.progress = progress < 0.0f ? -1.0f : Math.max(0.0f, Math.min(1.0f, progress));
            return this;
        }

        public Builder progressStyle(LiveActivityProgressStyle style) {
            this.progressStyle = style != null ? style : LiveActivityProgressStyle.NONE;
            return this;
        }

        public Builder progressColor(int argbColor) {
            this.progressColor = argbColor;
            return this;
        }

        public Builder autoCountdownProgress(boolean autoCountdown) {
            this.autoCountdownProgress = autoCountdown;
            return this;
        }

        public Builder iconPng(byte[] pngBytes) {
            this.iconPng = pngBytes;
            this.iconItemId = "";
            this.previewFace8x8 = null;
            return this;
        }

        public Builder iconItem(String itemId) {
            this.iconItemId = itemId != null ? itemId.trim() : "";
            this.iconPng = null;
            this.previewFace8x8 = null;
            if (!this.iconItemId.isEmpty()) {
                try {
                    Identifier ident = this.iconItemId.contains(":") ? Identifier.parse(this.iconItemId) : Identifier.fromNamespaceAndPath("minecraft", this.iconItemId);
                    Item item = BuiltInRegistries.ITEM.getValue(ident);
                    if (item != null && item != Items.AIR) {
                        this.previewItem = McCompat.createItemStack(item);
                    }
                } catch (Exception ignored) {
                }
            }
            return this;
        }

        public Builder iconItemStack(ItemStack stack) {
            if (stack != null && !stack.isEmpty()) {
                this.previewItem = stack.copy();
                this.iconItemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                this.iconPng = null;
                this.previewFace8x8 = null;
            }
            return this;
        }

        public Builder iconPlayerHead(String playerName) {
            int[] face = TouchBarIcons.extractPlayerFace8x8(playerName);
            this.previewFace8x8 = face;
            this.previewItem = ItemStack.EMPTY;
            this.iconPng = PngEncoder.scaleAndEncodeArgb(8, 8, face, 2);
            return this;
        }

        /**
         * Duration in milliseconds. Pass 0 to remain visible until explicitly dismissed.
         */
        public Builder durationMs(long durationMs) {
            this.durationMs = Math.max(0, durationMs);
            return this;
        }

        public Builder autoMinimizeAfterMs(long delayMs) {
            this.autoMinimizeAfterMs = Math.max(0, delayMs);
            if (delayMs > 0) {
                this.minimizable = true;
            }
            return this;
        }

        public Builder priority(LiveActivityPriority priority) {
            this.priority = priority != null ? priority : LiveActivityPriority.NORMAL;
            return this;
        }

        public Builder addButton(LiveActivityButton button) {
            if (button != null) {
                this.buttons.add(button);
            }
            return this;
        }

        public Builder onDismiss(Runnable onDismiss) {
            this.onDismiss = onDismiss;
            return this;
        }

        public TouchBarLiveActivity build() {
            return new TouchBarLiveActivity(this);
        }
    }
}
