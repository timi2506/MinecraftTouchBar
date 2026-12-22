package com.timi2506.minecrafttouchbar.client.gui;

import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import com.timi2506.minecrafttouchbar.client.config.MacroEntry;
import com.timi2506.minecrafttouchbar.client.config.MacroScope;
import com.timi2506.minecrafttouchbar.client.config.MenuEntry;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.integration.LitematicaIntegration;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.AdvancementLiveActivityPlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.HypixelPartyInvitePlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.TpaRequestPlugin;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import com.timi2506.minecrafttouchbar.client.touchbar.VirtualKeyManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptive, Hotwire-styled configuration screen for MinecraftTouchBar.
 */
public class TouchBarConfigScreen extends Screen {
    private enum Tab {
        WIDGETS("Widgets", false),
        MENUS("Menus", false),
        MACROS("Macros", false),
        DEBUG("Debug", false),
        FN_KEYS("FN Keys", false),
        LITEMATICA("Litematica", false),
        LIVE_ACTIVITIES("Live Activities", true),
        SETTINGS("Settings", true);

        final String label;
        final boolean mainOnly;

        Tab(String label, boolean mainOnly) {
            this.label = label;
            this.mainOnly = mainOnly;
        }
    }

    private record Layout(
            int shellX, int shellY, int shellW, int shellH,
            boolean compactNav, int headerH, int railW, int tabBarH,
            int workX, int workY, int workW, int workH,
            int padX, int contentX, int contentW,
            int barX, int barY, int barW, int barH,
            int dividerY, int viewportTop, int viewportBottom, int viewportH,
            int gridW
    ) {
    }

    private record BarStripGeometry(
            int closeBtnW, int availableW, int startX, int[] itemWidths
    ) {
    }

    private final Screen parent;
    private final List<String> activeWidgets = new ArrayList<>();
    private boolean showEmptySlots;
    private String editingMenuId = null;

    private Tab currentTab = Tab.WIDGETS;
    private int contentScrollY = 0;
    private int maxContentScrollY = 0;
    private boolean isDraggingScrollbar = false;

    // Drag and Drop State
    private String draggingWidgetId = null;
    private int draggingSourceIndex = -1;
    private double dragX = 0;
    private double dragY = 0;
    private double dragStartX = 0;
    private double dragStartY = 0;
    private boolean hasDraggedDistance = false;

    // Macro Modal State
    private boolean showMacroModal = false;
    private MacroEntry editingMacro = null;
    private String draftMacroName = "Home";
    private String draftMacroCommand = "/home";
    private MacroScope selectedMacroScope = MacroScope.GLOBAL;
    private String selectedMacroIcon = "";
    private boolean selectedMacroIconOnly = false;
    private EditBox macroNameInput;
    private EditBox macroCommandInput;

    // Menu Modal State
    private boolean showMenuModal = false;
    private MenuEntry editingMenu = null;
    private String draftMenuName = "Menu";
    private String selectedMenuIcon = "minecraft:chest";
    private boolean selectedMenuIconOnly = false;
    private EditBox menuNameInput;

    // Deferred Tooltip
    private String pendingTooltip = null;

    public TouchBarConfigScreen(Screen parent) {
        this(parent, null);
    }

    public TouchBarConfigScreen(Screen parent, String editingMenuId) {
        super(Component.literal("Touch Bar Configuration"));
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

    private void exitSubMenuMode() {
        saveCurrentWidgetsToConfig();
        this.editingMenuId = null;
        this.contentScrollY = 0;
        loadActiveWidgetsForCurrentMode();
        this.init();
        syncTouchBarPreview();
    }

    private Layout computeLayout() {
        int marginX = this.width < 440 ? 6 : Math.min(28, this.width / 22);
        int marginY = this.height < 280 ? 6 : Math.min(20, this.height / 24);
        int shellW = Math.max(260, Math.min(this.width - marginX * 2, 920));
        int shellH = Math.max(200, Math.min(this.height - marginY * 2, 620));
        int shellX = (this.width - shellW) / 2;
        int shellY = (this.height - shellH) / 2;

        boolean compactNav = shellW < 500;
        int headerH = 34;
        int railW = compactNav ? 0 : Math.clamp(shellW / 5, 116, 148);
        int tabBarH = compactNav ? 24 : 0;

        int workX = shellX + railW;
        int workY = shellY + headerH + tabBarH;
        int workW = shellW - railW;
        int workH = shellH - headerH - tabBarH;

        int padX = shellW < 420 ? 10 : 16;
        int contentX = workX + padX;
        int contentW = Math.max(120, workW - padX * 2);

        int barX = contentX;
        int barY = workY + 21;
        int barW = contentW;
        int barH = 38;

        int dividerY = barY + barH + 10;
        int viewportTop = dividerY + 1;
        int viewportBottom = shellY + shellH - 8;
        int viewportH = Math.max(40, viewportBottom - viewportTop);
        int gridW = Math.max(100, contentW - 8);

        return new Layout(
                shellX, shellY, shellW, shellH,
                compactNav, headerH, railW, tabBarH,
                workX, workY, workW, workH,
                padX, contentX, contentW,
                barX, barY, barW, barH,
                dividerY, viewportTop, viewportBottom, viewportH,
                gridW
        );
    }

    private List<Tab> getVisibleTabs() {
        List<Tab> tabs = new ArrayList<>();
        tabs.add(Tab.WIDGETS);
        tabs.add(Tab.MENUS);
        tabs.add(Tab.MACROS);
        tabs.add(Tab.DEBUG);
        tabs.add(Tab.FN_KEYS);
        if (LitematicaIntegration.isInstalled()) {
            tabs.add(Tab.LITEMATICA);
        }
        if (this.editingMenuId == null) {
            tabs.add(Tab.LIVE_ACTIVITIES);
            tabs.add(Tab.SETTINGS);
        }
        return tabs;
    }

    private void selectTab(Tab tab) {
        if (this.currentTab != tab) {
            this.currentTab = tab;
            this.contentScrollY = 0;
        }
    }

    @Override
    protected void init() {
        this.clearWidgets();

        if (this.editingMenuId != null && this.currentTab.mainOnly) {
            this.currentTab = Tab.WIDGETS;
        }
        if (this.currentTab == Tab.LITEMATICA && !LitematicaIntegration.isInstalled()) {
            this.currentTab = Tab.WIDGETS;
        }

        if (this.showMacroModal) {
            int modalW = Math.min(300, this.width - 24);
            int modalH = 216;
            int modalX = (this.width - modalW) / 2;
            int modalY = (this.height - modalH) / 2;

            this.macroNameInput = new EditBox(this.font, modalX + 18, modalY + 46, modalW - 36, 12, Component.literal("Name"));
            this.macroNameInput.setBordered(false);
            this.macroNameInput.setTextColor(TouchBarUi.TEXT);
            this.macroNameInput.setMaxLength(20);
            this.macroNameInput.setValue(this.draftMacroName);
            this.macroNameInput.setResponder(s -> this.draftMacroName = s);
            this.addRenderableWidget(this.macroNameInput);

            this.macroCommandInput = new EditBox(this.font, modalX + 18, modalY + 84, modalW - 36, 12, Component.literal("Command"));
            this.macroCommandInput.setBordered(false);
            this.macroCommandInput.setTextColor(TouchBarUi.TEXT);
            this.macroCommandInput.setMaxLength(100);
            this.macroCommandInput.setValue(this.draftMacroCommand);
            this.macroCommandInput.setResponder(s -> this.draftMacroCommand = s);
            this.addRenderableWidget(this.macroCommandInput);

            this.setInitialFocus(this.macroNameInput);
        } else if (this.showMenuModal) {
            int modalW = Math.min(300, this.width - 24);
            int modalH = 178;
            int modalX = (this.width - modalW) / 2;
            int modalY = (this.height - modalH) / 2;

            this.menuNameInput = new EditBox(this.font, modalX + 18, modalY + 46, modalW - 36, 12, Component.literal("Menu Name"));
            this.menuNameInput.setBordered(false);
            this.menuNameInput.setTextColor(TouchBarUi.TEXT);
            this.menuNameInput.setMaxLength(20);
            this.menuNameInput.setValue(this.draftMenuName);
            this.menuNameInput.setResponder(s -> this.draftMenuName = s);
            this.addRenderableWidget(this.menuNameInput);

            this.setInitialFocus(this.menuNameInput);
        }

        syncTouchBarPreview();
    }

    @Override
    public void onClose() {
        saveAndClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            if (this.showMacroModal) {
                this.showMacroModal = false;
                this.editingMacro = null;
                this.init();
                return true;
            }
            if (this.showMenuModal) {
                this.showMenuModal = false;
                this.editingMenu = null;
                this.init();
                return true;
            }
            if (this.editingMenuId != null) {
                exitSubMenuMode();
                return true;
            }
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.showMacroModal) {
                submitMacroModal();
                return true;
            }
            if (this.showMenuModal) {
                submitMenuModal();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        if (this.minecraft != null && this.minecraft.level == null) {
            this.extractPanorama(extractor, partialTick);
        }
        this.extractBlurredBackground(extractor);
        extractor.fill(0, 0, this.width, this.height, TouchBarUi.BACKDROP);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        this.pendingTooltip = null;
        Layout l = computeLayout();
        boolean modalOpen = this.showMacroModal || this.showMenuModal;
        int effMouseX = modalOpen ? -10000 : mouseX;
        int effMouseY = modalOpen ? -10000 : mouseY;

        if (this.draggingWidgetId != null) {
            this.dragX = mouseX;
            this.dragY = mouseY;
        }

        // Main Shell
        TouchBarUi.drawPanel(extractor, l.shellX(), l.shellY(), l.shellW(), l.shellH());

        // Header Bar
        renderHeader(extractor, l, effMouseX, effMouseY);

        // Navigation (Sidebar Rail or Compact Top Tabs)
        if (l.compactNav()) {
            renderCompactTabs(extractor, l, effMouseX, effMouseY);
        } else {
            renderSidebarRail(extractor, l, effMouseX, effMouseY);
        }

        // Persistent Live Touch Bar Preview Strip
        renderPreviewDock(extractor, l, effMouseX, effMouseY);

        // Divider above scrollable workspace
        extractor.fill(l.workX(), l.dividerY(), l.workX() + l.workW(), l.dividerY() + 1, TouchBarUi.HAIRLINE);

        // Scrollable Tab Content
        int contentHeight = renderTabContent(extractor, l, effMouseX, effMouseY);
        this.maxContentScrollY = Math.max(0, contentHeight - l.viewportH());
        if (this.contentScrollY > this.maxContentScrollY) {
            this.contentScrollY = this.maxContentScrollY;
        }

        if (this.maxContentScrollY > 0) {
            int sbX = l.contentX() + l.contentW() - 4;
            int sbY = l.viewportTop() + 6;
            int sbH = Math.max(20, l.viewportH() - 12);
            boolean sbHover = this.isDraggingScrollbar || TouchBarUi.hit(effMouseX, effMouseY, sbX - 2, sbY, 8, sbH);
            TouchBarUi.drawScrollbar(extractor, sbX, sbY, sbH, this.contentScrollY, this.maxContentScrollY, contentHeight, l.viewportH(), sbHover);
        }

        // Drag Ghost
        if (this.draggingWidgetId != null && this.hasDraggedDistance) {
            renderDragGhost(extractor);
        }

        // Modals
        if (this.showMacroModal) {
            renderMacroModal(extractor, mouseX, mouseY);
        } else if (this.showMenuModal) {
            renderMenuModal(extractor, mouseX, mouseY);
        }

        super.extractRenderState(extractor, mouseX, mouseY, partialTick);

        if (this.pendingTooltip != null && !modalOpen && this.draggingWidgetId == null) {
            extractor.setTooltipForNextFrame(this.font, Component.literal(this.pendingTooltip), mouseX, mouseY);
        }
    }

    private void renderHeader(GuiGraphicsExtractor extractor, Layout l, int mouseX, int mouseY) {
        int hx = l.shellX();
        int hy = l.shellY();
        int hw = l.shellW();
        int hh = l.headerH();

        extractor.fill(hx + 1, hy + 1, hx + hw - 1, hy + hh, TouchBarUi.SIDEBAR);
        extractor.fill(hx + 1, hy + hh - 1, hx + hw - 1, hy + hh, TouchBarUi.HAIRLINE);

        int rightCursor = hx + hw - 10;
        int btnY = hy + (hh - 20) / 2;

        if (this.editingMenuId == null) {
            int doneW = 54;
            rightCursor -= doneW;
            boolean doneHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, doneW, 20);
            TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, doneW, 20, "Done", doneHover, true, false);

            int resetW = 52;
            rightCursor -= (resetW + 6);
            boolean resetHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, resetW, 20);
            TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, resetW, 20, "Reset", resetHover, false, false);
        } else {
            int doneW = 92;
            rightCursor -= doneW;
            boolean doneHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, doneW, 20);
            TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, doneW, 20, "Save Sub-Menu", doneHover, true, false);
        }

        int leftX = hx + 12;
        int maxTitleArea = Math.max(40, rightCursor - leftX - 10);

        if (this.editingMenuId == null) {
            String title = "Touch Bar";
            extractor.text(this.font, title, leftX, hy + (hh - 8) / 2, TouchBarUi.TEXT);
            int tw = this.font.width(title);
            if (maxTitleArea > tw + 60) {
                extractor.text(this.font, "Configuration", leftX + tw + 8, hy + (hh - 8) / 2, TouchBarUi.TEXT_DIM);
            }
        } else {
            int backW = 68;
            boolean backHover = TouchBarUi.hit(mouseX, mouseY, leftX, btnY, backW, 20);
            TouchBarUi.drawButton(extractor, this.font, leftX, btnY, backW, 20, "< Main Bar", backHover, false, false);

            int crumbX = leftX + backW + 8;
            MenuEntry menu = ModConfig.get().getMenuById(this.editingMenuId);
            String menuName = menu != null ? menu.name : "Sub-Menu";
            int pillW = maxTitleArea > backW + 130 ? 58 : 0;
            String clippedMenu = TouchBarUi.clipText(this.font, menuName, Math.max(24, maxTitleArea - backW - pillW - 18));
            extractor.text(this.font, clippedMenu, crumbX, hy + (hh - 8) / 2, TouchBarUi.WARN);

            if (pillW > 0) {
                int px = crumbX + this.font.width(clippedMenu) + 8;
                TouchBarUi.drawPillBadge(extractor, this.font, px, hy + (hh - 11) / 2, "Sub-Menu", TouchBarUi.WARN);
            }
        }
    }

    private void renderSidebarRail(GuiGraphicsExtractor extractor, Layout l, int mouseX, int mouseY) {
        int rx = l.shellX() + 1;
        int ry = l.shellY() + l.headerH();
        int rw = l.railW() - 1;
        int rh = l.shellH() - l.headerH() - 1;

        extractor.fill(rx, ry, rx + rw, ry + rh, TouchBarUi.SIDEBAR);
        extractor.fill(rx + rw, ry, rx + rw + 1, ry + rh, TouchBarUi.HAIRLINE);

        List<Tab> tabs = getVisibleTabs();
        int y = ry + 10;
        boolean drewDivider = false;

        for (Tab tab : tabs) {
            if (tab.mainOnly && !drewDivider) {
                extractor.fill(rx + 10, y + 3, rx + rw - 10, y + 4, TouchBarUi.HAIRLINE);
                y += 10;
                drewDivider = true;
            }
            int itemX = rx + 6;
            int itemW = rw - 12;
            int itemH = 22;
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, itemX, y, itemW, itemH);
            boolean selected = (this.currentTab == tab);
            int accent = (tab == Tab.LIVE_ACTIVITIES) ? TouchBarUi.ACCENT_ROSE : TouchBarUi.ACCENT;
            TouchBarUi.drawNavItem(extractor, this.font, itemX, y, itemW, itemH, tab.label, getTabBadge(tab), selected, hovered, accent);
            y += itemH + 3;
        }

        // Subtle footer info in sidebar if room permits
        if (y + 24 < ry + rh) {
            String hint = this.editingMenuId != null ? "Editing Sub-Menu" : (this.activeWidgets.size() + " active");
            extractor.text(this.font, hint, rx + 12, ry + rh - 16, TouchBarUi.TEXT_FAINT);
        }
    }

    private void renderCompactTabs(GuiGraphicsExtractor extractor, Layout l, int mouseX, int mouseY) {
        int tx = l.shellX() + 1;
        int ty = l.shellY() + l.headerH();
        int tw = l.shellW() - 2;
        int th = l.tabBarH();

        extractor.fill(tx, ty, tx + tw, ty + th, TouchBarUi.SIDEBAR);
        extractor.fill(tx, ty + th - 1, tx + tw, ty + th, TouchBarUi.HAIRLINE);

        List<Tab> tabs = getVisibleTabs();
        int count = Math.max(1, tabs.size());
        int tabW = Math.max(32, (tw - 8) / count);
        int curX = tx + 4;

        for (Tab tab : tabs) {
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th - 1);
            boolean selected = (this.currentTab == tab);
            int accent = (tab == Tab.LIVE_ACTIVITIES) ? TouchBarUi.ACCENT_ROSE : TouchBarUi.ACCENT;
            TouchBarUi.drawTopTab(extractor, this.font, curX, ty, tabW, th - 1, tab.label, selected, hovered, accent);
            curX += tabW;
        }
    }

    private String getTabBadge(Tab tab) {
        ModConfig cfg = ModConfig.get();
        return switch (tab) {
            case WIDGETS -> "4";
            case MENUS -> String.valueOf(cfg.menus.size());
            case MACROS -> String.valueOf(cfg.macros.size());
            case DEBUG -> String.valueOf(VirtualKeyManager.getDebugActions().size());
            case FN_KEYS -> String.valueOf(VirtualKeyManager.getFnKeyActions().size());
            case LITEMATICA -> String.valueOf(LitematicaIntegration.getActions().size());
            case LIVE_ACTIVITIES -> String.valueOf(LiveActivityManager.getRegisteredPlugins().size());
            case SETTINGS -> "";
        };
    }

    private BarStripGeometry computeBarStripGeometry(Layout l, ItemStack[] demoStacks) {
        int closeBtnW = (this.editingMenuId != null) ? 32 : 0;
        int innerPad = 6;
        int availableW = Math.max(40, l.barW() - innerPad * 2 - closeBtnW - (closeBtnW > 0 ? 4 : 0));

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

        int startX = l.barX() + innerPad + closeBtnW + (closeBtnW > 0 ? 4 : 0) + Math.max(0, (availableW - totalActualW) / 2);
        return new BarStripGeometry(closeBtnW, availableW, startX, itemWidths);
    }

    private void renderPreviewDock(GuiGraphicsExtractor extractor, Layout l, int mouseX, int mouseY) {
        int headerY = l.workY() + 8;
        String label = this.editingMenuId != null
                ? "Sub-Menu Preview (Leftmost button closes menu)"
                : "Live Touch Bar Preview";
        extractor.text(this.font, label, l.barX(), headerY, TouchBarUi.TEXT_DIM);

        String countBadge = this.activeWidgets.size() + (this.activeWidgets.size() == 1 ? " item" : " items");
        int badgeW = this.font.width(countBadge);
        extractor.text(this.font, countBadge, l.barX() + l.barW() - badgeW, headerY, TouchBarUi.TEXT_FAINT);

        if (l.barW() > 360 && this.editingMenuId == null) {
            String hint = "Drag to reorder";
            int hw = this.font.width(hint);
            extractor.text(this.font, hint, l.barX() + l.barW() - badgeW - hw - 12, headerY, TouchBarUi.TEXT_FAINT);
        }

        // Touch Bar Chassis
        TouchBarUi.drawBox(extractor, l.barX(), l.barY(), l.barW(), l.barH(), 0xFF0C0912, TouchBarUi.BORDER);

        TouchBarLiveActivity activeLive = LiveActivityManager.getCurrentActivity();
        if (activeLive != null) {
            LiveActivitiesScreen.renderLiveActivityPreview(
                    extractor, this.font, l.barX() + 1, l.barY() + 1, l.barW() - 2, l.barH() - 2,
                    mouseX, mouseY, activeLive, LiveActivityManager.getCurrentActivityStartMs()
            );
            return;
        }

        ItemStack[] demoStacks = TouchBarManager.getDemoOrPlayerHotbar(this.minecraft);
        BarStripGeometry geom = computeBarStripGeometry(l, demoStacks);

        // Sub-menu fixed close button
        if (this.editingMenuId != null) {
            int cx = l.barX() + 6;
            int cy = l.barY() + 4;
            int ch = l.barH() - 8;
            boolean closeHover = TouchBarUi.hit(mouseX, mouseY, cx, cy, geom.closeBtnW(), ch);
            TouchBarUi.drawBox(extractor, cx, cy, geom.closeBtnW(), ch,
                    closeHover ? TouchBarUi.withAlpha(TouchBarUi.BAD, 0.25f) : TouchBarUi.withAlpha(TouchBarUi.BAD, 0.14f),
                    TouchBarUi.withAlpha(TouchBarUi.BAD, 0.6f));
            extractor.centeredText(this.font, "×", cx + geom.closeBtnW() / 2, cy + (ch - 8) / 2, TouchBarUi.BAD);
        }

        boolean isHoveringBar = this.draggingWidgetId != null &&
                mouseY >= l.barY() - 14 && mouseY <= l.barY() + l.barH() + 14 &&
                mouseX >= l.barX() - 10 && mouseX <= l.barX() + l.barW() + 10;
        int dropIdx = isHoveringBar ? computeDropIndex(geom, mouseX) : -1;

        if (this.activeWidgets.isEmpty()) {
            String emptyText = "Drop widgets here or click + below";
            extractor.centeredText(this.font, emptyText, l.barX() + l.barW() / 2, l.barY() + (l.barH() - 8) / 2, TouchBarUi.TEXT_FAINT);
            if (isHoveringBar) {
                TouchBarUi.drawBox(extractor, l.barX() + 1, l.barY() + 1, l.barW() - 2, l.barH() - 2,
                        TouchBarUi.withAlpha(TouchBarUi.ACCENT, 0.10f), TouchBarUi.ACCENT);
            }
            return;
        }

        int curX = geom.startX();
        int count = this.activeWidgets.size();
        for (int i = 0; i < count; i++) {
            String id = this.activeWidgets.get(i);
            int itemX = curX;
            int itemY = l.barY() + 4;
            int itemW = geom.itemWidths()[i];
            int itemH = l.barH() - 8;

            if (isHoveringBar && dropIdx == i) {
                extractor.fill(itemX - 2, itemY - 2, itemX, itemY + itemH + 2, TouchBarUi.ACCENT_ROSE);
            }

            boolean hovered = TouchBarUi.hit(mouseX, mouseY, itemX, itemY, itemW, itemH);
            boolean isDraggedSource = (this.draggingSourceIndex == i && this.hasDraggedDistance);

            int slotFill = isDraggedSource ? TouchBarUi.TRACK : (hovered ? TouchBarUi.SURFACE_ACTIVE : TouchBarUi.SURFACE);
            int slotBorder = hovered ? TouchBarUi.ACCENT : TouchBarUi.BORDER;
            TouchBarUi.drawBox(extractor, itemX, itemY, itemW, itemH, slotFill, slotBorder);

            renderWidgetPreviewContent(extractor, itemX, itemY, itemW, itemH, id, demoStacks);

            if (hovered && this.draggingWidgetId == null) {
                int xSize = 10;
                int rx = itemX + itemW - xSize - 1;
                int ry = itemY + 1;
                boolean xHover = TouchBarUi.hit(mouseX, mouseY, rx, ry, xSize, xSize);
                extractor.fill(rx, ry, rx + xSize, ry + xSize, xHover ? TouchBarUi.BAD : TouchBarUi.withAlpha(TouchBarUi.BAD, 0.78f));
                extractor.centeredText(this.font, "×", rx + xSize / 2, ry + 1, TouchBarUi.DARK_OUTLINE);
                this.pendingTooltip = getWidgetTooltip(id) + " (Click × to remove, drag to reorder)";
            }

            curX += itemW;
        }

        if (isHoveringBar && dropIdx == count) {
            extractor.fill(curX, l.barY() + 2, curX + 2, l.barY() + l.barH() - 2, TouchBarUi.ACCENT_ROSE);
        }
    }

    private int computeDropIndex(BarStripGeometry geom, double mouseX) {
        int count = this.activeWidgets.size();
        if (count == 0) return 0;
        int curX = geom.startX();
        for (int i = 0; i < count; i++) {
            int mid = curX + geom.itemWidths()[i] / 2;
            if (mouseX < mid) {
                return i;
            }
            curX += geom.itemWidths()[i];
        }
        return count;
    }

    private int renderTabContent(GuiGraphicsExtractor extractor, Layout l, int mouseX, int mouseY) {
        extractor.enableScissor(l.workX(), l.viewportTop(), l.workX() + l.workW(), l.viewportBottom());
        int scissoredMouseX = (mouseY >= l.viewportTop() && mouseY <= l.viewportBottom()) ? mouseX : -10000;
        int scissoredMouseY = (mouseY >= l.viewportTop() && mouseY <= l.viewportBottom()) ? mouseY : -10000;

        int startY = l.viewportTop() + 10 - this.contentScrollY;
        int endY = switch (this.currentTab) {
            case WIDGETS -> renderWidgetsTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case MENUS -> renderMenusTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case MACROS -> renderMacrosTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case DEBUG -> renderDebugTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case FN_KEYS -> renderFnKeysTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case LITEMATICA -> renderLitematicaTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case LIVE_ACTIVITIES -> renderLiveActivitiesTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case SETTINGS -> renderSettingsTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
        };

        extractor.disableScissor();
        return Math.max(0, (endY + this.contentScrollY) - l.viewportTop() + 10);
    }

    private int renderSectionHeader(GuiGraphicsExtractor extractor, Layout l, int y, String title, String subtitle,
                                    String actionLabel, int mouseX, int mouseY, boolean actionPrimary) {
        int actionW = 0;
        if (actionLabel != null && !actionLabel.isEmpty()) {
            actionW = Math.max(76, this.font.width(actionLabel) + 16);
            int ax = l.contentX() + l.gridW() - actionW;
            boolean hover = TouchBarUi.hit(mouseX, mouseY, ax, y - 2, actionW, 18);
            TouchBarUi.drawButton(extractor, this.font, ax, y - 2, actionW, 18, actionLabel, hover, actionPrimary, false);
        }

        int maxTitleW = Math.max(60, l.gridW() - (actionW > 0 ? actionW + 10 : 0));
        extractor.text(this.font, TouchBarUi.clipText(this.font, title, maxTitleW), l.contentX(), y, TouchBarUi.TEXT);
        if (subtitle != null && !subtitle.isEmpty()) {
            extractor.text(this.font, TouchBarUi.clipText(this.font, subtitle, maxTitleW), l.contentX(), y + 12, TouchBarUi.TEXT_DIM);
            return y + 26;
        }
        return y + 18;
    }

    private int renderWidgetsTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Standard Widgets", "Drag any widget onto the Touch Bar or click + to append", null, mouseX, mouseY, false);

        String[] ids = {"hotbar", "stats", "perspective", "chat"};
        String[] titles = {"Hotbar", "Status HUD", "Perspective", "Chat"};
        String[] descs = {"9-slot item bar", "Health, food & armor", "Cycle camera view", "Open chat input"};
        Item[] icons = {Items.CRAFTING_TABLE, Items.GOLDEN_APPLE, Items.SPYGLASS, Items.WRITABLE_BOOK};

        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (164 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 44;

        for (int i = 0; i < ids.length; i++) {
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);

            boolean inBar = this.activeWidgets.contains(ids[i]);
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH);
            TouchBarUi.drawCard(extractor, cx, cy, cardW, cardH, hovered, inBar);

            TouchBarUi.drawDragGrip(extractor, cx + 6, cy + (cardH - 7) / 2, hovered ? TouchBarUi.TEXT_DIM : TouchBarUi.TEXT_FAINT);
            extractor.fakeItem(new ItemStack(icons[i]), cx + 14, cy + (cardH - 16) / 2);

            int addSize = 18;
            int addX = cx + cardW - addSize - 8;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            int textX = cx + 35;
            int maxTextW = Math.max(24, addX - textX - 6);
            String titleStr = TouchBarUi.clipText(this.font, titles[i], maxTextW);
            extractor.text(this.font, titleStr, textX, cy + 10, TouchBarUi.TEXT);

            if (inBar) {
                int titleW = this.font.width(titleStr);
                if (titleW + 42 <= maxTextW) {
                    TouchBarUi.drawPillBadge(extractor, this.font, textX + titleW + 6, cy + 8, "In Bar", TouchBarUi.GOOD);
                }
            }

            extractor.text(this.font, TouchBarUi.clipText(this.font, descs[i], maxTextW), textX, cy + 24, TouchBarUi.TEXT_DIM);
        }

        int rows = (int) Math.ceil(ids.length / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderMenusTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Sub-Menus", "Tap a menu on the Touch Bar to open a nested bar with a Close button", "+ New Menu", mouseX, mouseY, true);

        ModConfig cfg = ModConfig.get();
        if (cfg.menus.isEmpty()) {
            TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), 46, TouchBarUi.SURFACE, TouchBarUi.BORDER);
            extractor.centeredText(this.font, "No sub-menus yet. Click + New Menu to create one.", l.contentX() + l.gridW() / 2, y + 19, TouchBarUi.TEXT_DIM);
            return y + 46;
        }

        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (196 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 58;

        for (int i = 0; i < cfg.menus.size(); i++) {
            MenuEntry m = cfg.menus.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);

            boolean inBar = this.activeWidgets.contains("menu:" + m.id);
            boolean isEditingThis = m.id.equals(this.editingMenuId);
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH);
            TouchBarUi.drawCard(extractor, cx, cy, cardW, cardH, hovered, inBar || isEditingThis);

            TouchBarUi.drawDragGrip(extractor, cx + 6, cy + 12, hovered ? TouchBarUi.TEXT_DIM : TouchBarUi.TEXT_FAINT);
            extractor.fakeItem(getItemStackFromId(m.iconItemId, Items.CHEST), cx + 14, cy + 8);

            // Top-right badge
            int badgeReserved = 0;
            if (isEditingThis) {
                badgeReserved = this.font.width("Editing") + 12;
                TouchBarUi.drawPillBadge(extractor, this.font, cx + cardW - badgeReserved - 4, cy + 8, "Editing", TouchBarUi.WARN);
            } else if (inBar) {
                badgeReserved = this.font.width("In Bar") + 12;
                TouchBarUi.drawPillBadge(extractor, this.font, cx + cardW - badgeReserved - 4, cy + 8, "In Bar", TouchBarUi.GOOD);
            }

            int textX = cx + 35;
            int maxTitleW = Math.max(24, cardW - 42 - badgeReserved);
            extractor.text(this.font, TouchBarUi.clipText(this.font, m.name, maxTitleW), textX, cy + 7, TouchBarUi.TEXT);

            String meta = m.activeWidgetIds.size() + (m.activeWidgetIds.size() == 1 ? " widget" : " widgets")
                    + " · " + (m.isIconOnly() ? "Icon only" : "Icon & text");
            extractor.text(this.font, TouchBarUi.clipText(this.font, meta, cardW - 42), textX, cy + 19, TouchBarUi.TEXT_DIM);

            // Bottom action strip inside card
            int btnY = cy + cardH - 22;
            int btnH = 16;
            int delW = 16;
            int delX = cx + cardW - delW - 6;
            boolean delHover = TouchBarUi.hit(mouseX, mouseY, delX, btnY, delW, btnH);
            TouchBarUi.drawButton(extractor, this.font, delX, btnY, delW, btnH, "×", delHover, false, true);

            int editW = 34;
            int editX = delX - editW - 4;
            boolean editHover = TouchBarUi.hit(mouseX, mouseY, editX, btnY, editW, btnH);
            TouchBarUi.drawButton(extractor, this.font, editX, btnY, editW, btnH, "Edit", editHover, false, false);

            int layoutW = 46;
            int layoutX = editX - layoutW - 4;
            boolean layoutHover = TouchBarUi.hit(mouseX, mouseY, layoutX, btnY, layoutW, btnH);
            TouchBarUi.drawButton(extractor, this.font, layoutX, btnY, layoutW, btnH, "Layout", layoutHover, false, false);

            if (!isEditingThis) {
                int addW = Math.min(44, Math.max(28, layoutX - (cx + 8) - 4));
                if (addW >= 28) {
                    int addX = cx + 8;
                    boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, btnY, addW, btnH);
                    TouchBarUi.drawButton(extractor, this.font, addX, btnY, addW, btnH, "+ Add", addHover, false, false);
                }
            }
        }

        int rows = (int) Math.ceil(cfg.menus.size() / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderMacrosTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Command Macros", "Create custom command buttons with item icons and world scoping", "+ New Macro", mouseX, mouseY, true);

        ModConfig cfg = ModConfig.get();
        if (cfg.macros.isEmpty()) {
            TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), 46, TouchBarUi.SURFACE, TouchBarUi.BORDER);
            extractor.centeredText(this.font, "No macros configured. Click + New Macro to create one.", l.contentX() + l.gridW() / 2, y + 19, TouchBarUi.TEXT_DIM);
            return y + 46;
        }

        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (196 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 58;

        for (int i = 0; i < cfg.macros.size(); i++) {
            MacroEntry m = cfg.macros.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);

            boolean inBar = this.activeWidgets.contains("macro:" + m.id);
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH);
            TouchBarUi.drawCard(extractor, cx, cy, cardW, cardH, hovered, inBar);

            TouchBarUi.drawDragGrip(extractor, cx + 6, cy + 12, hovered ? TouchBarUi.TEXT_DIM : TouchBarUi.TEXT_FAINT);
            extractor.fakeItem(getItemStackFromId(m.iconItemId, Items.COMMAND_BLOCK), cx + 14, cy + 8);

            String scopeLabel = m.scope == MacroScope.WORLD_ONLY ? "World" : "Global";
            int scopeCol = m.scope == MacroScope.WORLD_ONLY ? TouchBarUi.WARN : TouchBarUi.ACCENT_SOFT;
            int scopeW = this.font.width(scopeLabel) + 8;
            TouchBarUi.drawPillBadge(extractor, this.font, cx + cardW - scopeW - 6, cy + 7, scopeLabel, scopeCol);

            int textX = cx + 35;
            int maxTitleW = Math.max(24, cardW - 44 - scopeW);
            extractor.text(this.font, TouchBarUi.clipText(this.font, m.name, maxTitleW), textX, cy + 7, TouchBarUi.TEXT);
            extractor.text(this.font, TouchBarUi.clipText(this.font, m.command, cardW - 42), textX, cy + 19, TouchBarUi.TEXT_DIM);

            int btnY = cy + cardH - 22;
            int btnH = 16;
            int delW = 16;
            int delX = cx + cardW - delW - 6;
            boolean delHover = TouchBarUi.hit(mouseX, mouseY, delX, btnY, delW, btnH);
            TouchBarUi.drawButton(extractor, this.font, delX, btnY, delW, btnH, "×", delHover, false, true);

            int editW = 36;
            int editX = delX - editW - 4;
            boolean editHover = TouchBarUi.hit(mouseX, mouseY, editX, btnY, editW, btnH);
            TouchBarUi.drawButton(extractor, this.font, editX, btnY, editW, btnH, "Edit", editHover, false, false);

            int addW = 44;
            int addX = cx + 8;
            if (addX + addW <= editX - 4) {
                boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, btnY, addW, btnH);
                TouchBarUi.drawButton(extractor, this.font, addX, btnY, addW, btnH, "+ Add", addHover, false, false);
            }

            if (inBar) {
                int inBarX = addX + addW + 6;
                if (inBarX + 38 <= editX - 4) {
                    TouchBarUi.drawPillBadge(extractor, this.font, inBarX, btnY + 2, "In Bar", TouchBarUi.GOOD);
                }
            }
        }

        int rows = (int) Math.ceil(cfg.macros.size() / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderDebugTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Debug Combos", "Simulate F3 debug shortcuts directly from the Touch Bar", "+ Add as Menu", mouseX, mouseY, false);

        List<VirtualKeyManager.DebugAction> actions = VirtualKeyManager.getDebugActions();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (152 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 42;

        for (int i = 0; i < actions.size(); i++) {
            VirtualKeyManager.DebugAction action = actions.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);

            boolean inBar = this.activeWidgets.contains(action.widgetId());
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH);
            TouchBarUi.drawCard(extractor, cx, cy, cardW, cardH, hovered, inBar);

            extractor.fakeItem(new ItemStack(action.previewItem()), cx + 7, cy + (cardH - 16) / 2);

            int addSize = 18;
            int addX = cx + cardW - addSize - 7;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            int textX = cx + 27;
            int maxTextW = Math.max(20, addX - textX - 5);
            extractor.text(this.font, TouchBarUi.clipText(this.font, action.displayName(), maxTextW), textX, cy + 9, TouchBarUi.TEXT);

            String sub = action.holdable() ? action.touchBarLabel() + " · Holdable" : action.touchBarLabel();
            extractor.text(this.font, TouchBarUi.clipText(this.font, sub, maxTextW), textX, cy + 23,
                    inBar ? TouchBarUi.GOOD : TouchBarUi.TEXT_DIM);
        }

        int rows = (int) Math.ceil(actions.size() / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderFnKeysTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Function Keys", "Touch Bar F1-F12 keys support continuous press-and-hold", "+ Add as Menu", mouseX, mouseY, false);

        List<VirtualKeyManager.FnKeyAction> actions = VirtualKeyManager.getFnKeyActions();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (92 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 38;

        for (int i = 0; i < actions.size(); i++) {
            VirtualKeyManager.FnKeyAction action = actions.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);

            boolean inBar = this.activeWidgets.contains(action.widgetId());
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH);
            TouchBarUi.drawCard(extractor, cx, cy, cardW, cardH, hovered, inBar);

            int addSize = 18;
            int addX = cx + cardW - addSize - 7;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            extractor.text(this.font, action.label(), cx + 10, cy + 8, TouchBarUi.TEXT);
            extractor.text(this.font, inBar ? "In Bar" : "Hold", cx + 10, cy + 21, inBar ? TouchBarUi.GOOD : TouchBarUi.TEXT_DIM);
        }

        int rows = (int) Math.ceil(actions.size() / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderLitematicaTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Litematica Integration", "Auto-detected schematic shortcuts and render controls", "+ Add as Menu", mouseX, mouseY, false);

        List<LitematicaIntegration.LitematicaAction> actions = LitematicaIntegration.getActions();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (156 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 42;

        for (int i = 0; i < actions.size(); i++) {
            LitematicaIntegration.LitematicaAction action = actions.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);

            boolean inBar = this.activeWidgets.contains(action.widgetId());
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH);
            TouchBarUi.drawCard(extractor, cx, cy, cardW, cardH, hovered, inBar);

            extractor.fakeItem(new ItemStack(action.previewItem()), cx + 7, cy + (cardH - 16) / 2);

            int addSize = 18;
            int addX = cx + cardW - addSize - 7;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            int textX = cx + 27;
            int maxTextW = Math.max(20, addX - textX - 5);
            extractor.text(this.font, TouchBarUi.clipText(this.font, action.displayName(), maxTextW), textX, cy + 9, TouchBarUi.TEXT);
            extractor.text(this.font, inBar ? "In Bar" : action.touchBarLabel(), textX, cy + 23,
                    inBar ? TouchBarUi.GOOD : TouchBarUi.TEXT_DIM);
        }

        int rows = (int) Math.ceil(actions.size() / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderLiveActivitiesTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        ModConfig cfg = ModConfig.get();
        y = renderSectionHeader(extractor, l, y, "Live Activities & Plugins", "Temporary Touch Bar banners for advancements, party invites, and TPA requests", null, mouseX, mouseY, false);

        // Master toggle row
        int rowH = 38;
        boolean toggleRowHover = TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH);
        TouchBarUi.drawCard(extractor, l.contentX(), y, l.gridW(), rowH, toggleRowHover, cfg.enableLiveActivities);
        extractor.text(this.font, "Enable Live Activities", l.contentX() + 10, y + 8, TouchBarUi.TEXT);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Automatically surface event banners over your Touch Bar", l.gridW() - 52),
                l.contentX() + 10, y + 21, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawToggleSwitch(extractor, l.contentX() + l.gridW() - 34, y + (rowH - 12) / 2, cfg.enableLiveActivities, toggleRowHover);
        y += rowH + 8;

        // Test trigger buttons row
        boolean hasActive = LiveActivityManager.hasActiveActivity();
        String[] testLabels = hasActive
                ? new String[]{"Test Advancement", "Test Party Invite", "Test TPA", "Dismiss"}
                : new String[]{"Test Advancement", "Test Party Invite", "Test TPA"};
        int btnGap = 6;
        int cols = l.gridW() < 360 ? 2 : testLabels.length;
        int btnW = (l.gridW() - btnGap * (cols - 1)) / cols;
        int btnH = 20;
        for (int i = 0; i < testLabels.length; i++) {
            int col = i % cols;
            int row = i / cols;
            int bx = l.contentX() + col * (btnW + btnGap);
            int by = y + row * (btnH + btnGap);
            boolean hover = TouchBarUi.hit(mouseX, mouseY, bx, by, btnW, btnH);
            boolean isDismiss = "Dismiss".equals(testLabels[i]);
            TouchBarUi.drawButton(extractor, this.font, bx, by, btnW, btnH, testLabels[i], hover, false, isDismiss);
        }
        int btnRows = (int) Math.ceil(testLabels.length / (double) cols);
        y += btnRows * (btnH + btnGap) + 6;

        extractor.text(this.font, "Registered Plugins", l.contentX(), y, TouchBarUi.TEXT_DIM);
        y += 14;

        List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
        if (plugins.isEmpty()) {
            TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), 40, TouchBarUi.SURFACE, TouchBarUi.BORDER);
            extractor.centeredText(this.font, "No Touch Bar plugins discovered.", l.contentX() + l.gridW() / 2, y + 16, TouchBarUi.TEXT_DIM);
            return y + 40;
        }

        int pRowH = 40;
        for (LiveActivityManager.PluginContainerInfo info : plugins) {
            String pluginId = info.getPlugin().getPluginId();
            boolean enabled = cfg.isPluginEnabled(pluginId);
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), pRowH);
            TouchBarUi.drawCard(extractor, l.contentX(), y, l.gridW(), pRowH, hovered, enabled);

            int maxNameW = Math.max(40, l.gridW() - 56);
            String name = info.getPlugin().getPluginName();
            String clippedName = TouchBarUi.clipText(this.font, name, maxNameW);
            extractor.text(this.font, clippedName, l.contentX() + 10, y + 8, enabled ? TouchBarUi.TEXT : TouchBarUi.TEXT_DIM);

            int nameW = this.font.width(clippedName);
            if (nameW + 70 < maxNameW) {
                String tag = info.getModName() + " · " + pluginId;
                extractor.text(this.font, TouchBarUi.clipText(this.font, tag, maxNameW - nameW - 10),
                        l.contentX() + 18 + nameW, y + 8, TouchBarUi.TEXT_FAINT);
            }

            String desc = info.getPlugin().getPluginDescription();
            extractor.text(this.font, TouchBarUi.clipText(this.font, desc, l.gridW() - 52), l.contentX() + 10, y + 22, TouchBarUi.TEXT_DIM);

            TouchBarUi.drawToggleSwitch(extractor, l.contentX() + l.gridW() - 34, y + (pRowH - 12) / 2, enabled, hovered);
            y += pRowH + 6;
        }
        return y - 6;
    }

    private int renderSettingsTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Settings", "General Touch Bar behavior and layout preferences", null, mouseX, mouseY, false);

        ModConfig cfg = ModConfig.get();
        int rowH = 40;

        y = renderSettingToggleRow(extractor, l, y, rowH, "Enable Touch Bar",
                "Show Minecraft widgets on your MacBook Touch Bar while in-game", cfg.enabled, mouseX, mouseY);
        y += 6;
        y = renderSettingToggleRow(extractor, l, y, rowH, "Show Empty Hotbar Slots",
                "Render all 9 hotbar slots even when empty", this.showEmptySlots, mouseX, mouseY);
        y += 6;
        y = renderSettingToggleRow(extractor, l, y, rowH, "Enable Live Activities",
                "Allow plugins to display temporary banners on the Touch Bar", cfg.enableLiveActivities, mouseX, mouseY);
        y += 10;

        // Reset Action Row
        boolean resetHover = TouchBarUi.hit(mouseX, mouseY, l.contentX() + l.gridW() - 78, y + 10, 68, 20);
        TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), rowH, TouchBarUi.SURFACE, TouchBarUi.BORDER);
        extractor.text(this.font, "Reset Main Layout", l.contentX() + 10, y + 8, TouchBarUi.TEXT);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Restore default Hotbar, Status HUD, Perspective, and Chat widgets", l.gridW() - 96),
                l.contentX() + 10, y + 22, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawButton(extractor, this.font, l.contentX() + l.gridW() - 78, y + 10, 68, 20, "Reset", resetHover, false, true);

        return y + rowH;
    }

    private int renderSettingToggleRow(GuiGraphicsExtractor extractor, Layout l, int y, int rowH,
                                       String title, String desc, boolean on, int mouseX, int mouseY) {
        boolean hovered = TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH);
        TouchBarUi.drawCard(extractor, l.contentX(), y, l.gridW(), rowH, hovered, on);
        extractor.text(this.font, title, l.contentX() + 10, y + 8, TouchBarUi.TEXT);
        extractor.text(this.font, TouchBarUi.clipText(this.font, desc, l.gridW() - 52), l.contentX() + 10, y + 22, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawToggleSwitch(extractor, l.contentX() + l.gridW() - 34, y + (rowH - 12) / 2, on, hovered);
        return y + rowH;
    }

    private void renderDragGhost(GuiGraphicsExtractor extractor) {
        String label = getWidgetShortName(this.draggingWidgetId);
        int dwW = Math.max(64, this.font.width(label) + 18);
        int dwH = 24;
        int dwX = (int) (this.dragX - dwW / 2.0);
        int dwY = (int) (this.dragY - dwH / 2.0);

        extractor.fill(dwX + 2, dwY + 2, dwX + dwW + 2, dwY + dwH + 2, 0x80000000);
        TouchBarUi.drawBox(extractor, dwX, dwY, dwW, dwH, TouchBarUi.SURFACE_ACTIVE, TouchBarUi.ACCENT);
        extractor.centeredText(this.font, label, dwX + dwW / 2, dwY + (dwH - 8) / 2, TouchBarUi.TEXT);
    }

    private void renderMacroModal(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
        extractor.fill(0, 0, this.width, this.height, TouchBarUi.SCRIM);

        int modalW = Math.min(300, this.width - 24);
        int modalH = 216;
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;

        TouchBarUi.drawPanel(extractor, mx, my, modalW, modalH);
        extractor.fill(mx + 1, my + 1, mx + modalW - 1, my + 26, TouchBarUi.SIDEBAR);
        extractor.fill(mx + 1, my + 26, mx + modalW - 1, my + 27, TouchBarUi.HAIRLINE);

        String title = this.editingMacro != null ? "Edit Command Macro" : "New Command Macro";
        extractor.text(this.font, title, mx + 14, my + 9, TouchBarUi.TEXT);

        int fieldW = modalW - 28;
        extractor.text(this.font, "Name", mx + 14, my + 32, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawInputWell(extractor, mx + 14, my + 42, fieldW, 18, this.macroNameInput != null && this.macroNameInput.isFocused());

        extractor.text(this.font, "Command", mx + 14, my + 70, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawInputWell(extractor, mx + 14, my + 80, fieldW, 18, this.macroCommandInput != null && this.macroCommandInput.isFocused());

        // Scope segmented control
        TouchBarUi.drawSegmentedToggle(extractor, this.font, mx + 14, my + 106, fieldW, 18,
                "Global", "World Only", this.selectedMacroScope == MacroScope.WORLD_ONLY, mouseX, mouseY);

        // Icon row
        int iconRowY = my + 130;
        boolean iconHover = TouchBarUi.hit(mouseX, mouseY, mx + 14, iconRowY, fieldW, 22);
        TouchBarUi.drawCard(extractor, mx + 14, iconRowY, fieldW, 22, iconHover, false);
        ItemStack iconStack = getItemStackFromId(this.selectedMacroIcon, null);
        if (!iconStack.isEmpty()) {
            extractor.fakeItem(iconStack, mx + 18, iconRowY + 3);
        } else {
            extractor.fakeItem(new ItemStack(Items.COMMAND_BLOCK), mx + 18, iconRowY + 3);
        }
        String iconName = this.selectedMacroIcon.isEmpty() ? "Default" : getItemShortName(this.selectedMacroIcon);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Icon: " + iconName, fieldW - 86), mx + 38, iconRowY + 7, TouchBarUi.TEXT);
        extractor.text(this.font, "Choose...", mx + fieldW - 36, iconRowY + 7, iconHover ? TouchBarUi.ACCENT : TouchBarUi.TEXT_DIM);

        // Display mode segmented control
        TouchBarUi.drawSegmentedToggle(extractor, this.font, mx + 14, my + 158, fieldW, 18,
                "Icon & Text", "Icon Only", this.selectedMacroIconOnly, mouseX, mouseY);

        // Footer buttons
        int btnY = my + modalH - 28;
        int btnW = (fieldW - 8) / 2;
        boolean cancelHover = TouchBarUi.hit(mouseX, mouseY, mx + 14, btnY, btnW, 20);
        boolean saveHover = TouchBarUi.hit(mouseX, mouseY, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20);
        TouchBarUi.drawButton(extractor, this.font, mx + 14, btnY, btnW, 20, "Cancel", cancelHover, false, false);
        TouchBarUi.drawButton(extractor, this.font, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20,
                this.editingMacro != null ? "Save" : "Create", saveHover, true, false);
    }

    private void renderMenuModal(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
        extractor.fill(0, 0, this.width, this.height, TouchBarUi.SCRIM);

        int modalW = Math.min(300, this.width - 24);
        int modalH = 178;
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;

        TouchBarUi.drawPanel(extractor, mx, my, modalW, modalH);
        extractor.fill(mx + 1, my + 1, mx + modalW - 1, my + 26, TouchBarUi.SIDEBAR);
        extractor.fill(mx + 1, my + 26, mx + modalW - 1, my + 27, TouchBarUi.HAIRLINE);

        String title = this.editingMenu != null ? "Edit Sub-Menu" : "New Sub-Menu";
        extractor.text(this.font, title, mx + 14, my + 9, TouchBarUi.TEXT);

        int fieldW = modalW - 28;
        extractor.text(this.font, "Menu Name", mx + 14, my + 32, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawInputWell(extractor, mx + 14, my + 42, fieldW, 18, this.menuNameInput != null && this.menuNameInput.isFocused());

        int iconRowY = my + 68;
        boolean iconHover = TouchBarUi.hit(mouseX, mouseY, mx + 14, iconRowY, fieldW, 22);
        TouchBarUi.drawCard(extractor, mx + 14, iconRowY, fieldW, 22, iconHover, false);
        extractor.fakeItem(getItemStackFromId(this.selectedMenuIcon, Items.CHEST), mx + 18, iconRowY + 3);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Icon: " + getItemShortName(this.selectedMenuIcon), fieldW - 86),
                mx + 38, iconRowY + 7, TouchBarUi.TEXT);
        extractor.text(this.font, "Choose...", mx + fieldW - 36, iconRowY + 7, iconHover ? TouchBarUi.ACCENT : TouchBarUi.TEXT_DIM);

        TouchBarUi.drawSegmentedToggle(extractor, this.font, mx + 14, my + 98, fieldW, 18,
                "Icon & Text", "Icon Only", this.selectedMenuIconOnly, mouseX, mouseY);

        int btnY = my + modalH - 28;
        int btnW = (fieldW - 8) / 2;
        boolean cancelHover = TouchBarUi.hit(mouseX, mouseY, mx + 14, btnY, btnW, 20);
        boolean saveHover = TouchBarUi.hit(mouseX, mouseY, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20);
        TouchBarUi.drawButton(extractor, this.font, mx + 14, btnY, btnW, 20, "Cancel", cancelHover, false, false);
        TouchBarUi.drawButton(extractor, this.font, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20,
                this.editingMenu != null ? "Save" : "Create", saveHover, true, false);
    }

    // -------------------------------------------------------------------------
    // Preview Strip Widget Renderers (Zero Emojis)
    // -------------------------------------------------------------------------

    private void renderWidgetPreviewContent(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id, ItemStack[] demoStacks) {
        if ("hotbar".equalsIgnoreCase(id)) {
            renderHotbarPreview(extractor, x, y, w, h, demoStacks);
        } else if ("stats".equalsIgnoreCase(id)) {
            renderStatsPreview(extractor, x, y, w, h);
        } else if ("perspective".equalsIgnoreCase(id)) {
            renderPerspectivePreview(extractor, x, y, w, h);
        } else if ("chat".equalsIgnoreCase(id)) {
            renderChatPreview(extractor, x, y, w, h);
        } else if (id.startsWith("macro:")) {
            renderMacroPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("menu:")) {
            renderMenuPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("litematica:")) {
            renderLitematicaPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("debug:")) {
            renderDebugPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("fn:")) {
            renderFnPreview(extractor, x, y, w, h, id);
        }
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
            if (curX + slotSize > x + w - 1) {
                break;
            }

            TouchBarUi.drawBox(extractor, curX, curY, slotSize, slotSize, 0xFF130F1B,
                    i == selSlot ? TouchBarUi.TEXT : TouchBarUi.BORDER);

            if (stack != null && !stack.isEmpty()) {
                extractor.fakeItem(stack, curX + 1, curY + 1);
                if (stack.getCount() > 1) {
                    String cnt = String.valueOf(stack.getCount());
                    extractor.text(this.font, cnt, curX + slotSize - this.font.width(cnt) - 1, curY + slotSize - 7, TouchBarUi.TEXT);
                }
            }
            curX += slotSize;
        }
    }

    private void renderStatsPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        float hp = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getHealth() : 20.0f;
        int food = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getFoodData().getFoodLevel() : 20;
        int armor = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getArmorValue() : 4;

        String label = String.format("HP %.0f · %d · %d", hp, food, armor);
        if (w >= 76) {
            extractor.fakeItem(new ItemStack(Items.GOLDEN_APPLE), x + 4, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, label, w - 24), x + 22, y + (h - 8) / 2, TouchBarUi.TEXT);
        } else {
            extractor.fakeItem(new ItemStack(Items.GOLDEN_APPLE), x + (w - 16) / 2, y + (h - 16) / 2);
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
        if (w >= 42) {
            extractor.fakeItem(new ItemStack(Items.SPYGLASS), x + 3, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, p, w - 22), x + 21, y + (h - 8) / 2, TouchBarUi.TEXT);
        } else {
            extractor.fakeItem(new ItemStack(Items.SPYGLASS), x + (w - 16) / 2, y + (h - 16) / 2);
        }
    }

    private void renderChatPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        if (w >= 42) {
            extractor.fakeItem(new ItemStack(Items.WRITABLE_BOOK), x + 3, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, "Chat", w - 22), x + 21, y + (h - 8) / 2, TouchBarUi.TEXT);
        } else {
            extractor.fakeItem(new ItemStack(Items.WRITABLE_BOOK), x + (w - 16) / 2, y + (h - 16) / 2);
        }
    }

    private void renderMacroPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        String mId = id.substring("macro:".length());
        MacroEntry m = ModConfig.get().getMacroById(mId);
        if (m == null) return;

        ItemStack icon = getItemStackFromId(m.iconItemId, Items.COMMAND_BLOCK);
        if (m.isIconOnly() || w < 36) {
            extractor.fakeItem(icon, x + (w - 16) / 2, y + (h - 16) / 2);
        } else {
            extractor.fakeItem(icon, x + 4, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, m.name, w - 26), x + 22, y + (h - 8) / 2, TouchBarUi.WARN);
        }
    }

    private void renderMenuPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        String menuId = id.substring("menu:".length());
        MenuEntry m = ModConfig.get().getMenuById(menuId);
        if (m == null) return;

        ItemStack icon = getItemStackFromId(m.iconItemId, Items.CHEST);
        if (m.isIconOnly() || w < 36) {
            extractor.fakeItem(icon, x + (w - 16) / 2, y + (h - 16) / 2);
        } else {
            extractor.fakeItem(icon, x + 4, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, m.name, w - 26), x + 22, y + (h - 8) / 2, TouchBarUi.ACCENT);
        }
    }

    private void renderLitematicaPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
        if (action == null) return;

        if (w < 36) {
            extractor.fakeItem(new ItemStack(action.previewItem()), x + (w - 16) / 2, y + (h - 16) / 2);
        } else {
            extractor.fakeItem(new ItemStack(action.previewItem()), x + 4, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, action.touchBarLabel(), w - 26), x + 22, y + (h - 8) / 2, TouchBarUi.ACCENT_ROSE);
        }
    }

    private void renderDebugPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
        String label = (action != null) ? action.touchBarLabel() : "F3";
        extractor.centeredText(this.font, TouchBarUi.clipText(this.font, label, w - 4), x + w / 2, y + (h - 8) / 2, TouchBarUi.GOOD);
    }

    private void renderFnPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(id);
        String label = (action != null) ? action.label() : "FN";
        extractor.centeredText(this.font, TouchBarUi.clipText(this.font, label, w - 4), x + w / 2, y + (h - 8) / 2, TouchBarUi.TEXT);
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
            return 88;
        } else if ("perspective".equalsIgnoreCase(id)) {
            return 48;
        } else if ("chat".equalsIgnoreCase(id)) {
            return 48;
        } else if (id.startsWith("macro:")) {
            MacroEntry m = ModConfig.get().getMacroById(id.substring("macro:".length()));
            if (m != null && m.isIconOnly()) return 30;
            String name = (m != null) ? m.name : "Macro";
            return Math.max(48, this.font.width(name) + 28);
        } else if (id.startsWith("menu:")) {
            MenuEntry m = ModConfig.get().getMenuById(id.substring("menu:".length()));
            if (m != null && m.isIconOnly()) return 30;
            String name = (m != null) ? m.name : "Menu";
            return Math.max(52, this.font.width(name) + 28);
        } else if (id.startsWith("litematica:")) {
            LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
            String label = (action != null) ? action.touchBarLabel() : "Litematica";
            return Math.max(50, this.font.width(label) + 28);
        } else if (id.startsWith("debug:")) {
            VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
            String label = (action != null) ? action.touchBarLabel() : "F3";
            return Math.max(36, this.font.width(label) + 12);
        } else if (id.startsWith("fn:")) {
            VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(id);
            String label = (action != null) ? action.label() : "FN";
            return Math.max(30, this.font.width(label) + 10);
        }
        return 50;
    }

    // -------------------------------------------------------------------------
    // Input Handling
    // -------------------------------------------------------------------------

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!this.showMacroModal && !this.showMenuModal && this.maxContentScrollY > 0 && verticalAmount != 0) {
            this.contentScrollY = (int) Math.max(0, Math.min(this.maxContentScrollY, this.contentScrollY - Math.signum(verticalAmount) * 20));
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

        if (this.showMacroModal) {
            return handleMacroModalClick(mouseX, mouseY, event, isDoubleClick);
        }
        if (this.showMenuModal) {
            return handleMenuModalClick(mouseX, mouseY, event, isDoubleClick);
        }

        Layout l = computeLayout();

        // 1. Header Buttons
        if (handleHeaderClick(l, mouseX, mouseY)) {
            return true;
        }

        // 2. Navigation (Sidebar Rail or Compact Top Tabs)
        if (handleNavClick(l, mouseX, mouseY)) {
            return true;
        }

        // 3. Preview Strip
        if (handlePreviewStripClick(l, mouseX, mouseY)) {
            return true;
        }

        // 4. Scrollbar Click
        if (this.maxContentScrollY > 0) {
            int sbX = l.contentX() + l.contentW() - 4;
            int sbY = l.viewportTop() + 6;
            int sbH = Math.max(20, l.viewportH() - 12);
            if (TouchBarUi.hit(mouseX, mouseY, sbX - 3, sbY, 10, sbH)) {
                this.isDraggingScrollbar = true;
                updateScrollbarDrag(mouseY, sbY, sbH);
                return true;
            }
        }

        // 5. Scrollable Tab Content
        if (mouseY >= l.viewportTop() && mouseY <= l.viewportBottom() && mouseX >= l.workX() && mouseX <= l.workX() + l.workW()) {
            int startY = l.viewportTop() + 10 - this.contentScrollY;
            boolean handled = switch (this.currentTab) {
                case WIDGETS -> handleWidgetsTabClick(l, startY, mouseX, mouseY);
                case MENUS -> handleMenusTabClick(l, startY, mouseX, mouseY);
                case MACROS -> handleMacrosTabClick(l, startY, mouseX, mouseY);
                case DEBUG -> handleDebugTabClick(l, startY, mouseX, mouseY);
                case FN_KEYS -> handleFnKeysTabClick(l, startY, mouseX, mouseY);
                case LITEMATICA -> handleLitematicaTabClick(l, startY, mouseX, mouseY);
                case LIVE_ACTIVITIES -> handleLiveActivitiesTabClick(l, startY, mouseX, mouseY);
                case SETTINGS -> handleSettingsTabClick(l, startY, mouseX, mouseY);
            };
            if (handled) {
                return true;
            }
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    private boolean handleHeaderClick(Layout l, double mouseX, double mouseY) {
        int hx = l.shellX();
        int hy = l.shellY();
        int hw = l.shellW();
        int hh = l.headerH();
        if (mouseY < hy || mouseY > hy + hh) return false;

        int rightCursor = hx + hw - 10;
        int btnY = hy + (hh - 20) / 2;

        if (this.editingMenuId == null) {
            int doneW = 54;
            rightCursor -= doneW;
            if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, doneW, 20)) {
                saveAndClose();
                return true;
            }
            int resetW = 52;
            rightCursor -= (resetW + 6);
            if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, resetW, 20)) {
                this.activeWidgets.clear();
                this.activeWidgets.addAll(List.of("hotbar", "stats", "perspective", "chat"));
                syncTouchBarPreview();
                return true;
            }
        } else {
            int doneW = 92;
            rightCursor -= doneW;
            if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, doneW, 20)) {
                exitSubMenuMode();
                return true;
            }
            int leftX = hx + 12;
            if (TouchBarUi.hit(mouseX, mouseY, leftX, btnY, 68, 20)) {
                exitSubMenuMode();
                return true;
            }
        }
        return false;
    }

    private boolean handleNavClick(Layout l, double mouseX, double mouseY) {
        List<Tab> tabs = getVisibleTabs();
        if (l.compactNav()) {
            int tx = l.shellX() + 1;
            int ty = l.shellY() + l.headerH();
            int tw = l.shellW() - 2;
            int th = l.tabBarH();
            if (mouseY < ty || mouseY > ty + th) return false;
            int tabW = Math.max(32, (tw - 8) / Math.max(1, tabs.size()));
            int curX = tx + 4;
            for (Tab tab : tabs) {
                if (TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th)) {
                    selectTab(tab);
                    return true;
                }
                curX += tabW;
            }
        } else {
            int rx = l.shellX() + 1;
            int ry = l.shellY() + l.headerH();
            int rw = l.railW() - 1;
            if (mouseX < rx || mouseX > rx + rw) return false;
            int y = ry + 10;
            boolean drewDivider = false;
            for (Tab tab : tabs) {
                if (tab.mainOnly && !drewDivider) {
                    y += 10;
                    drewDivider = true;
                }
                if (TouchBarUi.hit(mouseX, mouseY, rx + 6, y, rw - 12, 22)) {
                    selectTab(tab);
                    return true;
                }
                y += 25;
            }
        }
        return false;
    }

    private boolean handlePreviewStripClick(Layout l, double mouseX, double mouseY) {
        if (mouseY < l.barY() || mouseY > l.barY() + l.barH() || mouseX < l.barX() || mouseX > l.barX() + l.barW()) {
            return false;
        }

        TouchBarLiveActivity activeLive = LiveActivityManager.getCurrentActivity();
        if (activeLive != null) {
            return LiveActivitiesScreen.handleLiveActivityPreviewClick(
                    l.barX() + 1, l.barY() + 1, l.barW() - 2, l.barH() - 2, mouseX, mouseY, activeLive, this.font);
        }

        if (this.activeWidgets.isEmpty()) {
            return false;
        }

        ItemStack[] demoStacks = TouchBarManager.getDemoOrPlayerHotbar(this.minecraft);
        BarStripGeometry geom = computeBarStripGeometry(l, demoStacks);
        int curX = geom.startX();
        int itemY = l.barY() + 4;
        int itemH = l.barH() - 8;

        for (int i = 0; i < this.activeWidgets.size(); i++) {
            int itemW = geom.itemWidths()[i];
            if (TouchBarUi.hit(mouseX, mouseY, curX, itemY, itemW, itemH)) {
                if (mouseX >= curX + itemW - 12 && mouseY <= itemY + 12) {
                    this.activeWidgets.remove(i);
                    syncTouchBarPreview();
                    return true;
                }
                startDrag(this.activeWidgets.get(i), i, mouseX, mouseY);
                return true;
            }
            curX += itemW;
        }
        return false;
    }

    private boolean handleWidgetsTabClick(Layout l, int y, double mouseX, double mouseY) {
        y += 26; // Section header height with subtitle
        String[] ids = {"hotbar", "stats", "perspective", "chat"};
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (164 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 44;

        for (int i = 0; i < ids.length; i++) {
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);
            if (TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH)) {
                int addX = cx + cardW - 18 - 8;
                int addY = cy + (cardH - 18) / 2;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(ids[i]);
                    syncTouchBarPreview();
                    return true;
                }
                startDrag(ids[i], -1, mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    private boolean handleMenusTabClick(Layout l, int y, double mouseX, double mouseY) {
        int actionW = Math.max(76, this.font.width("+ New Menu") + 16);
        int ax = l.contentX() + l.gridW() - actionW;
        if (TouchBarUi.hit(mouseX, mouseY, ax, y - 2, actionW, 18)) {
            this.editingMenu = null;
            this.draftMenuName = "Menu";
            this.selectedMenuIcon = "minecraft:chest";
            this.selectedMenuIconOnly = false;
            this.showMenuModal = true;
            this.init();
            return true;
        }
        y += 26;

        ModConfig cfg = ModConfig.get();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (196 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 58;

        for (int i = 0; i < cfg.menus.size(); i++) {
            MenuEntry m = cfg.menus.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);
            if (!TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH)) continue;

            int btnY = cy + cardH - 22;
            int btnH = 16;
            int delW = 16;
            int delX = cx + cardW - delW - 6;
            int editW = 34;
            int editX = delX - editW - 4;
            int layoutW = 46;
            int layoutX = editX - layoutW - 4;

            if (TouchBarUi.hit(mouseX, mouseY, delX, btnY, delW, btnH)) {
                boolean deletedCurrent = m.id.equals(this.editingMenuId);
                cfg.menus.remove(i);
                for (MenuEntry other : cfg.menus) {
                    other.activeWidgetIds.removeIf(w -> w.equals("menu:" + m.id));
                }
                cfg.activeWidgetIds.removeIf(w -> w.equals("menu:" + m.id));
                this.activeWidgets.removeIf(w -> w.equals("menu:" + m.id));
                cfg.save();
                if (deletedCurrent) {
                    this.editingMenuId = null;
                    loadActiveWidgetsForCurrentMode();
                    this.init();
                } else {
                    syncTouchBarPreview();
                }
                return true;
            }
            if (TouchBarUi.hit(mouseX, mouseY, editX, btnY, editW, btnH)) {
                this.editingMenu = m;
                this.draftMenuName = m.name;
                this.selectedMenuIcon = m.getIconItemId();
                this.selectedMenuIconOnly = m.isIconOnly();
                this.showMenuModal = true;
                this.init();
                return true;
            }
            if (TouchBarUi.hit(mouseX, mouseY, layoutX, btnY, layoutW, btnH)) {
                saveCurrentWidgetsToConfig();
                this.editingMenuId = m.id;
                this.contentScrollY = 0;
                loadActiveWidgetsForCurrentMode();
                this.init();
                return true;
            }

            boolean isEditingThis = m.id.equals(this.editingMenuId);
            if (!isEditingThis) {
                int addW = Math.min(44, Math.max(28, layoutX - (cx + 8) - 4));
                if (addW >= 28 && TouchBarUi.hit(mouseX, mouseY, cx + 8, btnY, addW, btnH)) {
                    this.activeWidgets.add("menu:" + m.id);
                    syncTouchBarPreview();
                    return true;
                }
                startDrag("menu:" + m.id, -1, mouseX, mouseY);
                return true;
            }
            return true;
        }
        return false;
    }

    private boolean handleMacrosTabClick(Layout l, int y, double mouseX, double mouseY) {
        int actionW = Math.max(76, this.font.width("+ New Macro") + 16);
        int ax = l.contentX() + l.gridW() - actionW;
        if (TouchBarUi.hit(mouseX, mouseY, ax, y - 2, actionW, 18)) {
            this.editingMacro = null;
            this.draftMacroName = "Home";
            this.draftMacroCommand = "/home";
            this.selectedMacroScope = MacroScope.GLOBAL;
            this.selectedMacroIcon = "";
            this.selectedMacroIconOnly = false;
            this.showMacroModal = true;
            this.init();
            return true;
        }
        y += 26;

        ModConfig cfg = ModConfig.get();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (196 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 58;

        for (int i = 0; i < cfg.macros.size(); i++) {
            MacroEntry m = cfg.macros.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);
            if (!TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH)) continue;

            int btnY = cy + cardH - 22;
            int btnH = 16;
            int delW = 16;
            int delX = cx + cardW - delW - 6;
            int editW = 36;
            int editX = delX - editW - 4;

            if (TouchBarUi.hit(mouseX, mouseY, delX, btnY, delW, btnH)) {
                cfg.macros.remove(i);
                this.activeWidgets.removeIf(w -> w.equals("macro:" + m.id));
                cfg.save();
                syncTouchBarPreview();
                return true;
            }
            if (TouchBarUi.hit(mouseX, mouseY, editX, btnY, editW, btnH)) {
                this.editingMacro = m;
                this.draftMacroName = m.name;
                this.draftMacroCommand = m.command;
                this.selectedMacroScope = m.scope;
                this.selectedMacroIcon = m.getIconItemId();
                this.selectedMacroIconOnly = m.isIconOnly();
                this.showMacroModal = true;
                this.init();
                return true;
            }
            if (cx + 8 + 44 <= editX - 4 && TouchBarUi.hit(mouseX, mouseY, cx + 8, btnY, 44, btnH)) {
                this.activeWidgets.add("macro:" + m.id);
                syncTouchBarPreview();
                return true;
            }
            startDrag("macro:" + m.id, -1, mouseX, mouseY);
            return true;
        }
        return false;
    }

    private boolean handleDebugTabClick(Layout l, int y, double mouseX, double mouseY) {
        int actionW = Math.max(76, this.font.width("+ Add as Menu") + 16);
        int ax = l.contentX() + l.gridW() - actionW;
        if (TouchBarUi.hit(mouseX, mouseY, ax, y - 2, actionW, 18)) {
            createPresetMenu("Debug", "minecraft:compass", VirtualKeyManager.getDefaultDebugMenuWidgetIds());
            return true;
        }
        y += 26;

        List<VirtualKeyManager.DebugAction> actions = VirtualKeyManager.getDebugActions();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (152 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 42;

        for (int i = 0; i < actions.size(); i++) {
            VirtualKeyManager.DebugAction action = actions.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);
            if (TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH)) {
                int addX = cx + cardW - 18 - 7;
                int addY = cy + (cardH - 18) / 2;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(action.widgetId());
                    syncTouchBarPreview();
                    return true;
                }
                startDrag(action.widgetId(), -1, mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    private boolean handleFnKeysTabClick(Layout l, int y, double mouseX, double mouseY) {
        int actionW = Math.max(76, this.font.width("+ Add as Menu") + 16);
        int ax = l.contentX() + l.gridW() - actionW;
        if (TouchBarUi.hit(mouseX, mouseY, ax, y - 2, actionW, 18)) {
            createPresetMenu("FN Keys", "minecraft:lever", VirtualKeyManager.getDefaultFnMenuWidgetIds());
            return true;
        }
        y += 26;

        List<VirtualKeyManager.FnKeyAction> actions = VirtualKeyManager.getFnKeyActions();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (92 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 38;

        for (int i = 0; i < actions.size(); i++) {
            VirtualKeyManager.FnKeyAction action = actions.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);
            if (TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH)) {
                int addX = cx + cardW - 18 - 7;
                int addY = cy + (cardH - 18) / 2;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(action.widgetId());
                    syncTouchBarPreview();
                    return true;
                }
                startDrag(action.widgetId(), -1, mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    private boolean handleLitematicaTabClick(Layout l, int y, double mouseX, double mouseY) {
        int actionW = Math.max(76, this.font.width("+ Add as Menu") + 16);
        int ax = l.contentX() + l.gridW() - actionW;
        if (TouchBarUi.hit(mouseX, mouseY, ax, y - 2, actionW, 18)) {
            createPresetMenu("Litematica", "minecraft:stick", LitematicaIntegration.getDefaultSubMenuWidgetIds());
            return true;
        }
        y += 26;

        List<LitematicaIntegration.LitematicaAction> actions = LitematicaIntegration.getActions();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (156 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 42;

        for (int i = 0; i < actions.size(); i++) {
            LitematicaIntegration.LitematicaAction action = actions.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);
            if (TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH)) {
                int addX = cx + cardW - 18 - 7;
                int addY = cy + (cardH - 18) / 2;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(action.widgetId());
                    syncTouchBarPreview();
                    return true;
                }
                startDrag(action.widgetId(), -1, mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    private boolean handleLiveActivitiesTabClick(Layout l, int y, double mouseX, double mouseY) {
        ModConfig cfg = ModConfig.get();
        y += 26;

        int rowH = 38;
        if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH)) {
            cfg.enableLiveActivities = !cfg.enableLiveActivities;
            cfg.save();
            if (!cfg.enableLiveActivities) {
                LiveActivityManager.dismissAll();
            }
            return true;
        }
        y += rowH + 8;

        boolean hasActive = LiveActivityManager.hasActiveActivity();
        String[] testLabels = hasActive
                ? new String[]{"Test Advancement", "Test Party Invite", "Test TPA", "Dismiss"}
                : new String[]{"Test Advancement", "Test Party Invite", "Test TPA"};
        int btnGap = 6;
        int cols = l.gridW() < 360 ? 2 : testLabels.length;
        int btnW = (l.gridW() - btnGap * (cols - 1)) / cols;
        int btnH = 20;
        for (int i = 0; i < testLabels.length; i++) {
            int col = i % cols;
            int row = i / cols;
            int bx = l.contentX() + col * (btnW + btnGap);
            int by = y + row * (btnH + btnGap);
            if (TouchBarUi.hit(mouseX, mouseY, bx, by, btnW, btnH)) {
                switch (i) {
                    case 0 -> AdvancementLiveActivityPlugin.triggerDemoAdvancement();
                    case 1 -> HypixelPartyInvitePlugin.triggerDemoPartyInvite();
                    case 2 -> TpaRequestPlugin.triggerDemoTpaRequest();
                    case 3 -> LiveActivityManager.dismissAll();
                }
                return true;
            }
        }
        int btnRows = (int) Math.ceil(testLabels.length / (double) cols);
        y += btnRows * (btnH + btnGap) + 6 + 14;

        List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
        int pRowH = 40;
        for (LiveActivityManager.PluginContainerInfo info : plugins) {
            if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), pRowH)) {
                String pluginId = info.getPlugin().getPluginId();
                boolean newState = !cfg.isPluginEnabled(pluginId);
                cfg.setPluginEnabled(pluginId, newState);
                if (!newState && LiveActivityManager.getCurrentActivity() != null &&
                        pluginId.equals(LiveActivityManager.getCurrentActivity().getPluginId())) {
                    LiveActivityManager.dismissActivity(LiveActivityManager.getCurrentActivity().getId());
                }
                return true;
            }
            y += pRowH + 6;
        }
        return false;
    }

    private boolean handleSettingsTabClick(Layout l, int y, double mouseX, double mouseY) {
        ModConfig cfg = ModConfig.get();
        y += 26;
        int rowH = 40;

        if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH)) {
            cfg.enabled = !cfg.enabled;
            cfg.save();
            syncTouchBarPreview();
            return true;
        }
        y += rowH + 6;

        if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH)) {
            this.showEmptySlots = !this.showEmptySlots;
            cfg.showEmptyHotbarSlots = this.showEmptySlots;
            cfg.save();
            syncTouchBarPreview();
            return true;
        }
        y += rowH + 6;

        if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH)) {
            cfg.enableLiveActivities = !cfg.enableLiveActivities;
            cfg.save();
            if (!cfg.enableLiveActivities) {
                LiveActivityManager.dismissAll();
            }
            return true;
        }
        y += rowH + 10;

        if (TouchBarUi.hit(mouseX, mouseY, l.contentX() + l.gridW() - 78, y + 10, 68, 20)) {
            this.activeWidgets.clear();
            this.activeWidgets.addAll(List.of("hotbar", "stats", "perspective", "chat"));
            syncTouchBarPreview();
            return true;
        }
        return false;
    }

    private boolean handleMacroModalClick(double mouseX, double mouseY, MouseButtonEvent event, boolean isDoubleClick) {
        int modalW = Math.min(300, this.width - 24);
        int modalH = 216;
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;
        int fieldW = modalW - 28;

        if (!TouchBarUi.hit(mouseX, mouseY, mx, my, modalW, modalH)) {
            this.showMacroModal = false;
            this.editingMacro = null;
            this.init();
            return true;
        }

        // Scope segmented toggle
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 106, fieldW, 18)) {
            this.selectedMacroScope = (mouseX < mx + 14 + fieldW / 2.0) ? MacroScope.GLOBAL : MacroScope.WORLD_ONLY;
            return true;
        }

        // Icon picker row
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 130, fieldW, 22)) {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new ItemPickerScreen(this, this.selectedMacroIcon, newId -> {
                    this.selectedMacroIcon = newId;
                    this.init();
                }));
            }
            return true;
        }

        // Display mode segmented toggle
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 158, fieldW, 18)) {
            this.selectedMacroIconOnly = mouseX >= mx + 14 + fieldW / 2.0;
            return true;
        }

        // Footer buttons
        int btnY = my + modalH - 28;
        int btnW = (fieldW - 8) / 2;
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, btnY, btnW, 20)) {
            this.showMacroModal = false;
            this.editingMacro = null;
            this.init();
            return true;
        }
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20)) {
            submitMacroModal();
            return true;
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    private boolean handleMenuModalClick(double mouseX, double mouseY, MouseButtonEvent event, boolean isDoubleClick) {
        int modalW = Math.min(300, this.width - 24);
        int modalH = 178;
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;
        int fieldW = modalW - 28;

        if (!TouchBarUi.hit(mouseX, mouseY, mx, my, modalW, modalH)) {
            this.showMenuModal = false;
            this.editingMenu = null;
            this.init();
            return true;
        }

        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 68, fieldW, 22)) {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new ItemPickerScreen(this, this.selectedMenuIcon, newId -> {
                    this.selectedMenuIcon = newId;
                    this.init();
                }));
            }
            return true;
        }

        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 98, fieldW, 18)) {
            this.selectedMenuIconOnly = mouseX >= mx + 14 + fieldW / 2.0;
            return true;
        }

        int btnY = my + modalH - 28;
        int btnW = (fieldW - 8) / 2;
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, btnY, btnW, 20)) {
            this.showMenuModal = false;
            this.editingMenu = null;
            this.init();
            return true;
        }
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20)) {
            submitMenuModal();
            return true;
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    private void submitMacroModal() {
        String name = (this.macroNameInput != null ? this.macroNameInput.getValue() : this.draftMacroName).trim();
        String cmd = (this.macroCommandInput != null ? this.macroCommandInput.getValue() : this.draftMacroCommand).trim();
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
    }

    private void submitMenuModal() {
        String name = (this.menuNameInput != null ? this.menuNameInput.getValue() : this.draftMenuName).trim();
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
    }

    private void createPresetMenu(String name, String iconItemId, List<String> widgetIds) {
        ModConfig cfg = ModConfig.get();
        MenuEntry newMenu = new MenuEntry(name, iconItemId, false);
        newMenu.activeWidgetIds.addAll(widgetIds);
        cfg.menus.add(newMenu);
        this.activeWidgets.add("menu:" + newMenu.id);
        cfg.save();
        syncTouchBarPreview();
    }

    private void startDrag(String widgetId, int sourceIndex, double mouseX, double mouseY) {
        this.draggingWidgetId = widgetId;
        this.draggingSourceIndex = sourceIndex;
        this.dragX = mouseX;
        this.dragY = mouseY;
        this.dragStartX = mouseX;
        this.dragStartY = mouseY;
        this.hasDraggedDistance = false;
        this.setDragging(true);
    }

    private void updateScrollbarDrag(double mouseY, int sbY, int sbH) {
        if (this.maxContentScrollY <= 0 || sbH <= 0) return;
        double rel = Math.max(0.0, Math.min(1.0, (mouseY - sbY) / (double) sbH));
        this.contentScrollY = (int) Math.round(rel * this.maxContentScrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.isDraggingScrollbar) {
            Layout l = computeLayout();
            updateScrollbarDrag(event.y(), l.viewportTop() + 6, Math.max(20, l.viewportH() - 12));
            return true;
        }
        if (this.draggingWidgetId != null) {
            this.dragX = event.x();
            this.dragY = event.y();
            if (Math.hypot(this.dragX - this.dragStartX, this.dragY - this.dragStartY) > 3.0) {
                this.hasDraggedDistance = true;
            }
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.setDragging(false);
        this.isDraggingScrollbar = false;

        if (this.draggingWidgetId != null) {
            double mouseX = event.x();
            double mouseY = event.y();
            Layout l = computeLayout();

            if (!this.hasDraggedDistance) {
                if (this.draggingSourceIndex >= 0 && this.draggingSourceIndex < this.activeWidgets.size()) {
                    this.activeWidgets.remove(this.draggingSourceIndex);
                } else {
                    this.activeWidgets.add(this.draggingWidgetId);
                }
                syncTouchBarPreview();
            } else {
                boolean droppedInBar = mouseY >= l.barY() - 15 && mouseY <= l.barY() + l.barH() + 15 &&
                        mouseX >= l.barX() - 15 && mouseX <= l.barX() + l.barW() + 15;
                if (droppedInBar) {
                    ItemStack[] demoStacks = TouchBarManager.getDemoOrPlayerHotbar(this.minecraft);
                    BarStripGeometry geom = computeBarStripGeometry(l, demoStacks);
                    int targetIdx = computeDropIndex(geom, mouseX);
                    if (this.draggingSourceIndex >= 0 && this.draggingSourceIndex < this.activeWidgets.size()) {
                        this.activeWidgets.remove(this.draggingSourceIndex);
                    }
                    targetIdx = Math.max(0, Math.min(this.activeWidgets.size(), targetIdx));
                    this.activeWidgets.add(targetIdx, this.draggingWidgetId);
                    syncTouchBarPreview();
                } else if (this.draggingSourceIndex >= 0 && this.draggingSourceIndex < this.activeWidgets.size()) {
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
            return "None";
        }
        ItemStack stack = getItemStackFromId(idStr, null);
        if (!stack.isEmpty()) {
            return stack.getHoverName().getString();
        }
        return idStr.contains(":") ? idStr.substring(idStr.indexOf(':') + 1) : idStr;
    }

    private String getWidgetShortName(String id) {
        if ("hotbar".equalsIgnoreCase(id)) return "Hotbar";
        if ("stats".equalsIgnoreCase(id)) return "Status HUD";
        if ("perspective".equalsIgnoreCase(id)) return "Perspective";
        if ("chat".equalsIgnoreCase(id)) return "Chat";
        if (id.startsWith("macro:")) {
            MacroEntry m = ModConfig.get().getMacroById(id.substring("macro:".length()));
            return m != null ? m.name : "Macro";
        }
        if (id.startsWith("menu:")) {
            MenuEntry m = ModConfig.get().getMenuById(id.substring("menu:".length()));
            return m != null ? m.name : "Menu";
        }
        if (id.startsWith("litematica:")) {
            LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
            return action != null ? action.displayName() : "Litematica";
        }
        if (id.startsWith("debug:")) {
            VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
            return action != null ? action.touchBarLabel() : "Debug";
        }
        if (id.startsWith("fn:")) {
            VirtualKeyManager.FnKeyAction action = VirtualKeyManager.getFnKeyActionByWidgetId(id);
            return action != null ? action.label() : "FN";
        }
        return id;
    }

    private String getWidgetTooltip(String id) {
        if (id.startsWith("macro:")) {
            MacroEntry m = ModConfig.get().getMacroById(id.substring("macro:".length()));
            return m != null ? m.name + " (" + m.command + ")" : "Macro";
        }
        if (id.startsWith("menu:")) {
            MenuEntry m = ModConfig.get().getMenuById(id.substring("menu:".length()));
            return m != null ? "Sub-Menu: " + m.name : "Sub-Menu";
        }
        return getWidgetShortName(id);
    }
}
