package com.timi2506.minecrafttouchbar.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Shared Hotwire-inspired visual theme, color palette, and adaptive UI primitives
 * for MinecraftTouchBar configuration screens.
 */
public final class TouchBarUi {
    public static final int BACKDROP = 0xD80A0810;
    public static final int SHELL = 0xF0120D1A;
    public static final int SIDEBAR = 0xF50E0A15;
    public static final int SURFACE = 0xFF171224;
    public static final int SURFACE_HOVER = 0xFF201933;
    public static final int SURFACE_ACTIVE = 0xFF281F40;
    public static final int TRACK = 0xFF1F1830;
    public static final int BORDER = 0xFF251D38;
    public static final int BORDER_HOVER = 0xFF4B3C70;
    public static final int HAIRLINE = 0xFF1C152B;
    public static final int DARK_OUTLINE = 0xFF09070F;

    public static final int ACCENT = 0xFF9E7BE0;
    public static final int ACCENT_ROSE = 0xFFE06DAC;
    public static final int ACCENT_SOFT = 0xFF886CBC;

    public static final int TEXT = 0xFFEBE6F6;
    public static final int TEXT_DIM = 0xFF8F82B0;
    public static final int TEXT_FAINT = 0xFF5F557A;

    public static final int GOOD = 0xFF8EE3A8;
    public static final int WARN = 0xFFFFC94D;
    public static final int BAD = 0xFFFF8A8A;
    public static final int SCRIM = 0xB808060D;

    private TouchBarUi() {
    }

    public static int mix(int c1, int c2, float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = Math.round(a1 + (a2 - a1) * t);
        int r = Math.round(r1 + (r2 - r1) * t);
        int g = Math.round(g1 + (g2 - g1) * t);
        int b = Math.round(b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int withAlpha(int argb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(((argb >>> 24) & 0xFF) * Math.max(0.0f, Math.min(1.0f, alpha)))));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static String clipText(Font font, String text, int maxW) {
        if (text == null || text.isEmpty() || maxW <= 0) {
            return "";
        }
        if (font.width(text) <= maxW) {
            return text;
        }
        int ellW = font.width("...");
        if (maxW <= ellW) {
            return font.plainSubstrByWidth(text, maxW);
        }
        return font.plainSubstrByWidth(text, maxW - ellW) + "...";
    }

    public static void drawBox(GuiGraphicsExtractor extractor, int x, int y, int w, int h, int fill, int border) {
        if (w <= 0 || h <= 0) return;
        extractor.fill(x, y, x + w, y + h, fill);
        if ((border >>> 24) != 0) {
            extractor.fill(x, y, x + w, y + 1, border);
            extractor.fill(x, y + h - 1, x + w, y + h, border);
            extractor.fill(x, y + 1, x + 1, y + h - 1, border);
            extractor.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
        }
    }

    public static void drawPanel(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
        // Soft 3-step outer shadow
        extractor.fill(x - 4, y - 3, x + w + 4, y + h + 5, 0x20000000);
        extractor.fill(x - 2, y - 2, x + w + 2, y + h + 3, 0x38000000);
        extractor.fill(x - 1, y - 1, x + w + 1, y + h + 1, DARK_OUTLINE);
        drawBox(extractor, x, y, w, h, SHELL, BORDER);
    }

    public static void drawCard(GuiGraphicsExtractor extractor, int x, int y, int w, int h, boolean hovered, boolean active) {
        int fill = active ? mix(SURFACE, ACCENT, hovered ? 0.14f : 0.09f) : (hovered ? SURFACE_HOVER : SURFACE);
        int border = active ? mix(BORDER_HOVER, ACCENT, hovered ? 0.65f : 0.45f) : (hovered ? BORDER_HOVER : BORDER);
        drawBox(extractor, x, y, w, h, fill, border);
    }

    public static void drawNavItem(GuiGraphicsExtractor extractor, Font font, int x, int y, int w, int h,
                                   String label, String badge, boolean selected, boolean hovered, int accent) {
        if (selected) {
            extractor.fill(x, y, x + w, y + h, withAlpha(accent, hovered ? 0.16f : 0.12f));
            extractor.fill(x, y + 3, x + 2, y + h - 3, accent);
        } else if (hovered) {
            extractor.fill(x, y, x + w, y + h, withAlpha(SURFACE_HOVER, 0.85f));
        }

        int badgeW = 0;
        if (badge != null && !badge.isEmpty()) {
            badgeW = font.width(badge) + 8;
        }

        int textX = x + 9;
        int maxTextW = Math.max(8, w - 14 - badgeW);
        String clipped = clipText(font, label, maxTextW);
        int textColor = selected ? TEXT : (hovered ? TEXT : TEXT_DIM);
        extractor.text(font, clipped, textX, y + (h - 8) / 2, textColor);

        if (badge != null && !badge.isEmpty()) {
            int bx = x + w - font.width(badge) - 7;
            int badgeCol = selected ? mix(TEXT_DIM, accent, 0.5f) : TEXT_FAINT;
            extractor.text(font, badge, bx, y + (h - 8) / 2, badgeCol);
        }
    }

    public static void drawNavItemWithIcon(GuiGraphicsExtractor extractor, Font font, int x, int y, int w, int h,
                                           String label, String badge, boolean selected, boolean hovered, int accent,
                                           int iconW, Runnable drawIcon) {
        if (selected) {
            extractor.fill(x, y, x + w, y + h, withAlpha(accent, hovered ? 0.16f : 0.12f));
            extractor.fill(x, y + 3, x + 2, y + h - 3, accent);
        } else if (hovered) {
            extractor.fill(x, y, x + w, y + h, withAlpha(SURFACE_HOVER, 0.85f));
        }

        if (drawIcon != null) {
            drawIcon.run();
        }

        int badgeW = 0;
        if (badge != null && !badge.isEmpty()) {
            badgeW = font.width(badge) + 8;
        }

        int textX = x + 7 + iconW + 5;
        int maxTextW = Math.max(8, w - (textX - x) - 5 - badgeW);
        String clipped = clipText(font, label, maxTextW);
        int textColor = selected ? TEXT : (hovered ? TEXT : TEXT_DIM);
        extractor.text(font, clipped, textX, y + (h - 8) / 2, textColor);

        if (badge != null && !badge.isEmpty()) {
            int bx = x + w - font.width(badge) - 7;
            int badgeCol = selected ? mix(TEXT_DIM, accent, 0.5f) : TEXT_FAINT;
            extractor.text(font, badge, bx, y + (h - 8) / 2, badgeCol);
        }
    }

    public static void drawSmallCog(GuiGraphicsExtractor extractor, int x, int y, int color) {
        int cx = x + 6;
        int cy = y + 6;
        extractor.fill(cx - 1, cy - 5, cx + 1, cy - 3, color);
        extractor.fill(cx - 1, cy + 3, cx + 1, cy + 5, color);
        extractor.fill(cx - 5, cy - 1, cx - 3, cy + 1, color);
        extractor.fill(cx + 3, cy - 1, cx + 5, cy + 1, color);
        extractor.fill(cx - 4, cy - 4, cx - 2, cy - 2, color);
        extractor.fill(cx + 2, cy - 4, cx + 4, cy - 2, color);
        extractor.fill(cx - 4, cy + 2, cx - 2, cy + 4, color);
        extractor.fill(cx + 2, cy + 2, cx + 4, cy + 4, color);
        extractor.fill(cx - 3, cy - 3, cx + 3, cy + 3, color);
        extractor.fill(cx - 1, cy - 1, cx + 1, cy + 1, SIDEBAR);
    }

    public static void drawTopTab(GuiGraphicsExtractor extractor, Font font, int x, int y, int w, int h,
                                  String label, boolean selected, boolean hovered, int accent) {
        if (selected) {
            extractor.fill(x, y, x + w, y + h, withAlpha(accent, 0.12f));
            extractor.fill(x + 4, y + h - 2, x + w - 4, y + h, accent);
        } else if (hovered) {
            extractor.fill(x, y, x + w, y + h, withAlpha(SURFACE_HOVER, 0.7f));
        }
        String clipped = clipText(font, label, w - 8);
        extractor.centeredText(font, clipped, x + w / 2, y + (h - 8) / 2, selected ? TEXT : (hovered ? TEXT : TEXT_DIM));
    }

    public static void drawButton(GuiGraphicsExtractor extractor, Font font, int x, int y, int w, int h,
                                  String label, boolean hovered, boolean primary, boolean danger) {
        int fill;
        int border;
        int textCol;

        if (primary) {
            fill = hovered ? mix(ACCENT, 0xFFFFFFFF, 0.12f) : mix(ACCENT, SURFACE, 0.22f);
            border = hovered ? mix(ACCENT, 0xFFFFFFFF, 0.30f) : ACCENT;
            textCol = TEXT;
        } else if (danger) {
            fill = hovered ? withAlpha(BAD, 0.22f) : SURFACE;
            border = hovered ? BAD : BORDER;
            textCol = hovered ? BAD : TEXT_DIM;
        } else {
            fill = hovered ? SURFACE_HOVER : SURFACE;
            border = hovered ? BORDER_HOVER : BORDER;
            textCol = hovered ? TEXT : TEXT_DIM;
        }

        drawBox(extractor, x, y, w, h, fill, border);
        String clipped = clipText(font, label, Math.max(8, w - 8));
        extractor.centeredText(font, clipped, x + w / 2, y + (h - 8) / 2, textCol);
    }

    public static void drawIconButton(GuiGraphicsExtractor extractor, Font font, int x, int y, int size,
                                      String glyph, boolean hovered, int accent) {
        int fill = hovered ? withAlpha(accent, 0.20f) : TRACK;
        int border = hovered ? accent : BORDER;
        int col = hovered ? TEXT : TEXT_DIM;
        drawBox(extractor, x, y, size, size, fill, border);
        extractor.centeredText(font, glyph, x + size / 2, y + (size - 8) / 2, col);
    }

    public static void drawCogButton(GuiGraphicsExtractor extractor, int x, int y, int size, boolean hovered) {
        int fill = hovered ? withAlpha(ACCENT, 0.20f) : TRACK;
        int border = hovered ? ACCENT : BORDER;
        int col = hovered ? TEXT : TEXT_DIM;
        drawBox(extractor, x, y, size, size, fill, border);

        int cx = x + size / 2;
        int cy = y + size / 2;
        // Cardinal teeth (top, bottom, left, right)
        extractor.fill(cx - 1, cy - 5, cx + 1, cy - 3, col);
        extractor.fill(cx - 1, cy + 3, cx + 1, cy + 5, col);
        extractor.fill(cx - 5, cy - 1, cx - 3, cy + 1, col);
        extractor.fill(cx + 3, cy - 1, cx + 5, cy + 1, col);
        // Diagonal teeth
        extractor.fill(cx - 4, cy - 4, cx - 2, cy - 2, col);
        extractor.fill(cx + 2, cy - 4, cx + 4, cy - 2, col);
        extractor.fill(cx - 4, cy + 2, cx - 2, cy + 4, col);
        extractor.fill(cx + 2, cy + 2, cx + 4, cy + 4, col);
        // Outer ring
        extractor.fill(cx - 3, cy - 3, cx + 3, cy + 3, col);
        // Center hole
        extractor.fill(cx - 1, cy - 1, cx + 1, cy + 1, fill);
    }

    public static void drawToggleSwitch(GuiGraphicsExtractor extractor, int x, int y, boolean on, boolean hovered) {
        int w = 24;
        int h = 12;
        int trackFill = on ? (hovered ? mix(ACCENT, 0xFFFFFFFF, 0.12f) : ACCENT) : (hovered ? SURFACE_ACTIVE : TRACK);
        int trackBorder = on ? mix(ACCENT, 0xFFFFFFFF, 0.25f) : (hovered ? BORDER_HOVER : BORDER);
        drawBox(extractor, x, y, w, h, trackFill, trackBorder);

        int knobX = on ? (x + w - 10) : (x + 2);
        int knobY = y + 2;
        int knobCol = on ? TEXT : (hovered ? TEXT : TEXT_DIM);
        extractor.fill(knobX, knobY, knobX + 8, knobY + 8, knobCol);
    }

    public static int drawPillBadge(GuiGraphicsExtractor extractor, Font font, int x, int y, String text, int color) {
        int pw = font.width(text) + 8;
        int ph = 11;
        drawBox(extractor, x, y, pw, ph, withAlpha(color, 0.14f), withAlpha(color, 0.45f));
        extractor.text(font, text, x + 4, y + 2, color);
        return pw;
    }

    public static void drawSegmentedToggle(GuiGraphicsExtractor extractor, Font font, int x, int y, int w, int h,
                                           String leftLabel, String rightLabel, boolean rightSelected,
                                           int mouseX, int mouseY) {
        drawBox(extractor, x, y, w, h, TRACK, BORDER);
        int halfW = w / 2;
        boolean hoverLeft = hit(mouseX, mouseY, x, y, halfW, h);
        boolean hoverRight = hit(mouseX, mouseY, x + halfW, y, w - halfW, h);

        if (!rightSelected) {
            drawBox(extractor, x + 1, y + 1, halfW - 1, h - 2, SURFACE_ACTIVE, ACCENT);
        } else if (hoverLeft) {
            extractor.fill(x + 1, y + 1, x + halfW, y + h - 1, SURFACE_HOVER);
        }

        if (rightSelected) {
            drawBox(extractor, x + halfW, y + 1, w - halfW - 1, h - 2, SURFACE_ACTIVE, ACCENT);
        } else if (hoverRight) {
            extractor.fill(x + halfW, y + 1, x + w - 1, y + h - 1, SURFACE_HOVER);
        }

        extractor.centeredText(font, clipText(font, leftLabel, halfW - 6), x + halfW / 2, y + (h - 8) / 2,
                !rightSelected ? TEXT : (hoverLeft ? TEXT : TEXT_DIM));
        extractor.centeredText(font, clipText(font, rightLabel, w - halfW - 6), x + halfW + (w - halfW) / 2, y + (h - 8) / 2,
                rightSelected ? TEXT : (hoverRight ? TEXT : TEXT_DIM));
    }

    public static void drawInputWell(GuiGraphicsExtractor extractor, int x, int y, int w, int h, boolean focused) {
        drawBox(extractor, x, y, w, h, TRACK, focused ? ACCENT : BORDER);
    }

    public static void drawScrollbar(GuiGraphicsExtractor extractor, int x, int y, int h,
                                     int scroll, int maxScroll, int contentH, int viewportH, boolean hovered) {
        if (maxScroll <= 0 || h <= 0) return;
        extractor.fill(x, y, x + 4, y + h, withAlpha(TRACK, 0.8f));
        int thumbH = Math.max(18, (int) ((viewportH / (double) Math.max(1, contentH)) * h));
        thumbH = Math.min(h, thumbH);
        int thumbY = y + (int) ((scroll / (double) maxScroll) * (h - thumbH));
        int thumbCol = hovered ? ACCENT : BORDER_HOVER;
        extractor.fill(x, thumbY, x + 4, thumbY + thumbH, thumbCol);
    }

    public static void drawDragGrip(GuiGraphicsExtractor extractor, int x, int y, int color) {
        for (int r = 0; r < 3; r++) {
            extractor.fill(x, y + r * 3, x + 1, y + r * 3 + 1, color);
            extractor.fill(x + 3, y + r * 3, x + 4, y + r * 3 + 1, color);
        }
    }
}
