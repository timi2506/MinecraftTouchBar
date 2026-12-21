package com.timi2506.minecrafttouchbar.client.gui;

import com.timi2506.minecrafttouchbar.api.LiveActivityButton;
import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import com.timi2506.minecrafttouchbar.client.config.ModConfig;
import com.timi2506.minecrafttouchbar.client.liveactivity.LiveActivityManager;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.AdvancementLiveActivityPlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.HypixelPartyInvitePlugin;
import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.TpaRequestPlugin;
import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Configuration, testing, and plugin management screen for Touch Bar Live Activities.
 */
public class LiveActivitiesScreen extends Screen {
    private final Screen parent;
    private Button toggleLiveBtn;
    private Button testAchievementBtn;
    private Button testPartyBtn;
    private Button testTpaBtn;
    private Button backBtn;
    private int pluginScrollOffset = 0;

    public LiveActivitiesScreen(Screen parent) {
        super(Component.literal("Live Activities & Plugins"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearWidgets();

        int centerX = this.width / 2;
        ModConfig cfg = ModConfig.get();

        // Top controls row (below the live Touch Bar preview strip)
        int btnY = 74;
        this.toggleLiveBtn = Button.builder(
                Component.literal("Live: " + (cfg.enableLiveActivities ? "ON" : "OFF")),
                btn -> {
                    cfg.enableLiveActivities = !cfg.enableLiveActivities;
                    cfg.save();
                    btn.setMessage(Component.literal("Live: " + (cfg.enableLiveActivities ? "ON" : "OFF")));
                    if (!cfg.enableLiveActivities) {
                        LiveActivityManager.dismissAll();
                    }
                }
        ).bounds(centerX - 230, btnY, 82, 20).build();
        this.addRenderableWidget(this.toggleLiveBtn);

        this.testAchievementBtn = Button.builder(
                Component.literal("🏆 Advancement"),
                btn -> AdvancementLiveActivityPlugin.triggerDemoAdvancement()
        ).bounds(centerX - 144, btnY, 120, 20).build();
        this.addRenderableWidget(this.testAchievementBtn);

        this.testPartyBtn = Button.builder(
                Component.literal("🎉 Party Invite"),
                btn -> HypixelPartyInvitePlugin.triggerDemoPartyInvite()
        ).bounds(centerX - 20, btnY, 120, 20).build();
        this.addRenderableWidget(this.testPartyBtn);

        this.testTpaBtn = Button.builder(
                Component.literal("🌀 Test TPA"),
                btn -> TpaRequestPlugin.triggerDemoTpaRequest()
        ).bounds(centerX + 104, btnY, 126, 20).build();
        this.addRenderableWidget(this.testTpaBtn);

        // Bottom Back button
        this.backBtn = Button.builder(Component.literal("← Back to Touch Bar Editor"), btn -> onClose())
                .bounds(centerX - 95, this.height - 28, 190, 20)
                .build();
        this.addRenderableWidget(this.backBtn);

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
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
        int listTop = 114;
        int listBottom = this.height - 38;
        int visibleRows = Math.max(1, (listBottom - listTop) / 42);
        int maxScroll = Math.max(0, plugins.size() - visibleRows);
        if (verticalAmount != 0 && maxScroll > 0) {
            this.pluginScrollOffset = (int) Math.max(0, Math.min(maxScroll, this.pluginScrollOffset - Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == 0) {
            double mouseX = event.x();
            double mouseY = event.y();

            int centerX = this.width / 2;
            int barW = 460;
            int barH = 38;
            int barX = centerX - barW / 2;
            int barY = 26;

            TouchBarLiveActivity active = LiveActivityManager.getCurrentActivity();
            if (active != null && handleLiveActivityPreviewClick(barX, barY, barW, barH, mouseX, mouseY, active, this.font)) {
                return true;
            }

            // Check plugin enable/disable toggle buttons
            List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
            int listTop = 114;
            int listBottom = this.height - 38;
            int rowH = 38;
            int spacing = 4;

            for (int i = this.pluginScrollOffset; i < plugins.size(); i++) {
                int relIdx = i - this.pluginScrollOffset;
                int pY = listTop + relIdx * (rowH + spacing);
                if (pY + rowH > listBottom) break;

                int toggleW = 84;
                int toggleH = 20;
                int toggleX = barX + barW - toggleW - 8;
                int toggleY = pY + (rowH - toggleH) / 2;

                if (mouseX >= toggleX && mouseX <= toggleX + toggleW && mouseY >= toggleY && mouseY <= toggleY + toggleH) {
                    LiveActivityManager.PluginContainerInfo info = plugins.get(i);
                    String pluginId = info.getPlugin().getPluginId();
                    ModConfig cfg = ModConfig.get();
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
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        this.extractMenuBackground(extractor);

        int centerX = this.width / 2;
        extractor.centeredText(this.font, "Live Activities & Plugin System", centerX, 8, 0xFFFFD700);

        int barW = 460;
        int barH = 38;
        int barX = centerX - barW / 2;
        int barY = 26;

        TouchBarLiveActivity active = LiveActivityManager.getCurrentActivity();
        if (active != null) {
            renderLiveActivityPreview(
                    extractor, this.font, barX, barY, barW, barH, mouseX, mouseY,
                    active, LiveActivityManager.getCurrentActivityStartMs()
            );
        } else {
            extractor.fill(barX - 2, barY - 2, barX + barW + 2, barY + barH + 2, 0xFF101010);
            extractor.fill(barX, barY, barX + barW, barY + barH, 0xFF1C1C1C);
            extractor.centeredText(
                    this.font,
                    "No active Live Activity — click a Test button below to preview!",
                    centerX, barY + 15, 0xFF888888
            );
        }

        // Registered Plugins Section
        extractor.text(this.font, "Installed Touch Bar Plugins (Fabric entrypoint: \"minecrafttouchbar\"):", barX, 101, 0xFF55FFFF);

        List<LiveActivityManager.PluginContainerInfo> plugins = LiveActivityManager.getRegisteredPlugins();
        int listTop = 114;
        int listBottom = this.height - 38;
        int rowH = 38;
        int spacing = 4;

        if (plugins.isEmpty()) {
            extractor.centeredText(this.font, "No Touch Bar plugins discovered.", centerX, listTop + 20, 0xFF777777);
        } else {
            ModConfig cfg = ModConfig.get();
            for (int i = this.pluginScrollOffset; i < plugins.size(); i++) {
                int relIdx = i - this.pluginScrollOffset;
                int pY = listTop + relIdx * (rowH + spacing);
                if (pY + rowH > listBottom) break;

                LiveActivityManager.PluginContainerInfo info = plugins.get(i);
                String pluginId = info.getPlugin().getPluginId();
                boolean enabled = cfg.isPluginEnabled(pluginId);

                // Card Frame
                int borderColor = enabled ? 0xFF4CAF50 : 0xFF555555;
                extractor.fill(barX, pY, barX + barW, pY + rowH, 0xFF202226);
                extractor.fill(barX, pY, barX + barW, pY + 1, borderColor);
                extractor.fill(barX, pY, barX + 1, pY + rowH, borderColor);
                extractor.fill(barX, pY + rowH - 1, barX + barW, pY + rowH, 0xFF0E0F12);
                extractor.fill(barX + barW - 1, pY, barX + barW, pY + rowH, 0xFF0E0F12);

                // Title + Mod badge
                String name = info.getPlugin().getPluginName();
                extractor.text(this.font, name, barX + 10, pY + 5, enabled ? 0xFFFFFFFF : 0xFF888888);
                int nameW = this.font.width(name);
                String badge = "[" + info.getModName() + " • " + pluginId + "]";
                int maxBadgeW = Math.max(40, barW - nameW - 115);
                String clippedBadge = this.font.plainSubstrByWidth(badge, maxBadgeW);
                extractor.text(this.font, clippedBadge, barX + 16 + nameW, pY + 5, 0xFF88AABB);

                // Description
                String desc = info.getPlugin().getPluginDescription();
                String clippedDesc = this.font.plainSubstrByWidth(desc, barW - 112);
                extractor.text(this.font, clippedDesc, barX + 10, pY + 20, 0xFFAAAAAA);

                // Toggle button
                int toggleW = 84;
                int toggleH = 20;
                int toggleX = barX + barW - toggleW - 8;
                int toggleY = pY + (rowH - toggleH) / 2;
                boolean hoverToggle = mouseX >= toggleX && mouseX <= toggleX + toggleW && mouseY >= toggleY && mouseY <= toggleY + toggleH;

                int tBg = enabled ? (hoverToggle ? 0xFF2E8B34 : 0xFF1F6B24) : (hoverToggle ? 0xFF5A2525 : 0xFF421A1A);
                extractor.fill(toggleX, toggleY, toggleX + toggleW, toggleY + toggleH, tBg);
                extractor.fill(toggleX, toggleY, toggleX + toggleW, toggleY + 1, 0xFFAAAAAA);
                extractor.fill(toggleX, toggleY, toggleX + 1, toggleY + toggleH, 0xFFAAAAAA);
                extractor.fill(toggleX, toggleY + toggleH - 1, toggleX + toggleW, toggleY + toggleH, 0xFF111111);
                extractor.fill(toggleX + toggleW - 1, toggleY, toggleX + toggleW, toggleY + toggleH, 0xFF111111);
                extractor.centeredText(
                        this.font,
                        enabled ? "Enabled: ON" : "Enabled: OFF",
                        toggleX + toggleW / 2, toggleY + 6,
                        enabled ? 0xFFCCFFCC : 0xFFFFBBBB
                );
            }
        }

        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
    }

    /**
     * Shared renderer for an active Live Activity inside the 460x38 on-screen Touch Bar strip.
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

        // 1. Frameless dark Minecraft background (zero frame/border around party invite or advancement)
        int innerBg = 0xFF000000 | (activity.getBackgroundColor() & 0x00FFFFFF);
        extractor.fill(barX, barY, barX + barW, barY + barH, innerBg);

        int contentLeftX = barX + 8;

        // Leftmost Dismiss [✕] Button (flush edge)
        if (activity.isDismissible()) {
            int xBtnW = 26;
            int xBtnH = barH;
            int xBtnX = barX;
            int xBtnY = barY;
            boolean hoverX = mouseX >= xBtnX && mouseX <= xBtnX + xBtnW && mouseY >= xBtnY && mouseY <= xBtnY + xBtnH;

            extractor.fill(xBtnX, xBtnY, xBtnX + xBtnW, xBtnY + xBtnH, hoverX ? 0xFF8C2828 : 0xFF6B1919);
            extractor.fill(xBtnX, xBtnY, xBtnX + xBtnW, xBtnY + 1, 0xFFFF7777);
            extractor.fill(xBtnX, xBtnY, xBtnX + 1, xBtnY + xBtnH, 0xFFFF7777);
            extractor.fill(xBtnX, xBtnY + xBtnH - 1, xBtnX + xBtnW, xBtnY + xBtnH, 0xFF3A0A0A);
            extractor.fill(xBtnX + xBtnW - 1, xBtnY, xBtnX + xBtnW, xBtnY + xBtnH, 0xFF3A0A0A);
            extractor.centeredText(font, "✕", xBtnX + xBtnW / 2, xBtnY + (xBtnH - 8) / 2, 0xFFFFFFFF);

            contentLeftX = xBtnX + xBtnW + 8;
        }

        // 2. Icon (ItemStack OR 8x8 Player Head)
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

        // 3. Right-aligned interactive buttons (flush right edge, zero auto-padding)
        int contentRightX = barX + barW;
        List<LiveActivityButton> buttons = activity.getButtons();
        for (int i = buttons.size() - 1; i >= 0; i--) {
            LiveActivityButton btn = buttons.get(i);
            int bw = Math.max(40, font.width(btn.getLabel()) + 10);
            int bh = barH;
            int bx = contentRightX - bw;
            int by = barY;
            boolean hoverBtn = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + bh;

            int baseBg = btn.getBackgroundColor() != 0 ? btn.getBackgroundColor() : 0xFF474747;
            int fillBg = hoverBtn ? lerpArgb(baseBg, 0xFFFFFFFF, 0.18f) : baseBg;
            extractor.fill(bx, by, bx + bw, by + bh, fillBg);
            extractor.fill(bx, by, bx + bw, by + 1, lerpArgb(fillBg, 0xFFFFFFFF, 0.35f));
            extractor.fill(bx, by, bx + 1, by + bh, lerpArgb(fillBg, 0xFFFFFFFF, 0.35f));
            extractor.fill(bx, by + bh - 1, bx + bw, by + bh, 0xFF101010);
            extractor.fill(bx + bw - 1, by, bx + bw, by + bh, 0xFF101010);
            extractor.centeredText(font, btn.getLabel(), bx + bw / 2, by + (bh - 8) / 2, 0xFFFFFFFF);

            contentRightX = bx;
        }

        // 4. Title & Subtitle in remaining middle region
        int textMaxW = Math.max(0, contentRightX - contentLeftX - 6);
        if (textMaxW > 12) {
            String title = font.plainSubstrByWidth(activity.getTitle(), textMaxW);
            String subtitle = font.plainSubstrByWidth(activity.getSubtitle(), textMaxW);

            if (!subtitle.isEmpty()) {
                extractor.text(font, title, contentLeftX, barY + 6, activity.getTitleColor());
                extractor.text(font, subtitle, contentLeftX, barY + 20, activity.getSubtitleColor());
            } else {
                extractor.text(font, title, contentLeftX, barY + 14, activity.getTitleColor());
            }
        }

        // 5. Shiny specular sweep animation ABOVE the view (on top of background, icon, and text)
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
                // Crisp specular glint sparkles along top & bottom of beam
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
            int xBtnW = 26;
            if (mouseX >= barX && mouseX <= barX + xBtnW) {
                LiveActivityManager.onNativeDismiss();
                return true;
            }
        }

        int contentRightX = barX + barW;
        List<LiveActivityButton> buttons = activity.getButtons();
        for (int i = buttons.size() - 1; i >= 0; i--) {
            LiveActivityButton btn = buttons.get(i);
            int bw = Math.max(40, font.width(btn.getLabel()) + 10);
            int bx = contentRightX - bw;
            if (mouseX >= bx && mouseX <= bx + bw) {
                LiveActivityManager.onNativeButtonClick(i, btn.getId());
                return true;
            }
            contentRightX = bx;
        }

        return false;
    }

    private static int lerpArgb(int c1, int c2, float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
