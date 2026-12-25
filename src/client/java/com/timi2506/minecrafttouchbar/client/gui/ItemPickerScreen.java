package com.timi2506.minecrafttouchbar.client.gui;

import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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

/**
 * Adaptive, Hotwire-styled item icon picker screen.
 */
public class ItemPickerScreen extends TouchBarScreen {
    private record PickerLayout(
            int shellX, int shellY, int shellW, int shellH,
            int headerH, int contentX, int contentW,
            int searchY, int gridX, int gridY, int gridW, int gridH,
            int slotSize, int cols, int rows,
            int scrollX
    ) {
    }

    private final Screen parent;
    private final String currentSelectedId;
    private final Consumer<String> onSelect;

    private EditBox searchBox;
    private final List<Item> allItems = new ArrayList<>();
    private final List<Item> filteredItems = new ArrayList<>();
    private String lastSearch = "";

    private int scrollOffsetRows = 0;
    private boolean isDraggingScrollbar = false;
    private ItemStack hoveredStack = null;
    private Item hoveredItem = null;

    public ItemPickerScreen(Screen parent, String currentSelectedId, Consumer<String> onSelect) {
        super(Component.literal("Choose Item Icon"));
        this.parent = parent;
        this.currentSelectedId = currentSelectedId != null ? currentSelectedId : "";
        this.onSelect = onSelect;

        for (Item item : BuiltInRegistries.ITEM) {
            this.allItems.add(item);
        }
        this.filteredItems.addAll(this.allItems);
    }

    private PickerLayout computeLayout() {
        int marginX = this.width < 400 ? 8 : Math.min(28, this.width / 18);
        int marginY = this.height < 260 ? 8 : Math.min(24, this.height / 18);
        int shellW = Math.max(240, Math.min(this.width - marginX * 2, 620));
        int shellH = Math.max(180, Math.min(this.height - marginY * 2, 420));
        int shellX = (this.width - shellW) / 2;
        int shellY = (this.height - shellH) / 2;

        int headerH = 32;
        int padX = shellW < 340 ? 10 : 14;
        int contentX = shellX + padX;
        int contentW = shellW - padX * 2;
        int searchY = shellY + headerH + 8;

        int gridY = searchY + 26;
        int footerH = 18;
        int availH = Math.max(48, (shellY + shellH - footerH) - gridY);

        int slotSize = shellW < 360 ? 22 : 24;
        int cols = Math.max(6, (contentW - 8) / slotSize);
        int rows = Math.max(2, availH / slotSize);
        int gridW = cols * slotSize;
        int gridH = rows * slotSize;
        int gridX = contentX + Math.max(0, (contentW - 8 - gridW) / 2);
        int scrollX = gridX + gridW + 4;

        return new PickerLayout(
                shellX, shellY, shellW, shellH,
                headerH, contentX, contentW,
                searchY, gridX, gridY, gridW, gridH,
                slotSize, cols, rows, scrollX
        );
    }

    @Override
    protected void init() {
        this.clearWidgets();
        PickerLayout l = computeLayout();

        this.searchBox = new EditBox(this.font, l.contentX() + 6, l.searchY() + 5, l.contentW() - 12, 12, Component.literal("Search"));
        this.searchBox.setBordered(false);
        this.searchBox.setTextColor(TouchBarUi.TEXT);
        this.searchBox.setHint(Component.literal("Search items by name or ID..."));
        this.searchBox.setValue(this.lastSearch);
        this.searchBox.setResponder(this::updateSearchFilter);
        this.addRenderableWidget(this.searchBox);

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
                String name = McCompat.getItemDisplayName(item).toLowerCase(Locale.ROOT);
                if (path.contains(q) || name.contains(q)) {
                    this.filteredItems.add(item);
                }
            }
        }
        this.scrollOffsetRows = 0;
    }

    @Override
    protected void renderTouchBarScreen(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        this.hoveredStack = null;
        this.hoveredItem = null;
        PickerLayout l = computeLayout();
        TouchBarUi.drawPanel(extractor, l.shellX(), l.shellY(), l.shellW(), l.shellH());

        // Header
        extractor.fill(l.shellX() + 1, l.shellY() + 1, l.shellX() + l.shellW() - 1, l.shellY() + l.headerH(), TouchBarUi.SIDEBAR);
        extractor.fill(l.shellX() + 1, l.shellY() + l.headerH() - 1, l.shellX() + l.shellW() - 1, l.shellY() + l.headerH(), TouchBarUi.HAIRLINE);

        int btnY = l.shellY() + (l.headerH() - 18) / 2;
        int cancelW = 54;
        int cancelX = l.shellX() + l.shellW() - cancelW - 10;
        boolean cancelHover = TouchBarUi.hit(mouseX, mouseY, cancelX, btnY, cancelW, 18);
        TouchBarUi.drawButton(extractor, this.font, cancelX, btnY, cancelW, 18, "Cancel", cancelHover, false, false);

        int clearW = 58;
        int clearX = cancelX - clearW - 6;
        boolean clearHover = TouchBarUi.hit(mouseX, mouseY, clearX, btnY, clearW, 18);
        TouchBarUi.drawButton(extractor, this.font, clearX, btnY, clearW, 18, "No Icon", clearHover, false, false);

        int maxTitleW = Math.max(40, clearX - (l.shellX() + 12) - 8);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Choose Item Icon", maxTitleW),
                l.shellX() + 12, l.shellY() + (l.headerH() - 8) / 2, TouchBarUi.TEXT);

        // Search input well
        TouchBarUi.drawInputWell(extractor, l.contentX(), l.searchY(), l.contentW(), 18,
                this.searchBox != null && this.searchBox.isFocused());

        // Item Grid
        int maxRows = (int) Math.ceil((double) this.filteredItems.size() / l.cols());
        int maxScroll = Math.max(0, maxRows - l.rows());
        if (this.scrollOffsetRows > maxScroll) {
            this.scrollOffsetRows = maxScroll;
        }

        TouchBarUi.drawBox(extractor, l.gridX() - 2, l.gridY() - 2, l.gridW() + 4, l.gridH() + 4,
                0xFF0E0A16, TouchBarUi.BORDER);

        int startIdx = this.scrollOffsetRows * l.cols();
        int itemOffset = (l.slotSize() - 16) / 2;

        for (int r = 0; r < l.rows(); r++) {
            for (int c = 0; c < l.cols(); c++) {
                int itemIdx = startIdx + r * l.cols() + c;
                int sx = l.gridX() + c * l.slotSize();
                int sy = l.gridY() + r * l.slotSize();

                boolean hovered = TouchBarUi.hit(mouseX, mouseY, sx, sy, l.slotSize(), l.slotSize());

                if (itemIdx < this.filteredItems.size()) {
                    Item item = this.filteredItems.get(itemIdx);
                    ItemStack stack = McCompat.createItemStack(item);
                    Identifier id = BuiltInRegistries.ITEM.getKey(item);
                    boolean selected = id.toString().equalsIgnoreCase(this.currentSelectedId);

                    int fill = selected ? TouchBarUi.withAlpha(TouchBarUi.ACCENT, 0.22f)
                            : (hovered ? TouchBarUi.SURFACE_HOVER : TouchBarUi.SURFACE);
                    int border = selected ? TouchBarUi.ACCENT
                            : (hovered ? TouchBarUi.BORDER_HOVER : TouchBarUi.HAIRLINE);
                    TouchBarUi.drawBox(extractor, sx, sy, l.slotSize(), l.slotSize(), fill, border);
                    extractor.item(stack, sx + itemOffset, sy + itemOffset);

                    if (hovered) {
                        this.hoveredStack = stack;
                        this.hoveredItem = item;
                    }
                } else {
                    TouchBarUi.drawBox(extractor, sx, sy, l.slotSize(), l.slotSize(), 0xFF110C1A, TouchBarUi.HAIRLINE);
                }
            }
        }

        // Scrollbar
        if (maxScroll > 0) {
            boolean sbHover = this.isDraggingScrollbar || TouchBarUi.hit(mouseX, mouseY, l.scrollX() - 2, l.gridY(), 8, l.gridH());
            TouchBarUi.drawScrollbar(extractor, l.scrollX(), l.gridY(), l.gridH(),
                    this.scrollOffsetRows, maxScroll, maxRows, l.rows(), sbHover);
        }

        // Footer count
        String countStr = this.filteredItems.size() + (this.filteredItems.size() == 1 ? " item" : " items");
        extractor.text(this.font, countStr, l.contentX(), l.shellY() + l.shellH() - 13, TouchBarUi.TEXT_FAINT);
    }

    @Override
    protected void renderTouchBarOverlay(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        if (this.hoveredItem != null) {
            if (this.hoveredStack != null && McCompat.areItemComponentsBound(this.hoveredItem)) {
                extractor.setTooltipForNextFrame(this.font, this.hoveredStack, mouseX, mouseY);
            } else {
                extractor.setTooltipForNextFrame(this.font, Component.literal(McCompat.getItemDisplayName(this.hoveredItem)), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        PickerLayout l = computeLayout();
        int maxRows = (int) Math.ceil((double) this.filteredItems.size() / l.cols());
        int maxScroll = Math.max(0, maxRows - l.rows());
        if (verticalAmount != 0 && maxScroll > 0) {
            this.scrollOffsetRows = (int) Math.max(0, Math.min(maxScroll, this.scrollOffsetRows - Math.signum(verticalAmount) * 2));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (!McCompat.isLeftClick(event)) {
            return super.mouseClicked(event, isDoubleClick);
        }

        double mouseX = event.x();
        double mouseY = event.y();
        PickerLayout l = computeLayout();

        int btnY = l.shellY() + (l.headerH() - 18) / 2;
        int cancelW = 54;
        int cancelX = l.shellX() + l.shellW() - cancelW - 10;
        if (TouchBarUi.hit(mouseX, mouseY, cancelX, btnY, cancelW, 18)) {
            onClose();
            return true;
        }

        int clearW = 58;
        int clearX = cancelX - clearW - 6;
        if (TouchBarUi.hit(mouseX, mouseY, clearX, btnY, clearW, 18)) {
            if (this.onSelect != null) {
                this.onSelect.accept("");
            }
            onClose();
            return true;
        }

        if (TouchBarUi.hit(mouseX, mouseY, l.gridX(), l.gridY(), l.gridW(), l.gridH())) {
            int col = (int) ((mouseX - l.gridX()) / l.slotSize());
            int row = (int) ((mouseY - l.gridY()) / l.slotSize());
            int idx = (this.scrollOffsetRows + row) * l.cols() + col;

            if (idx >= 0 && idx < this.filteredItems.size()) {
                Item item = this.filteredItems.get(idx);
                Identifier id = BuiltInRegistries.ITEM.getKey(item);
                if (this.onSelect != null) {
                    this.onSelect.accept(id.toString());
                }
                onClose();
                return true;
            }
        }

        if (TouchBarUi.hit(mouseX, mouseY, l.scrollX() - 2, l.gridY(), 10, l.gridH())) {
            this.isDraggingScrollbar = true;
            updateScrollbarDrag(mouseY, l);
            return true;
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.isDraggingScrollbar) {
            updateScrollbarDrag(event.y(), computeLayout());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.isDraggingScrollbar = false;
        return super.mouseReleased(event);
    }

    private void updateScrollbarDrag(double mouseY, PickerLayout l) {
        int maxRows = (int) Math.ceil((double) this.filteredItems.size() / l.cols());
        int maxScroll = Math.max(0, maxRows - l.rows());
        if (maxScroll <= 0) return;

        double rel = (mouseY - l.gridY()) / (double) Math.max(1, l.gridH());
        this.scrollOffsetRows = (int) Math.max(0, Math.min(maxScroll, Math.round(rel * maxScroll)));
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            McCompat.setScreen(this.minecraft, this.parent);
        }
    }
}
