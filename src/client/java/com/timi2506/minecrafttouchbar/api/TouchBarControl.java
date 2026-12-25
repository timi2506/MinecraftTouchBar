package com.timi2506.minecrafttouchbar.api;

import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.liveactivity.PngEncoder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Immutable specification for a custom Touch Bar control registered by a third-party mod.
 */
public class TouchBarControl {
    private final String id;
    private final String pluginId;
    private final String category;
    private final String displayName;
    private final String description;
    private final String label;
    private final TouchBarControlKind kind;
    private final byte[] iconPng;
    private final String iconItemId;
    private final ItemStack previewItem;
    private final int[] previewFace8x8;
    private final boolean iconOnly;
    private final int backgroundColor;
    private final int activeColor;
    private final int progressColor;
    private final boolean initialActive;
    private final Runnable onClick;
    private final Consumer<Boolean> onToggle;
    private final Runnable onPress;
    private final Runnable onRelease;
    private final Supplier<String> labelSupplier;
    private final BooleanSupplier stateSupplier;
    private final DoubleSupplier progressSupplier;
    private final List<TouchBarControlOption> options;
    private final Function<Screen, Screen> configScreenFactory;

    private TouchBarControl(Builder builder) {
        this.id = builder.id;
        this.pluginId = builder.pluginId;
        this.category = builder.category;
        this.displayName = builder.displayName;
        this.description = builder.description;
        this.label = builder.label;
        this.kind = builder.kind;
        this.iconPng = builder.iconPng;
        this.iconItemId = builder.iconItemId;
        this.previewItem = builder.previewItem;
        this.previewFace8x8 = builder.previewFace8x8;
        this.iconOnly = builder.iconOnly;
        this.backgroundColor = builder.backgroundColor;
        this.activeColor = builder.activeColor;
        this.progressColor = builder.progressColor;
        this.initialActive = builder.initialActive;
        this.onClick = builder.onClick;
        this.onToggle = builder.onToggle;
        this.onPress = builder.onPress;
        this.onRelease = builder.onRelease;
        this.labelSupplier = builder.labelSupplier;
        this.stateSupplier = builder.stateSupplier;
        this.progressSupplier = builder.progressSupplier;
        this.options = List.copyOf(builder.options);
        this.configScreenFactory = builder.configScreenFactory;
    }

    public String getId() {
        return id;
    }

    public String getWidgetId() {
        return "plugin:" + id;
    }

    public String getPluginId() {
        return pluginId;
    }

    public String getCategory() {
        return category;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getLabel() {
        return label;
    }

    public TouchBarControlKind getKind() {
        return kind;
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

    public boolean isIconOnly() {
        return iconOnly;
    }

    public int getBackgroundColor() {
        return backgroundColor;
    }

    public int getActiveColor() {
        return activeColor;
    }

    public int getProgressColor() {
        return progressColor;
    }

    public boolean isInitialActive() {
        return initialActive;
    }

    public Runnable getOnClick() {
        return onClick;
    }

    public Consumer<Boolean> getOnToggle() {
        return onToggle;
    }

    public Runnable getOnPress() {
        return onPress;
    }

    public Runnable getOnRelease() {
        return onRelease;
    }

    public Supplier<String> getLabelSupplier() {
        return labelSupplier;
    }

    public BooleanSupplier getStateSupplier() {
        return stateSupplier;
    }

    public DoubleSupplier getProgressSupplier() {
        return progressSupplier;
    }

    public List<TouchBarControlOption> getOptions() {
        return options;
    }

    public Function<Screen, Screen> getConfigScreenFactory() {
        return configScreenFactory;
    }

    public boolean hasConfig() {
        return !options.isEmpty() || configScreenFactory != null;
    }

    public boolean getBooleanOption(String key, boolean defaultValue) {
        return TouchBarAPI.getControlBooleanOption(getWidgetId(), key, defaultValue);
    }

    public int getIntOption(String key, int defaultValue) {
        return TouchBarAPI.getControlIntOption(getWidgetId(), key, defaultValue);
    }

    public String getStringOption(String key, String defaultValue) {
        return TouchBarAPI.getControlStringOption(getWidgetId(), key, defaultValue);
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public static final class Builder {
        private final String id;
        private String pluginId = "";
        private String category = "Custom";
        private String displayName = "";
        private String description = "";
        private String label = "";
        private TouchBarControlKind kind = TouchBarControlKind.BUTTON;
        private byte[] iconPng = null;
        private String iconItemId = "";
        private ItemStack previewItem = ItemStack.EMPTY;
        private int[] previewFace8x8 = null;
        private boolean iconOnly = false;
        private int backgroundColor = 0;
        private int activeColor = 0xFF227830;
        private int progressColor = 0xFF55FFFF;
        private boolean initialActive = false;
        private Runnable onClick = null;
        private Consumer<Boolean> onToggle = null;
        private Runnable onPress = null;
        private Runnable onRelease = null;
        private Supplier<String> labelSupplier = null;
        private BooleanSupplier stateSupplier = null;
        private DoubleSupplier progressSupplier = null;
        private final List<TouchBarControlOption> options = new ArrayList<>();
        private Function<Screen, Screen> configScreenFactory = null;

        private Builder(String id) {
            this.id = (id != null && !id.trim().isEmpty()) ? id.trim() : "ctrl_" + System.nanoTime();
        }

        public Builder pluginId(String pluginId) {
            this.pluginId = pluginId != null ? pluginId : "";
            return this;
        }

        public Builder category(String category) {
            this.category = (category != null && !category.isEmpty()) ? category : "Custom";
            return this;
        }

        public Builder displayName(String displayName) {
            this.displayName = displayName != null ? displayName : "";
            return this;
        }

        public Builder description(String description) {
            this.description = description != null ? description : "";
            return this;
        }

        public Builder label(String label) {
            this.label = label != null ? label : "";
            return this;
        }

        public Builder kind(TouchBarControlKind kind) {
            this.kind = kind != null ? kind : TouchBarControlKind.BUTTON;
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

        public Builder iconOnly(boolean iconOnly) {
            this.iconOnly = iconOnly;
            return this;
        }

        public Builder backgroundColor(int argbColor) {
            this.backgroundColor = argbColor;
            return this;
        }

        public Builder activeColor(int argbColor) {
            this.activeColor = argbColor;
            return this;
        }

        public Builder progressColor(int argbColor) {
            this.progressColor = argbColor;
            return this;
        }

        public Builder initialActive(boolean initialActive) {
            this.initialActive = initialActive;
            return this;
        }

        public Builder onClick(Runnable onClick) {
            this.onClick = onClick;
            return this;
        }

        public Builder onToggle(Consumer<Boolean> onToggle) {
            this.onToggle = onToggle;
            return this;
        }

        public Builder onPress(Runnable onPress) {
            this.onPress = onPress;
            return this;
        }

        public Builder onRelease(Runnable onRelease) {
            this.onRelease = onRelease;
            return this;
        }

        public Builder labelSupplier(Supplier<String> labelSupplier) {
            this.labelSupplier = labelSupplier;
            return this;
        }

        public Builder stateSupplier(BooleanSupplier stateSupplier) {
            this.stateSupplier = stateSupplier;
            return this;
        }

        public Builder progressSupplier(DoubleSupplier progressSupplier) {
            this.progressSupplier = progressSupplier;
            return this;
        }

        public Builder addOption(TouchBarControlOption option) {
            if (option != null) {
                this.options.add(option);
            }
            return this;
        }

        public Builder options(List<TouchBarControlOption> options) {
            this.options.clear();
            if (options != null) {
                for (TouchBarControlOption option : options) {
                    if (option != null) {
                        this.options.add(option);
                    }
                }
            }
            return this;
        }

        public Builder configScreen(Function<Screen, Screen> screenFactory) {
            this.configScreenFactory = screenFactory;
            return this;
        }

        public TouchBarControl build() {
            if (this.displayName.isEmpty()) {
                this.displayName = !this.label.isEmpty() ? this.label : this.id;
            }
            if (this.label.isEmpty() && !this.iconOnly) {
                this.label = this.displayName;
            }
            return new TouchBarControl(this);
        }
    }
}
