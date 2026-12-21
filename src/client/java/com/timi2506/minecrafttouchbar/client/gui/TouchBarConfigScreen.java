package com.timi2506.minecrafttouchbar.client.gui;

import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import com.timi2506.minecrafttouchbar.client.config.MacroEntry;
import com.timi2506.minecrafttouchbar.client.config.MacroScope;
import com.timi2506.minecrafttouchbar.client.config.MenuEntry;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.integration.LitematicaIntegration;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import com.timi2506.minecrafttouchbar.client.touchbar.VirtualKeyManager;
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
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class TouchBarConfigScreen extends Screen {
    private final Screen parent;
    private final List<String> activeWidgets = new ArrayList<>();
    private boolean showEmptySlots;

    // Sub-Menu Editing State
    private String editingMenuId = null; // null = Main TouchBar, non-null = Editing that specific menu

    // Palette Scroll State
    private int paletteScrollY = 0;
    private int maxPaletteScrollY = 0;

    // Drag and Drop State
    private String draggingWidgetId = null;
    private int draggingSourceIndex = -1;
    private double dragX = 0, dragY = 0;
    private double dragStartX = 0, dragStartY = 0;
    private boolean hasDraggedDistance = false;

    // Macro Modal State (Create or Edit)
    private boolean showMacroModal = false;
    private MacroEntry editingMacro = null;
    private EditBox macroNameInput;
    private EditBox macroCommandInput;
    private MacroScope selectedMacroScope = MacroScope.GLOBAL;
    private String selectedMacroIcon = "";
    private boolean selectedMacroIconOnly = false;
    private Button macroScopeBtn;
    private Button macroIconBtn;
    private Button macroDisplayBtn;
    private Button saveMacroBtn;
    private Button cancelMacroBtn;

    // Menu Modal State (Create or Edit)
    private boolean showMenuModal = false;
    private MenuEntry editingMenu = null;
    private EditBox menuNameInput;
    private String selectedMenuIcon = "minecraft:chest";
    private boolean selectedMenuIconOnly = false;
    private Button menuIconBtn;
    private Button menuDisplayBtn;
    private Button saveMenuBtn;
    private Button cancelMenuBtn;

    // Screen Widgets
    private Button toggleEmptySlotsBtn;
    private Button liveActivitiesBtn;
    private Button doneBtn;
    private Button resetBtn;
    private Button backToMainBtn;

    public TouchBarConfigScreen(Screen parent) {
        this(parent, null);
    }

    public TouchBarConfigScreen(Screen parent, String editingMenuId) {
        super(Component.literal("Touch Bar Layout Editor"));
        this.parent = parent;
        this.editingMenuId = editingMenuId;
        ModConfig cfg = ModConfig.get();
        this.showEmptySlots = cfg.showEmptyHotbarSlots;
        loadActiveWidgetsForCurrentMode();
    }

    private void loadActiveWidgetsForCurrentMode() {
        this.activeWidgets.clear();
        ModConfig cfg = ModConfig.get();
        if (this.editingMenuId != null) {
            MenuEntry menu = cfg.getMenuById(this.editingMenuId);
            if (menu != null) {
                this.activeWidgets.addAll(menu.activeWidgetIds);
            } else {
                this.editingMenuId = null;
                this.activeWidgets.addAll(cfg.activeWidgetIds);
            }
        } else {
            this.activeWidgets.addAll(cfg.activeWidgetIds);
        }
    }

    private void saveCurrentWidgetsToConfig() {
        ModConfig cfg = ModConfig.get();
        if (this.editingMenuId != null) {
            MenuEntry menu = cfg.getMenuById(this.editingMenuId);
            if (menu != null) {
                menu.activeWidgetIds = new ArrayList<>(this.activeWidgets);
            }
        } else {
            cfg.activeWidgetIds = new ArrayList<>(this.activeWidgets);
            cfg.showEmptyHotbarSlots = this.showEmptySlots;
        }
        cfg.save();
    }

    @Override
    protected void init() {
        this.clearWidgets();

        int centerX = this.width / 2;

        if (this.editingMenuId == null) {
            // Main TouchBar Editor Buttons
            this.toggleEmptySlotsBtn = Button.builder(
                    Component.literal("Empty Hotbar Slots: " + (this.showEmptySlots ? "ON" : "OFF")),
                    btn -> {
                        this.showEmptySlots = !this.showEmptySlots;
                        btn.setMessage(Component.literal("Empty Hotbar Slots: " + (this.showEmptySlots ? "ON" : "OFF")));
                        syncTouchBarPreview();
                    }
            ).bounds(centerX - 184, this.height - 56, 180, 20).build();
            this.addRenderableWidget(this.toggleEmptySlotsBtn);

            this.liveActivitiesBtn = Button.builder(
                    Component.literal("⚡ Live Activities & Plugins"),
                    btn -> {
                        saveCurrentWidgetsToConfig();
                        if (this.minecraft != null) {
                            this.minecraft.gui.setScreen(new LiveActivitiesScreen(this));
                        }
                    }
            ).bounds(centerX + 4, this.height - 56, 180, 20).build();
            this.addRenderableWidget(this.liveActivitiesBtn);

            this.doneBtn = Button.builder(Component.literal("Save & Done"), btn -> {
                saveAndClose();
            }).bounds(centerX - 105, this.height - 28, 100, 20).build();
            this.addRenderableWidget(this.doneBtn);

            this.resetBtn = Button.builder(Component.literal("Reset Layout"), btn -> {
                this.activeWidgets.clear();
                this.activeWidgets.addAll(List.of("hotbar", "stats", "perspective", "chat"));
                syncTouchBarPreview();
            }).bounds(centerX + 5, this.height - 28, 100, 20).build();
            this.addRenderableWidget(this.resetBtn);
        } else {
            // Sub-Menu Editor Buttons
            this.backToMainBtn = Button.builder(Component.literal("← Back to Main TouchBar"), btn -> {
                saveCurrentWidgetsToConfig();
                this.editingMenuId = null;
                loadActiveWidgetsForCurrentMode();
                this.init();
                syncTouchBarPreview();
            }).bounds(centerX - 90, this.height - 34, 180, 22).build();
            this.addRenderableWidget(this.backToMainBtn);
        }

        // Setup Macro Modal Inputs
        int modalX = centerX - 120;
        int modalY = this.height / 2 - 95;

        this.macroNameInput = new EditBox(this.font, modalX + 15, modalY + 28, 210, 18, Component.literal("Name"));
        this.macroNameInput.setMaxLength(20);
        this.macroNameInput.setValue(this.editingMacro != null ? this.editingMacro.name : "Home");

        this.macroCommandInput = new EditBox(this.font, modalX + 15, modalY + 62, 210, 18, Component.literal("Command"));
        this.macroCommandInput.setMaxLength(100);
        this.macroCommandInput.setValue(this.editingMacro != null ? this.editingMacro.command : "/home");

        this.macroScopeBtn = Button.builder(
                Component.literal("Scope: " + this.selectedMacroScope.name()),
                btn -> {
                    this.selectedMacroScope = (this.selectedMacroScope == MacroScope.GLOBAL) ? MacroScope.WORLD_ONLY : MacroScope.GLOBAL;
                    btn.setMessage(Component.literal("Scope: " + this.selectedMacroScope.name()));
                }
        ).bounds(modalX + 15, modalY + 86, 210, 18).build();

        this.macroIconBtn = Button.builder(
                Component.literal("Icon: " + getItemShortName(this.selectedMacroIcon)),
                btn -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new ItemPickerScreen(this, this.selectedMacroIcon, newId -> {
                            this.selectedMacroIcon = newId;
                            this.init();
                        }));
                    }
                }
        ).bounds(modalX + 15, modalY + 108, 210, 18).build();

        this.macroDisplayBtn = Button.builder(
                Component.literal("Display: " + (this.selectedMacroIconOnly ? "Only Icon" : "Icon & Text")),
                btn -> {
                    this.selectedMacroIconOnly = !this.selectedMacroIconOnly;
                    btn.setMessage(Component.literal("Display: " + (this.selectedMacroIconOnly ? "Only Icon" : "Icon & Text")));
                }
        ).bounds(modalX + 15, modalY + 130, 210, 18).build();

        this.saveMacroBtn = Button.builder(Component.literal(this.editingMacro != null ? "Save" : "Create"), btn -> {
            String name = this.macroNameInput.getValue().trim();
            String cmd = this.macroCommandInput.getValue().trim();
            if (!cmd.isEmpty()) {
                ModConfig cfg = ModConfig.get();
                if (this.editingMacro != null) {
                    this.editingMacro.name = name.isEmpty() ? "Macro" : name;
                    this.editingMacro.command = cmd;
                    this.editingMacro.scope = this.selectedMacroScope;
                    this.editingMacro.iconItemId = this.selectedMacroIcon;
                    this.editingMacro.iconOnly = this.selectedMacroIconOnly;
                } else {
                    MacroEntry entry = new MacroEntry(name.isEmpty() ? "Macro" : name, cmd, this.selectedMacroScope, "", 1,
                            this.selectedMacroIcon, this.selectedMacroIconOnly);
                    cfg.macros.add(entry);
                    this.activeWidgets.add("macro:" + entry.id);
                }
                cfg.save();
                syncTouchBarPreview();
            }
            this.showMacroModal = false;
            this.editingMacro = null;
            this.init();
        }).bounds(modalX + 15, modalY + 156, 100, 20).build();

        this.cancelMacroBtn = Button.builder(Component.literal("Cancel"), btn -> {
            this.showMacroModal = false;
            this.editingMacro = null;
            this.init();
        }).bounds(modalX + 125, modalY + 156, 100, 20).build();

        if (this.showMacroModal) {
            this.addRenderableWidget(this.macroNameInput);
            this.addRenderableWidget(this.macroCommandInput);
            this.addRenderableWidget(this.macroScopeBtn);
            this.addRenderableWidget(this.macroIconBtn);
            this.addRenderableWidget(this.macroDisplayBtn);
            this.addRenderableWidget(this.saveMacroBtn);
            this.addRenderableWidget(this.cancelMacroBtn);
        }

        // Setup Menu Modal Inputs
        this.menuNameInput = new EditBox(this.font, modalX + 15, modalY + 36, 210, 18, Component.literal("Menu Name"));
        this.menuNameInput.setMaxLength(20);
        this.menuNameInput.setValue(this.editingMenu != null ? this.editingMenu.name : "Menu");

        this.menuIconBtn = Button.builder(
                Component.literal("Icon: " + getItemShortName(this.selectedMenuIcon)),
                btn -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new ItemPickerScreen(this, this.selectedMenuIcon, newId -> {
                            this.selectedMenuIcon = newId;
                            this.init();
                        }));
                    }
                }
        ).bounds(modalX + 15, modalY + 68, 210, 20).build();

        this.menuDisplayBtn = Button.builder(
                Component.literal("Display: " + (this.selectedMenuIconOnly ? "Only Icon" : "Icon & Text")),
                btn -> {
                    this.selectedMenuIconOnly = !this.selectedMenuIconOnly;
                    btn.setMessage(Component.literal("Display: " + (this.selectedMenuIconOnly ? "Only Icon" : "Icon & Text")));
                }
        ).bounds(modalX + 15, modalY + 96, 210, 20).build();

        this.saveMenuBtn = Button.builder(Component.literal(this.editingMenu != null ? "Save" : "Create"), btn -> {
            String name = this.menuNameInput.getValue().trim();
            ModConfig cfg = ModConfig.get();
            if (this.editingMenu != null) {
                this.editingMenu.name = name.isEmpty() ? "Menu" : name;
                this.editingMenu.iconItemId = this.selectedMenuIcon;
                this.editingMenu.iconOnly = this.selectedMenuIconOnly;
            } else {
                MenuEntry newMenu = new MenuEntry(name.isEmpty() ? "Menu" : name, this.selectedMenuIcon, this.selectedMenuIconOnly);
                cfg.menus.add(newMenu);
                if (this.editingMenuId == null) {
                    this.activeWidgets.add("menu:" + newMenu.id);
                }
            }
            cfg.save();
            syncTouchBarPreview();
            this.showMenuModal = false;
            this.editingMenu = null;
            this.init();
        }).bounds(modalX + 15, modalY + 130, 100, 20).build();

        this.cancelMenuBtn = Button.builder(Component.literal("Cancel"), btn -> {
            this.showMenuModal = false;
            this.editingMenu = null;
            this.init();
        }).bounds(modalX + 125, modalY + 130, 100, 20).build();

        if (this.showMenuModal) {
            this.addRenderableWidget(this.menuNameInput);
            this.addRenderableWidget(this.menuIconBtn);
            this.addRenderableWidget(this.menuDisplayBtn);
            this.addRenderableWidget(this.saveMenuBtn);
            this.addRenderableWidget(this.cancelMenuBtn);
        }

        // Live preview on physical MacBook TouchBar
        syncTouchBarPreview();
    }

    public void syncPreviewFromManager() {
        syncTouchBarPreview();
    }

    private void syncTouchBarPreview() {
        TouchBarManager.syncPreview(this.activeWidgets, this.showEmptySlots, this.editingMenuId != null);
    }

    private void saveAndClose() {
        saveCurrentWidgetsToConfig();
        TouchBarManager.syncLayout();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    @Override
    public void onClose() {
        saveAndClose();
    }

    private int getWidgetDesiredWidth(String id, ItemStack[] demoStacks) {
        if ("hotbar".equalsIgnoreCase(id)) {
            int count = 0;
            for (int i = 0; i < 9; i++) {
                if (this.showEmptySlots || (demoStacks[i] != null && !demoStacks[i].isEmpty())) {
                    count++;
                }
            }
            return Math.max(1, count) * 18 + 2;
        } else if ("stats".equalsIgnoreCase(id)) {
            return 86;
        } else if ("perspective".equalsIgnoreCase(id)) {
            return 46;
        } else if ("chat".equalsIgnoreCase(id)) {
            return 46;
        } else if (id.startsWith("macro:")) {
            String mId = id.substring("macro:".length());
            MacroEntry m = ModConfig.get().getMacroById(mId);
            if (m != null && m.isIconOnly()) {
                return 32;
            }
            String name = (m != null) ? m.name : "Macro";
            int tw = this.font.width(name);
            return Math.max(50, tw + 28);
        } else if (id.startsWith("menu:")) {
            String menuId = id.substring("menu:".length());
            MenuEntry m = ModConfig.get().getMenuById(menuId);
            if (m != null && m.isIconOnly()) {
                return 32;
            }
            String name = (m != null) ? m.name : "Menu";
            int tw = this.font.width(name);
            return Math.max(54, tw + 28);
        } else if (id.startsWith("litematica:")) {
            LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
            String label = (action != null) ? action.touchBarLabel() : "Litematica";
            int tw = this.font.width(label);
            return Math.max(52, tw + 28);
        } else if (id.startsWith("debug:")) {
            VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
            String label = (action != null) ? action.touchBarLabel() : "F3";
            return Math.max(38, this.font.width(label) + 12);
        } else if (id.startsWith("fn:")) {
            VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(id);
            String label = (action != null) ? action.label() : "FN";
            return Math.max(34, this.font.width(label) + 10);
        }
        return 50;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        this.extractMenuBackground(extractor);

        if (this.draggingWidgetId != null) {
            this.dragX = mouseX;
            this.dragY = mouseY;
        }

        int centerX = this.width / 2;

        // Title
        if (this.editingMenuId != null) {
            MenuEntry m = ModConfig.get().getMenuById(this.editingMenuId);
            String title = "Editing Sub-Menu: \"" + (m != null ? m.name : "Menu") + "\"";
            extractor.centeredText(this.font, title, centerX, 10, 0xFFFFAA00);
        } else {
            extractor.centeredText(this.font, "MacBook Touch Bar Layout Editor", centerX, 10, 0xFFFFFFFF);
        }

        // -----------------------------------------------------------------
        // Top Section: Live Touch Bar Strip Preview
        // -----------------------------------------------------------------
        int barW = 460;
        int barH = 38;
        int barX = centerX - barW / 2;
        int barY = 26;

        String subTitle = (this.editingMenuId != null)
                ? "Sub-Menu Touch Bar (Leftmost button is ✕ Exit; drag items to reorder)"
                : "Live Touch Bar Strip (Preview active on your MacBook Touch Bar)";
        extractor.centeredText(this.font, subTitle, centerX, barY - 9, 0xFFAAAAAA);

        // Touch Bar chassis background
        extractor.fill(barX - 2, barY - 2, barX + barW + 2, barY + barH + 2, 0xFF101010);
        extractor.fill(barX, barY, barX + barW, barY + barH, 0xFF1C1C1C);

        ItemStack[] demoStacks = TouchBarManager.getDemoOrPlayerHotbar(this.minecraft);
        TouchBarLiveActivity activeLive = LiveActivityManager.getCurrentActivity();
        if (activeLive != null) {
            LiveActivitiesScreen.renderLiveActivityPreview(
                    extractor, this.font, barX, barY, barW, barH, mouseX, mouseY,
                    activeLive, LiveActivityManager.getCurrentActivityStartMs()
            );
        } else {

        // In Sub-Menu mode, index 0 is always the fixed Close button (✕ Back)
        int closeBtnW = (this.editingMenuId != null) ? 38 : 0;
        int availableW = barW - 12 - closeBtnW;

        int count = this.activeWidgets.size();
        int[] itemWidths = new int[count];
        int totalDesiredW = 0;
        for (int i = 0; i < count; i++) {
            itemWidths[i] = getWidgetDesiredWidth(this.activeWidgets.get(i), demoStacks);
            totalDesiredW += itemWidths[i];
        }

        float scale = 1.0f;
        if (totalDesiredW > availableW && totalDesiredW > 0) {
            scale = (float) availableW / (float) totalDesiredW;
        }

        int totalActualW = 0;
        for (int i = 0; i < count; i++) {
            itemWidths[i] = Math.max(22, (int) (itemWidths[i] * scale));
            totalActualW += itemWidths[i];
        }

        int startX = barX + 6 + closeBtnW + Math.max(0, (availableW - totalActualW) / 2);

        // Render fixed [✕ Close] button in sub-menu mode
        if (this.editingMenuId != null) {
            int closeX = barX + 6;
            int closeY = barY + 4;
            int closeH = 30;
            boolean closeHover = (mouseX >= closeX && mouseX <= closeX + closeBtnW && mouseY >= closeY && mouseY <= closeY + closeH);
            int closeBg = closeHover ? 0xFF4A2020 : 0xFF351818;
            extractor.fill(closeX, closeY, closeX + closeBtnW, closeY + closeH, closeBg);
            extractor.fill(closeX, closeY, closeX + closeBtnW, closeY + 1, 0xFFFF5555);
            extractor.fill(closeX, closeY, closeX + 1, closeY + closeH, 0xFFFF5555);
            extractor.fill(closeX, closeY + closeH - 1, closeX + closeBtnW, closeY + closeH, 0xFF551111);
            extractor.fill(closeX + closeBtnW - 1, closeY, closeX + closeBtnW, closeY + closeH, 0xFF551111);
            extractor.centeredText(this.font, "✕", closeX + closeBtnW / 2, closeY + 10, 0xFFFF8888);
        }

        // Calculate drop insertion index if dragging over top bar
        boolean isHoveringBar = (this.draggingWidgetId != null &&
                mouseY >= barY - 15 && mouseY <= barY + barH + 15 &&
                mouseX >= barX - 10 && mouseX <= barX + barW + 10);
        int dropTargetIdx = -1;
        if (isHoveringBar) {
            if (count == 0) {
                dropTargetIdx = 0;
            } else {
                int curX = startX;
                dropTargetIdx = count;
                for (int i = 0; i < count; i++) {
                    int mid = curX + itemWidths[i] / 2;
                    if (mouseX < mid) {
                        dropTargetIdx = i;
                        break;
                    }
                    curX += itemWidths[i];
                }
            }
        }

        // Render Active Widgets inside Top Bar
        if (this.activeWidgets.isEmpty()) {
            extractor.centeredText(this.font, "Empty: Click [+] or drag widgets here from below!", centerX, barY + 14, 0xFF666666);
        } else {
            int curItemX = startX;
            for (int i = 0; i < count; i++) {
                String id = this.activeWidgets.get(i);
                int itemX = curItemX;
                int itemY = barY + 4;
                int itemW = itemWidths[i];
                int itemH = 30;

                // Draw insertion indicator before this slot
                if (isHoveringBar && dropTargetIdx == i) {
                    extractor.fill(itemX - 3, itemY - 2, itemX - 1, itemY + itemH + 2, 0xFF55FF55);
                }

                boolean hovered = (mouseX >= itemX && mouseX <= itemX + itemW && mouseY >= itemY && mouseY <= itemY + itemH);

                // Slot container box
                int bg = hovered ? 0xFF353535 : 0xFF242424;
                extractor.fill(itemX, itemY, itemX + itemW, itemY + itemH, bg);
                extractor.fill(itemX, itemY, itemX + itemW, itemY + 1, 0xFF4A4A4A);
                extractor.fill(itemX, itemY, itemX + 1, itemY + itemH, 0xFF4A4A4A);
                extractor.fill(itemX, itemY + itemH - 1, itemX + itemW, itemY + itemH, 0xFF121212);
                extractor.fill(itemX + itemW - 1, itemY, itemX + itemW, itemY + itemH, 0xFF121212);

                // Render specific widget preview content
                if ("hotbar".equalsIgnoreCase(id)) {
                    renderHotbarPreview(extractor, itemX, itemY, itemW, itemH, demoStacks);
                } else if ("stats".equalsIgnoreCase(id)) {
                    renderStatsPreview(extractor, itemX, itemY, itemW, itemH);
                } else if ("perspective".equalsIgnoreCase(id)) {
                    renderPerspectivePreview(extractor, itemX, itemY, itemW, itemH);
                } else if ("chat".equalsIgnoreCase(id)) {
                    renderChatPreview(extractor, itemX, itemY, itemW, itemH);
                } else if (id.startsWith("macro:")) {
                    renderMacroPreview(extractor, itemX, itemY, itemW, itemH, id);
                } else if (id.startsWith("menu:")) {
                    renderMenuPreview(extractor, itemX, itemY, itemW, itemH, id);
                } else if (id.startsWith("litematica:")) {
                    renderLitematicaPreview(extractor, itemX, itemY, itemW, itemH, id);
                } else if (id.startsWith("debug:")) {
                    renderDebugPreview(extractor, itemX, itemY, itemW, itemH, id);
                } else if (id.startsWith("fn:")) {
                    renderFnPreview(extractor, itemX, itemY, itemW, itemH, id);
                }

                // Remove [x] button on hover
                if (hovered) {
                    extractor.fill(itemX + itemW - 10, itemY + 1, itemX + itemW - 1, itemY + 10, 0xCCFF2222);
                    extractor.text(this.font, "x", itemX + itemW - 8, itemY + 1, 0xFFFFFFFF);
                }

                curItemX += itemW;
            }

            // Draw insertion indicator after the last slot
            if (isHoveringBar && dropTargetIdx == count) {
                extractor.fill(curItemX - 2, barY + 3, curItemX, barY + barH - 3, 0xFF55FF55);
            }
        }
        }

        // -----------------------------------------------------------------
        // Scrollable Middle Palette Sections
        // -----------------------------------------------------------------
        int paletteTop = 72;
        int paletteBottom = (this.editingMenuId == null) ? (this.height - 62) : (this.height - 40);
        extractor.enableScissor(0, paletteTop, this.width, paletteBottom);

        // Middle Section 1: Standard Widgets Palette
        int gridY = 74 - this.paletteScrollY;
        extractor.text(this.font, "Standard Widgets (Click [+] or Drag to Bar):", barX, gridY, 0xFFFFFF55);

        int stdY = gridY + 12;
        String[] standardWidgets = {"hotbar", "stats", "perspective", "chat"};
        int cardW = 105;
        int cardH = 30;
        int spacing = 10;

        for (int i = 0; i < standardWidgets.length; i++) {
            String wId = standardWidgets[i];
            int cX = barX + i * (cardW + spacing);
            int cY = stdY;

            boolean inBar = this.activeWidgets.contains(wId);
            int borderCol = inBar ? 0xFF55FF55 : 0xFF888888;

            extractor.fill(cX, cY, cX + cardW, cY + cardH, 0xFF242424);
            extractor.fill(cX, cY, cX + cardW, cY + 1, borderCol);
            extractor.fill(cX, cY, cX + 1, cY + cardH, borderCol);
            extractor.fill(cX, cY + cardH - 1, cX + cardW, cY + cardH, 0xFF111111);
            extractor.fill(cX + cardW - 1, cY, cX + cardW, cY + cardH, 0xFF111111);

            extractor.text(this.font, getWidgetDisplayName(wId), cX + 6, cY + 6, 0xFFFFFFFF);

            // [+] Add Button
            int btnX = cX + cardW - 20;
            int btnY = cY + 6;
            extractor.fill(btnX, btnY, btnX + 15, btnY + 16, 0xFF353535);
            extractor.centeredText(this.font, "+", btnX + 7, btnY + 4, 0xFF55FF55);
        }

        // -----------------------------------------------------------------
        // Middle Section 2: Menus (Sub-TouchBars) Palette
        // -----------------------------------------------------------------
        int menuSecY = stdY + cardH + 10;
        extractor.text(this.font, "Menus (Sub-TouchBars - Tap to open second TouchBar with ✕):", barX, menuSecY, 0xFF55FFFF);

        ModConfig cfg = ModConfig.get();
        int rowStartY = menuSecY + 12;
        int cols = 4;
        int totalMenus = cfg.menus.size();

        for (int i = 0; i < totalMenus; i++) {
            MenuEntry m = cfg.menus.get(i);
            int col = i % cols;
            int row = i / cols;
            int mX = barX + col * (cardW + spacing);
            int mY = rowStartY + row * (cardH + 6);

            extractor.fill(mX, mY, mX + cardW, mY + cardH, 0xFF22262B);
            extractor.fill(mX, mY, mX + cardW, mY + 1, 0xFF55FFFF);
            extractor.fill(mX, mY, mX + 1, mY + cardH, 0xFF55FFFF);
            extractor.fill(mX, mY + cardH - 1, mX + cardW, mY + cardH, 0xFF0D1217);
            extractor.fill(mX + cardW - 1, mY, mX + cardW, mY + cardH, 0xFF0D1217);

            // Icon & Name
            ItemStack iconStack = getItemStackFromId(m.iconItemId, Items.CHEST);
            extractor.item(iconStack, mX + 4, mY + 3);

            String displayName = m.name;
            if (displayName.length() > 6) displayName = displayName.substring(0, 5) + ".";
            extractor.text(this.font, displayName, mX + 24, mY + 6, 0xFFFFFFFF);

            // Action Buttons: [+] Add, [⚙] Configure, [-] Delete
            int addX = mX + cardW - 48;
            int cfgX = mX + cardW - 32;
            int delX = mX + cardW - 16;
            int bY = mY + 6;

            extractor.fill(addX, bY, addX + 13, bY + 16, 0xFF2D353F);
            extractor.centeredText(this.font, "+", addX + 6, bY + 4, 0xFF55FF55);

            extractor.fill(cfgX, bY, cfgX + 13, bY + 16, 0xFF2D353F);
            extractor.centeredText(this.font, "⚙", cfgX + 6, bY + 4, 0xFFFFFF55);

            extractor.fill(delX, bY, delX + 13, bY + 16, 0xFF2D353F);
            extractor.centeredText(this.font, "-", delX + 6, bY + 4, 0xFFFF5555);
        }

        // [+ New Menu] Button Card
        int newMenuCol = totalMenus % cols;
        int newMenuRow = totalMenus / cols;
        int newMenuX = barX + newMenuCol * (cardW + spacing);
        int newMenuY = rowStartY + newMenuRow * (cardH + 6);

        extractor.fill(newMenuX, newMenuY, newMenuX + cardW, newMenuY + cardH, 0xFF192A32);
        extractor.fill(newMenuX, newMenuY, newMenuX + cardW, newMenuY + 1, 0xFF55FFFF);
        extractor.fill(newMenuX, newMenuY, newMenuX + 1, newMenuY + cardH, 0xFF55FFFF);
        extractor.centeredText(this.font, "+ New Menu", newMenuX + cardW / 2, newMenuY + 11, 0xFF55FFFF);

        // -----------------------------------------------------------------
        // Middle Section 3: Command Macros Palette
        // -----------------------------------------------------------------
        int macroSecY = rowStartY + (newMenuRow + 1) * (cardH + 6) + 6;
        extractor.text(this.font, "Command Macros (Customize Command, Icon & Display):", barX, macroSecY, 0xFFFFAA00);

        int macroRowStartY = macroSecY + 12;
        int totalMacros = cfg.macros.size();

        for (int i = 0; i < totalMacros; i++) {
            MacroEntry m = cfg.macros.get(i);
            int col = i % cols;
            int row = i / cols;
            int mX = barX + col * (cardW + spacing);
            int mY = macroRowStartY + row * (cardH + 6);

            extractor.fill(mX, mY, mX + cardW, mY + cardH, 0xFF282520);
            extractor.fill(mX, mY, mX + cardW, mY + 1, 0xFFFFAA00);
            extractor.fill(mX, mY, mX + 1, mY + cardH, 0xFFFFAA00);
            extractor.fill(mX, mY + cardH - 1, mX + cardW, mY + cardH, 0xFF141008);
            extractor.fill(mX + cardW - 1, mY, mX + cardW, mY + cardH, 0xFF141008);

            // Icon & Name
            ItemStack iconStack = getItemStackFromId(m.iconItemId, null);
            if (!iconStack.isEmpty()) {
                extractor.item(iconStack, mX + 4, mY + 3);
            } else {
                extractor.centeredText(this.font, "⭐", mX + 12, mY + 6, 0xFFFFAA00);
            }

            String displayName = m.name;
            if (displayName.length() > 6) displayName = displayName.substring(0, 5) + ".";
            extractor.text(this.font, displayName, mX + 24, mY + 6, 0xFFFFFFFF);

            // Action Buttons: [+] Add, [✎] Edit, [-] Delete
            int addX = mX + cardW - 48;
            int edtX = mX + cardW - 32;
            int delX = mX + cardW - 16;
            int bY = mY + 6;

            extractor.fill(addX, bY, addX + 13, bY + 16, 0xFF3D372F);
            extractor.centeredText(this.font, "+", addX + 6, bY + 4, 0xFF55FF55);

            extractor.fill(edtX, bY, edtX + 13, bY + 16, 0xFF3D372F);
            extractor.centeredText(this.font, "✎", edtX + 6, bY + 4, 0xFF55FFFF);

            extractor.fill(delX, bY, delX + 13, bY + 16, 0xFF3D372F);
            extractor.centeredText(this.font, "-", delX + 6, bY + 4, 0xFFFF5555);
        }

        // [+ New Macro] Button Card
        int newCol = totalMacros % cols;
        int newRow = totalMacros / cols;
        int newX = barX + newCol * (cardW + spacing);
        int newY = macroRowStartY + newRow * (cardH + 6);

        extractor.fill(newX, newY, newX + cardW, newY + cardH, 0xFF2A2419);
        extractor.fill(newX, newY, newX + cardW, newY + 1, 0xFFFFAA00);
        extractor.fill(newX, newY, newX + 1, newY + cardH, 0xFFFFAA00);
        extractor.centeredText(this.font, "+ New Macro", newX + cardW / 2, newY + 11, 0xFFFFAA00);

        int contentEndY = newY + cardH;

        // -----------------------------------------------------------------
        // Middle Section 4: Litematica Widgets (Auto-Detected)
        // -----------------------------------------------------------------
        if (LitematicaIntegration.isInstalled()) {
            int litSecY = newY + cardH + 10;
            extractor.text(this.font, "Litematica (Detected! Click [+] or Drag to Bar):", barX, litSecY, 0xFFD070FF);

            int menuPillW = 108;
            int menuPillH = 13;
            int menuPillX = barX + barW - menuPillW;
            int menuPillY = litSecY - 2;
            boolean pillHover = mouseX >= menuPillX && mouseX <= menuPillX + menuPillW &&
                    mouseY >= menuPillY && mouseY <= menuPillY + menuPillH &&
                    mouseY >= paletteTop && mouseY <= paletteBottom;
            extractor.fill(menuPillX, menuPillY, menuPillX + menuPillW, menuPillY + menuPillH, pillHover ? 0xFF4A2860 : 0xFF331B44);
            extractor.fill(menuPillX, menuPillY, menuPillX + menuPillW, menuPillY + 1, 0xFFD070FF);
            extractor.fill(menuPillX, menuPillY, menuPillX + 1, menuPillY + menuPillH, 0xFFD070FF);
            extractor.fill(menuPillX, menuPillY + menuPillH - 1, menuPillX + menuPillW, menuPillY + menuPillH, 0xFF1A0D24);
            extractor.fill(menuPillX + menuPillW - 1, menuPillY, menuPillX + menuPillW, menuPillY + menuPillH, 0xFF1A0D24);
            extractor.centeredText(this.font, "+ Litematica Menu", menuPillX + menuPillW / 2, menuPillY + 3, 0xFFF0B8FF);

            int litRowStartY = litSecY + 12;
            List<LitematicaIntegration.LitematicaAction> litActions = LitematicaIntegration.getActions();
            for (int i = 0; i < litActions.size(); i++) {
                LitematicaIntegration.LitematicaAction action = litActions.get(i);
                int col = i % cols;
                int row = i / cols;
                int lX = barX + col * (cardW + spacing);
                int lY = litRowStartY + row * (cardH + 6);

                boolean inBar = this.activeWidgets.contains(action.widgetId());
                int borderCol = inBar ? 0xFF55FF55 : 0xFFD070FF;

                extractor.fill(lX, lY, lX + cardW, lY + cardH, 0xFF261E2B);
                extractor.fill(lX, lY, lX + cardW, lY + 1, borderCol);
                extractor.fill(lX, lY, lX + 1, lY + cardH, borderCol);
                extractor.fill(lX, lY + cardH - 1, lX + cardW, lY + cardH, 0xFF130B18);
                extractor.fill(lX + cardW - 1, lY, lX + cardW, lY + cardH, 0xFF130B18);

                extractor.item(new ItemStack(action.previewItem()), lX + 4, lY + 7);
                String name = action.displayName();
                if (this.font.width(name) > cardW - 44) {
                    name = this.font.plainSubstrByWidth(name, cardW - 47) + ".";
                }
                extractor.text(this.font, name, lX + 22, lY + 11, 0xFFFFFFFF);

                int btnX = lX + cardW - 20;
                int btnY = lY + 6;
                extractor.fill(btnX, btnY, btnX + 15, btnY + 16, 0xFF3A2945);
                extractor.centeredText(this.font, "+", btnX + 7, btnY + 4, 0xFF55FF55);
            }

            int litRows = (int) Math.ceil((double) litActions.size() / cols);
            contentEndY = litRowStartY + Math.max(1, litRows) * (cardH + 6) - 6;
        }

        // -----------------------------------------------------------------
        // Middle Section 5: Debug Combos (F3 + Key)
        // -----------------------------------------------------------------
        int dbgSecY = contentEndY + 10;
        extractor.text(this.font, "Debug Combos (F3 + Key - Click [+] or Drag to Bar):", barX, dbgSecY, 0xFF55FF99);

        int dbgPillW = 92;
        int dbgPillH = 13;
        int dbgPillX = barX + barW - dbgPillW;
        int dbgPillY = dbgSecY - 2;
        boolean dbgPillHover = mouseX >= dbgPillX && mouseX <= dbgPillX + dbgPillW &&
                mouseY >= dbgPillY && mouseY <= dbgPillY + dbgPillH &&
                mouseY >= paletteTop && mouseY <= paletteBottom;
        extractor.fill(dbgPillX, dbgPillY, dbgPillX + dbgPillW, dbgPillY + dbgPillH, dbgPillHover ? 0xFF214A34 : 0xFF173424);
        extractor.fill(dbgPillX, dbgPillY, dbgPillX + dbgPillW, dbgPillY + 1, 0xFF55FF99);
        extractor.fill(dbgPillX, dbgPillY, dbgPillX + 1, dbgPillY + dbgPillH, 0xFF55FF99);
        extractor.fill(dbgPillX, dbgPillY + dbgPillH - 1, dbgPillX + dbgPillW, dbgPillY + dbgPillH, 0xFF0A1B12);
        extractor.fill(dbgPillX + dbgPillW - 1, dbgPillY, dbgPillX + dbgPillW, dbgPillY + dbgPillH, 0xFF0A1B12);
        extractor.centeredText(this.font, "+ Debug Menu", dbgPillX + dbgPillW / 2, dbgPillY + 3, 0xFFAAFFCC);

        int dbgRowStartY = dbgSecY + 12;
        List<VirtualKeyManager.DebugAction> dbgActions = VirtualKeyManager.getDebugActions();
        for (int i = 0; i < dbgActions.size(); i++) {
            VirtualKeyManager.DebugAction action = dbgActions.get(i);
            int col = i % cols;
            int row = i / cols;
            int dX = barX + col * (cardW + spacing);
            int dY = dbgRowStartY + row * (cardH + 6);

            boolean inBar = this.activeWidgets.contains(action.widgetId());
            int borderCol = inBar ? 0xFF55FF55 : 0xFF55FF99;

            extractor.fill(dX, dY, dX + cardW, dY + cardH, 0xFF1B2622);
            extractor.fill(dX, dY, dX + cardW, dY + 1, borderCol);
            extractor.fill(dX, dY, dX + 1, dY + cardH, borderCol);
            extractor.fill(dX, dY + cardH - 1, dX + cardW, dY + cardH, 0xFF0B1410);
            extractor.fill(dX + cardW - 1, dY, dX + cardW, dY + cardH, 0xFF0B1410);

            extractor.item(new ItemStack(action.previewItem()), dX + 4, dY + 7);
            String name = action.displayName();
            if (this.font.width(name) > cardW - 44) {
                name = this.font.plainSubstrByWidth(name, cardW - 47) + ".";
            }
            extractor.text(this.font, name, dX + 22, dY + 11, 0xFFFFFFFF);

            int btnX = dX + cardW - 20;
            int btnY = dY + 6;
            extractor.fill(btnX, btnY, btnX + 15, btnY + 16, 0xFF283D33);
            extractor.centeredText(this.font, "+", btnX + 7, btnY + 4, 0xFF55FF55);
        }
        int dbgRows = (int) Math.ceil((double) dbgActions.size() / cols);
        contentEndY = dbgRowStartY + Math.max(1, dbgRows) * (cardH + 6) - 6;

        // -----------------------------------------------------------------
        // Middle Section 6: FN Keys (Supports Press & Hold!)
        // -----------------------------------------------------------------
        int fnSecY = contentEndY + 10;
        extractor.text(this.font, "FN Keys (Supports Holding on TouchBar!):", barX, fnSecY, 0xFF70B8FF);

        int fnPillW = 104;
        int fnPillH = 13;
        int fnPillX = barX + barW - fnPillW;
        int fnPillY = fnSecY - 2;
        boolean fnPillHover = mouseX >= fnPillX && mouseX <= fnPillX + fnPillW &&
                mouseY >= fnPillY && mouseY <= fnPillY + fnPillH &&
                mouseY >= paletteTop && mouseY <= paletteBottom;
        extractor.fill(fnPillX, fnPillY, fnPillX + fnPillW, fnPillY + fnPillH, fnPillHover ? 0xFF243B59 : 0xFF192B42);
        extractor.fill(fnPillX, fnPillY, fnPillX + fnPillW, fnPillY + 1, 0xFF70B8FF);
        extractor.fill(fnPillX, fnPillY, fnPillX + 1, fnPillY + fnPillH, 0xFF70B8FF);
        extractor.fill(fnPillX, fnPillY + fnPillH - 1, fnPillX + fnPillW, fnPillY + fnPillH, 0xFF0C1521);
        extractor.fill(fnPillX + fnPillW - 1, fnPillY, fnPillX + fnPillW, fnPillY + fnPillH, 0xFF0C1521);
        extractor.centeredText(this.font, "+ FN Keys Menu", fnPillX + fnPillW / 2, fnPillY + 3, 0xFFB8DCFF);

        int fnRowStartY = fnSecY + 12;
        List<VirtualKeyManager.FnKeyAction> fnActions = VirtualKeyManager.getFnKeyActions();
        for (int i = 0; i < fnActions.size(); i++) {
            VirtualKeyManager.FnKeyAction action = fnActions.get(i);
            int col = i % cols;
            int row = i / cols;
            int fX = barX + col * (cardW + spacing);
            int fY = fnRowStartY + row * (cardH + 6);

            boolean inBar = this.activeWidgets.contains(action.widgetId());
            int borderCol = inBar ? 0xFF55FF55 : 0xFF70B8FF;

            extractor.fill(fX, fY, fX + cardW, fY + cardH, 0xFF1D222B);
            extractor.fill(fX, fY, fX + cardW, fY + 1, borderCol);
            extractor.fill(fX, fY, fX + 1, fY + cardH, borderCol);
            extractor.fill(fX, fY + cardH - 1, fX + cardW, fY + cardH, 0xFF0D1016);
            extractor.fill(fX + cardW - 1, fY, fX + cardW, fY + cardH, 0xFF0D1016);

            extractor.text(this.font, action.label() + " (Hold)", fX + 8, fY + 11, 0xFFFFFFFF);

            int btnX = fX + cardW - 20;
            int btnY = fY + 6;
            extractor.fill(btnX, btnY, btnX + 15, btnY + 16, 0xFF2B3544);
            extractor.centeredText(this.font, "+", btnX + 7, btnY + 4, 0xFF55FF55);
        }
        int fnRows = (int) Math.ceil((double) fnActions.size() / cols);
        contentEndY = fnRowStartY + Math.max(1, fnRows) * (cardH + 6) - 6;

        extractor.disableScissor();

        int unScrolledBottomY = contentEndY + this.paletteScrollY;
        this.maxPaletteScrollY = Math.max(0, unScrolledBottomY - paletteBottom + 6);
        if (this.paletteScrollY > this.maxPaletteScrollY) {
            this.paletteScrollY = this.maxPaletteScrollY;
        }

        if (this.maxPaletteScrollY > 0) {
            int sbX = barX + barW + 6;
            int trackH = Math.max(10, paletteBottom - paletteTop);
            extractor.fill(sbX, paletteTop, sbX + 4, paletteBottom, 0xFF181818);
            int thumbH = Math.max(16, (int) ((trackH / (double) (trackH + this.maxPaletteScrollY)) * trackH));
            int thumbY = paletteTop + (int) ((this.paletteScrollY / (double) this.maxPaletteScrollY) * (trackH - thumbH));
            extractor.fill(sbX, thumbY, sbX + 4, thumbY + thumbH, 0xFF888888);
        }

        // -----------------------------------------------------------------
        // Render Dragged Widget (Follows mouse cursor)
        // -----------------------------------------------------------------
        if (this.draggingWidgetId != null) {
            int dwW = 75;
            int dwH = 26;
            int dwX = (int) (this.dragX - dwW / 2);
            int dwY = (int) (this.dragY - dwH / 2);

            extractor.fill(dwX + 2, dwY + 2, dwX + dwW + 2, dwY + dwH + 2, 0x99000000);
            extractor.fill(dwX, dwY, dwX + dwW, dwY + dwH, 0xEE333333);
            extractor.fill(dwX, dwY, dwX + dwW, dwY + 1, 0xFFFFFFFF);
            extractor.fill(dwX, dwY, dwX + 1, dwY + dwH, 0xFFFFFFFF);
            extractor.fill(dwX, dwY + dwH - 1, dwX + dwW, dwY + dwH, 0xFFFFFFFF);
            extractor.fill(dwX + dwW - 1, dwY, dwX + dwW, dwY + dwH, 0xFFFFFFFF);
            extractor.centeredText(this.font, getWidgetShortName(this.draggingWidgetId), dwX + dwW / 2, dwY + 9, 0xFFFFFFFF);
        }

        // -----------------------------------------------------------------
        // Macro Modal Dialog
        // -----------------------------------------------------------------
        if (this.showMacroModal) {
            extractor.fill(0, 0, this.width, this.height, 0xAA000000);

            int modalW = 240;
            int modalH = 190;
            int mModalX = centerX - modalW / 2;
            int mModalY = this.height / 2 - modalH / 2;

            extractor.fill(mModalX, mModalY, mModalX + modalW, mModalY + modalH, 0xFF222222);
            extractor.fill(mModalX, mModalY, mModalX + modalW, mModalY + 1, 0xFFFFAA00);
            extractor.fill(mModalX, mModalY, mModalX + 1, mModalY + modalH, 0xFFFFAA00);
            extractor.fill(mModalX, mModalY + modalH - 1, mModalX + modalW, mModalY + modalH, 0xFF000000);
            extractor.fill(mModalX + modalW - 1, mModalY, mModalX + modalW, mModalY + modalH, 0xFF000000);

            String modalTitle = (this.editingMacro != null) ? "Edit Command Macro" : "Create Command Macro";
            extractor.centeredText(this.font, modalTitle, centerX, mModalY + 8, 0xFFFFAA00);
            extractor.text(this.font, "Button Name:", mModalX + 15, mModalY + 18, 0xFFAAAAAA);
            extractor.text(this.font, "Command (e.g. /home):", mModalX + 15, mModalY + 52, 0xFFAAAAAA);

            // Draw miniature icon preview right next to icon button
            ItemStack previewIcon = getItemStackFromId(this.selectedMacroIcon, null);
            if (!previewIcon.isEmpty()) {
                extractor.item(previewIcon, mModalX + modalW - 36, mModalY + 109);
            }
        }

        // -----------------------------------------------------------------
        // Menu Modal Dialog
        // -----------------------------------------------------------------
        if (this.showMenuModal) {
            extractor.fill(0, 0, this.width, this.height, 0xAA000000);

            int modalW = 240;
            int modalH = 165;
            int mModalX = centerX - modalW / 2;
            int mModalY = this.height / 2 - modalH / 2;

            extractor.fill(mModalX, mModalY, mModalX + modalW, mModalY + modalH, 0xFF222222);
            extractor.fill(mModalX, mModalY, mModalX + modalW, mModalY + 1, 0xFF55FFFF);
            extractor.fill(mModalX, mModalY, mModalX + 1, mModalY + modalH, 0xFF55FFFF);
            extractor.fill(mModalX, mModalY + modalH - 1, mModalX + modalW, mModalY + modalH, 0xFF000000);
            extractor.fill(mModalX + modalW - 1, mModalY, mModalX + modalW, mModalY + modalH, 0xFF000000);

            String modalTitle = (this.editingMenu != null) ? "Edit Sub-Menu" : "Create Sub-Menu";
            extractor.centeredText(this.font, modalTitle, centerX, mModalY + 8, 0xFF55FFFF);
            extractor.text(this.font, "Menu Name:", mModalX + 15, mModalY + 24, 0xFFAAAAAA);

            ItemStack previewIcon = getItemStackFromId(this.selectedMenuIcon, Items.CHEST);
            extractor.item(previewIcon, mModalX + modalW - 36, mModalY + 70);
        }

        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
    }

    private void renderHotbarPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, ItemStack[] demoStacks) {
        int selSlot = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getInventory().getSelectedSlot() : 0;
        int slotSize = 18;
        int curX = x + 1;
        int curY = y + (h - slotSize) / 2;

        for (int i = 0; i < 9; i++) {
            ItemStack stack = demoStacks[i];
            if (!this.showEmptySlots && (stack == null || stack.isEmpty())) {
                continue;
            }
            if (curX + slotSize > x + w - 2) {
                break;
            }

            extractor.fill(curX, curY, curX + slotSize, curY + slotSize, 0xFF141414);
            extractor.fill(curX, curY, curX + slotSize, curY + 1, 0xFF222222);
            extractor.fill(curX, curY, curX + 1, curY + slotSize, 0xFF222222);
            extractor.fill(curX, curY + slotSize - 1, curX + slotSize, curY + slotSize, 0xFF3D3D3D);
            extractor.fill(curX + slotSize - 1, curY, curX + slotSize, curY + slotSize, 0xFF3D3D3D);

            if (i == selSlot) {
                extractor.fill(curX, curY, curX + slotSize, curY + 1, 0xFFFFFFFF);
                extractor.fill(curX, curY, curX + 1, curY + slotSize, 0xFFFFFFFF);
                extractor.fill(curX, curY + slotSize - 1, curX + slotSize, curY + slotSize, 0xFFFFFFFF);
                extractor.fill(curX + slotSize - 1, curY, curX + slotSize, curY + slotSize, 0xFFFFFFFF);
            }

            if (stack != null && !stack.isEmpty()) {
                extractor.fakeItem(stack, curX + 1, curY + 1);
                if (stack.getCount() > 1) {
                    String cnt = String.valueOf(stack.getCount());
                    extractor.text(this.font, cnt, curX + slotSize - this.font.width(cnt) - 1, curY + slotSize - 7, 0xFFFFFFFF);
                }
            }

            curX += slotSize;
        }
    }

    private void renderStatsPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        float hp = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getHealth() : 20.0f;
        int food = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getFoodData().getFoodLevel() : 20;
        int armor = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getArmorValue() : 4;

        int midY = y + h / 2 - 4;
        int curX = x + 5;

        extractor.text(this.font, "❤️", curX, midY, 0xFFFF3333);
        curX += 11;
        String hpStr = String.format("%.0f", hp);
        extractor.text(this.font, hpStr, curX, midY, 0xFFFFFFFF);
        curX += this.font.width(hpStr) + 5;

        extractor.text(this.font, "🍗", curX, midY, 0xFFFFAA00);
        curX += 11;
        String foodStr = String.valueOf(food);
        extractor.text(this.font, foodStr, curX, midY, 0xFFFFFFFF);
        curX += this.font.width(foodStr) + 5;

        if (curX + 20 <= x + w) {
            extractor.text(this.font, "🛡️", curX, midY, 0xFF55FFFF);
            curX += 11;
            extractor.text(this.font, String.valueOf(armor), curX, midY, 0xFFFFFFFF);
        }
    }

    private void renderPerspectivePreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        String p = "1st";
        if (this.minecraft != null && this.minecraft.options != null) {
            p = switch (this.minecraft.options.getCameraType()) {
                case FIRST_PERSON -> "1st";
                case THIRD_PERSON_BACK -> "3rd";
                case THIRD_PERSON_FRONT -> "Front";
            };
        }
        extractor.centeredText(this.font, "🔭 " + p, x + w / 2, y + h / 2 - 4, 0xFFEEEEEE);
    }

    private void renderChatPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        extractor.centeredText(this.font, "💬 Chat", x + w / 2, y + h / 2 - 4, 0xFFEEEEEE);
    }

    private void renderMacroPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        String mId = id.substring("macro:".length());
        MacroEntry m = ModConfig.get().getMacroById(mId);
        if (m == null) return;

        ItemStack icon = getItemStackFromId(m.iconItemId, null);

        if (m.isIconOnly()) {
            if (!icon.isEmpty()) {
                extractor.item(icon, x + (w - 16) / 2, y + (h - 16) / 2);
            } else {
                extractor.centeredText(this.font, "⭐", x + w / 2, y + h / 2 - 4, 0xFFFFAA00);
            }
        } else {
            int textStartX = x + 6;
            if (!icon.isEmpty()) {
                extractor.item(icon, x + 4, y + (h - 16) / 2);
                textStartX = x + 24;
            }
            String name = m.name;
            if (this.font.width(name) > (x + w - textStartX - 2)) {
                name = name.substring(0, Math.min(name.length(), 4)) + ".";
            }
            extractor.text(this.font, name, textStartX, y + h / 2 - 4, 0xFFFFAA00);
        }
    }

    private void renderMenuPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        String menuId = id.substring("menu:".length());
        MenuEntry m = ModConfig.get().getMenuById(menuId);
        if (m == null) return;

        ItemStack icon = getItemStackFromId(m.iconItemId, Items.CHEST);

        if (m.isIconOnly()) {
            extractor.item(icon, x + (w - 16) / 2, y + (h - 16) / 2);
        } else {
            extractor.item(icon, x + 4, y + (h - 16) / 2);
            String name = m.name;
            int textStartX = x + 24;
            if (this.font.width(name) > (x + w - textStartX - 2)) {
                name = name.substring(0, Math.min(name.length(), 4)) + ".";
            }
            extractor.text(this.font, name, textStartX, y + h / 2 - 4, 0xFF55FFFF);
        }
    }

    private void renderLitematicaPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
        if (action == null) return;

        extractor.item(new ItemStack(action.previewItem()), x + 4, y + (h - 16) / 2);
        String name = action.touchBarLabel();
        int textStartX = x + 24;
        if (this.font.width(name) > (x + w - textStartX - 2)) {
            name = this.font.plainSubstrByWidth(name, Math.max(8, x + w - textStartX - 5)) + ".";
        }
        extractor.text(this.font, name, textStartX, y + h / 2 - 4, 0xFFD070FF);
    }

    private void renderDebugPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
        String label = (action != null) ? action.touchBarLabel() : "F3";
        if (this.font.width(label) > w - 4) {
            label = this.font.plainSubstrByWidth(label, Math.max(6, w - 6));
        }
        extractor.centeredText(this.font, label, x + w / 2, y + h / 2 - 4, 0xFF55FF99);
    }

    private void renderFnPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(id);
        String label = (action != null) ? action.label() : "FN";
        extractor.centeredText(this.font, label, x + w / 2, y + h / 2 - 4, 0xFF70B8FF);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!this.showMacroModal && !this.showMenuModal && this.maxPaletteScrollY > 0 && verticalAmount != 0) {
            this.paletteScrollY = (int) Math.max(0, Math.min(this.maxPaletteScrollY, this.paletteScrollY - Math.signum(verticalAmount) * 18));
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

        if (this.showMacroModal || this.showMenuModal) {
            return super.mouseClicked(event, isDoubleClick);
        }

        int centerX = this.width / 2;
        int barW = 460;
        int barH = 38;
        int barX = centerX - barW / 2;
        int barY = 26;

        TouchBarLiveActivity activeLive = LiveActivityManager.getCurrentActivity();
        if (activeLive != null && LiveActivitiesScreen.handleLiveActivityPreviewClick(barX, barY, barW, barH, mouseX, mouseY, activeLive, this.font)) {
            return true;
        }

        ItemStack[] demoStacks = TouchBarManager.getDemoOrPlayerHotbar(this.minecraft);
        int count = this.activeWidgets.size();

        int closeBtnW = (this.editingMenuId != null) ? 38 : 0;
        int availableW = barW - 12 - closeBtnW;

        // 1. Check clicks on Active Strip (Top)
        if (activeLive == null && count > 0 && mouseY >= barY && mouseY <= barY + barH) {
            int[] itemWidths = new int[count];
            int totalDesiredW = 0;
            for (int i = 0; i < count; i++) {
                itemWidths[i] = getWidgetDesiredWidth(this.activeWidgets.get(i), demoStacks);
                totalDesiredW += itemWidths[i];
            }

            float scale = 1.0f;
            if (totalDesiredW > availableW && totalDesiredW > 0) {
                scale = (float) availableW / (float) totalDesiredW;
            }

            int totalActualW = 0;
            for (int i = 0; i < count; i++) {
                itemWidths[i] = Math.max(22, (int) (itemWidths[i] * scale));
                totalActualW += itemWidths[i];
            }

            int curItemX = barX + 6 + closeBtnW + Math.max(0, (availableW - totalActualW) / 2);

            for (int i = 0; i < count; i++) {
                int itemX = curItemX;
                int itemW = itemWidths[i];
                int itemH = 30;
                int itemY = barY + 4;

                if (mouseX >= itemX && mouseX <= itemX + itemW && mouseY >= itemY && mouseY <= itemY + itemH) {
                    // Check if clicked the small [x] on the top-right
                    if (mouseX >= itemX + itemW - 12 && mouseY <= itemY + 12) {
                        this.activeWidgets.remove(i);
                        syncTouchBarPreview();
                        return true;
                    }
                    // Start dragging active widget to reorder or remove
                    this.draggingWidgetId = this.activeWidgets.get(i);
                    this.draggingSourceIndex = i;
                    this.dragX = mouseX;
                    this.dragY = mouseY;
                    this.dragStartX = mouseX;
                    this.dragStartY = mouseY;
                    this.hasDraggedDistance = false;
                    this.setDragging(true);
                    return true;
                }
                curItemX += itemW;
            }
        }

        int paletteTop = 72;
        int paletteBottom = (this.editingMenuId == null) ? (this.height - 62) : (this.height - 40);
        if (mouseY < paletteTop || mouseY > paletteBottom) {
            return super.mouseClicked(event, isDoubleClick);
        }

        // 2. Check clicks on Standard Widgets Palette
        int gridY = 74 - this.paletteScrollY;
        int stdY = gridY + 12;
        String[] standardWidgets = {"hotbar", "stats", "perspective", "chat"};
        int cardW = 105;
        int cardH = 30;
        int spacing = 10;

        for (int i = 0; i < standardWidgets.length; i++) {
            String wId = standardWidgets[i];
            int cX = barX + i * (cardW + spacing);
            int cY = stdY;
            if (mouseX >= cX && mouseX <= cX + cardW && mouseY >= cY && mouseY <= cY + cardH) {
                int btnX = cX + cardW - 20;
                if (mouseX >= btnX) {
                    this.activeWidgets.add(wId);
                    syncTouchBarPreview();
                    return true;
                }
                this.draggingWidgetId = wId;
                this.draggingSourceIndex = -1;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.dragStartX = mouseX;
                this.dragStartY = mouseY;
                this.hasDraggedDistance = false;
                this.setDragging(true);
                return true;
            }
        }

        // 3. Check clicks on Menus Palette
        int menuSecY = stdY + cardH + 10;
        int rowStartY = menuSecY + 12;
        int cols = 4;
        ModConfig cfg = ModConfig.get();
        int totalMenus = cfg.menus.size();

        for (int i = 0; i < totalMenus; i++) {
            MenuEntry m = cfg.menus.get(i);
            int col = i % cols;
            int row = i / cols;
            int mX = barX + col * (cardW + spacing);
            int mY = rowStartY + row * (cardH + 6);

            if (mouseX >= mX && mouseX <= mX + cardW && mouseY >= mY && mouseY <= mY + cardH) {
                int addX = mX + cardW - 48;
                int cfgX = mX + cardW - 32;
                int delX = mX + cardW - 16;

                if (mouseX >= delX) {
                    // Delete Menu
                    cfg.menus.remove(i);
                    this.activeWidgets.removeIf(w -> w.equals("menu:" + m.id));
                    cfg.save();
                    syncTouchBarPreview();
                    return true;
                } else if (mouseX >= cfgX) {
                    // Configure this menu (open sub-menu editor)
                    saveCurrentWidgetsToConfig();
                    this.editingMenuId = m.id;
                    loadActiveWidgetsForCurrentMode();
                    this.init();
                    syncTouchBarPreview();
                    return true;
                } else if (mouseX >= addX) {
                    // Add menu widget to bar
                    this.activeWidgets.add("menu:" + m.id);
                    syncTouchBarPreview();
                    return true;
                }

                // Drag menu widget
                this.draggingWidgetId = "menu:" + m.id;
                this.draggingSourceIndex = -1;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.dragStartX = mouseX;
                this.dragStartY = mouseY;
                this.hasDraggedDistance = false;
                this.setDragging(true);
                return true;
            }
        }

        // Check [+ New Menu] Button
        int newMenuCol = totalMenus % cols;
        int newMenuRow = totalMenus / cols;
        int newMenuX = barX + newMenuCol * (cardW + spacing);
        int newMenuY = rowStartY + newMenuRow * (cardH + 6);
        if (mouseX >= newMenuX && mouseX <= newMenuX + cardW && mouseY >= newMenuY && mouseY <= newMenuY + cardH) {
            this.editingMenu = null;
            this.selectedMenuIcon = "minecraft:chest";
            this.selectedMenuIconOnly = false;
            this.showMenuModal = true;
            this.init();
            return true;
        }

        // 4. Check clicks on Macros Palette
        int macroSecY = rowStartY + (newMenuRow + 1) * (cardH + 6) + 6;
        int macroRowStartY = macroSecY + 12;
        int totalMacros = cfg.macros.size();

        for (int i = 0; i < totalMacros; i++) {
            MacroEntry m = cfg.macros.get(i);
            int col = i % cols;
            int row = i / cols;
            int mX = barX + col * (cardW + spacing);
            int mY = macroRowStartY + row * (cardH + 6);

            if (mouseX >= mX && mouseX <= mX + cardW && mouseY >= mY && mouseY <= mY + cardH) {
                int addX = mX + cardW - 48;
                int edtX = mX + cardW - 32;
                int delX = mX + cardW - 16;

                if (mouseX >= delX) {
                    // Delete macro
                    cfg.macros.remove(i);
                    this.activeWidgets.removeIf(w -> w.equals("macro:" + m.id));
                    cfg.save();
                    syncTouchBarPreview();
                    return true;
                } else if (mouseX >= edtX) {
                    // Edit macro details
                    this.editingMacro = m;
                    this.selectedMacroScope = m.scope;
                    this.selectedMacroIcon = m.getIconItemId();
                    this.selectedMacroIconOnly = m.isIconOnly();
                    this.showMacroModal = true;
                    this.init();
                    return true;
                } else if (mouseX >= addX) {
                    // Add macro to bar
                    this.activeWidgets.add("macro:" + m.id);
                    syncTouchBarPreview();
                    return true;
                }

                // Drag macro widget
                this.draggingWidgetId = "macro:" + m.id;
                this.draggingSourceIndex = -1;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.dragStartX = mouseX;
                this.dragStartY = mouseY;
                this.hasDraggedDistance = false;
                this.setDragging(true);
                return true;
            }
        }

        // Check [+ New Macro] Button
        int newCol = totalMacros % cols;
        int newRow = totalMacros / cols;
        int newX = barX + newCol * (cardW + spacing);
        int newY = macroRowStartY + newRow * (cardH + 6);
        if (mouseX >= newX && mouseX <= newX + cardW && mouseY >= newY && mouseY <= newY + cardH) {
            this.editingMacro = null;
            this.selectedMacroScope = MacroScope.GLOBAL;
            this.selectedMacroIcon = "";
            this.selectedMacroIconOnly = false;
            this.showMacroModal = true;
            this.init();
            return true;
        }

        // 5. Check clicks on Litematica Palette (Auto-Detected)
        if (LitematicaIntegration.isInstalled()) {
            int litSecY = newY + cardH + 10;
            int menuPillW = 108;
            int menuPillH = 13;
            int menuPillX = barX + barW - menuPillW;
            int menuPillY = litSecY - 2;
            if (mouseX >= menuPillX && mouseX <= menuPillX + menuPillW && mouseY >= menuPillY && mouseY <= menuPillY + menuPillH) {
                MenuEntry newMenu = new MenuEntry("Litematica", "minecraft:stick", false);
                newMenu.activeWidgetIds.addAll(LitematicaIntegration.getDefaultSubMenuWidgetIds());
                cfg.menus.add(newMenu);
                this.activeWidgets.add("menu:" + newMenu.id);
                cfg.save();
                syncTouchBarPreview();
                return true;
            }

            int litRowStartY = litSecY + 12;
            List<LitematicaIntegration.LitematicaAction> litActions = LitematicaIntegration.getActions();
            for (int i = 0; i < litActions.size(); i++) {
                LitematicaIntegration.LitematicaAction action = litActions.get(i);
                int col = i % cols;
                int row = i / cols;
                int lX = barX + col * (cardW + spacing);
                int lY = litRowStartY + row * (cardH + 6);
                if (mouseX >= lX && mouseX <= lX + cardW && mouseY >= lY && mouseY <= lY + cardH) {
                    int btnX = lX + cardW - 20;
                    if (mouseX >= btnX) {
                        this.activeWidgets.add(action.widgetId());
                        syncTouchBarPreview();
                        return true;
                    }
                    this.draggingWidgetId = action.widgetId();
                    this.draggingSourceIndex = -1;
                    this.dragX = mouseX;
                    this.dragY = mouseY;
                    this.dragStartX = mouseX;
                    this.dragStartY = mouseY;
                    this.hasDraggedDistance = false;
                    this.setDragging(true);
                    return true;
                }
            }
            int litRows = (int) Math.ceil((double) litActions.size() / cols);
            newY = litRowStartY + Math.max(1, litRows) * (cardH + 6) - 6 - cardH;
        }

        // 6. Check clicks on Debug Combos Palette
        int dbgSecY = newY + cardH + 10;
        int dbgPillW = 92;
        int dbgPillH = 13;
        int dbgPillX = barX + barW - dbgPillW;
        int dbgPillY = dbgSecY - 2;
        if (mouseX >= dbgPillX && mouseX <= dbgPillX + dbgPillW && mouseY >= dbgPillY && mouseY <= dbgPillY + dbgPillH) {
            MenuEntry newMenu = new MenuEntry("Debug", "minecraft:compass", false);
            newMenu.activeWidgetIds.addAll(VirtualKeyManager.getDefaultDebugMenuWidgetIds());
            cfg.menus.add(newMenu);
            this.activeWidgets.add("menu:" + newMenu.id);
            cfg.save();
            syncTouchBarPreview();
            return true;
        }

        int dbgRowStartY = dbgSecY + 12;
        List<VirtualKeyManager.DebugAction> dbgActions = VirtualKeyManager.getDebugActions();
        for (int i = 0; i < dbgActions.size(); i++) {
            VirtualKeyManager.DebugAction action = dbgActions.get(i);
            int col = i % cols;
            int row = i / cols;
            int dX = barX + col * (cardW + spacing);
            int dY = dbgRowStartY + row * (cardH + 6);
            if (mouseX >= dX && mouseX <= dX + cardW && mouseY >= dY && mouseY <= dY + cardH) {
                int btnX = dX + cardW - 20;
                if (mouseX >= btnX) {
                    this.activeWidgets.add(action.widgetId());
                    syncTouchBarPreview();
                    return true;
                }
                this.draggingWidgetId = action.widgetId();
                this.draggingSourceIndex = -1;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.dragStartX = mouseX;
                this.dragStartY = mouseY;
                this.hasDraggedDistance = false;
                this.setDragging(true);
                return true;
            }
        }
        int dbgRows = (int) Math.ceil((double) dbgActions.size() / cols);
        int afterDbgY = dbgRowStartY + Math.max(1, dbgRows) * (cardH + 6) - 6;

        // 7. Check clicks on FN Keys Palette
        int fnSecY = afterDbgY + 10;
        int fnPillW = 104;
        int fnPillH = 13;
        int fnPillX = barX + barW - fnPillW;
        int fnPillY = fnSecY - 2;
        if (mouseX >= fnPillX && mouseX <= fnPillX + fnPillW && mouseY >= fnPillY && mouseY <= fnPillY + fnPillH) {
            MenuEntry newMenu = new MenuEntry("FN Keys", "minecraft:lever", false);
            newMenu.activeWidgetIds.addAll(VirtualKeyManager.getDefaultFnMenuWidgetIds());
            cfg.menus.add(newMenu);
            this.activeWidgets.add("menu:" + newMenu.id);
            cfg.save();
            syncTouchBarPreview();
            return true;
        }

        int fnRowStartY = fnSecY + 12;
        List<VirtualKeyManager.FnKeyAction> fnActions = VirtualKeyManager.getFnKeyActions();
        for (int i = 0; i < fnActions.size(); i++) {
            VirtualKeyManager.FnKeyAction action = fnActions.get(i);
            int col = i % cols;
            int row = i / cols;
            int fX = barX + col * (cardW + spacing);
            int fY = fnRowStartY + row * (cardH + 6);
            if (mouseX >= fX && mouseX <= fX + cardW && mouseY >= fY && mouseY <= fY + cardH) {
                int btnX = fX + cardW - 20;
                if (mouseX >= btnX) {
                    this.activeWidgets.add(action.widgetId());
                    syncTouchBarPreview();
                    return true;
                }
                this.draggingWidgetId = action.widgetId();
                this.draggingSourceIndex = -1;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.dragStartX = mouseX;
                this.dragStartY = mouseY;
                this.hasDraggedDistance = false;
                this.setDragging(true);
                return true;
            }
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.draggingWidgetId != null) {
            this.dragX = event.x();
            this.dragY = event.y();
            if (Math.hypot(this.dragX - this.dragStartX, this.dragY - this.dragStartY) > 3) {
                this.hasDraggedDistance = true;
            }
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.setDragging(false);

        if (this.draggingWidgetId != null) {
            double mouseX = event.x();
            double mouseY = event.y();

            int centerX = this.width / 2;
            int barW = 460;
            int barH = 38;
            int barX = centerX - barW / 2;
            int barY = 26;

            ItemStack[] demoStacks = TouchBarManager.getDemoOrPlayerHotbar(this.minecraft);
            int count = this.activeWidgets.size();
            int closeBtnW = (this.editingMenuId != null) ? 38 : 0;
            int availableW = barW - 12 - closeBtnW;

            if (!this.hasDraggedDistance) {
                // User simply clicked the widget without dragging
                if (this.draggingSourceIndex >= 0) {
                    this.activeWidgets.remove(this.draggingSourceIndex);
                } else {
                    this.activeWidgets.add(this.draggingWidgetId);
                }
                syncTouchBarPreview();
            } else {
                // User dragged the widget
                boolean droppedInBar = (mouseY >= barY - 15 && mouseY <= barY + barH + 15 &&
                        mouseX >= barX - 15 && mouseX <= barX + barW + 15);

                if (droppedInBar) {
                    int targetIdx = count;
                    if (count > 0) {
                        int[] itemWidths = new int[count];
                        int totalDesiredW = 0;
                        for (int i = 0; i < count; i++) {
                            itemWidths[i] = getWidgetDesiredWidth(this.activeWidgets.get(i), demoStacks);
                            totalDesiredW += itemWidths[i];
                        }

                        float scale = 1.0f;
                        if (totalDesiredW > availableW && totalDesiredW > 0) {
                            scale = (float) availableW / (float) totalDesiredW;
                        }

                        int totalActualW = 0;
                        for (int i = 0; i < count; i++) {
                            itemWidths[i] = Math.max(22, (int) (itemWidths[i] * scale));
                            totalActualW += itemWidths[i];
                        }

                        int curItemX = barX + 6 + closeBtnW + Math.max(0, (availableW - totalActualW) / 2);
                        targetIdx = count;
                        for (int i = 0; i < count; i++) {
                            int mid = curItemX + itemWidths[i] / 2;
                            if (mouseX < mid) {
                                targetIdx = i;
                                break;
                            }
                            curItemX += itemWidths[i];
                        }
                    } else {
                        targetIdx = 0;
                    }

                    if (this.draggingSourceIndex >= 0) {
                        this.activeWidgets.remove(this.draggingSourceIndex);
                        if (targetIdx > this.activeWidgets.size()) targetIdx = this.activeWidgets.size();
                        this.activeWidgets.add(targetIdx, this.draggingWidgetId);
                    } else {
                        if (targetIdx > this.activeWidgets.size()) targetIdx = this.activeWidgets.size();
                        this.activeWidgets.add(targetIdx, this.draggingWidgetId);
                    }
                    syncTouchBarPreview();
                } else if (this.draggingSourceIndex >= 0) {
                    this.activeWidgets.remove(this.draggingSourceIndex);
                    syncTouchBarPreview();
                }
            }

            this.draggingWidgetId = null;
            this.draggingSourceIndex = -1;
            this.hasDraggedDistance = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    private ItemStack getItemStackFromId(String idStr, Item fallback) {
        if (idStr != null && !idStr.trim().isEmpty()) {
            try {
                Identifier id = idStr.contains(":") ? Identifier.parse(idStr.trim()) : Identifier.fromNamespaceAndPath("minecraft", idStr.trim());
                Item item = BuiltInRegistries.ITEM.getValue(id);
                if (item != null && item != Items.AIR) {
                    return new ItemStack(item);
                }
            } catch (Exception ignored) {
            }
        }
        return fallback != null ? new ItemStack(fallback) : ItemStack.EMPTY;
    }

    private String getItemShortName(String idStr) {
        if (idStr == null || idStr.trim().isEmpty()) {
            return "[None]";
        }
        ItemStack stack = getItemStackFromId(idStr, null);
        if (!stack.isEmpty()) {
            return stack.getHoverName().getString();
        }
        return idStr.contains(":") ? idStr.substring(idStr.indexOf(':') + 1) : idStr;
    }

    private String getWidgetShortName(String id) {
        if ("hotbar".equalsIgnoreCase(id)) return "🧱 Hotbar";
        if ("stats".equalsIgnoreCase(id)) return "❤️ Stats";
        if ("perspective".equalsIgnoreCase(id)) return "🔭 Cam";
        if ("chat".equalsIgnoreCase(id)) return "💬 Chat";
        if (id.startsWith("macro:")) {
            String mId = id.substring("macro:".length());
            MacroEntry m = ModConfig.get().getMacroById(mId);
            return m != null ? "⭐ " + (m.name.length() > 6 ? m.name.substring(0, 6) : m.name) : "⭐ Macro";
        }
        if (id.startsWith("menu:")) {
            String menuId = id.substring("menu:".length());
            MenuEntry m = ModConfig.get().getMenuById(menuId);
            return m != null ? "📁 " + (m.name.length() > 6 ? m.name.substring(0, 6) : m.name) : "📁 Menu";
        }
        if (id.startsWith("litematica:")) {
            LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
            return action != null ? "📐 " + action.touchBarLabel() : "📐 Litematica";
        }
        if (id.startsWith("debug:")) {
            VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
            return action != null ? "🐞 " + action.touchBarLabel() : "🐞 Debug";
        }
        if (id.startsWith("fn:")) {
            VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(id);
            return action != null ? "⌨ " + action.label() : "⌨ FN";
        }
        return id;
    }

    private String getWidgetDisplayName(String id) {
        if ("hotbar".equalsIgnoreCase(id)) return "🧱 Hotbar";
        if ("stats".equalsIgnoreCase(id)) return "❤️ Status HUD";
        if ("perspective".equalsIgnoreCase(id)) return "🔭 Perspective";
        if ("chat".equalsIgnoreCase(id)) return "💬 Chat Button";
        return id;
    }
}
