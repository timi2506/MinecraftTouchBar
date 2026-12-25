package com.timi2506.minecrafttouchbar.client.gui;

import com.timi2506.minecrafttouchbar.api.LiveActivityButton;
import com.timi2506.minecrafttouchbar.api.LiveActivityPriority;
import com.timi2506.minecrafttouchbar.api.LiveActivityProgressStyle;
import com.timi2506.minecrafttouchbar.api.TouchBarAPI;
import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.AdvancementLiveActivityPlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.HypixelPartyInvitePlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.TpaRequestPlugin;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Configuration, testing, and plugin management screen for Touch Bar Live Activities.
 */
public class LiveActivitiesScreen extends TouchBarScreen {
    private record LiveLayout(
            int shellX, int shellY, int shellW, int shellH,
            int headerH, int contentX, int contentW,
            int barX, int barY, int barW, int barH,
            int toggleY, int testY, int testCols, int testRows,
            int listTop, int listBottom, int gridW
    ) {
    }

    private final Screen parent;
    private int pluginScrollOffset = 0;

    public LiveActivitiesScreen(Screen parent) {
        super(Component.literal("Live Activities & Plugins"));
        this.parent = parent;
    }

    private LiveLayout computeLayout() {
        int marginX = this.width < 440 ? 8 : Math.min(28, this.width / 20);
        int marginY = this.height < 280 ? 8 : Math.min(22, this.height / 20);
        int shellW = Math.max(260, Math.min(this.width - marginX * 2, 760));
        int shellH = Math.max(200, Math.min(this.height - marginY * 2, 540));
        int shellX = (this.width - shellW) / 2;
        int shellY = (this.height - shellH) / 2;

        int headerH = 34;
        int padX = shellW < 400 ? 10 : 16;
        int contentX = shellX + padX;
        int contentW = Math.max(120, shellW - padX * 2);

        int barX = contentX;
        int barY = shellY + headerH + 20;
        int barW = contentW;
        int barH = 38;

        int toggleY = barY + barH + 10;
        int testY = toggleY + 42;
        int testCols = contentW < 360 ? 2 : 3;
        boolean debugEnabled = ModConfig.get().enableDebug;
        int testRows = debugEnabled ? (int) Math.ceil(3.0 / testCols) : 0;
        int listTop = debugEnabled ? (testY + testRows * 26 + 16) : (toggleY + 36 + 18);
        int listBottom = shellY + shellH - 10;
        int gridW = Math.max(100, contentW - 8);

        return new LiveLayout(
                shellX, shellY, shellW, shellH,
                headerH, contentX, contentW,
                barX, barY, barW, barH,
                toggleY, testY, testCols, testRows,
                listTop, listBottom, gridW
        );
    }

    @Override
    protected void init() {
        this.clearWidgets();
        syncNormalPreviewToTouchBar();
    }

    public void syncNormalPreviewToTouchBar() {
        if (!LiveActivityManager.hasActiveActivity()) {
            ModConfig cfg = ModConfig.get();
            TouchBarManager.syncPreview(cfg.activeWidgetIds, cfg.showEmptyHotbarSlots, false);
        }
    }

    @Override
    public void onClose() {
        if (this.parent instanceof TouchBarConfigScreen configScreen) {
            configScreen.syncPreviewFromManager();
        }
        if (this.minecraft != null) {
            com.timi2506.minecrafttouchbar.client.compat.McCompat.setScreen(this.minecraft, this.parent);
        }
    }


    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        LiveLayout l = computeLayout();
        List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
        int visibleRows = Math.max(1, (l.listBottom() - l.listTop()) / 46);
        int maxScroll = Math.max(0, plugins.size() - visibleRows);
        if (verticalAmount != 0 && maxScroll > 0) {
            this.pluginScrollOffset = (int) Math.max(0, Math.min(maxScroll, this.pluginScrollOffset - Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (McCompat.isLeftClick(event)) {
            double mouseX = event.x();
            double mouseY = event.y();
            LiveLayout l = computeLayout();
            ModConfig cfg = ModConfig.get();

            // Header Back button
            int backW = 68;
            int backX = l.shellX() + l.shellW() - backW - 10;
            int backY = l.shellY() + (l.headerH() - 20) / 2;
            if (TouchBarUi.hit(mouseX, mouseY, backX, backY, backW, 20)) {
                onClose();
                return true;
            }

            // Live activity preview bar click
            TouchBarLiveActivity active = LiveActivityManager.getCurrentActivity();
            if (active != null && handleLiveActivityPreviewClick(l.barX() + 1, l.barY() + 1, l.barW() - 2, l.barH() - 2, mouseX, mouseY, active, this.font)) {
                return true;
            }

            // Enable Live Activities toggle row
            if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), l.toggleY(), l.contentW(), 36)) {
                cfg.enableLiveActivities = !cfg.enableLiveActivities;
                cfg.save();
                if (!cfg.enableLiveActivities) {
                    LiveActivityManager.dismissAll();
                }
                return true;
            }

            // Test trigger buttons (only when Enable Debug is on)
            if (cfg.enableDebug) {
                int btnGap = 6;
                int btnW = (l.contentW() - btnGap * (l.testCols() - 1)) / l.testCols();
                for (int i = 0; i < 3; i++) {
                    int col = i % l.testCols();
                    int row = i / l.testCols();
                    int bx = l.contentX() + col * (btnW + btnGap);
                    int by = l.testY() + row * 26;
                    if (TouchBarUi.hit(mouseX, mouseY, bx, by, btnW, 20)) {
                        switch (i) {
                            case 0 -> AdvancementLiveActivityPlugin.triggerDemoAdvancement();
                            case 1 -> HypixelPartyInvitePlugin.triggerDemoPartyInvite();
                            case 2 -> TpaRequestPlugin.triggerDemoTpaRequest();
                        }
                        return true;
                    }
                }
            }

            // Registered plugin rows
            List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
            int rowH = 40;
            int spacing = 6;
            for (int i = this.pluginScrollOffset; i < plugins.size(); i++) {
                int relIdx = i - this.pluginScrollOffset;
                int pY = l.listTop() + relIdx * (rowH + spacing);
                if (pY + rowH > l.listBottom()) break;

                if (TouchBarUi.hit(mouseX, mouseY, l.contentX(), pY, l.gridW(), rowH)) {
                    LiveActivityManager.PluginContainerInfo info = plugins.get(i);
                    String pluginId = info.getPlugin().getPluginId();
                    boolean newState = !cfg.isPluginEnabled(pluginId);
                    cfg.setPluginEnabled(pluginId, newState);
                    if (!newState && LiveActivityManager.getCurrentActivity() != null &&
                            pluginId.equals(LiveActivityManager.getCurrentActivity().getPluginId())) {
                        LiveActivityManager.dismissActivity(LiveActivityManager.getCurrentActivity().getId());
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    protected void renderTouchBarScreen(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        LiveLayout l = computeLayout();
        ModConfig cfg = ModConfig.get();

        TouchBarUi.drawPanel(extractor, l.shellX(), l.shellY(), l.shellW(), l.shellH());

        // Header
        extractor.fill(l.shellX() + 1, l.shellY() + 1, l.shellX() + l.shellW() - 1, l.shellY() + l.headerH(), TouchBarUi.SIDEBAR);
        extractor.fill(l.shellX() + 1, l.shellY() + l.headerH() - 1, l.shellX() + l.shellW() - 1, l.shellY() + l.headerH(), TouchBarUi.HAIRLINE);
        extractor.text(this.font, "Live Activities & Plugins", l.shellX() + 12, l.shellY() + (l.headerH() - 8) / 2, TouchBarUi.TEXT);

        int backW = 68;
        int backX = l.shellX() + l.shellW() - backW - 10;
        int backY = l.shellY() + (l.headerH() - 20) / 2;
        TouchBarUi.drawButton(extractor, this.font, backX, backY, backW, 20, "Done",
                TouchBarUi.hit(mouseX, mouseY, backX, backY, backW, 20), true, false);

        // Preview strip
        extractor.text(this.font, "Live Banner Preview", l.barX(), l.barY() - 12, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawBox(extractor, l.barX(), l.barY(), l.barW(), l.barH(), 0xFF0C0912, TouchBarUi.BORDER);
        TouchBarLiveActivity active = LiveActivityManager.getCurrentActivity();
        if (active != null) {
            renderLiveActivityPreview(
                    extractor, this.font, l.barX() + 1, l.barY() + 1, l.barW() - 2, l.barH() - 2,
                    mouseX, mouseY, active, LiveActivityManager.getCurrentActivityStartMs()
            );
        } else {
            extractor.centeredText(
                    this.font,
                    "No active banner — trigger a demo below",
                    l.barX() + l.barW() / 2, l.barY() + (l.barH() - 8) / 2, TouchBarUi.TEXT_FAINT
            );
        }

        // Enable toggle row
        boolean toggleHover = TouchBarUi.hit(mouseX, mouseY, l.contentX(), l.toggleY(), l.contentW(), 36);
        TouchBarUi.drawCard(extractor, l.contentX(), l.toggleY(), l.contentW(), 36, toggleHover, cfg.enableLiveActivities);
        extractor.text(this.font, "Enable Live Activities", l.contentX() + 10, l.toggleY() + 7, TouchBarUi.TEXT);
        extractor.text(this.font, TouchBarUi.clipText(this.font, "Surface event banners over your Touch Bar", l.contentW() - 52),
                l.contentX() + 10, l.toggleY() + 20, TouchBarUi.TEXT_DIM);
        TouchBarUi.drawToggleSwitch(extractor, l.contentX() + l.contentW() - 34, l.toggleY() + 12, cfg.enableLiveActivities, toggleHover);

        // Test trigger buttons (only when Enable Debug is on)
        if (cfg.enableDebug) {
            String[] testLabels = {"Test Advancement", "Test Party Invite", "Test TPA"};
            int btnGap = 6;
            int btnW = (l.contentW() - btnGap * (l.testCols() - 1)) / l.testCols();
            for (int i = 0; i < 3; i++) {
                int col = i % l.testCols();
                int row = i / l.testCols();
                int bx = l.contentX() + col * (btnW + btnGap);
                int by = l.testY() + row * 26;
                boolean hover = TouchBarUi.hit(mouseX, mouseY, bx, by, btnW, 20);
                TouchBarUi.drawButton(extractor, this.font, bx, by, btnW, 20, testLabels[i], hover, false, false);
            }
        }

        // Registered Plugins Section
        extractor.text(this.font, "Installed Plugins", l.contentX(), l.listTop() - 13, TouchBarUi.TEXT_DIM);

        List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
        int rowH = 40;
        int spacing = 6;

        if (plugins.isEmpty()) {
            TouchBarUi.drawBox(extractor, l.contentX(), l.listTop(), l.gridW(), 40, TouchBarUi.SURFACE, TouchBarUi.BORDER);
            extractor.centeredText(this.font, "No Touch Bar plugins discovered.", l.contentX() + l.gridW() / 2, l.listTop() + 16, TouchBarUi.TEXT_DIM);
        } else {
            for (int i = this.pluginScrollOffset; i < plugins.size(); i++) {
                int relIdx = i - this.pluginScrollOffset;
                int pY = l.listTop() + relIdx * (rowH + spacing);
                if (pY + rowH > l.listBottom()) break;

                LiveActivityManager.PluginContainerInfo info = plugins.get(i);
                String pluginId = info.getPlugin().getPluginId();
                boolean enabled = cfg.isPluginEnabled(pluginId);
                boolean hovered = TouchBarUi.hit(mouseX, mouseY, l.contentX(), pY, l.gridW(), rowH);

                TouchBarUi.drawCard(extractor, l.contentX(), pY, l.gridW(), rowH, hovered, enabled);

                int maxNameW = Math.max(40, l.gridW() - 56);
                String name = TouchBarUi.clipText(this.font, info.getPlugin().getPluginName(), maxNameW);
                extractor.text(this.font, name, l.contentX() + 10, pY + 8, enabled ? TouchBarUi.TEXT : TouchBarUi.TEXT_DIM);

                int nameW = this.font.width(name);
                if (nameW + 70 < maxNameW) {
                    String badge = info.getModName() + " · " + pluginId;
                    extractor.text(this.font, TouchBarUi.clipText(this.font, badge, maxNameW - nameW - 10),
                            l.contentX() + 18 + nameW, pY + 8, TouchBarUi.TEXT_FAINT);
                }

                String desc = info.getPlugin().getPluginDescription();
                extractor.text(this.font, TouchBarUi.clipText(this.font, desc, l.gridW() - 52),
                        l.contentX() + 10, pY + 22, TouchBarUi.TEXT_DIM);

                TouchBarUi.drawToggleSwitch(extractor, l.contentX() + l.gridW() - 34, pY + (rowH - 12) / 2, enabled, hovered);
            }
        }
    }

    /**
     * Shared renderer for an active Live Activity inside any dynamic-width Touch Bar preview strip.
     */
    public static void renderLiveActivityPreview(GuiGraphicsExtractor extractor, Font font,
                                                 int barX, int barY, int barW, int barH,
                                                 int mouseX, int mouseY,
                                                 TouchBarLiveActivity activity, long startMs) {
        long elapsed = Math.max(0L, System.currentTimeMillis() - startMs);
        double cycleMs = 1100.0;
        double totalShineMs = activity.getFlashCount() * cycleMs;
        boolean hasShine = activity.getFlashCount() > 0 && elapsed < totalShineMs;
        double phase = hasShine ? ((elapsed % (long) cycleMs) / cycleMs) : 0.0;

        int innerBg = 0xFF000000 | (activity.getBackgroundColor() & 0x00FFFFFF);
        extractor.fill(barX, barY, barX + barW, barY + barH, innerBg);

        int contentLeftX = barX + 8;

        if (activity.isDismissible()) {
            int xBtnW = 24;
            int xBtnH = barH - 4;
            int xBtnX = barX + 3;
            int xBtnY = barY + 2;
            boolean hoverX = mouseX >= xBtnX && mouseX <= xBtnX + xBtnW && mouseY >= xBtnY && mouseY <= xBtnY + xBtnH;

            extractor.fill(xBtnX, xBtnY, xBtnX + xBtnW, xBtnY + xBtnH, hoverX ? 0xFF8C2828 : 0xFF6B1919);
            extractor.centeredText(font, "×", xBtnX + xBtnW / 2, xBtnY + (xBtnH - 8) / 2, 0xFFFFFFFF);
            contentLeftX = xBtnX + xBtnW + 8;
        }
        if (activity.isMinimizable()) {
            int mBtnW = 24;
            int mBtnH = barH - 4;
            int mBtnX = activity.isDismissible() ? (barX + 30) : (barX + 3);
            int mBtnY = barY + 2;
            boolean hoverM = mouseX >= mBtnX && mouseX <= mBtnX + mBtnW && mouseY >= mBtnY && mouseY <= mBtnY + mBtnH;

            extractor.fill(mBtnX, mBtnY, mBtnX + mBtnW, mBtnY + mBtnH, hoverM ? 0xFF424554 : 0xFF2E303B);
            extractor.centeredText(font, "v", mBtnX + mBtnW / 2, mBtnY + (mBtnH - 8) / 2, 0xFFFFFFFF);
            contentLeftX = mBtnX + mBtnW + 8;
        }

        ItemStack previewItem = activity.getPreviewItem();
        int[] face8x8 = activity.getPreviewFace8x8();
        if (previewItem != null && !previewItem.isEmpty()) {
            extractor.fakeItem(previewItem, contentLeftX, barY + (barH - 16) / 2);
            contentLeftX += 22;
        } else if (face8x8 != null && face8x8.length >= 64) {
            int faceX = contentLeftX;
            int faceY = barY + (barH - 16) / 2;
            for (int py = 0; py < 8; py++) {
                for (int px = 0; px < 8; px++) {
                    int argb = face8x8[py * 8 + px];
                    extractor.fill(faceX + px * 2, faceY + py * 2, faceX + px * 2 + 2, faceY + py * 2 + 2, argb);
                }
            }
            contentLeftX += 22;
        }

        int contentRightX = barX + barW - 3;
        List<LiveActivityButton> buttons = activity.getButtons();
        for (int i = buttons.size() - 1; i >= 0; i--) {
            LiveActivityButton btn = buttons.get(i);
            String btnText = btn.getPreviewLabel();
            int bh = barH - 4;
            int bw = btn.isIconOnly() ? bh : Math.max(40, font.width(btnText) + 12);
            int bx = contentRightX - bw;
            int by = barY + 2;
            boolean hoverBtn = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + bh;

            int baseBg = btn.getBackgroundColor() != 0 ? btn.getBackgroundColor() : 0xFF474747;
            int fillBg = hoverBtn ? TouchBarUi.mix(baseBg, 0xFFFFFFFF, 0.18f) : baseBg;
            extractor.fill(bx, by, bx + bw, by + bh, fillBg);
            extractor.centeredText(font, btnText, bx + bw / 2, by + (bh - 8) / 2, 0xFFFFFFFF);
            contentRightX = bx - 3;
        }

        int textMaxW = Math.max(0, contentRightX - contentLeftX - 6);
        if (textMaxW > 12) {
            String title = font.plainSubstrByWidth(activity.getTitle(), textMaxW);
            String subtitle = font.plainSubstrByWidth(activity.getSubtitle(), textMaxW);

            if (!subtitle.isEmpty()) {
                extractor.text(font, title, contentLeftX, barY + 6, activity.getTitleColor());
                extractor.text(font, subtitle, contentLeftX, barY + 20, activity.getSubtitleColor());
            } else {
                extractor.text(font, title, contentLeftX, barY + (barH - 8) / 2, activity.getTitleColor());
            }
        }

        float effProgress = LiveActivityManager.getEffectiveProgress(activity, startMs);
        if (effProgress >= 0.0f && activity.getProgressStyle() != LiveActivityProgressStyle.NONE) {
            int barCol = activity.getProgressColor() != 0 ? activity.getProgressColor() : activity.getTitleColor();
            extractor.fill(barX, barY + barH - 2, barX + barW, barY + barH, 0x66000000);
            int pw = Math.round(barW * Math.max(0.0f, Math.min(1.0f, effProgress)));
            if (pw > 0) {
                extractor.fill(barX, barY + barH - 2, barX + pw, barY + barH, barCol);
            }
        }

        if (hasShine) {
            double activeT = phase / 0.72;
            if (activeT >= 0.0 && activeT <= 1.0) {
                int sweepX = barX + (int) (activeT * (barW + 140)) - 70;
                int auraCol = 0x2E000000 | (activity.getFlashColor() & 0x00FFFFFF);

                extractor.enableScissor(barX, barY, barX + barW, barY + barH);
                for (int row = 0; row < barH; row++) {
                    int slantOffset = (int) (row * 0.65f);
                    int ry = barY + row;
                    extractor.fill(sweepX - 18 - slantOffset, ry, sweepX + 38 - slantOffset, ry + 1, auraCol);
                    extractor.fill(sweepX - slantOffset, ry, sweepX + 16 - slantOffset, ry + 1, 0x66FFFFFF);
                    extractor.fill(sweepX - 24 - slantOffset, ry, sweepX - 18 - slantOffset, ry + 1, 0x38FFFFFF);
                }
                extractor.fill(sweepX + 4, barY + 4, sweepX + 6, barY + 6, 0xCCFFFFFF);
                extractor.fill(sweepX - 10, barY + barH - 9, sweepX - 8, barY + barH - 7, 0xCCFFFFFF);
                extractor.disableScissor();
            }
        }
    }

    public static boolean handleLiveActivityPreviewClick(int barX, int barY, int barW, int barH,
                                                         double mouseX, double mouseY,
                                                         TouchBarLiveActivity activity, Font font) {
        if (mouseY < barY || mouseY > barY + barH || mouseX < barX || mouseX > barX + barW) {
            return false;
        }

        if (activity.isDismissible()) {
            int xBtnW = 24;
            if (mouseX >= barX + 3 && mouseX <= barX + 3 + xBtnW) {
                LiveActivityManager.onNativeDismiss();
                return true;
            }
        }
        if (activity.isMinimizable()) {
            int mBtnW = 24;
            int mBtnX = activity.isDismissible() ? (barX + 30) : (barX + 3);
            if (mouseX >= mBtnX && mouseX <= mBtnX + mBtnW) {
                LiveActivityManager.onNativeMinimize();
                return true;
            }
        }

        int contentRightX = barX + barW - 3;
        List<LiveActivityButton> buttons = activity.getButtons();
        for (int i = buttons.size() - 1; i >= 0; i--) {
            LiveActivityButton btn = buttons.get(i);
            String btnText = btn.getPreviewLabel();
            int bw = btn.isIconOnly() ? (barH - 4) : Math.max(40, font.width(btnText) + 12);
            int bx = contentRightX - bw;
            if (mouseX >= bx && mouseX <= bx + bw) {
                LiveActivityManager.onNativeButtonClick(i, btn.getId());
                return true;
            }
            contentRightX = bx - 3;
        }

        return false;
    }

    public static int getMinimizedTrayWidth(Font font, List<LiveActivityManager.ActiveEntry> entries) {
        if (entries == null || entries.isEmpty()) return 0;
        int total = 8;
        for (int i = 0; i < entries.size(); i++) {
            LiveActivityManager.ActiveEntry entry = entries.get(i);
            total += getMinimizedPillWidth(font, entry);
            if (i > 0) total += 4;
        }
        return total;
    }

    private static int getMinimizedPillWidth(Font font, LiveActivityManager.ActiveEntry entry) {
        TouchBarLiveActivity act = entry.activity;
        int w = 10;
        boolean hasIcon = (act.getPreviewItem() != null && !act.getPreviewItem().isEmpty())
                || (act.getPreviewFace8x8() != null && act.getPreviewFace8x8().length >= 64);
        if (hasIcon) w += 18;
        String lbl = LiveActivityManager.getEffectiveCompactLabel(act, entry.startMs);
        if (!lbl.isEmpty()) {
            w += (hasIcon ? 4 : 0) + font.width(lbl);
        }
        float prog = LiveActivityManager.getEffectiveProgress(act, entry.startMs);
        if (prog >= 0.0f && act.getProgressStyle() != LiveActivityProgressStyle.NONE) {
            w += ((hasIcon || !lbl.isEmpty()) ? 5 : 0) + 16;
        }
        return Math.max(26, w);
    }

    public static void renderMinimizedTrayPreview(GuiGraphicsExtractor extractor, Font font,
                                                  int barX, int barY, int barW, int barH,
                                                  int mouseX, int mouseY,
                                                  List<LiveActivityManager.ActiveEntry> entries) {
        if (entries == null || entries.isEmpty()) return;
        int trayW = getMinimizedTrayWidth(font, entries);
        int divX = barX + barW - trayW;
        extractor.fill(divX, barY + 5, divX + 1, barY + barH - 5, TouchBarUi.BORDER_HOVER);

        int curX = barX + barW - 4;
        for (int i = entries.size() - 1; i >= 0; i--) {
            LiveActivityManager.ActiveEntry entry = entries.get(i);
            TouchBarLiveActivity act = entry.activity;
            int pw = getMinimizedPillWidth(font, entry);
            int ph = barH - 8;
            int px = curX - pw;
            int py = barY + 4;
            if (px < divX + 4) break;

            boolean hovered = TouchBarUi.hit(mouseX, mouseY, px, py, pw, ph);
            int accent = act.getTitleColor() != 0 ? act.getTitleColor() : TouchBarUi.ACCENT;
            int fill = hovered ? TouchBarUi.SURFACE_ACTIVE : TouchBarUi.SURFACE;
            TouchBarUi.drawBox(extractor, px, py, pw, ph, fill, TouchBarUi.withAlpha(accent, hovered ? 0.85f : 0.45f));

            int cx = px + 5;
            ItemStack item = act.getPreviewItem();
            int[] face = act.getPreviewFace8x8();
            if (item != null && !item.isEmpty()) {
                extractor.fakeItem(item, cx, py + (ph - 16) / 2);
                cx += 18;
            } else if (face != null && face.length >= 64) {
                int fy = py + (ph - 16) / 2;
                for (int r = 0; r < 8; r++) {
                    for (int c = 0; c < 8; c++) {
                        extractor.fill(cx + c * 2, fy + r * 2, cx + c * 2 + 2, fy + r * 2 + 2, face[r * 8 + c]);
                    }
                }
                cx += 18;
            }

            String lbl = LiveActivityManager.getEffectiveCompactLabel(act, entry.startMs);
            if (!lbl.isEmpty()) {
                if (cx > px + 5) cx += 4;
                extractor.text(font, lbl, cx, py + (ph - 8) / 2, TouchBarUi.TEXT);
                cx += font.width(lbl);
            }

            float prog = LiveActivityManager.getEffectiveProgress(act, entry.startMs);
            if (prog >= 0.0f && act.getProgressStyle() != LiveActivityProgressStyle.NONE) {
                if (cx > px + 5) cx += 5;
                int pCol = act.getProgressColor() != 0 ? act.getProgressColor() : accent;
                int gw = 16;
                int gy = py + (ph - 5) / 2;
                extractor.fill(cx, gy, cx + gw, gy + 5, 0xFF0A0810);
                int fw = Math.round(gw * Math.max(0.0f, Math.min(1.0f, prog)));
                if (fw > 0) {
                    extractor.fill(cx, gy, cx + fw, gy + 5, pCol);
                }
            }

            curX = px - 4;
        }
    }

    public static boolean handleMinimizedTrayPreviewClick(int barX, int barY, int barW, int barH,
                                                        double mouseX, double mouseY, Font font,
                                                        List<LiveActivityManager.ActiveEntry> entries) {
        if (entries == null || entries.isEmpty()) return false;
        int trayW = getMinimizedTrayWidth(font, entries);
        int divX = barX + barW - trayW;
        int curX = barX + barW - 4;
        for (int i = entries.size() - 1; i >= 0; i--) {
            LiveActivityManager.ActiveEntry entry = entries.get(i);
            int pw = getMinimizedPillWidth(font, entry);
            int ph = barH - 8;
            int px = curX - pw;
            int py = barY + 4;
            if (px < divX + 4) break;

            if (TouchBarUi.hit(mouseX, mouseY, px, py, pw, ph)) {
                LiveActivityManager.onNativeExpand(entry.activity.getId());
                return true;
            }
            curX = px - 4;
        }
        return false;
    }

    public static void triggerDemoProgressActivity() {
        TouchBarLiveActivity demo = TouchBarLiveActivity.builder("demo:brewing_timer")
                .pluginId("minecrafttouchbar:advancements")
                .title("Potion Brewing")
                .subtitle("Swiftness II · 25s remaining")
                .titleColor(0xFF70D8FF)
                .subtitleColor(0xFFDDDDDD)
                .backgroundColor(0xFF1D1F28)
                .dismissible(true)
                .minimizable(true)
                .startMinimized(true)
                .autoCountdownProgress(true)
                .progressStyle(LiveActivityProgressStyle.RING)
                .progressColor(0xFF55FFAA)
                .iconItemStack(McCompat.createItemStack(Items.BREWING_STAND))
                .durationMs(25000)
                .priority(LiveActivityPriority.NORMAL)
                .addButton(LiveActivityButton.builder("done", "Done")
                        .backgroundColor(0xFF285838)
                        .closeOnClick(true)
                        .build())
                .build();
        TouchBarAPI.showLiveActivity(demo);
    }
}
