package com.timi2506.minecrafttouchbar.client.gui;

import com.timi2506.minecrafttouchbar.api.MinecraftTouchBarPlugin;
import com.timi2506.minecrafttouchbar.api.TouchBarAPI;
import com.timi2506.minecrafttouchbar.api.TouchBarControl;
import com.timi2506.minecrafttouchbar.api.TouchBarControlKind;
import com.timi2506.minecrafttouchbar.api.TouchBarControlOption;
import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.config.BuiltInWidgetSettings;
import com.timi2506.minecrafttouchbar.client.config.LabelStyle;
import com.timi2506.minecrafttouchbar.client.config.MacroEntry;
import com.timi2506.minecrafttouchbar.client.config.MacroScope;
import com.timi2506.minecrafttouchbar.client.config.MenuEntry;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.config.ProfileEntry;
import com.timi2506.minecrafttouchbar.client.integration.LitematicaIntegration;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.AdvancementLiveActivityPlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.HypixelPartyInvitePlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.TpaRequestPlugin;
import com.timi2506.minecrafttouchbar.client.plugin.CustomControlRegistry;
import com.timi2506.minecrafttouchbar.client.touchbar.ItemTextureResolver;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarBridge;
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Adaptive, Hotwire-styled configuration screen for MinecraftTouchBar.
 */
public class TouchBarConfigScreen extends TouchBarScreen {
    private enum Tab {
        WIDGETS("Widgets", false),
        MENUS("Menus", false),
        MACROS("Macros", false),
        DEBUG("Debug", false),
        MOD("Mod", false),
        PROFILES("Profiles", true),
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

    private record SidebarModEntry(
            String key,
            String modId,
            String modName,
            int count,
            boolean builtInLitematica,
            CustomControlRegistry.ModControlGroup group,
            ItemStack fallbackItem,
            byte[] fallbackPng
    ) {
    }

    private final Screen parent;
    private final List<String> activeWidgets = new ArrayList<>();
    private boolean showEmptySlots;
    private String editingMenuId = null;

    private Tab currentTab = Tab.WIDGETS;
    private String selectedModKey = null;
    private int contentScrollY = 0;
    private int maxContentScrollY = 0;
    private boolean isDraggingScrollbar = false;
    private int sidebarScrollY = 0;
    private int maxSidebarScrollY = 0;
    private boolean isDraggingSidebarScrollbar = false;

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
    private LabelStyle selectedMacroLabelStyle = LabelStyle.ICON_TEXT;
    private EditBox macroNameInput;
    private EditBox macroCommandInput;

    // Menu Modal State
    private boolean showMenuModal = false;
    private MenuEntry editingMenu = null;
    private String draftMenuName = "Menu";
    private String selectedMenuIcon = "minecraft:chest";
    private LabelStyle selectedMenuLabelStyle = LabelStyle.ICON_TEXT;
    private EditBox menuNameInput;

    // Unified Per-Item Settings Modal State
    private boolean showItemSettingsModal = false;
    private String itemSettingsKey = "";
    private String itemSettingsTitle = "";
    private ItemStack itemSettingsIcon = ItemStack.EMPTY;
    private List<TouchBarControlOption> itemSettingsOptions = List.of();
    private Function<Screen, Screen> itemSettingsCustomScreen = null;
    private boolean itemSettingsIsBuiltIn = false;
    private final Map<String, EditBox> itemSettingsTextInputs = new LinkedHashMap<>();

    // Profile Modal State
    private String editingProfileId = "default";
    private boolean showProfileModal = false;
    private ProfileEntry editingProfileEntry = null;
    private EditBox profileNameInput;
    private EditBox profileServersInput;
    private String draftProfileName = "";
    private String draftProfileServers = "";
    private String draftProfileAlignment = "";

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
        ProfileEntry eff = cfg.getEffectiveProfile(ModConfig.getCurrentWorldOrServer());
        this.editingProfileId = (eff != null) ? eff.id : cfg.selectedProfileId;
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
                ProfileEntry p = cfg.getProfileById(this.editingProfileId);
                if (p != null) {
                    this.activeWidgets.addAll(p.activeWidgetIds);
                } else {
                    this.activeWidgets.addAll(cfg.activeWidgetIds);
                }
            }
        } else {
            ProfileEntry p = cfg.getProfileById(this.editingProfileId);
            if (p == null) {
                p = cfg.getSelectedProfile();
                if (p != null) {
                    this.editingProfileId = p.id;
                }
            }
            if (p != null) {
                this.activeWidgets.addAll(p.activeWidgetIds);
            } else {
                this.activeWidgets.addAll(cfg.activeWidgetIds);
            }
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
            ProfileEntry p = cfg.getProfileById(this.editingProfileId);
            if (p != null) {
                p.activeWidgetIds = new ArrayList<>(this.activeWidgets);
            }
            cfg.syncLegacyActiveWidgets();
            cfg.showEmptyHotbarSlots = this.showEmptySlots;
        }
        cfg.save();
    }

    public void syncPreviewFromManager() {
        syncTouchBarPreview();
    }

    private void syncTouchBarPreview() {
        String alignOverride = null;
        if (this.editingMenuId == null) {
            ProfileEntry p = ModConfig.get().getProfileById(this.editingProfileId);
            if (p != null && p.touchBarAlignment != null && !p.touchBarAlignment.isBlank()) {
                alignOverride = p.touchBarAlignment;
            }
        }
        TouchBarManager.syncPreview(this.activeWidgets, this.showEmptySlots, this.editingMenuId != null, alignOverride);
    }

    private void saveAndClose() {
        TouchBarBridge.setPreviewWindowVisible(false);
        saveCurrentWidgetsToConfig();
        TouchBarManager.syncLayout();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    @Override
    public void removed() {
        TouchBarBridge.setPreviewWindowVisible(false);
        super.removed();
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
        if (this.editingMenuId == null) {
            tabs.add(Tab.PROFILES);
        }
        return tabs;
    }

    private List<SidebarModEntry> getSidebarModEntries() {
        List<SidebarModEntry> entries = new ArrayList<>();
        if (LitematicaIntegration.isInstalled()) {
            entries.add(new SidebarModEntry(
                    "litematica",
                    "litematica",
                    "Litematica",
                    LitematicaIntegration.getActions().size(),
                    true,
                    null,
                    McCompat.createItemStack(Items.STICK),
                    null
            ));
        }
        for (CustomControlRegistry.ModControlGroup group : CustomControlRegistry.getEnabledModGroups()) {
            ItemStack fallbackItem = ItemStack.EMPTY;
            byte[] fallbackPng = null;
            for (TouchBarControl ctrl : group.controls()) {
                if (fallbackPng == null && ctrl.getIconPng() != null && ctrl.getIconPng().length > 0) {
                    fallbackPng = ctrl.getIconPng();
                }
                if (fallbackItem.isEmpty() && ctrl.getPreviewItem() != null && !ctrl.getPreviewItem().isEmpty()) {
                    fallbackItem = ctrl.getPreviewItem();
                }
            }
            if (fallbackPng == null && fallbackItem.isEmpty() && !group.presetMenus().isEmpty()) {
                fallbackPng = ItemTextureResolver.getItemTextureById(group.presetMenus().get(0).iconItemId());
            }
            int count = !group.controls().isEmpty() ? group.controls().size() : group.presetMenus().size();
            String key = group.modId().equals("litematica") ? "plugin:litematica" : group.modId();
            entries.add(new SidebarModEntry(
                    key,
                    group.modId(),
                    group.modName(),
                    count,
                    false,
                    group,
                    fallbackItem,
                    fallbackPng
            ));
        }
        return entries;
    }

    private SidebarModEntry getSelectedModEntry() {
        if (this.selectedModKey == null) return null;
        for (SidebarModEntry entry : getSidebarModEntries()) {
            if (this.selectedModKey.equals(entry.key())) {
                return entry;
            }
        }
        return null;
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
        if (this.currentTab == Tab.MOD && getSelectedModEntry() == null) {
            this.currentTab = Tab.WIDGETS;
            this.selectedModKey = null;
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
        } else if (this.showItemSettingsModal) {
            this.itemSettingsTextInputs.clear();
            int modalW = Math.min(320, this.width - 24);
            int modalH = computeItemSettingsModalHeight();
            int modalX = (this.width - modalW) / 2;
            int modalY = (this.height - modalH) / 2;
            int rowY = modalY + 34;

            for (TouchBarControlOption opt : this.itemSettingsOptions) {
                if (opt.getType() == TouchBarControlOption.OptionType.STRING) {
                    EditBox box = new EditBox(this.font, modalX + 18, rowY + 24, modalW - 36, 12, Component.literal(opt.getLabel()));
                    box.setBordered(false);
                    box.setTextColor(TouchBarUi.TEXT);
                    box.setMaxLength(64);
                    Object curVal = getItemSettingsValue(opt);
                    box.setValue(curVal != null ? curVal.toString() : opt.getDefaultString());
                    box.setResponder(s -> setItemSettingsValue(opt, s));
                    this.addRenderableWidget(box);
                    this.itemSettingsTextInputs.put(opt.getKey(), box);
                    rowY += 46;
                } else {
                    rowY += 42;
                }
            }
        } else if (this.showProfileModal) {
            int modalW = Math.min(320, this.width - 24);
            int modalH = 224;
            int modalX = (this.width - modalW) / 2;
            int modalY = (this.height - modalH) / 2;

            this.profileNameInput = new EditBox(this.font, modalX + 18, modalY + 46, modalW - 36, 12, Component.literal("Profile Name"));
            this.profileNameInput.setBordered(false);
            this.profileNameInput.setTextColor(TouchBarUi.TEXT);
            this.profileNameInput.setMaxLength(24);
            this.profileNameInput.setValue(this.draftProfileName);
            this.profileNameInput.setResponder(s -> this.draftProfileName = s);
            this.addRenderableWidget(this.profileNameInput);

            this.profileServersInput = new EditBox(this.font, modalX + 18, modalY + 84, modalW - 36, 12, Component.literal("Auto-Apply Servers"));
            this.profileServersInput.setBordered(false);
            this.profileServersInput.setTextColor(TouchBarUi.TEXT);
            this.profileServersInput.setMaxLength(256);
            this.profileServersInput.setValue(this.draftProfileServers);
            this.profileServersInput.setResponder(s -> this.draftProfileServers = s);
            this.addRenderableWidget(this.profileServersInput);

            this.setInitialFocus(this.profileNameInput);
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
            if (this.showItemSettingsModal) {
                this.showItemSettingsModal = false;
                this.itemSettingsTextInputs.clear();
                this.init();
                return true;
            }
            if (this.showProfileModal) {
                this.showProfileModal = false;
                this.editingProfileEntry = null;
                this.init();
                return true;
            }
            if (this.editingMenuId != null) {
                exitSubMenuMode();
                return true;
            }
        }
        if (McCompat.isEnterKey(event)) {
            if (this.showMacroModal) {
                submitMacroModal();
                return true;
            }
            if (this.showMenuModal) {
                submitMenuModal();
                return true;
            }
            if (this.showItemSettingsModal) {
                this.showItemSettingsModal = false;
                this.itemSettingsTextInputs.clear();
                this.init();
                return true;
            }
            if (this.showProfileModal) {
                submitProfileModal();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected void renderTouchBarScreen(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        this.pendingTooltip = null;
        Layout l = computeLayout();
        boolean modalOpen = this.showMacroModal || this.showMenuModal || this.showItemSettingsModal;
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
        } else if (this.showItemSettingsModal) {
            renderItemSettingsModal(extractor, mouseX, mouseY);
        } else if (this.showProfileModal) {
            renderProfileModal(extractor, mouseX, mouseY);
        }
    }

    @Override
    protected void renderTouchBarOverlay(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        boolean modalOpen = this.showMacroModal || this.showMenuModal || this.showItemSettingsModal || this.showProfileModal;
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

            if (TouchBarBridge.isSupported()) {
                boolean previewOpen = TouchBarBridge.isPreviewWindowVisible();
                String prevLabel = previewOpen ? "Hide Preview" : "Show Preview";
                int prevW = Math.max(76, this.font.width(prevLabel) + 14);
                rightCursor -= (prevW + 6);
                boolean prevHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, prevW, 20);
                TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, prevW, 20, prevLabel, prevHover, previewOpen, false);
            }
        } else {
            int doneW = 92;
            rightCursor -= doneW;
            boolean doneHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, doneW, 20);
            TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, doneW, 20, "Save Sub-Menu", doneHover, true, false);

            if (TouchBarBridge.isSupported()) {
                boolean previewOpen = TouchBarBridge.isPreviewWindowVisible();
                String prevLabel = previewOpen ? "Hide Preview" : "Show Preview";
                int prevW = Math.max(76, this.font.width(prevLabel) + 14);
                rightCursor -= (prevW + 6);
                boolean prevHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, prevW, 20);
                TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, prevW, 20, prevLabel, prevHover, previewOpen, false);
            }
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
        int footerH = (this.editingMenuId == null) ? 36 : 22;
        int scrollTop = ry;
        int scrollBottom = ry + rh - footerH;
        int scrollViewportH = Math.max(24, scrollBottom - scrollTop);

        extractor.fill(rx, ry, rx + rw, ry + rh, TouchBarUi.SIDEBAR);
        extractor.fill(rx + rw, ry, rx + rw + 1, ry + rh, TouchBarUi.HAIRLINE);

        List<Tab> tabs = getVisibleTabs();
        List<SidebarModEntry> modEntries = getSidebarModEntries();

        extractor.enableScissor(rx, scrollTop, rx + rw, scrollBottom);
        int scissoredMouseY = (mouseY >= scrollTop && mouseY < scrollBottom) ? mouseY : -10000;
        int y = scrollTop + 8 - this.sidebarScrollY;
        int itemX = rx + 6;
        int itemW = rw - 12 - (this.maxSidebarScrollY > 0 ? 5 : 0);
        boolean drewDivider = false;

        for (Tab tab : tabs) {
            if (tab.mainOnly && !drewDivider) {
                extractor.fill(rx + 10, y + 3, rx + rw - 10, y + 4, TouchBarUi.HAIRLINE);
                y += 10;
                drewDivider = true;
            }
            int itemH = 22;
            boolean hovered = TouchBarUi.hit(mouseX, scissoredMouseY, itemX, y, itemW, itemH);
            boolean selected = (this.currentTab == tab);
            TouchBarUi.drawNavItem(extractor, this.font, itemX, y, itemW, itemH, tab.label, getTabBadge(tab), selected, hovered, TouchBarUi.ACCENT);
            y += itemH + 3;
        }

        if (!modEntries.isEmpty()) {
            y += 3;
            extractor.fill(rx + 10, y, rx + rw - 10, y + 1, TouchBarUi.HAIRLINE);
            y += 6;
            extractor.text(this.font, "MODS", rx + 10, y, TouchBarUi.TEXT_FAINT);
            y += 12;

            for (SidebarModEntry entry : modEntries) {
                int itemH = 22;
                boolean hovered = TouchBarUi.hit(mouseX, scissoredMouseY, itemX, y, itemW, itemH);
                boolean selected = (this.currentTab == Tab.MOD && entry.key().equals(this.selectedModKey));
                int iconX = itemX + 7;
                int iconY = y + 5;
                TouchBarUi.drawNavItemWithIcon(
                        extractor, this.font, itemX, y, itemW, itemH,
                        entry.modName(), String.valueOf(entry.count()),
                        selected, hovered, TouchBarUi.ACCENT, 12,
                        () -> ModIconCache.drawModIcon(extractor, this.font, iconX, iconY, 12,
                                entry.modId(), entry.modName(), entry.fallbackItem(), entry.fallbackPng())
                );
                y += itemH + 3;
            }
        }

        int totalContentH = (y + this.sidebarScrollY) - scrollTop + 6;
        this.maxSidebarScrollY = Math.max(0, totalContentH - scrollViewportH);
        if (this.sidebarScrollY > this.maxSidebarScrollY) {
            this.sidebarScrollY = this.maxSidebarScrollY;
        }
        extractor.disableScissor();

        if (this.maxSidebarScrollY > 0) {
            int sbX = rx + rw - 5;
            int sbY = scrollTop + 4;
            int sbH = Math.max(16, scrollViewportH - 8);
            boolean sbHover = this.isDraggingSidebarScrollbar || TouchBarUi.hit(mouseX, mouseY, sbX - 2, sbY, 7, sbH);
            TouchBarUi.drawScrollbar(extractor, sbX, sbY, sbH, this.sidebarScrollY, this.maxSidebarScrollY, totalContentH, scrollViewportH, sbHover);
        }

        // Pinned bottom footer (outside scrollview)
        extractor.fill(rx, scrollBottom, rx + rw, scrollBottom + 1, TouchBarUi.HAIRLINE);
        if (this.editingMenuId == null) {
            int setX = rx + 6;
            int setY = scrollBottom + 6;
            int setW = rw - 12;
            int setH = 24;
            boolean setHover = TouchBarUi.hit(mouseX, mouseY, setX, setY, setW, setH);
            boolean setSelected = (this.currentTab == Tab.SETTINGS);
            int cogCol = setSelected ? TouchBarUi.ACCENT : (setHover ? TouchBarUi.TEXT : TouchBarUi.TEXT_DIM);
            TouchBarUi.drawNavItemWithIcon(
                    extractor, this.font, setX, setY, setW, setH,
                    "Settings", "", setSelected, setHover, TouchBarUi.ACCENT, 12,
                    () -> TouchBarUi.drawSmallCog(extractor, setX + 7, setY + 6, cogCol)
            );
        } else {
            extractor.text(this.font, "Editing Sub-Menu", rx + 10, scrollBottom + 7, TouchBarUi.TEXT_FAINT);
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
        List<SidebarModEntry> modEntries = getSidebarModEntries();
        int count = Math.max(1, tabs.size() + modEntries.size() + (this.editingMenuId == null ? 1 : 0));
        int tabW = Math.max(28, (tw - 8) / count);
        int curX = tx + 4;

        for (Tab tab : tabs) {
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th - 1);
            boolean selected = (this.currentTab == tab);
            TouchBarUi.drawTopTab(extractor, this.font, curX, ty, tabW, th - 1, tab.label, selected, hovered, TouchBarUi.ACCENT);
            curX += tabW;
        }
        for (SidebarModEntry entry : modEntries) {
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th - 1);
            boolean selected = (this.currentTab == Tab.MOD && entry.key().equals(this.selectedModKey));
            TouchBarUi.drawTopTab(extractor, this.font, curX, ty, tabW, th - 1, entry.modName(), selected, hovered, TouchBarUi.ACCENT);
            curX += tabW;
        }
        if (this.editingMenuId == null) {
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th - 1);
            boolean selected = (this.currentTab == Tab.SETTINGS);
            TouchBarUi.drawTopTab(extractor, this.font, curX, ty, tabW, th - 1, "Settings", selected, hovered, TouchBarUi.ACCENT);
        }
    }

    private String getTabBadge(Tab tab) {
        ModConfig cfg = ModConfig.get();
        return switch (tab) {
            case WIDGETS -> "5";
            case MENUS -> String.valueOf(cfg.menus.size());
            case MACROS -> String.valueOf(cfg.macros.size());
            case DEBUG -> String.valueOf(VirtualKeyManager.getDebugActions().size());
            case MOD -> "";
            case PROFILES -> String.valueOf(cfg.profiles.size());
            case SETTINGS -> "";
        };
    }

    private BarStripGeometry computeBarStripGeometry(Layout l, ItemStack[] demoStacks) {
        int closeBtnW = (this.editingMenuId != null) ? 32 : 0;
        int innerPad = 6;
        int itemGap = 3;
        List<LiveActivityManager.ActiveEntry> minimized = LiveActivityManager.getMinimizedEntries();
        int trayW = (this.editingMenuId == null && !minimized.isEmpty())
                ? LiveActivitiesScreen.getMinimizedTrayWidth(this.font, minimized) + 4
                : 0;
        int availableW = Math.max(40, l.barW() - innerPad * 2 - closeBtnW - (closeBtnW > 0 ? 4 : 0) - trayW);

        int count = this.activeWidgets.size();
        int totalGapW = Math.max(0, count - 1) * itemGap;
        int availableItemsW = Math.max(24, availableW - totalGapW);

        int[] itemWidths = new int[count];
        int totalDesiredW = 0;
        for (int i = 0; i < count; i++) {
            itemWidths[i] = getWidgetDesiredWidth(this.activeWidgets.get(i), demoStacks);
            totalDesiredW += itemWidths[i];
        }

        float scale = 1.0f;
        if (totalDesiredW > availableItemsW && totalDesiredW > 0) {
            scale = (float) availableItemsW / (float) totalDesiredW;
        }

        int totalActualW = totalGapW;
        for (int i = 0; i < count; i++) {
            itemWidths[i] = Math.max(22, (int) (itemWidths[i] * scale));
            totalActualW += itemWidths[i];
        }

        ProfileEntry activeProfile = (this.editingMenuId == null) ? ModConfig.get().getProfileById(this.editingProfileId) : null;
        String align = (activeProfile != null && activeProfile.touchBarAlignment != null && !activeProfile.touchBarAlignment.isBlank())
                ? activeProfile.touchBarAlignment
                : ModConfig.get().touchBarAlignment;
        boolean centered = "center".equalsIgnoreCase(align);
        int extraOffset = centered ? Math.max(0, (availableW - totalActualW) / 2) : 0;
        int startX = l.barX() + innerPad + closeBtnW + (closeBtnW > 0 ? 4 : 0) + extraOffset;
        return new BarStripGeometry(closeBtnW, availableW, startX, itemWidths);
    }

    private void renderPreviewDock(GuiGraphicsExtractor extractor, Layout l, int mouseX, int mouseY) {
        int headerY = l.workY() + 8;
        ProfileEntry activeProfile = (this.editingMenuId == null) ? ModConfig.get().getProfileById(this.editingProfileId) : null;
        String label = this.editingMenuId != null
                ? "Sub-Menu Layout (Leftmost button closes menu)"
                : "Touch Bar Layout" + (activeProfile != null ? " — " + activeProfile.name : "");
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

        List<LiveActivityManager.ActiveEntry> minimized = LiveActivityManager.getMinimizedEntries();
        if (this.editingMenuId == null && !minimized.isEmpty()) {
            LiveActivitiesScreen.renderMinimizedTrayPreview(
                    extractor, this.font, l.barX() + 1, l.barY() + 1, l.barW() - 2, l.barH() - 2,
                    mouseX, mouseY, minimized
            );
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

            curX += itemW + 3;
        }

        if (isHoveringBar && dropIdx == count) {
            extractor.fill(curX - 2, l.barY() + 2, curX, l.barY() + l.barH() - 2, TouchBarUi.ACCENT_ROSE);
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
            curX += geom.itemWidths()[i] + 3;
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
            case MOD -> renderModTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
            case PROFILES -> renderProfilesTab(extractor, l, startY, scissoredMouseX, scissoredMouseY);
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

        String[] ids = {"hotbar", "stats", "perspective", "chat", "settings"};
        String[] titles = {"Hotbar", "Status HUD", "Perspective", "Chat", "TouchBar Settings"};
        String[] descs = {"9-slot item bar", "Health, food & armor", "Cycle camera view", "Open chat input", "Open Touch Bar settings"};
        Item[] icons = {Items.CRAFTING_TABLE, Items.GOLDEN_APPLE, Items.SPYGLASS, Items.WRITABLE_BOOK, Items.COMPARATOR};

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
            extractor.fakeItem(McCompat.createItemStack(icons[i]), cx + 14, cy + (cardH - 16) / 2);

            int addSize = 18;
            int addX = cx + cardW - addSize - 8;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            int cogX = addX - addSize - 4;
            boolean cogHover = TouchBarUi.hit(mouseX, mouseY, cogX, addY, addSize, addSize);
            TouchBarUi.drawCogButton(extractor, cogX, addY, addSize, cogHover);
            if (cogHover) {
                this.pendingTooltip = "Configure " + titles[i];
            }

            int textX = cx + 35;
            int maxTextW = Math.max(24, cogX - textX - 6);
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
                    + " · " + m.getLabelStyle().displayName();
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

            extractor.fakeItem(McCompat.createItemStack(action.previewItem()), cx + 7, cy + (cardH - 16) / 2);

            int addSize = 18;
            int addX = cx + cardW - addSize - 7;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            int cogX = addX - addSize - 4;
            boolean cogHover = TouchBarUi.hit(mouseX, mouseY, cogX, addY, addSize, addSize);
            TouchBarUi.drawCogButton(extractor, cogX, addY, addSize, cogHover);
            if (cogHover) {
                this.pendingTooltip = "Configure " + action.displayName();
            }

            int textX = cx + 27;
            int maxTextW = Math.max(20, cogX - textX - 5);
            extractor.text(this.font, TouchBarUi.clipText(this.font, action.displayName(), maxTextW), textX, cy + 9, TouchBarUi.TEXT);
            extractor.text(this.font, TouchBarUi.clipText(this.font, action.touchBarLabel(), maxTextW), textX, cy + 23,
                    inBar ? TouchBarUi.GOOD : TouchBarUi.TEXT_DIM);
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

            extractor.fakeItem(McCompat.createItemStack(action.previewItem()), cx + 7, cy + (cardH - 16) / 2);

            int addSize = 18;
            int addX = cx + cardW - addSize - 7;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            int cogX = addX - addSize - 4;
            boolean cogHover = TouchBarUi.hit(mouseX, mouseY, cogX, addY, addSize, addSize);
            TouchBarUi.drawCogButton(extractor, cogX, addY, addSize, cogHover);
            if (cogHover) {
                this.pendingTooltip = "Configure " + action.displayName();
            }

            int textX = cx + 27;
            int maxTextW = Math.max(20, cogX - textX - 5);
            extractor.text(this.font, TouchBarUi.clipText(this.font, action.displayName(), maxTextW), textX, cy + 9, TouchBarUi.TEXT);
            extractor.text(this.font, inBar ? "In Bar" : action.touchBarLabel(), textX, cy + 23,
                    inBar ? TouchBarUi.GOOD : TouchBarUi.TEXT_DIM);
        }

        int rows = (int) Math.ceil(actions.size() / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderModTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        SidebarModEntry entry = getSelectedModEntry();
        if (entry == null) {
            TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), 40, TouchBarUi.SURFACE, TouchBarUi.BORDER);
            extractor.centeredText(this.font, "Select a mod from the sidebar.", l.contentX() + l.gridW() / 2, y + 16, TouchBarUi.TEXT_DIM);
            return y + 40;
        }
        if (entry.builtInLitematica()) {
            return renderLitematicaTab(extractor, l, y, mouseX, mouseY);
        }

        CustomControlRegistry.ModControlGroup group = entry.group();
        y = renderSectionHeader(extractor, l, y, entry.modName(),
                "Custom Touch Bar controls provided by " + entry.modName(), null, mouseX, mouseY, false);

        List<CustomControlRegistry.PresetMenu> presets = group != null ? group.presetMenus() : List.of();
        if (!presets.isEmpty()) {
            int pGap = 6;
            int pCols = Math.max(1, (l.gridW() + pGap) / (150 + pGap));
            int pW = (l.gridW() - pGap * (pCols - 1)) / pCols;
            int pH = 20;
            for (int i = 0; i < presets.size(); i++) {
                CustomControlRegistry.PresetMenu preset = presets.get(i);
                int col = i % pCols;
                int row = i / pCols;
                int bx = l.contentX() + col * (pW + pGap);
                int by = y + row * (pH + pGap);
                boolean hover = TouchBarUi.hit(mouseX, mouseY, bx, by, pW, pH);
                TouchBarUi.drawButton(extractor, this.font, bx, by, pW, pH, "+ Menu: " + preset.name(), hover, false, false);
            }
            int pRows = (int) Math.ceil(presets.size() / (double) pCols);
            y += pRows * (pH + pGap) + 6;
        }

        List<TouchBarControl> controls = group != null ? group.controls() : List.of();
        if (controls.isEmpty()) {
            if (presets.isEmpty()) {
                TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), 40, TouchBarUi.SURFACE, TouchBarUi.BORDER);
                extractor.centeredText(this.font, "No custom plugin controls registered.", l.contentX() + l.gridW() / 2, y + 16, TouchBarUi.TEXT_DIM);
                return y + 40;
            }
            return y - 6;
        }

        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (164 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 44;

        for (int i = 0; i < controls.size(); i++) {
            TouchBarControl ctrl = controls.get(i);
            String widgetId = ctrl.getWidgetId();
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);

            boolean inBar = this.activeWidgets.contains(widgetId);
            boolean hovered = TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH);
            TouchBarUi.drawCard(extractor, cx, cy, cardW, cardH, hovered, inBar);

            TouchBarUi.drawDragGrip(extractor, cx + 6, cy + (cardH - 7) / 2, hovered ? TouchBarUi.TEXT_DIM : TouchBarUi.TEXT_FAINT);
            int textX = cx + 14;
            ItemStack icon = ctrl.getPreviewItem();
            if (icon != null && !icon.isEmpty()) {
                extractor.fakeItem(icon, cx + 14, cy + (cardH - 16) / 2);
                textX = cx + 34;
            }

            int addSize = 18;
            int addX = cx + cardW - addSize - 8;
            int addY = cy + (cardH - addSize) / 2;
            boolean addHover = TouchBarUi.hit(mouseX, mouseY, addX, addY, addSize, addSize);
            TouchBarUi.drawIconButton(extractor, this.font, addX, addY, addSize, "+", addHover, TouchBarUi.ACCENT);

            int cogX = addX - addSize - 4;
            boolean cogHover = TouchBarUi.hit(mouseX, mouseY, cogX, addY, addSize, addSize);
            TouchBarUi.drawCogButton(extractor, cogX, addY, addSize, cogHover);
            if (cogHover) {
                this.pendingTooltip = "Configure " + ctrl.getDisplayName();
            }
            int rightEdge = cogX;

            int maxTextW = Math.max(20, rightEdge - textX - 6);
            extractor.text(this.font, TouchBarUi.clipText(this.font, ctrl.getLabel(), maxTextW), textX, cy + 10, TouchBarUi.TEXT);
            String kindLabel = switch (ctrl.getKind()) {
                case BUTTON -> "Button";
                case TOGGLE -> "Toggle";
                case HOLD_KEY -> "Hold Key";
                case STATUS_BADGE -> "Status";
            };
            String sub = inBar ? "In Bar • " + kindLabel : kindLabel;
            extractor.text(this.font, TouchBarUi.clipText(this.font, sub, maxTextW), textX, cy + 24,
                    inBar ? TouchBarUi.GOOD : TouchBarUi.TEXT_DIM);
        }

        int rows = (int) Math.ceil(controls.size() / (double) cols);
        return y + rows * (cardH + gap) - gap;
    }

    private int renderSettingsTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Settings", "General Touch Bar behavior (per-item options are under the cog on each widget)", null, mouseX, mouseY, false);

        ModConfig cfg = ModConfig.get();
        int rowH = 40;

        y = renderSettingToggleRow(extractor, l, y, rowH, "Enable Touch Bar",
                "Show Minecraft widgets on your MacBook Touch Bar while in-game", cfg.enabled, mouseX, mouseY);
        y += 6;

        // Touch Bar Alignment Row (Left / Center)
        boolean alignCardHover = TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH);
        TouchBarUi.drawCard(extractor, l.contentX(), y, l.gridW(), rowH, alignCardHover, false);
        extractor.text(this.font, "Touch Bar Alignment", l.contentX() + 10, y + 8, TouchBarUi.TEXT);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Align widgets to the left or center of the Touch Bar", l.gridW() - 96),
                l.contentX() + 10, y + 22, TouchBarUi.TEXT_DIM);
        String alignLabel = "center".equalsIgnoreCase(cfg.touchBarAlignment) ? "Center" : "Left";
        int alignBtnW = 64;
        int alignBtnX = l.contentX() + l.gridW() - alignBtnW - 10;
        int alignBtnY = y + 10;
        TouchBarUi.drawButton(extractor, this.font, alignBtnX, alignBtnY, alignBtnW, 20, alignLabel,
                TouchBarUi.hit(mouseX, mouseY, alignBtnX, alignBtnY, alignBtnW, 20), false, false);
        y += rowH + 6;

        y = renderSettingToggleRow(extractor, l, y, rowH, "Enable Debug",
                "Show Live Activity test triggers and debug options", cfg.enableDebug, mouseX, mouseY);
        y += 6;

        // Reset Action Row
        boolean resetHover = TouchBarUi.hit(mouseX, mouseY, l.contentX() + l.gridW() - 78, y + 10, 68, 20);
        TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), rowH, TouchBarUi.SURFACE, TouchBarUi.BORDER);
        extractor.text(this.font, "Reset Main Layout", l.contentX() + 10, y + 8, TouchBarUi.TEXT);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Restore default Hotbar, Status HUD, Perspective, and Chat widgets", l.gridW() - 96),
                l.contentX() + 10, y + 22, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawButton(extractor, this.font, l.contentX() + l.gridW() - 78, y + 10, 68, 20, "Reset", resetHover, false, true);
        y += rowH;

        // Divider before Live Activities & Plugins
        y += 14;
        extractor.fill(l.contentX(), y, l.contentX() + l.gridW(), y + 1, TouchBarUi.HAIRLINE);
        y += 12;

        y = renderSectionHeader(extractor, l, y, "Live Activities & Plugins",
                "Temporary Touch Bar banners for advancements, party invites, and TPA requests", null, mouseX, mouseY, false);

        int liveRowH = 38;
        boolean toggleRowHover = TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), liveRowH);
        TouchBarUi.drawCard(extractor, l.contentX(), y, l.gridW(), liveRowH, toggleRowHover, cfg.enableLiveActivities);
        extractor.text(this.font, "Enable Live Activities", l.contentX() + 10, y + 8, TouchBarUi.TEXT);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Automatically surface event banners over your Touch Bar", l.gridW() - 52),
                l.contentX() + 10, y + 21, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawToggleSwitch(extractor, l.contentX() + l.gridW() - 34, y + (liveRowH - 12) / 2, cfg.enableLiveActivities, toggleRowHover);
        y += liveRowH + 8;

        boolean hasActive = LiveActivityManager.hasActiveActivity();
        if (cfg.enableDebug) {
            String[] testLabels = hasActive
                    ? new String[]{"Test Advancement", "Test Party Invite", "Test TPA", "Test Progress", "Dismiss"}
                    : new String[]{"Test Advancement", "Test Party Invite", "Test TPA", "Test Progress"};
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
        } else if (hasActive) {
            boolean hover = TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), 20);
            TouchBarUi.drawButton(extractor, this.font, l.contentX(), y, l.gridW(), 20, "Dismiss Active Live Activity", hover, false, true);
            y += 26;
        }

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
            int rightReserve = info.getPlugin().hasConfig() ? 76 : 52;
            extractor.text(this.font, TouchBarUi.clipText(this.font, desc, l.gridW() - rightReserve), l.contentX() + 10, y + 22, TouchBarUi.TEXT_DIM);

            if (info.getPlugin().hasConfig()) {
                int cogX = l.contentX() + l.gridW() - 34 - 24;
                int cogY = y + (pRowH - 18) / 2;
                boolean cogHover = TouchBarUi.hit(mouseX, mouseY, cogX, cogY, 18, 18);
                TouchBarUi.drawCogButton(extractor, cogX, cogY, 18, cogHover);
                if (cogHover) {
                    this.pendingTooltip = "Configure " + name;
                }
            }

            TouchBarUi.drawToggleSwitch(extractor, l.contentX() + l.gridW() - 34, y + (pRowH - 12) / 2, enabled, hovered);
            y += pRowH + 6;
        }
        return y - 6;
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
            extractor.fakeItem(McCompat.createItemStack(Items.COMMAND_BLOCK), mx + 18, iconRowY + 3);
        }
        String iconName = this.selectedMacroIcon.isEmpty() ? "Default" : getItemShortName(this.selectedMacroIcon);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Icon: " + iconName, fieldW - 86), mx + 38, iconRowY + 7, TouchBarUi.TEXT);
        extractor.text(this.font, "Choose...", mx + fieldW - 36, iconRowY + 7, iconHover ? TouchBarUi.ACCENT : TouchBarUi.TEXT_DIM);

        // Label Style 3-way selector
        renderLabelStyleSelector(extractor, mx + 14, my + 158, fieldW, this.selectedMacroLabelStyle, mouseX, mouseY);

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

        renderLabelStyleSelector(extractor, mx + 14, my + 98, fieldW, this.selectedMenuLabelStyle, mouseX, mouseY);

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
        } else if ("settings".equalsIgnoreCase(id)) {
            renderSettingsWidgetPreview(extractor, x, y, w, h);
        } else if (id.startsWith("macro:")) {
            renderMacroPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("menu:")) {
            renderMenuPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("litematica:")) {
            renderLitematicaPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("debug:")) {
            renderDebugPreview(extractor, x, y, w, h, id);
        } else if (id.startsWith("plugin:")) {
            renderPluginControlPreview(extractor, x, y, w, h, id);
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
                if (ModConfig.get().hotbarShowItemCounts && stack.getCount() > 1) {
                    String cnt = String.valueOf(stack.getCount());
                    extractor.text(this.font, cnt, curX + slotSize - this.font.width(cnt) - 1, curY + slotSize - 7, TouchBarUi.TEXT);
                }
            }
            curX += slotSize;
        }
    }

    private void renderStatsPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        ModConfig cfg = ModConfig.get();
        float hp = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getHealth() : 20.0f;
        int food = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getFoodData().getFoodLevel() : 20;
        int armor = (this.minecraft != null && this.minecraft.player != null) ? this.minecraft.player.getArmorValue() : 4;

        List<String> parts = new ArrayList<>();
        if (cfg.statsShowHealth) parts.add(String.format("HP %.0f", hp));
        if (cfg.statsShowFood) parts.add(String.valueOf(food));
        if (cfg.statsShowArmor && armor > 0) parts.add(String.valueOf(armor));
        String label = parts.isEmpty() ? "HUD" : String.join(" · ", parts);

        if (w >= 48) {
            extractor.fakeItem(McCompat.createItemStack(Items.GOLDEN_APPLE), x + 4, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, label, w - 24), x + 22, y + (h - 8) / 2, TouchBarUi.TEXT);
        } else {
            extractor.fakeItem(McCompat.createItemStack(Items.GOLDEN_APPLE), x + (w - 16) / 2, y + (h - 16) / 2);
        }
    }

    private void renderPerspectivePreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        ModConfig cfg = ModConfig.get();
        LabelStyle style = cfg.getLabelStyle("perspective", LabelStyle.ICON_TEXT);
        String p = "1st";
        if (this.minecraft != null && this.minecraft.options != null) {
            p = switch (this.minecraft.options.getCameraType()) {
                case FIRST_PERSON -> "1st";
                case THIRD_PERSON_BACK -> "3rd";
                case THIRD_PERSON_FRONT -> "Front";
            };
        }
        renderStyledButtonPreview(extractor, x, y, w, h, style, McCompat.createItemStack(Items.SPYGLASS), p, TouchBarUi.TEXT);
    }

    private void renderChatPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        ModConfig cfg = ModConfig.get();
        LabelStyle style = cfg.getLabelStyle("chat", LabelStyle.ICON_TEXT);
        String label = (cfg.chatLabel == null || cfg.chatLabel.isBlank()) ? "Chat" : cfg.chatLabel;
        renderStyledButtonPreview(extractor, x, y, w, h, style, McCompat.createItemStack(Items.WRITABLE_BOOK), label, TouchBarUi.TEXT);
    }

    private void renderSettingsWidgetPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        ModConfig cfg = ModConfig.get();
        LabelStyle style = cfg.getLabelStyle("settings", LabelStyle.ICON_TEXT);
        String label = (cfg.settingsLabel == null || cfg.settingsLabel.isBlank()) ? "Settings" : cfg.settingsLabel;
        renderStyledButtonPreview(extractor, x, y, w, h, style, McCompat.createItemStack(Items.COMPARATOR), label, TouchBarUi.ACCENT);
    }

    private void renderMacroPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        String mId = id.substring("macro:".length());
        MacroEntry m = ModConfig.get().getMacroById(mId);
        if (m == null) return;

        ItemStack icon = getItemStackFromId(m.iconItemId, Items.COMMAND_BLOCK);
        renderStyledButtonPreview(extractor, x, y, w, h, m.getLabelStyle(), icon, m.name, TouchBarUi.WARN);
    }

    private void renderMenuPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        String menuId = id.substring("menu:".length());
        MenuEntry m = ModConfig.get().getMenuById(menuId);
        if (m == null) return;

        ItemStack icon = getItemStackFromId(m.iconItemId, Items.CHEST);
        renderStyledButtonPreview(extractor, x, y, w, h, m.getLabelStyle(), icon, m.name, TouchBarUi.ACCENT);
    }

    private void renderLitematicaPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
        if (action == null) return;
        LabelStyle style = ModConfig.get().getLabelStyle(action.widgetId(), LabelStyle.ICON_TEXT);
        renderStyledButtonPreview(extractor, x, y, w, h, style, McCompat.createItemStack(action.previewItem()), action.touchBarLabel(), TouchBarUi.ACCENT_ROSE);
    }

    private void renderDebugPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
        String label = (action != null) ? action.touchBarLabel() : "F3";
        ItemStack icon = (action != null) ? McCompat.createItemStack(action.previewItem()) : ItemStack.EMPTY;
        LabelStyle style = ModConfig.get().getLabelStyle(id, LabelStyle.TEXT);
        renderStyledButtonPreview(extractor, x, y, w, h, style, icon, label, TouchBarUi.GOOD);
    }

    private void renderPluginControlPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h, String id) {
        CustomControlRegistry.RegisteredControl entry = CustomControlRegistry.getEntryByWidgetId(id);
        if (entry == null) {
            extractor.centeredText(this.font, TouchBarUi.clipText(this.font, id, w - 4), x + w / 2, y + (h - 8) / 2, TouchBarUi.TEXT_DIM);
            return;
        }
        TouchBarControl ctrl = entry.getControl();
        String label = CustomControlRegistry.evaluateLabel(entry);
        int textColor = (ctrl.getKind() == TouchBarControlKind.TOGGLE && entry.isActiveState())
                ? TouchBarUi.GOOD
                : (ctrl.getKind() == TouchBarControlKind.STATUS_BADGE ? TouchBarUi.ACCENT : TouchBarUi.TEXT);
        ItemStack stack = ctrl.getPreviewItem();
        LabelStyle defaultStyle = ctrl.isIconOnly() ? LabelStyle.ICON : LabelStyle.ICON_TEXT;
        LabelStyle style = ModConfig.get().getLabelStyle(id, defaultStyle);
        renderStyledButtonPreview(extractor, x, y, w, h, style, stack != null ? stack : ItemStack.EMPTY, label, textColor);
    }

    private void renderStyledButtonPreview(GuiGraphicsExtractor extractor, int x, int y, int w, int h,
                                           LabelStyle style, ItemStack icon, String text, int textColor) {
        boolean hasIcon = icon != null && !icon.isEmpty();
        if (style == LabelStyle.ICON && hasIcon) {
            extractor.fakeItem(icon, x + (w - 16) / 2, y + (h - 16) / 2);
        } else if (style == LabelStyle.TEXT || !hasIcon) {
            extractor.centeredText(this.font, TouchBarUi.clipText(this.font, text, w - 6), x + w / 2, y + (h - 8) / 2, textColor);
        } else if (w < 36) {
            extractor.fakeItem(icon, x + (w - 16) / 2, y + (h - 16) / 2);
        } else {
            extractor.fakeItem(icon, x + 4, y + (h - 16) / 2);
            extractor.text(this.font, TouchBarUi.clipText(this.font, text, w - 26), x + 22, y + (h - 8) / 2, textColor);
        }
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
            ModConfig cfg = ModConfig.get();
            int count = (cfg.statsShowHealth ? 1 : 0) + (cfg.statsShowFood ? 1 : 0) + (cfg.statsShowArmor ? 1 : 0);
            return count <= 1 ? 52 : (count == 2 ? 70 : 88);
        } else if ("perspective".equalsIgnoreCase(id)) {
            LabelStyle style = ModConfig.get().getLabelStyle("perspective", LabelStyle.ICON_TEXT);
            if (style == LabelStyle.ICON) return 30;
            return style == LabelStyle.TEXT ? 36 : 48;
        } else if ("chat".equalsIgnoreCase(id)) {
            ModConfig cfg = ModConfig.get();
            LabelStyle style = cfg.getLabelStyle("chat", LabelStyle.ICON_TEXT);
            if (style == LabelStyle.ICON) return 30;
            String label = (cfg.chatLabel == null || cfg.chatLabel.isBlank()) ? "Chat" : cfg.chatLabel;
            return Math.max(style == LabelStyle.TEXT ? 36 : 46, this.font.width(label) + (style == LabelStyle.TEXT ? 14 : 26));
        } else if ("settings".equalsIgnoreCase(id)) {
            ModConfig cfg = ModConfig.get();
            LabelStyle style = cfg.getLabelStyle("settings", LabelStyle.ICON_TEXT);
            if (style == LabelStyle.ICON) return 30;
            String label = (cfg.settingsLabel == null || cfg.settingsLabel.isBlank()) ? "Settings" : cfg.settingsLabel;
            return Math.max(style == LabelStyle.TEXT ? 42 : 52, this.font.width(label) + (style == LabelStyle.TEXT ? 14 : 26));
        } else if (id.startsWith("macro:")) {
            MacroEntry m = ModConfig.get().getMacroById(id.substring("macro:".length()));
            LabelStyle style = (m != null) ? m.getLabelStyle() : LabelStyle.ICON_TEXT;
            if (style == LabelStyle.ICON) return 30;
            String name = (m != null) ? m.name : "Macro";
            return Math.max(style == LabelStyle.TEXT ? 38 : 48, this.font.width(name) + (style == LabelStyle.TEXT ? 14 : 28));
        } else if (id.startsWith("menu:")) {
            MenuEntry m = ModConfig.get().getMenuById(id.substring("menu:".length()));
            LabelStyle style = (m != null) ? m.getLabelStyle() : LabelStyle.ICON_TEXT;
            if (style == LabelStyle.ICON) return 30;
            String name = (m != null) ? m.name : "Menu";
            return Math.max(style == LabelStyle.TEXT ? 40 : 52, this.font.width(name) + (style == LabelStyle.TEXT ? 14 : 28));
        } else if (id.startsWith("litematica:")) {
            LitematicaIntegration.LitematicaAction action = LitematicaIntegration.getByWidgetId(id);
            LabelStyle style = ModConfig.get().getLabelStyle(id, LabelStyle.ICON_TEXT);
            if (style == LabelStyle.ICON) return 30;
            String label = (action != null) ? action.touchBarLabel() : "Litematica";
            return Math.max(style == LabelStyle.TEXT ? 40 : 50, this.font.width(label) + (style == LabelStyle.TEXT ? 14 : 28));
        } else if (id.startsWith("debug:")) {
            VirtualKeyManager.DebugAction action = VirtualKeyManager.getDebugActionByWidgetId(id);
            LabelStyle style = ModConfig.get().getLabelStyle(id, LabelStyle.TEXT);
            if (style == LabelStyle.ICON) return 30;
            String label = (action != null) ? action.touchBarLabel() : "F3";
            return Math.max(36, this.font.width(label) + (style == LabelStyle.TEXT ? 12 : 26));
        } else if (id.startsWith("plugin:")) {
            CustomControlRegistry.RegisteredControl entry = CustomControlRegistry.getEntryByWidgetId(id);
            if (entry != null) {
                TouchBarControl ctrl = entry.getControl();
                LabelStyle defaultStyle = ctrl.isIconOnly() ? LabelStyle.ICON : LabelStyle.ICON_TEXT;
                LabelStyle style = ModConfig.get().getLabelStyle(id, defaultStyle);
                ItemStack icon = ctrl.getPreviewItem();
                boolean hasIcon = (icon != null && !icon.isEmpty()) || (ctrl.getIconPng() != null && ctrl.getIconPng().length > 0);
                if (style == LabelStyle.ICON && hasIcon) return 30;
                String label = CustomControlRegistry.evaluateLabel(entry);
                int iconPad = (style == LabelStyle.ICON_TEXT && icon != null && !icon.isEmpty()) ? 28 : 14;
                return Math.max(44, this.font.width(label) + iconPad);
            }
            return 54;
        }
        return 50;
    }

    // -------------------------------------------------------------------------
    // Input Handling
    // -------------------------------------------------------------------------

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!this.showMacroModal && !this.showMenuModal && !this.showItemSettingsModal && !this.showProfileModal && verticalAmount != 0) {
            Layout l = computeLayout();
            if (!l.compactNav()) {
                int rx = l.shellX() + 1;
                int ry = l.shellY() + l.headerH();
                int rw = l.railW() - 1;
                int rh = l.shellH() - l.headerH() - 1;
                int footerH = (this.editingMenuId == null) ? 36 : 22;
                int scrollTop = ry;
                int scrollBottom = ry + rh - footerH;
                if (mouseX >= rx && mouseX < rx + rw && mouseY >= scrollTop && mouseY < scrollBottom && this.maxSidebarScrollY > 0) {
                    this.sidebarScrollY = (int) Math.max(0, Math.min(this.maxSidebarScrollY, this.sidebarScrollY - Math.signum(verticalAmount) * 18));
                    return true;
                }
            }
            if (this.maxContentScrollY > 0) {
                this.contentScrollY = (int) Math.max(0, Math.min(this.maxContentScrollY, this.contentScrollY - Math.signum(verticalAmount) * 20));
                return true;
            }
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

        if (this.showMacroModal) {
            return handleMacroModalClick(mouseX, mouseY, event, isDoubleClick);
        }
        if (this.showMenuModal) {
            return handleMenuModalClick(mouseX, mouseY, event, isDoubleClick);
        }
        if (this.showItemSettingsModal) {
            return handleItemSettingsModalClick(mouseX, mouseY, event, isDoubleClick);
        }
        if (this.showProfileModal) {
            return handleProfileModalClick(mouseX, mouseY, event, isDoubleClick);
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
                case MOD -> handleModTabClick(l, startY, mouseX, mouseY);
                case PROFILES -> handleProfilesTabClick(l, startY, mouseX, mouseY);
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
            if (TouchBarBridge.isSupported()) {
                boolean previewOpen = TouchBarBridge.isPreviewWindowVisible();
                String prevLabel = previewOpen ? "Hide Preview" : "Show Preview";
                int prevW = Math.max(76, this.font.width(prevLabel) + 14);
                rightCursor -= (prevW + 6);
                if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, prevW, 20)) {
                    TouchBarBridge.setPreviewWindowVisible(!previewOpen);
                    return true;
                }
            }
        } else {
            int doneW = 92;
            rightCursor -= doneW;
            if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, doneW, 20)) {
                exitSubMenuMode();
                return true;
            }
            if (TouchBarBridge.isSupported()) {
                boolean previewOpen = TouchBarBridge.isPreviewWindowVisible();
                String prevLabel = previewOpen ? "Hide Preview" : "Show Preview";
                int prevW = Math.max(76, this.font.width(prevLabel) + 14);
                rightCursor -= (prevW + 6);
                if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, prevW, 20)) {
                    TouchBarBridge.setPreviewWindowVisible(!previewOpen);
                    return true;
                }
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
        List<SidebarModEntry> modEntries = getSidebarModEntries();
        if (l.compactNav()) {
            int tx = l.shellX() + 1;
            int ty = l.shellY() + l.headerH();
            int tw = l.shellW() - 2;
            int th = l.tabBarH();
            if (mouseY < ty || mouseY > ty + th) return false;
            int count = Math.max(1, tabs.size() + modEntries.size() + (this.editingMenuId == null ? 1 : 0));
            int tabW = Math.max(28, (tw - 8) / count);
            int curX = tx + 4;
            for (Tab tab : tabs) {
                if (TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th)) {
                    selectTab(tab);
                    return true;
                }
                curX += tabW;
            }
            for (SidebarModEntry entry : modEntries) {
                if (TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th)) {
                    this.selectedModKey = entry.key();
                    selectTab(Tab.MOD);
                    return true;
                }
                curX += tabW;
            }
            if (this.editingMenuId == null && TouchBarUi.hit(mouseX, mouseY, curX, ty, tabW, th)) {
                selectTab(Tab.SETTINGS);
                return true;
            }
        } else {
            int rx = l.shellX() + 1;
            int ry = l.shellY() + l.headerH();
            int rw = l.railW() - 1;
            int rh = l.shellH() - l.headerH() - 1;
            int footerH = (this.editingMenuId == null) ? 36 : 22;
            int scrollTop = ry;
            int scrollBottom = ry + rh - footerH;
            int scrollViewportH = Math.max(24, scrollBottom - scrollTop);

            if (mouseX < rx || mouseX > rx + rw || mouseY < ry || mouseY > ry + rh) return false;

            // Pinned Settings footer
            if (this.editingMenuId == null && TouchBarUi.hit(mouseX, mouseY, rx + 6, scrollBottom + 6, rw - 12, 24)) {
                selectTab(Tab.SETTINGS);
                return true;
            }

            // Sidebar scrollbar
            if (this.maxSidebarScrollY > 0) {
                int sbX = rx + rw - 5;
                int sbY = scrollTop + 4;
                int sbH = Math.max(16, scrollViewportH - 8);
                if (TouchBarUi.hit(mouseX, mouseY, sbX - 3, sbY, 8, sbH)) {
                    this.isDraggingSidebarScrollbar = true;
                    updateSidebarScrollbarDrag(mouseY, sbY, sbH);
                    return true;
                }
            }

            if (mouseY < scrollTop || mouseY >= scrollBottom) return false;

            int y = scrollTop + 8 - this.sidebarScrollY;
            int itemX = rx + 6;
            int itemW = rw - 12 - (this.maxSidebarScrollY > 0 ? 5 : 0);
            boolean drewDivider = false;
            for (Tab tab : tabs) {
                if (tab.mainOnly && !drewDivider) {
                    y += 10;
                    drewDivider = true;
                }
                if (TouchBarUi.hit(mouseX, mouseY, itemX, y, itemW, 22)) {
                    selectTab(tab);
                    return true;
                }
                y += 25;
            }

            if (!modEntries.isEmpty()) {
                y += 3 + 6 + 12;
                for (SidebarModEntry entry : modEntries) {
                    if (TouchBarUi.hit(mouseX, mouseY, itemX, y, itemW, 22)) {
                        this.selectedModKey = entry.key();
                        selectTab(Tab.MOD);
                        return true;
                    }
                    y += 25;
                }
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

        List<LiveActivityManager.ActiveEntry> minimized = LiveActivityManager.getMinimizedEntries();
        if (this.editingMenuId == null && !minimized.isEmpty()) {
            if (LiveActivitiesScreen.handleMinimizedTrayPreviewClick(
                    l.barX() + 1, l.barY() + 1, l.barW() - 2, l.barH() - 2, mouseX, mouseY, this.font, minimized)) {
                return true;
            }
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
            curX += itemW + 3;
        }
        return false;
    }

    private boolean handleWidgetsTabClick(Layout l, int y, double mouseX, double mouseY) {
        y += 26; // Section header height with subtitle
        String[] ids = {"hotbar", "stats", "perspective", "chat", "settings"};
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
                int cogX = addX - 18 - 4;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(ids[i]);
                    syncTouchBarPreview();
                    return true;
                }
                if (TouchBarUi.hit(mouseX, mouseY, cogX, addY, 18, 18)) {
                    openBuiltInWidgetSettings(ids[i]);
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
            this.selectedMenuLabelStyle = LabelStyle.ICON_TEXT;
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
                this.selectedMenuLabelStyle = m.getLabelStyle();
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
            this.selectedMacroLabelStyle = LabelStyle.ICON_TEXT;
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
                this.selectedMacroLabelStyle = m.getLabelStyle();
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
                int cogX = addX - 18 - 4;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(action.widgetId());
                    syncTouchBarPreview();
                    return true;
                }
                if (TouchBarUi.hit(mouseX, mouseY, cogX, addY, 18, 18)) {
                    openGenericItemSettings(
                            action.widgetId(),
                            action.displayName() + " Settings",
                            McCompat.createItemStack(action.previewItem()),
                            List.of(LabelStyle.createOption(LabelStyle.TEXT))
                    );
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
                int cogX = addX - 18 - 4;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(action.widgetId());
                    syncTouchBarPreview();
                    return true;
                }
                if (TouchBarUi.hit(mouseX, mouseY, cogX, addY, 18, 18)) {
                    openGenericItemSettings(
                            action.widgetId(),
                            action.displayName() + " Settings",
                            McCompat.createItemStack(action.previewItem()),
                            List.of(LabelStyle.createOption(LabelStyle.ICON_TEXT))
                    );
                    return true;
                }
                startDrag(action.widgetId(), -1, mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    private boolean handleModTabClick(Layout l, int y, double mouseX, double mouseY) {
        SidebarModEntry entry = getSelectedModEntry();
        if (entry == null) {
            return false;
        }
        if (entry.builtInLitematica()) {
            return handleLitematicaTabClick(l, y, mouseX, mouseY);
        }

        CustomControlRegistry.ModControlGroup group = entry.group();
        if (group == null) {
            return false;
        }

        y += 26;
        List<CustomControlRegistry.PresetMenu> presets = group.presetMenus();
        if (!presets.isEmpty()) {
            int pGap = 6;
            int pCols = Math.max(1, (l.gridW() + pGap) / (150 + pGap));
            int pW = (l.gridW() - pGap * (pCols - 1)) / pCols;
            int pH = 20;
            for (int i = 0; i < presets.size(); i++) {
                CustomControlRegistry.PresetMenu preset = presets.get(i);
                int col = i % pCols;
                int row = i / pCols;
                int bx = l.contentX() + col * (pW + pGap);
                int by = y + row * (pH + pGap);
                if (TouchBarUi.hit(mouseX, mouseY, bx, by, pW, pH)) {
                    createPresetMenu(preset.name(), preset.iconItemId(), preset.controlWidgetIds());
                    return true;
                }
            }
            int pRows = (int) Math.ceil(presets.size() / (double) pCols);
            y += pRows * (pH + pGap) + 6;
        }

        List<TouchBarControl> controls = group.controls();
        int gap = 8;
        int cols = Math.max(1, (l.gridW() + gap) / (164 + gap));
        int cardW = (l.gridW() - gap * (cols - 1)) / cols;
        int cardH = 44;

        for (int i = 0; i < controls.size(); i++) {
            TouchBarControl ctrl = controls.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = l.contentX() + col * (cardW + gap);
            int cy = y + row * (cardH + gap);
            if (TouchBarUi.hit(mouseX, mouseY, cx, cy, cardW, cardH)) {
                int addX = cx + cardW - 18 - 8;
                int addY = cy + (cardH - 18) / 2;
                int cogX = addX - 18 - 4;
                if (TouchBarUi.hit(mouseX, mouseY, addX, addY, 18, 18)) {
                    this.activeWidgets.add(ctrl.getWidgetId());
                    syncTouchBarPreview();
                    return true;
                }
                if (TouchBarUi.hit(mouseX, mouseY, cogX, addY, 18, 18)) {
                    openPluginControlSettings(ctrl);
                    return true;
                }
                startDrag(ctrl.getWidgetId(), -1, mouseX, mouseY);
                return true;
            }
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
            cfg.touchBarAlignment = "center".equalsIgnoreCase(cfg.touchBarAlignment) ? "left" : "center";
            cfg.save();
            syncTouchBarPreview();
            return true;
        }
        y += rowH + 6;

        if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), rowH)) {
            cfg.enableDebug = !cfg.enableDebug;
            cfg.save();
            return true;
        }
        y += rowH + 6;

        if (TouchBarUi.hit(mouseX, mouseY, l.contentX() + l.gridW() - 78, y + 10, 68, 20)) {
            this.activeWidgets.clear();
            this.activeWidgets.addAll(List.of("hotbar", "stats", "perspective", "chat"));
            syncTouchBarPreview();
            return true;
        }
        y += rowH;

        // Divider + Live Activities & Plugins section header
        y += 14 + 12 + 26;

        int liveRowH = 38;
        if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), liveRowH)) {
            cfg.enableLiveActivities = !cfg.enableLiveActivities;
            cfg.save();
            if (!cfg.enableLiveActivities) {
                LiveActivityManager.dismissAll();
            }
            return true;
        }
        y += liveRowH + 8;

        boolean hasActive = LiveActivityManager.hasActiveActivity();
        if (cfg.enableDebug) {
            String[] testLabels = hasActive
                    ? new String[]{"Test Advancement", "Test Party Invite", "Test TPA", "Test Progress", "Dismiss"}
                    : new String[]{"Test Advancement", "Test Party Invite", "Test TPA", "Test Progress"};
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
                        case 3 -> LiveActivitiesScreen.triggerDemoProgressActivity();
                        case 4 -> LiveActivityManager.dismissAll();
                    }
                    return true;
                }
            }
            int btnRows = (int) Math.ceil(testLabels.length / (double) cols);
            y += btnRows * (btnH + btnGap) + 6 + 14;
        } else if (hasActive) {
            if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), 20)) {
                LiveActivityManager.dismissAll();
                return true;
            }
            y += 26 + 14;
        } else {
            y += 14;
        }

        List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
        int pRowH = 40;
        for (LiveActivityManager.PluginContainerInfo info : plugins) {
            if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), pRowH)) {
                if (info.getPlugin().hasConfig()) {
                    int cogX = l.contentX() + l.gridW() - 34 - 24;
                    int cogY = y + (pRowH - 18) / 2;
                    if (TouchBarUi.hit(mouseX, mouseY, cogX, cogY, 18, 18)) {
                        openPluginSettings(info.getPlugin());
                        return true;
                    }
                }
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

        // Label Style 3-way selector
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 158, fieldW, 18)) {
            this.selectedMacroLabelStyle = hitLabelStyleSelector(mx + 14, fieldW, mouseX);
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
            this.selectedMenuLabelStyle = hitLabelStyleSelector(mx + 14, fieldW, mouseX);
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
                this.editingMacro.setLabelStyle(this.selectedMacroLabelStyle);
            } else {
                MacroEntry entry = new MacroEntry(name.isEmpty() ? "Macro" : name, cmd, this.selectedMacroScope, "", 1,
                        this.selectedMacroIcon, this.selectedMacroLabelStyle == LabelStyle.ICON);
                entry.setLabelStyle(this.selectedMacroLabelStyle);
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
            this.editingMenu.setLabelStyle(this.selectedMenuLabelStyle);
        } else {
            MenuEntry newMenu = new MenuEntry(name.isEmpty() ? "Menu" : name, this.selectedMenuIcon,
                    this.selectedMenuLabelStyle == LabelStyle.ICON);
            newMenu.setLabelStyle(this.selectedMenuLabelStyle);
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

    // -------------------------------------------------------------------------
    // Profiles Tab & Profile Editor Modal
    // -------------------------------------------------------------------------

    private int renderProfilesTab(GuiGraphicsExtractor extractor, Layout l, int y, int mouseX, int mouseY) {
        y = renderSectionHeader(extractor, l, y, "Profiles",
                "Create Touch Bar layouts and auto-apply them on specific servers or worlds",
                "+ New Profile", mouseX, mouseY, true);

        ModConfig cfg = ModConfig.get();
        String currentWorld = ModConfig.getCurrentWorldOrServer();
        ProfileEntry autoMatched = cfg.getMatchingAutoProfile(currentWorld);

        // Current Server / World status banner
        int bannerH = 26;
        TouchBarUi.drawBox(extractor, l.contentX(), y, l.gridW(), bannerH, TouchBarUi.SIDEBAR, TouchBarUi.HAIRLINE);
        String worldDisplay = "current".equals(currentWorld) ? "Not connected to a server or world" : currentWorld;
        String statusText = "Current: " + worldDisplay + (autoMatched != null ? "  (Auto: " + autoMatched.name + ")" : "");
        extractor.text(this.font, TouchBarUi.clipText(this.font, statusText, l.gridW() - 20), l.contentX() + 10, y + 9,
                autoMatched != null ? TouchBarUi.GOOD : TouchBarUi.TEXT_DIM);
        y += bannerH + 8;

        int cardH = 52;
        for (ProfileEntry profile : cfg.profiles) {
            boolean isEditing = profile.id.equals(this.editingProfileId);
            boolean isSelected = profile.id.equals(cfg.selectedProfileId);
            boolean isAutoMatch = profile.matchesServer(currentWorld);
            boolean cardHover = TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), cardH);

            TouchBarUi.drawCard(extractor, l.contentX(), y, l.gridW(), cardH, cardHover, isEditing);

            int textX = l.contentX() + 10;
            int nameY = y + 8;
            extractor.text(this.font, profile.name, textX, nameY, TouchBarUi.TEXT);

            int badgeX = textX + this.font.width(profile.name) + 6;
            if (isEditing) {
                badgeX += TouchBarUi.drawPillBadge(extractor, this.font, badgeX, nameY - 2, "EDITING", TouchBarUi.GOOD) + 4;
            } else if (isSelected) {
                badgeX += TouchBarUi.drawPillBadge(extractor, this.font, badgeX, nameY - 2, "DEFAULT", TouchBarUi.ACCENT) + 4;
            }
            if (isAutoMatch) {
                badgeX += TouchBarUi.drawPillBadge(extractor, this.font, badgeX, nameY - 2, "AUTO", TouchBarUi.ACCENT) + 4;
            }
            if (profile.touchBarAlignment != null && !profile.touchBarAlignment.isBlank()) {
                String alignBadge = "center".equalsIgnoreCase(profile.touchBarAlignment) ? "CENTER" : "LEFT";
                TouchBarUi.drawPillBadge(extractor, this.font, badgeX, nameY - 2, alignBadge, TouchBarUi.TEXT_DIM);
            }

            int widgetCount = profile.activeWidgetIds != null ? profile.activeWidgetIds.size() : 0;
            String serversText = (profile.autoApplyServers != null && !profile.autoApplyServers.isEmpty())
                    ? "Auto: " + profile.formatServersCsv()
                    : "Manual only";
            String sub = widgetCount + " widget" + (widgetCount == 1 ? "" : "s") + "  •  " + serversText;

            boolean canDelete = cfg.profiles.size() > 1;
            int rightCursor = l.contentX() + l.gridW() - 10;
            int btnY = y + (cardH - 20) / 2;

            if (canDelete) {
                rightCursor -= 20;
                boolean delHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, 20, 20);
                TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, 20, 20, "×", delHover, false, true);
                rightCursor -= 4;
            }

            int copyW = 42;
            rightCursor -= copyW;
            boolean copyHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, copyW, 20);
            TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, copyW, 20, "Copy", copyHover, false, false);
            rightCursor -= 4;

            int editW = 40;
            rightCursor -= editW;
            boolean editHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, editW, 20);
            TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, editW, 20, "Edit", editHover, false, false);
            rightCursor -= 4;

            int useW = 48;
            rightCursor -= useW;
            boolean useHover = TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, useW, 20);
            TouchBarUi.drawButton(extractor, this.font, rightCursor, btnY, useW, 20, isEditing ? "Active" : "Use",
                    useHover, isEditing, false);

            int maxSubW = Math.max(60, rightCursor - textX - 10);
            extractor.text(this.font, TouchBarUi.clipText(this.font, sub, maxSubW), textX, y + 26, TouchBarUi.TEXT_DIM);

            y += cardH + 6;
        }

        return y;
    }

    private boolean handleProfilesTabClick(Layout l, int y, double mouseX, double mouseY) {
        String newLabel = "+ New Profile";
        int newW = Math.max(76, this.font.width(newLabel) + 16);
        int newX = l.contentX() + l.gridW() - newW;
        if (TouchBarUi.hit(mouseX, mouseY, newX, y - 2, newW, 18)) {
            openProfileModal(null);
            return true;
        }

        y += 26; // section header
        y += 26 + 8; // status banner

        ModConfig cfg = ModConfig.get();
        int cardH = 52;
        for (int i = 0; i < cfg.profiles.size(); i++) {
            ProfileEntry profile = cfg.profiles.get(i);
            if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), y, l.gridW(), cardH)) {
                boolean canDelete = cfg.profiles.size() > 1;
                int rightCursor = l.contentX() + l.gridW() - 10;
                int btnY = y + (cardH - 20) / 2;

                if (canDelete) {
                    rightCursor -= 20;
                    if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, 20, 20)) {
                        cfg.profiles.remove(i);
                        if (profile.id.equals(cfg.selectedProfileId) && !cfg.profiles.isEmpty()) {
                            cfg.selectedProfileId = cfg.profiles.get(0).id;
                        }
                        if (profile.id.equals(this.editingProfileId) && !cfg.profiles.isEmpty()) {
                            this.editingProfileId = cfg.profiles.get(0).id;
                            loadActiveWidgetsForCurrentMode();
                        }
                        cfg.syncLegacyActiveWidgets();
                        cfg.save();
                        syncTouchBarPreview();
                        return true;
                    }
                    rightCursor -= 4;
                }

                int copyW = 42;
                rightCursor -= copyW;
                if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, copyW, 20)) {
                    saveCurrentWidgetsToConfig();
                    ProfileEntry copy = new ProfileEntry(null, profile.name + " Copy", profile.activeWidgetIds,
                            new ArrayList<>(), profile.touchBarAlignment);
                    cfg.profiles.add(copy);
                    cfg.save();
                    return true;
                }
                rightCursor -= 4;

                int editW = 40;
                rightCursor -= editW;
                if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, editW, 20)) {
                    openProfileModal(profile);
                    return true;
                }
                rightCursor -= 4;

                int useW = 48;
                rightCursor -= useW;
                if (TouchBarUi.hit(mouseX, mouseY, rightCursor, btnY, useW, 20) || true) {
                    saveCurrentWidgetsToConfig();
                    this.editingProfileId = profile.id;
                    cfg.selectedProfileId = profile.id;
                    cfg.syncLegacyActiveWidgets();
                    cfg.save();
                    loadActiveWidgetsForCurrentMode();
                    syncTouchBarPreview();
                    return true;
                }
            }
            y += cardH + 6;
        }
        return false;
    }

    private void openProfileModal(ProfileEntry existing) {
        this.editingProfileEntry = existing;
        if (existing != null) {
            this.draftProfileName = existing.name;
            this.draftProfileServers = existing.formatServersCsv();
            this.draftProfileAlignment = existing.touchBarAlignment != null ? existing.touchBarAlignment : "";
        } else {
            this.draftProfileName = "New Profile";
            String cur = ModConfig.getCurrentWorldOrServer();
            this.draftProfileServers = "current".equals(cur) ? "" : cur;
            this.draftProfileAlignment = "";
        }
        this.showProfileModal = true;
        this.init();
    }

    private void renderProfileModal(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
        extractor.fill(0, 0, this.width, this.height, TouchBarUi.SCRIM);

        int modalW = Math.min(320, this.width - 24);
        int modalH = 224;
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;

        TouchBarUi.drawPanel(extractor, mx, my, modalW, modalH);
        extractor.fill(mx + 1, my + 1, mx + modalW - 1, my + 26, TouchBarUi.SIDEBAR);
        extractor.fill(mx + 1, my + 26, mx + modalW - 1, my + 27, TouchBarUi.HAIRLINE);
        extractor.text(this.font, this.editingProfileEntry != null ? "Edit Profile" : "New Profile", mx + 14, my + 10, TouchBarUi.TEXT);

        int fieldW = modalW - 28;
        extractor.text(this.font, "Profile Name", mx + 14, my + 32, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawInputWell(extractor, mx + 14, my + 42, fieldW, 18,
                this.profileNameInput != null && this.profileNameInput.isFocused());

        extractor.text(this.font, "Auto-Apply Servers / Worlds (comma-separated)", mx + 14, my + 70, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawInputWell(extractor, mx + 14, my + 80, fieldW, 18,
                this.profileServersInput != null && this.profileServersInput.isFocused());

        // "+ Add Current Server" helper button
        String curWorld = ModConfig.getCurrentWorldOrServer();
        boolean hasCur = curWorld != null && !curWorld.isBlank() && !"current".equals(curWorld);
        String addCurLabel = hasCur ? "+ Add Current: " + curWorld : "Not connected to a server/world";
        boolean addCurHover = hasCur && TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 104, fieldW, 18);
        TouchBarUi.drawButton(extractor, this.font, mx + 14, my + 104, fieldW, 18,
                TouchBarUi.clipText(this.font, addCurLabel, fieldW - 12), addCurHover, false, false);

        // Alignment Override segmented control
        extractor.text(this.font, "Touch Bar Alignment Override", mx + 14, my + 130, TouchBarUi.TEXT_DIM);
        int segY = my + 142;
        int segW = fieldW / 3;
        String[] segLabels = {"Global", "Left", "Center"};
        String[] segVals = {"", "left", "center"};
        for (int i = 0; i < 3; i++) {
            int sx = mx + 14 + i * segW;
            int sw = (i == 2) ? (fieldW - segW * 2) : segW;
            boolean sel = segVals[i].equalsIgnoreCase(this.draftProfileAlignment);
            boolean hov = TouchBarUi.hit(mouseX, mouseY, sx, segY, sw, 18);
            TouchBarUi.drawButton(extractor, this.font, sx, segY, sw, 18, segLabels[i], hov, sel, false);
        }

        extractor.text(this.font, TouchBarUi.clipText(this.font, "Matches exact host, *.domain.com, or singleplayer:<world>", fieldW),
                mx + 14, my + 168, TouchBarUi.TEXT_FAINT);

        int btnY = my + modalH - 28;
        int btnW = (fieldW - 8) / 2;
        boolean cancelHover = TouchBarUi.hit(mouseX, mouseY, mx + 14, btnY, btnW, 20);
        boolean saveHover = TouchBarUi.hit(mouseX, mouseY, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20);
        TouchBarUi.drawButton(extractor, this.font, mx + 14, btnY, btnW, 20, "Cancel", cancelHover, false, false);
        TouchBarUi.drawButton(extractor, this.font, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20, "Save Profile", saveHover, true, false);
    }

    private boolean handleProfileModalClick(double mouseX, double mouseY, MouseButtonEvent event, boolean isDoubleClick) {
        int modalW = Math.min(320, this.width - 24);
        int modalH = 224;
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;
        int fieldW = modalW - 28;

        if (!TouchBarUi.hit(mouseX, mouseY, mx, my, modalW, modalH)) {
            this.showProfileModal = false;
            this.editingProfileEntry = null;
            this.init();
            return true;
        }

        // "+ Add Current Server" button
        String curWorld = ModConfig.getCurrentWorldOrServer();
        boolean hasCur = curWorld != null && !curWorld.isBlank() && !"current".equals(curWorld);
        if (hasCur && TouchBarUi.hit(mouseX, mouseY, mx + 14, my + 104, fieldW, 18)) {
            String curText = (this.profileServersInput != null ? this.profileServersInput.getValue() : this.draftProfileServers).trim();
            if (curText.isEmpty()) {
                this.draftProfileServers = curWorld;
            } else if (!curText.toLowerCase().contains(curWorld.toLowerCase())) {
                this.draftProfileServers = curText + ", " + curWorld;
            }
            if (this.profileServersInput != null) {
                this.profileServersInput.setValue(this.draftProfileServers);
            }
            return true;
        }

        // Alignment Override segmented control
        int segY = my + 142;
        int segW = fieldW / 3;
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, segY, fieldW, 18)) {
            if (mouseX < mx + 14 + segW) {
                this.draftProfileAlignment = "";
            } else if (mouseX < mx + 14 + segW * 2) {
                this.draftProfileAlignment = "left";
            } else {
                this.draftProfileAlignment = "center";
            }
            return true;
        }

        int btnY = my + modalH - 28;
        int btnW = (fieldW - 8) / 2;
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14, btnY, btnW, 20)) {
            this.showProfileModal = false;
            this.editingProfileEntry = null;
            this.init();
            return true;
        }
        if (TouchBarUi.hit(mouseX, mouseY, mx + 14 + btnW + 8, btnY, fieldW - btnW - 8, 20)) {
            submitProfileModal();
            return true;
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    private void submitProfileModal() {
        String name = (this.profileNameInput != null ? this.profileNameInput.getValue() : this.draftProfileName).trim();
        String servers = (this.profileServersInput != null ? this.profileServersInput.getValue() : this.draftProfileServers).trim();
        ModConfig cfg = ModConfig.get();
        if (this.editingProfileEntry != null) {
            this.editingProfileEntry.name = name.isEmpty() ? "Profile" : name;
            this.editingProfileEntry.setServersFromCsv(servers);
            this.editingProfileEntry.touchBarAlignment = this.draftProfileAlignment;
        } else {
            saveCurrentWidgetsToConfig();
            ProfileEntry created = new ProfileEntry(null, name.isEmpty() ? "New Profile" : name,
                    this.activeWidgets, new ArrayList<>(), this.draftProfileAlignment);
            created.setServersFromCsv(servers);
            cfg.profiles.add(created);
            this.editingProfileId = created.id;
            cfg.selectedProfileId = created.id;
            cfg.syncLegacyActiveWidgets();
            loadActiveWidgetsForCurrentMode();
        }
        cfg.save();
        syncTouchBarPreview();
        this.showProfileModal = false;
        this.editingProfileEntry = null;
        this.init();
    }

    // -------------------------------------------------------------------------
    // Unified Per-Item Settings Modal (Built-In Widgets, Plugin Controls, Plugins)
    // -------------------------------------------------------------------------

    private void openBuiltInWidgetSettings(String widgetId) {
        if (!BuiltInWidgetSettings.hasSettings(widgetId)) return;
        this.itemSettingsKey = widgetId;
        this.itemSettingsTitle = BuiltInWidgetSettings.getTitle(widgetId);
        this.itemSettingsIcon = BuiltInWidgetSettings.getPreviewIcon(widgetId);
        this.itemSettingsOptions = BuiltInWidgetSettings.getOptions(widgetId);
        this.itemSettingsCustomScreen = null;
        this.itemSettingsIsBuiltIn = true;
        this.showItemSettingsModal = true;
        this.init();
    }

    private void renderLabelStyleSelector(GuiGraphicsExtractor extractor, int x, int y, int w,
                                          LabelStyle selected, int mouseX, int mouseY) {
        int segW = w / 3;
        LabelStyle[] values = LabelStyle.values();
        for (int i = 0; i < 3; i++) {
            int sx = x + i * segW;
            int sw = (i == 2) ? (w - segW * 2) : segW;
            boolean sel = (values[i] == selected);
            boolean hov = TouchBarUi.hit(mouseX, mouseY, sx, y, sw, 18);
            TouchBarUi.drawButton(extractor, this.font, sx, y, sw, 18, values[i].displayName(), hov, sel, false);
        }
    }

    private LabelStyle hitLabelStyleSelector(int x, int w, double mouseX) {
        int segW = w / 3;
        if (mouseX < x + segW) return LabelStyle.ICON_TEXT;
        if (mouseX < x + segW * 2) return LabelStyle.ICON;
        return LabelStyle.TEXT;
    }

    private void openGenericItemSettings(String itemKey, String title, ItemStack icon, List<TouchBarControlOption> options) {
        this.itemSettingsKey = itemKey;
        this.itemSettingsTitle = title;
        this.itemSettingsIcon = icon != null ? icon : ItemStack.EMPTY;
        this.itemSettingsOptions = options != null ? options : List.of();
        this.itemSettingsCustomScreen = null;
        this.itemSettingsIsBuiltIn = false;
        this.showItemSettingsModal = true;
        this.init();
    }

    private void openPluginControlSettings(TouchBarControl ctrl) {
        if (ctrl == null) return;
        LabelStyle defaultStyle = ctrl.isIconOnly() ? LabelStyle.ICON : LabelStyle.ICON_TEXT;
        List<TouchBarControlOption> merged = new ArrayList<>();
        merged.add(LabelStyle.createOption(defaultStyle));
        merged.addAll(ctrl.getOptions());

        this.itemSettingsKey = ctrl.getWidgetId();
        this.itemSettingsTitle = ctrl.getDisplayName() + " Settings";
        this.itemSettingsIcon = ctrl.getPreviewItem() != null ? ctrl.getPreviewItem() : ItemStack.EMPTY;
        this.itemSettingsOptions = List.copyOf(merged);
        this.itemSettingsCustomScreen = ctrl.getConfigScreenFactory();
        this.itemSettingsIsBuiltIn = false;
        this.showItemSettingsModal = true;
        this.init();
    }

    private void openPluginSettings(MinecraftTouchBarPlugin plugin) {
        if (plugin == null || !plugin.hasConfig()) return;
        if (plugin.getOptions().isEmpty() && plugin.hasConfigScreen()) {
            Screen custom = plugin.createConfigScreen(this);
            if (custom != null && this.minecraft != null && this.minecraft.gui != null) {
                this.minecraft.gui.setScreen(custom);
            }
            return;
        }
        this.itemSettingsKey = "plugin_cfg:" + plugin.getPluginId();
        this.itemSettingsTitle = plugin.getPluginName() + " Settings";
        this.itemSettingsIcon = McCompat.createItemStack(Items.COMPARATOR);
        this.itemSettingsOptions = plugin.getOptions();
        this.itemSettingsCustomScreen = plugin.hasConfigScreen() ? plugin::createConfigScreen : null;
        this.itemSettingsIsBuiltIn = false;
        this.showItemSettingsModal = true;
        this.init();
    }

    private Object getItemSettingsValue(TouchBarControlOption opt) {
        if (this.itemSettingsIsBuiltIn) {
            return BuiltInWidgetSettings.getValue(this.itemSettingsKey, opt);
        }
        return switch (opt.getType()) {
            case BOOLEAN -> TouchBarAPI.getControlBooleanOption(this.itemSettingsKey, opt.getKey(), opt.getDefaultBoolean());
            case INT -> TouchBarAPI.getControlIntOption(this.itemSettingsKey, opt.getKey(), opt.getDefaultInt());
            case STRING, CHOICE -> TouchBarAPI.getControlStringOption(this.itemSettingsKey, opt.getKey(), opt.getDefaultString());
        };
    }

    private void setItemSettingsValue(TouchBarControlOption opt, Object value) {
        if (this.itemSettingsIsBuiltIn) {
            BuiltInWidgetSettings.setValue(this.itemSettingsKey, opt, value);
            this.showEmptySlots = ModConfig.get().showEmptyHotbarSlots;
        } else {
            TouchBarAPI.setControlOption(this.itemSettingsKey, opt.getKey(), value);
            opt.notifyChange(value);
        }
        syncTouchBarPreview();
    }

    private int computeItemSettingsModalHeight() {
        int h = 34;
        for (TouchBarControlOption opt : this.itemSettingsOptions) {
            h += (opt.getType() == TouchBarControlOption.OptionType.STRING) ? 46 : 42;
        }
        if (this.itemSettingsOptions.isEmpty()) {
            h += 36;
        }
        return Math.min(this.height - 24, h + 34);
    }

    private void renderItemSettingsModal(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
        extractor.fill(0, 0, this.width, this.height, TouchBarUi.SCRIM);

        int modalW = Math.min(320, this.width - 24);
        int modalH = computeItemSettingsModalHeight();
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;

        TouchBarUi.drawPanel(extractor, mx, my, modalW, modalH);
        extractor.fill(mx + 1, my + 1, mx + modalW - 1, my + 26, TouchBarUi.SIDEBAR);
        extractor.fill(mx + 1, my + 26, mx + modalW - 1, my + 27, TouchBarUi.HAIRLINE);

        int titleX = mx + 12;
        if (this.itemSettingsIcon != null && !this.itemSettingsIcon.isEmpty()) {
            extractor.fakeItem(this.itemSettingsIcon, mx + 10, my + 5);
            titleX = mx + 30;
        }
        extractor.text(this.font, TouchBarUi.clipText(this.font, this.itemSettingsTitle, modalW - 36), titleX, my + 9, TouchBarUi.TEXT);

        int rowW = modalW - 24;
        int rowX = mx + 12;
        int rowY = my + 34;

        for (TouchBarControlOption opt : this.itemSettingsOptions) {
            if (opt.getType() == TouchBarControlOption.OptionType.STRING) {
                TouchBarUi.drawBox(extractor, rowX, rowY, rowW, 42, TouchBarUi.SURFACE, TouchBarUi.BORDER);
                extractor.text(this.font, TouchBarUi.clipText(this.font, opt.getLabel(), rowW - 16), rowX + 8, rowY + 6, TouchBarUi.TEXT);
                EditBox box = this.itemSettingsTextInputs.get(opt.getKey());
                TouchBarUi.drawInputWell(extractor, rowX + 6, rowY + 20, rowW - 12, 16, box != null && box.isFocused());
                rowY += 46;
            } else {
                boolean hovered = TouchBarUi.hit(mouseX, mouseY, rowX, rowY, rowW, 38);
                Object val = getItemSettingsValue(opt);
                boolean active = (opt.getType() == TouchBarControlOption.OptionType.BOOLEAN) && Boolean.TRUE.equals(val);
                TouchBarUi.drawCard(extractor, rowX, rowY, rowW, 38, hovered, active);

                int controlReserve = (opt.getType() == TouchBarControlOption.OptionType.BOOLEAN) ? 44 : 90;
                int maxW = Math.max(40, rowW - controlReserve - 10);
                extractor.text(this.font, TouchBarUi.clipText(this.font, opt.getLabel(), maxW), rowX + 10, rowY + 8, TouchBarUi.TEXT);
                extractor.text(this.font, TouchBarUi.clipText(this.font, opt.getDescription(), maxW), rowX + 10, rowY + 22, TouchBarUi.TEXT_DIM);

                if (opt.getType() == TouchBarControlOption.OptionType.BOOLEAN) {
                    TouchBarUi.drawToggleSwitch(extractor, rowX + rowW - 34, rowY + 13, active, hovered);
                } else if (opt.getType() == TouchBarControlOption.OptionType.INT) {
                    int intVal = (val instanceof Number n) ? n.intValue() : opt.getDefaultInt();
                    int plusX = rowX + rowW - 22;
                    int minusX = plusX - 44;
                    int by = rowY + 10;
                    TouchBarUi.drawIconButton(extractor, this.font, minusX, by, 18, "-", TouchBarUi.hit(mouseX, mouseY, minusX, by, 18, 18), TouchBarUi.ACCENT);
                    extractor.centeredText(this.font, String.valueOf(intVal), minusX + 31, rowY + 15, TouchBarUi.TEXT);
                    TouchBarUi.drawIconButton(extractor, this.font, plusX, by, 18, "+", TouchBarUi.hit(mouseX, mouseY, plusX, by, 18, 18), TouchBarUi.ACCENT);
                } else if (opt.getType() == TouchBarControlOption.OptionType.CHOICE) {
                    String choiceStr = val != null ? val.toString() : opt.getDefaultString();
                    int pillW = Math.min(82, Math.max(44, this.font.width(choiceStr) + 14));
                    int px = rowX + rowW - pillW - 8;
                    int py = rowY + 10;
                    boolean pHover = TouchBarUi.hit(mouseX, mouseY, px, py, pillW, 18);
                    TouchBarUi.drawButton(extractor, this.font, px, py, pillW, 18, choiceStr, pHover, false, false);
                }
                rowY += 42;
            }
        }

        int btnY = my + modalH - 26;
        int doneW = 72;
        int doneX = mx + modalW - doneW - 12;
        TouchBarUi.drawButton(extractor, this.font, doneX, btnY, doneW, 18, "Done",
                TouchBarUi.hit(mouseX, mouseY, doneX, btnY, doneW, 18), true, false);

        if (this.itemSettingsCustomScreen != null) {
            int advW = 108;
            int advX = mx + 12;
            TouchBarUi.drawButton(extractor, this.font, advX, btnY, advW, 18, "Open Mod Screen",
                    TouchBarUi.hit(mouseX, mouseY, advX, btnY, advW, 18), false, false);
        }
    }

    private boolean handleItemSettingsModalClick(double mouseX, double mouseY, MouseButtonEvent event, boolean isDoubleClick) {
        int modalW = Math.min(320, this.width - 24);
        int modalH = computeItemSettingsModalHeight();
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;

        if (!TouchBarUi.hit(mouseX, mouseY, mx, my, modalW, modalH)) {
            this.showItemSettingsModal = false;
            this.itemSettingsTextInputs.clear();
            this.init();
            return true;
        }

        int btnY = my + modalH - 26;
        int doneW = 72;
        int doneX = mx + modalW - doneW - 12;
        if (TouchBarUi.hit(mouseX, mouseY, doneX, btnY, doneW, 18)) {
            this.showItemSettingsModal = false;
            this.itemSettingsTextInputs.clear();
            this.init();
            return true;
        }

        if (this.itemSettingsCustomScreen != null) {
            int advW = 108;
            int advX = mx + 12;
            if (TouchBarUi.hit(mouseX, mouseY, advX, btnY, advW, 18)) {
                Screen custom = this.itemSettingsCustomScreen.apply(this);
                if (custom != null && this.minecraft != null && this.minecraft.gui != null) {
                    this.minecraft.gui.setScreen(custom);
                }
                return true;
            }
        }

        int rowW = modalW - 24;
        int rowX = mx + 12;
        int rowY = my + 34;

        for (TouchBarControlOption opt : this.itemSettingsOptions) {
            if (opt.getType() == TouchBarControlOption.OptionType.STRING) {
                rowY += 46;
                continue;
            }
            if (TouchBarUi.hit(mouseX, mouseY, rowX, rowY, rowW, 38)) {
                Object val = getItemSettingsValue(opt);
                if (opt.getType() == TouchBarControlOption.OptionType.BOOLEAN) {
                    setItemSettingsValue(opt, !Boolean.TRUE.equals(val));
                    return true;
                } else if (opt.getType() == TouchBarControlOption.OptionType.INT) {
                    int cur = (val instanceof Number n) ? n.intValue() : opt.getDefaultInt();
                    int plusX = rowX + rowW - 22;
                    int minusX = plusX - 44;
                    int by = rowY + 10;
                    if (TouchBarUi.hit(mouseX, mouseY, minusX, by, 18, 18)) {
                        setItemSettingsValue(opt, Math.max(opt.getMin(), cur - opt.getStep()));
                        return true;
                    }
                    if (TouchBarUi.hit(mouseX, mouseY, plusX, by, 18, 18)) {
                        setItemSettingsValue(opt, Math.min(opt.getMax(), cur + opt.getStep()));
                        return true;
                    }
                } else if (opt.getType() == TouchBarControlOption.OptionType.CHOICE) {
                    List<String> choices = opt.getChoices();
                    if (!choices.isEmpty()) {
                        String cur = val != null ? val.toString() : opt.getDefaultString();
                        int idx = choices.indexOf(cur);
                        String next = choices.get((idx + 1) % choices.size());
                        setItemSettingsValue(opt, next);
                        return true;
                    }
                }
            }
            rowY += 42;
        }

        return super.mouseClicked(event, isDoubleClick);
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

    private void updateSidebarScrollbarDrag(double mouseY, int trackY, int trackH) {
        double rel = Math.max(0.0, Math.min(1.0, (mouseY - trackY) / (double) Math.max(1, trackH)));
        this.sidebarScrollY = (int) Math.round(rel * this.maxSidebarScrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.isDraggingSidebarScrollbar) {
            Layout l = computeLayout();
            int ry = l.shellY() + l.headerH();
            int rh = l.shellH() - l.headerH() - 1;
            int footerH = (this.editingMenuId == null) ? 36 : 22;
            int scrollViewportH = Math.max(24, (ry + rh - footerH) - ry);
            updateSidebarScrollbarDrag(event.y(), ry + 4, Math.max(16, scrollViewportH - 8));
            return true;
        }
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
        this.isDraggingSidebarScrollbar = false;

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
                    return McCompat.createItemStack(item);
                }
            } catch (Exception ignored) {
            }
        }
        return fallback != null ? McCompat.createItemStack(fallback) : ItemStack.EMPTY;
    }

    private String getItemShortName(String idStr) {
        if (idStr == null || idStr.trim().isEmpty()) {
            return "None";
        }
        ItemStack stack = getItemStackFromId(idStr, null);
        if (!stack.isEmpty()) {
            return McCompat.getItemDisplayName(stack.getItem());
        }
        return idStr.contains(":") ? idStr.substring(idStr.indexOf(':') + 1) : idStr;
    }

    private String getWidgetShortName(String id) {
        if ("hotbar".equalsIgnoreCase(id)) return "Hotbar";
        if ("stats".equalsIgnoreCase(id)) return "Status HUD";
        if ("perspective".equalsIgnoreCase(id)) return "Perspective";
        if ("chat".equalsIgnoreCase(id)) return "Chat";
        if ("settings".equalsIgnoreCase(id)) return "TouchBar Settings";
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
        if (id.startsWith("plugin:")) {
            CustomControlRegistry.RegisteredControl entry = CustomControlRegistry.getEntryByWidgetId(id);
            return entry != null ? CustomControlRegistry.evaluateLabel(entry) : "Plugin Control";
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
