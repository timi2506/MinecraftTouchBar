package com.timi2506.minecrafttouchbar.client.gui;

import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Compatibility base Screen that supports both Minecraft 26.2/26.3 (4-arg extractRenderState/extractBackground)
 * and Minecraft 26.4+ (1-arg extractRenderState/extractBackground).
 */
public abstract class TouchBarScreen extends Screen {
    private static final MethodHandle SUPER_EXTRACT_RENDER_STATE_1;
    private static final MethodHandle SUPER_EXTRACT_PANORAMA_1;

    static {
        MethodHandle render1 = null;
        MethodHandle panorama1 = null;
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        try {
            render1 = lookup.findSpecial(
                    Screen.class,
                    "extractRenderState",
                    MethodType.methodType(void.class, GuiGraphicsExtractor.class),
                    TouchBarScreen.class
            );
        } catch (Throwable ignored) {
        }
        try {
            panorama1 = lookup.findSpecial(
                    Screen.class,
                    "extractPanorama",
                    MethodType.methodType(void.class, GuiGraphicsExtractor.class),
                    TouchBarScreen.class
            );
        } catch (Throwable ignored) {
        }
        SUPER_EXTRACT_RENDER_STATE_1 = render1;
        SUPER_EXTRACT_PANORAMA_1 = panorama1;
    }

    protected TouchBarScreen(Component title) {
        super(title);
    }

    protected abstract void renderTouchBarScreen(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick);

    protected void renderTouchBarOverlay(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
    }

    private void renderTouchBarBackdrop(GuiGraphicsExtractor extractor, float partialTick) {
        if (this.minecraft != null && this.minecraft.level == null) {
            if (SUPER_EXTRACT_PANORAMA_1 != null) {
                try {
                    SUPER_EXTRACT_PANORAMA_1.invoke(this, extractor);
                } catch (Throwable t) {
                    throw new RuntimeException(t);
                }
            } else {
                this.extractPanorama(extractor, partialTick);
            }
        }
        this.extractBlurredBackground(extractor);
        extractor.fill(0, 0, this.width, this.height, TouchBarUi.BACKDROP);
    }

    // Minecraft 26.2 & 26.3
    @Override
    public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        renderTouchBarBackdrop(extractor, partialTick);
    }

    // Minecraft 26.4+
    public void extractBackground(GuiGraphicsExtractor extractor) {
        renderTouchBarBackdrop(extractor, McCompat.getPartialTicks(extractor));
    }

    // Minecraft 26.2 & 26.3
    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        renderTouchBarScreen(extractor, mouseX, mouseY, partialTick);
        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
        renderTouchBarOverlay(extractor, mouseX, mouseY, partialTick);
    }

    // Minecraft 26.4+
    public void extractRenderState(GuiGraphicsExtractor extractor) {
        int mouseX = McCompat.getMouseX(extractor);
        int mouseY = McCompat.getMouseY(extractor);
        float partialTick = McCompat.getPartialTicks(extractor);

        renderTouchBarScreen(extractor, mouseX, mouseY, partialTick);
        if (SUPER_EXTRACT_RENDER_STATE_1 != null) {
            try {
                SUPER_EXTRACT_RENDER_STATE_1.invoke(this, extractor);
            } catch (Throwable t) {
                throw new RuntimeException(t);
            }
        }
        renderTouchBarOverlay(extractor, mouseX, mouseY, partialTick);
    }
}
