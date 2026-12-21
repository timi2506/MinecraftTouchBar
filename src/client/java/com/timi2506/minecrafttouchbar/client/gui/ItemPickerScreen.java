package com.timi2506.minecrafttouchbar.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class ItemPickerScreen extends Screen {
    private final Screen parent;
    private final String currentSelectedId;
    private final Consumer<String> onSelect;

    private EditBox searchBox;
    private Button clearBtn;
    private Button cancelBtn;

    private final List<Item> allItems = new ArrayList<>();
    private final List<Item> filteredItems = new ArrayList<>();
    private String lastSearch = "";

    private int scrollOffsetRows = 0;
    private boolean isDraggingScrollbar = false;

    private static final int COLS = 12;
    private static final int ROWS = 7;
    private static final int SLOT_SIZE = 22;

    public ItemPickerScreen(Screen parent, String currentSelectedId, Consumer<String> onSelect) {
        super(Component.literal("Choose Item Icon"));
        this.parent = parent;
        this.currentSelectedId = currentSelectedId != null ? currentSelectedId : "";
        this.onSelect = onSelect;

        for (Item item : BuiltInRegistries.ITEM) {
            allItems.add(item);
        }
        filteredItems.addAll(allItems);
    }

    @Override
    protected void init() {
        this.clearWidgets();

        int centerX = this.width / 2;
        int gridW = COLS * SLOT_SIZE;
        int gridX = centerX - gridW / 2;

        // Search Input Box
        this.searchBox = new EditBox(this.font, gridX, 26, gridW - 130, 20, Component.literal("Search"));
        this.searchBox.setHint(Component.literal("Search items..."));
        this.searchBox.setValue(this.lastSearch);
        this.searchBox.setResponder(this::updateSearchFilter);
        this.addRenderableWidget(this.searchBox);

        // Clear Icon Button
        this.clearBtn = Button.builder(Component.literal("✕ No Icon"), btn -> {
            if (this.onSelect != null) {
                this.onSelect.accept("");
            }
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(this.parent);
            }
        }).bounds(gridX + gridW - 125, 26, 60, 20).build();
        this.addRenderableWidget(this.clearBtn);

        // Cancel Button
        this.cancelBtn = Button.builder(Component.literal("Cancel"), btn -> {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(this.parent);
            }
        }).bounds(gridX + gridW - 60, 26, 60, 20).build();
        this.addRenderableWidget(this.cancelBtn);

        this.setInitialFocus(this.searchBox);
    }

    private void updateSearchFilter(String query) {
        this.lastSearch = query;
        this.filteredItems.clear();
        String q = query.trim().toLowerCase(Locale.ROOT);

        if (q.isEmpty()) {
            this.filteredItems.addAll(this.allItems);
        } else {
            for (Item item : this.allItems) {
                Identifier id = BuiltInRegistries.ITEM.getKey(item);
                String path = id.getPath().toLowerCase(Locale.ROOT);
                String name = item.getName(new ItemStack(item)).getString().toLowerCase(Locale.ROOT);
                if (path.contains(q) || name.contains(q)) {
                    this.filteredItems.add(item);
                }
            }
        }

        this.scrollOffsetRows = 0;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxRows = (int) Math.ceil((double) this.filteredItems.size() / COLS);
        int maxScroll = Math.max(0, maxRows - ROWS);
        if (verticalAmount != 0 && maxScroll > 0) {
            this.scrollOffsetRows = (int) Math.max(0, Math.min(maxScroll, this.scrollOffsetRows - Math.signum(verticalAmount) * 2));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, isDoubleClick);
        }

        double mouseX = event.x();
        double mouseY = event.y();

        int centerX = this.width / 2;
        int gridW = COLS * SLOT_SIZE;
        int gridH = ROWS * SLOT_SIZE;
        int gridX = centerX - gridW / 2;
        int gridY = 54;

        // Check grid click
        if (mouseX >= gridX && mouseX < gridX + gridW && mouseY >= gridY && mouseY < gridY + gridH) {
            int col = (int) ((mouseX - gridX) / SLOT_SIZE);
            int row = (int) ((mouseY - gridY) / SLOT_SIZE);
            int idx = (this.scrollOffsetRows + row) * COLS + col;

            if (idx >= 0 && idx < this.filteredItems.size()) {
                Item item = this.filteredItems.get(idx);
                Identifier id = BuiltInRegistries.ITEM.getKey(item);
                if (this.onSelect != null) {
                    this.onSelect.accept(id.toString());
                }
                if (this.minecraft != null) {
                    this.minecraft.gui.setScreen(this.parent);
                }
                return true;
            }
        }

        // Check scrollbar click
        int scrollBarX = gridX + gridW + 4;
        if (mouseX >= scrollBarX && mouseX <= scrollBarX + 8 && mouseY >= gridY && mouseY <= gridY + gridH) {
            this.isDraggingScrollbar = true;
            updateScrollbarDrag(mouseY, gridY, gridH);
            return true;
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.isDraggingScrollbar) {
            int centerX = this.width / 2;
            int gridH = ROWS * SLOT_SIZE;
            int gridY = 54;
            updateScrollbarDrag(event.y(), gridY, gridH);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.isDraggingScrollbar = false;
        return super.mouseReleased(event);
    }

    private void updateScrollbarDrag(double mouseY, int gridY, int gridH) {
        int maxRows = (int) Math.ceil((double) this.filteredItems.size() / COLS);
        int maxScroll = Math.max(0, maxRows - ROWS);
        if (maxScroll <= 0) return;

        double rel = (mouseY - gridY) / (double) gridH;
        this.scrollOffsetRows = (int) Math.max(0, Math.min(maxScroll, Math.round(rel * maxScroll)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        this.extractMenuBackground(extractor);

        int centerX = this.width / 2;
        int gridW = COLS * SLOT_SIZE;
        int gridH = ROWS * SLOT_SIZE;
        int gridX = centerX - gridW / 2;
        int gridY = 54;

        // Title
        extractor.centeredText(this.font, "Choose Item Icon for Button", centerX, 10, 0xFFFFFFFF);

        // Grid container background frame
        extractor.fill(gridX - 3, gridY - 3, gridX + gridW + 3, gridY + gridH + 3, 0xFF181818);
        extractor.fill(gridX - 2, gridY - 2, gridX + gridW + 2, gridY + gridH + 2, 0xFF282828);
        extractor.fill(gridX, gridY, gridX + gridW, gridY + gridH, 0xFF141414);

        int maxRows = (int) Math.ceil((double) this.filteredItems.size() / COLS);
        int maxScroll = Math.max(0, maxRows - ROWS);
        if (this.scrollOffsetRows > maxScroll) {
            this.scrollOffsetRows = maxScroll;
        }

        ItemStack hoveredStack = null;

        // Draw Slots & Items
        int startIdx = this.scrollOffsetRows * COLS;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int itemIdx = startIdx + r * COLS + c;
                int slotX = gridX + c * SLOT_SIZE;
                int slotY = gridY + r * SLOT_SIZE;

                // Slot bevel box
                extractor.fill(slotX, slotY, slotX + SLOT_SIZE, slotY + SLOT_SIZE, 0xFF202020);
                extractor.fill(slotX, slotY, slotX + SLOT_SIZE, slotY + 1, 0xFF101010);
                extractor.fill(slotX, slotY, slotX + 1, slotY + SLOT_SIZE, 0xFF101010);
                extractor.fill(slotX, slotY + SLOT_SIZE - 1, slotX + SLOT_SIZE, slotY + SLOT_SIZE, 0xFF353535);
                extractor.fill(slotX + SLOT_SIZE - 1, slotY, slotX + SLOT_SIZE, slotY + SLOT_SIZE, 0xFF353535);

                if (itemIdx < this.filteredItems.size()) {
                    Item item = this.filteredItems.get(itemIdx);
                    ItemStack stack = new ItemStack(item);
                    Identifier id = BuiltInRegistries.ITEM.getKey(item);

                    // Selected highlight
                    if (id.toString().equalsIgnoreCase(this.currentSelectedId)) {
                        extractor.fill(slotX + 1, slotY + 1, slotX + SLOT_SIZE - 1, slotY + SLOT_SIZE - 1, 0x5555FF55);
                        extractor.fill(slotX + 1, slotY + 1, slotX + SLOT_SIZE - 1, slotY + 2, 0xFF55FF55);
                        extractor.fill(slotX + 1, slotY + 1, slotX + 2, slotY + SLOT_SIZE - 1, 0xFF55FF55);
                        extractor.fill(slotX + 1, slotY + SLOT_SIZE - 2, slotX + SLOT_SIZE - 1, slotY + SLOT_SIZE - 1, 0xFF55FF55);
                        extractor.fill(slotX + SLOT_SIZE - 2, slotY + 1, slotX + SLOT_SIZE - 1, slotY + SLOT_SIZE - 1, 0xFF55FF55);
                    }

                    // Hover highlight
                    boolean hovered = (mouseX >= slotX && mouseX < slotX + SLOT_SIZE && mouseY >= slotY && mouseY < slotY + SLOT_SIZE);
                    if (hovered) {
                        extractor.fill(slotX + 1, slotY + 1, slotX + SLOT_SIZE - 1, slotY + SLOT_SIZE - 1, 0x80FFFFFF);
                        hoveredStack = stack;
                    }

                    extractor.item(stack, slotX + 3, slotY + 3);
                }
            }
        }

        // Draw Scrollbar
        int scrollBarX = gridX + gridW + 4;
        extractor.fill(scrollBarX, gridY, scrollBarX + 6, gridY + gridH, 0xFF1A1A1A);
        if (maxScroll > 0) {
            int thumbH = Math.max(16, (int) ((ROWS / (double) Math.max(ROWS, maxRows)) * gridH));
            int thumbY = gridY + (int) ((this.scrollOffsetRows / (double) maxScroll) * (gridH - thumbH));
            extractor.fill(scrollBarX, thumbY, scrollBarX + 6, thumbY + thumbH, 0xFF888888);
            extractor.fill(scrollBarX, thumbY, scrollBarX + 6, thumbY + 1, 0xFFCCCCCC);
        }

        // Footer info text
        String countStr = String.format("%d items found", this.filteredItems.size());
        extractor.text(this.font, countStr, gridX, gridY + gridH + 6, 0xFFAAAAAA);

        super.extractRenderState(extractor, mouseX, mouseY, partialTick);

        // Draw hovered tooltip on top
        if (hoveredStack != null) {
            extractor.setTooltipForNextFrame(this.font, hoveredStack, mouseX, mouseY);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
